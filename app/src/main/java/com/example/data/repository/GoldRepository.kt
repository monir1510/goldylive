package com.example.data.repository

import com.example.domain.model.SyncFailure
import com.example.domain.model.SyncFailedException
import com.example.data.remote.BajusFetchException
import com.example.domain.model.SyncErrorKind
import com.example.domain.model.afterFiring
import com.example.domain.model.afterUserToggle
import com.example.domain.model.shouldFire
import com.example.data.local.AlertEventEntity
import com.example.data.local.CurrentGoldPriceEntity
import com.example.data.local.GoldDao
import com.example.data.local.PriceHistoryEntity
import com.example.data.local.TargetAlertEntity
import com.example.data.preferences.AlertPreferences
import com.example.data.preferences.AlertPreferencesRepository
import com.example.data.remote.BajusPriceFetcher
import com.example.domain.format.BdtFormatter
import com.example.domain.model.AlertCondition
import com.example.domain.model.AlertEvent
import com.example.domain.model.GoldCategory
import com.example.domain.model.GoldPriceItem
import com.example.domain.model.PricePoint
import com.example.domain.model.TargetAlert
import com.example.notifications.GoldNotificationHelper
import com.example.ui.theme.GoldThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.abs

data class SyncOutcome(
    val rates: List<GoldPriceItem>,
    val movementTriggered: Boolean,
    val targetsTriggeredCount: Int
)

class GoldRepository(
    private val dao: GoldDao,
    private val fetcher: BajusPriceFetcher,
    private val preferencesRepository: AlertPreferencesRepository,
    private val notificationHelper: GoldNotificationHelper,
    private val onPricesChanged: suspend () -> Unit = {}
) {

    val currentPrices: Flow<List<GoldPriceItem>> = dao.observeCurrentPrices().map { entities ->
        entities.map { it.toDomain() }.sortedBy { it.category.sortOrder }
    }

    fun observeHistory(category: GoldCategory): Flow<List<PricePoint>> =
        dao.observeHistoryForCategory(category.id).map { list -> list.map { it.toDomain() } }

    val targetAlerts: Flow<List<TargetAlert>> = dao.observeTargetAlerts().map { list ->
        list.map { it.toDomain() }
    }

    val alertEvents: Flow<List<AlertEvent>> = dao.observeAlertEvents().map { list ->
        list.map { it.toDomain() }
    }

    val preferences: Flow<AlertPreferences> = preferencesRepository.preferences

    suspend fun syncLivePrices(triggerNotifications: Boolean): Result<SyncOutcome> {
        val fetchResult = fetcher.fetchLiveGoldPrices()
        if (fetchResult.isFailure) {
            val error = fetchResult.exceptionOrNull()
            val message = error?.message ?: "Failed to connect to bajus.org"
            val kind = (error as? BajusFetchException)?.kind ?: SyncErrorKind.classify(message)
            preferencesRepository.recordSyncError(message, kind)
            return Result.failure(SyncFailedException(SyncFailure(kind, message)))
        }

        val parsed = fetchResult.getOrThrow()
        val now = System.currentTimeMillis()
        val existingByCategory = dao.getCurrentPricesOnce().associateBy { it.categoryId }
        val prefs = preferencesRepository.getOnce()

        val updatedEntities = mutableListOf<CurrentGoldPriceEntity>()
        val changedSummaries = mutableListOf<String>()
        var headlineMovedRate: CurrentGoldPriceEntity? = null

        for (rate in parsed.rates) {
            val previous = existingByCategory[rate.category.id]
            val newVori = rate.pricePerVoriBdt

            val yesterdayRefDelta = if (rate.category == GoldCategory.GOLD_22K) {
                parsed.gold22kReferenceDeltas.firstOrNull { it.daysAgo == 1 }?.deltaFromTodayBdt
            } else {
                null
            }

            val (prevVori, deltaBdt) = if (previous == null) {
                if (yesterdayRefDelta != null && yesterdayRefDelta != 0L) {
                    (newVori - yesterdayRefDelta) to yesterdayRefDelta
                } else {
                    null to 0L
                }
            } else if (previous.pricePerVoriBdt != newVori) {
                previous.pricePerVoriBdt to (newVori - previous.pricePerVoriBdt)
            } else {
                previous.previousPricePerVoriBdt to previous.changePerVoriBdt
            }

            val entity = CurrentGoldPriceEntity(
                categoryId = rate.category.id,
                pricePerVoriBdt = newVori,
                pricePerGramBdt = rate.pricePerGramBdt,
                previousPricePerVoriBdt = prevVori,
                changePerVoriBdt = deltaBdt,
                bajusUpdatedLabel = parsed.updatedLabel ?: parsed.sourceName,
                fetchedAtMillis = now
            )
            updatedEntities.add(entity)

            val latestHistory = dao.getLatestHistoryForCategory(rate.category.id)
            if (latestHistory == null && rate.category == GoldCategory.GOLD_22K && parsed.gold22kReferenceDeltas.isNotEmpty()) {
                val sortedRefs = parsed.gold22kReferenceDeltas.sortedByDescending { it.daysAgo }
                var prevHistoricalPrice: Long? = null
                for (ref in sortedRefs) {
                    val histPrice = newVori - ref.deltaFromTodayBdt
                    val histDelta = if (prevHistoricalPrice == null) 0L else histPrice - prevHistoricalPrice
                    dao.insertPriceHistory(
                        PriceHistoryEntity(
                            categoryId = rate.category.id,
                            pricePerVoriBdt = histPrice,
                            pricePerGramBdt = histPrice.toDouble() / GoldCategory.GRAMS_PER_VORI,
                            deltaFromPreviousBdt = histDelta,
                            recordedAtMillis = now - (ref.daysAgo.toLong() * 24L * 60L * 60L * 1000L),
                            bajusUpdatedLabel = "${ref.daysAgo}d BAJUS reference"
                        )
                    )
                    prevHistoricalPrice = histPrice
                }
                val todayDelta = if (prevHistoricalPrice == null) 0L else newVori - prevHistoricalPrice
                dao.insertPriceHistory(
                    PriceHistoryEntity(
                        categoryId = rate.category.id,
                        pricePerVoriBdt = newVori,
                        pricePerGramBdt = rate.pricePerGramBdt,
                        deltaFromPreviousBdt = todayDelta,
                        recordedAtMillis = now,
                        bajusUpdatedLabel = parsed.updatedLabel ?: parsed.sourceName
                    )
                )
            } else {
                val shouldRecordSnapshot = latestHistory == null ||
                    latestHistory.pricePerVoriBdt != newVori ||
                    (now - latestHistory.recordedAtMillis) >= SNAPSHOT_CADENCE_MILLIS

                if (shouldRecordSnapshot) {
                    val historyDelta = if (latestHistory == null) {
                        yesterdayRefDelta ?: 0L
                    } else {
                        newVori - latestHistory.pricePerVoriBdt
                    }
                    dao.insertPriceHistory(
                        PriceHistoryEntity(
                            categoryId = rate.category.id,
                            pricePerVoriBdt = newVori,
                            pricePerGramBdt = rate.pricePerGramBdt,
                            deltaFromPreviousBdt = historyDelta,
                            recordedAtMillis = now,
                            bajusUpdatedLabel = parsed.updatedLabel ?: parsed.sourceName
                        )
                    )
                }
            }

            // Detect real price transition from previous synced value
            if (previous != null && previous.pricePerVoriBdt != newVori) {
                val moveDelta = newVori - previous.pricePerVoriBdt
                changedSummaries.add(
                    "${rate.category.shortLabel}: ${BdtFormatter.formatBdt(newVori)}/Vori (${BdtFormatter.formatSignedDelta(moveDelta)})"
                )
                if (headlineMovedRate == null || rate.category == GoldCategory.GOLD_22K) {
                    headlineMovedRate = entity
                }
            }
        }

        dao.upsertCurrentPrices(updatedEntities)
        preferencesRepository.recordSyncSuccess(now)
        // Home-screen widgets show these prices; push the new values to them.
        runCatching { onPricesChanged() }

        // Evaluate Up/Down movement notification
        var movementNotified = false
        if (headlineMovedRate != null) {
            val prev = existingByCategory[headlineMovedRate.categoryId]?.pricePerVoriBdt ?: headlineMovedRate.pricePerVoriBdt
            val moveDelta = headlineMovedRate.pricePerVoriBdt - prev
            val isUp = moveDelta > 0
            val meetsDirection = (isUp && prefs.notifyOnPriceUp) || (!isUp && prefs.notifyOnPriceDown)
            val meetsThreshold = abs(moveDelta) >= prefs.minMovementThresholdBdt

            if (meetsDirection && meetsThreshold) {
                val cat = GoldCategory.fromId(headlineMovedRate.categoryId)
                val eventTitle = if (isUp) {
                    "${cat.shortLabel} Gold Increased (${BdtFormatter.formatSignedDelta(moveDelta)}/Vori)"
                } else {
                    "${cat.shortLabel} Gold Dropped (${BdtFormatter.formatSignedDelta(moveDelta)}/Vori)"
                }
                dao.insertAlertEvent(
                    AlertEventEntity(
                        eventType = if (isUp) "PRICE_UP" else "PRICE_DOWN",
                        categoryId = cat.id,
                        title = eventTitle,
                        message = changedSummaries.joinToString(" • "),
                        pricePerVoriBdt = headlineMovedRate.pricePerVoriBdt,
                        deltaBdt = moveDelta,
                        createdAtMillis = now
                    )
                )
                if (triggerNotifications) {
                    notificationHelper.notifyPriceMovement(
                        headlineCategory = cat,
                        newPricePerVoriBdt = headlineMovedRate.pricePerVoriBdt,
                        deltaPerVoriBdt = moveDelta,
                        summaryLines = changedSummaries
                    )
                    movementNotified = true
                }
            }
        }

        // Evaluate personalized target price alerts
        val pricesByCategory = updatedEntities.associateBy { it.categoryId }
        val activeTargets = dao.getEnabledTargetAlertsOnce()
        var targetsTriggered = 0

        for (alert in activeTargets) {
            val currentRate = pricesByCategory[alert.categoryId] ?: continue
            val condition = AlertCondition.fromId(alert.condition)
            // Lifecycle rules (armed vs cooling down, price crossed) live in domain/model/TargetAlertState.kt.
            if (!alert.toDomain().shouldFire(currentRate.pricePerVoriBdt, now)) {
                continue
            }

            val category = GoldCategory.fromId(alert.categoryId)
            val notePart = if (alert.label.isNotBlank()) "${alert.label} • " else ""
            val title = "Target Hit: ${category.shortLabel} ${condition.symbol} ${BdtFormatter.formatBdt(alert.targetPricePerVoriBdt)}"
            val message = "${notePart}Live rate reached ${BdtFormatter.formatBdt(currentRate.pricePerVoriBdt)} / Vori"

            dao.insertAlertEvent(
                AlertEventEntity(
                    eventType = "TARGET_HIT",
                    categoryId = category.id,
                    title = title,
                    message = message,
                    pricePerVoriBdt = currentRate.pricePerVoriBdt,
                    deltaBdt = currentRate.pricePerVoriBdt - alert.targetPricePerVoriBdt,
                    createdAtMillis = now
                )
            )

            dao.updateTargetAlert(alert.toDomain().afterFiring(now).toEntity())

            if (triggerNotifications) {
                notificationHelper.notifyTargetReached(
                    alertId = alert.id,
                    category = category,
                    condition = condition,
                    targetPricePerVoriBdt = alert.targetPricePerVoriBdt,
                    currentPricePerVoriBdt = currentRate.pricePerVoriBdt,
                    customLabel = alert.label
                )
            }
            targetsTriggered++
        }

        return Result.success(
            SyncOutcome(
                rates = updatedEntities.map { it.toDomain() }.sortedBy { it.category.sortOrder },
                movementTriggered = movementNotified,
                targetsTriggeredCount = targetsTriggered
            )
        )
    }

    suspend fun addTargetAlert(
        category: GoldCategory,
        condition: AlertCondition,
        targetPricePerVoriBdt: Long,
        label: String,
        isRecurring: Boolean
    ) {
        dao.insertTargetAlert(
            TargetAlertEntity(
                categoryId = category.id,
                condition = condition.id,
                targetPricePerVoriBdt = targetPricePerVoriBdt,
                label = label.trim(),
                isEnabled = true,
                isRecurring = isRecurring
            )
        )
    }

    /** User flips the switch; re-arming a fired one-time alert lets it fire again. */
    suspend fun toggleTargetAlert(id: Long, enabled: Boolean) {
        val alert = dao.getTargetAlertById(id) ?: return
        dao.updateTargetAlert(alert.toDomain().afterUserToggle(enabled).toEntity())
    }

    suspend fun deleteTargetAlert(id: Long) {
        dao.deleteTargetAlertById(id)
    }

    /** Puts a just-deleted alert back exactly as it was (same id, state and history), for Undo. */
    suspend fun restoreTargetAlert(alert: TargetAlert) {
        dao.insertTargetAlert(alert.toEntity())
    }

    suspend fun clearAlertEvents() {
        dao.clearAlertEvents()
    }

    suspend fun markAllEventsRead() {
        dao.markAllEventsRead()
    }

    suspend fun setNotifyOnPriceUp(enabled: Boolean) = preferencesRepository.setNotifyOnPriceUp(enabled)
    suspend fun setNotifyOnPriceDown(enabled: Boolean) = preferencesRepository.setNotifyOnPriceDown(enabled)
    suspend fun setMinMovementThreshold(bdt: Long) = preferencesRepository.setMinMovementThreshold(bdt)
    suspend fun setCheckIntervalMinutes(minutes: Long) = preferencesRepository.setCheckIntervalMinutes(minutes)
    suspend fun setThemeMode(mode: GoldThemeMode) = preferencesRepository.setThemeMode(mode)

    suspend fun sendTestNotification() {
        val current22k = dao.getCurrentPricesOnce()
            .firstOrNull { it.categoryId == GoldCategory.GOLD_22K.id }
            ?.pricePerVoriBdt
        notificationHelper.sendTestNotification(current22k)
    }

    companion object {
        private const val SNAPSHOT_CADENCE_MILLIS = 60L * 60L * 1000L // 1 hour
    }
}

private fun TargetAlert.toEntity() = TargetAlertEntity(
    id = id,
    categoryId = category.id,
    condition = condition.id,
    targetPricePerVoriBdt = targetPricePerVoriBdt,
    label = label,
    isEnabled = isEnabled,
    isRecurring = isRecurring,
    lastTriggeredAtMillis = lastTriggeredAtMillis,
    createdAtMillis = createdAtMillis
)
