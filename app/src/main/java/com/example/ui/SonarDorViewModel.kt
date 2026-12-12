package com.example.ui

import com.example.domain.model.SyncErrorKind
import com.example.domain.model.SyncFailedException
import com.example.domain.model.SyncStatus
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.SonarDorApp
import com.example.data.preferences.AlertPreferences
import com.example.data.repository.GoldRepository
import com.example.domain.model.AlertCondition
import com.example.domain.model.AlertEvent
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.GoldCategory
import com.example.domain.model.GoldPriceItem
import com.example.domain.model.PricePoint
import com.example.domain.model.TargetAlert
import com.example.ui.theme.GoldThemeMode
import com.example.worker.WorkScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A one-shot snackbar message; [undoDeletedAlert] adds an Undo action that restores it. */
data class UiMessage(val text: String, val undoDeletedAlert: TargetAlert? = null)

data class MainUiState(
    val rates: List<GoldPriceItem> = emptyList(),
    val selectedChartCategory: GoldCategory = GoldCategory.GOLD_22K,
    val selectedTimeframe: ChartTimeframe = ChartTimeframe.DAY_7,
    val chartPoints: List<PricePoint> = emptyList(),
    val targetAlerts: List<TargetAlert> = emptyList(),
    val alertEvents: List<AlertEvent> = emptyList(),
    val preferences: AlertPreferences = AlertPreferences(),
    val isSyncing: Boolean = false,
    val snackbarMessage: UiMessage? = null
) {
    /** The sync/connection state machine; see [SyncStatus] for the states and transitions. */
    val syncStatus: SyncStatus
        get() = SyncStatus.of(isSyncing, rates.isNotEmpty(), preferences.lastSyncMillis, preferences.lastSyncFailure)

    val unreadAlertCount: Int
        get() = alertEvents.count { !it.isRead }

    val filteredChartPoints: List<PricePoint>
        get() {
            val window = selectedTimeframe.durationMillis ?: return chartPoints
            val cutoff = System.currentTimeMillis() - window
            val filtered = chartPoints.filter { it.recordedAtMillis >= cutoff }
            return if (filtered.isEmpty() && chartPoints.isNotEmpty()) {
                listOf(chartPoints.last())
            } else {
                filtered
            }
        }
}

class SonarDorViewModel(
    application: Application,
    private val repository: GoldRepository
) : AndroidViewModel(application) {

    private val selectedCategory = MutableStateFlow(GoldCategory.GOLD_22K)
    private val selectedTimeframe = MutableStateFlow(ChartTimeframe.DAY_7)
    private val isSyncing = MutableStateFlow(false)
    private val snackbarMessage = MutableStateFlow<UiMessage?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val chartHistoryFlow = selectedCategory.flatMapLatest { category ->
        repository.observeHistory(category)
    }

    val uiState: StateFlow<MainUiState> = combine(
        repository.currentPrices,
        selectedCategory,
        selectedTimeframe,
        chartHistoryFlow,
        repository.targetAlerts,
        repository.alertEvents,
        repository.preferences,
        isSyncing,
        snackbarMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        MainUiState(
            rates = values[0] as List<GoldPriceItem>,
            selectedChartCategory = values[1] as GoldCategory,
            selectedTimeframe = values[2] as ChartTimeframe,
            chartPoints = values[3] as List<PricePoint>,
            targetAlerts = values[4] as List<TargetAlert>,
            alertEvents = values[5] as List<AlertEvent>,
            preferences = values[6] as AlertPreferences,
            isSyncing = values[7] as Boolean,
            snackbarMessage = values[8] as UiMessage?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(isSyncing = true)
    )

    init {
        // Launch sync is silent: the snackbar only confirms a refresh the user asked for.
        refreshRates(triggerNotifications = true, announce = false)
    }

    fun refreshRates(triggerNotifications: Boolean = true, announce: Boolean = true) {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            val result = repository.syncLivePrices(triggerNotifications = triggerNotifications)
            isSyncing.value = false
            result.fold(
                onSuccess = { outcome ->
                    if (announce) {
                        val msg = when {
                            outcome.targetsTriggeredCount > 0 ->
                                "Synced live BAJUS rates • ${outcome.targetsTriggeredCount} target alert(s) triggered!"
                            outcome.movementTriggered ->
                                "Synced live BAJUS rates • Price change alert sent"
                            else ->
                                "Live BAJUS gold rates updated"
                        }
                        snackbarMessage.value = UiMessage(msg)
                    }
                },
                onFailure = { error ->
                    // The error card / footer shows the details; only a manual refresh gets a snackbar.
                    if (announce) {
                        val kind = (error as? SyncFailedException)?.failure?.kind ?: SyncErrorKind.classify(error.message)
                        snackbarMessage.value = UiMessage(kind.message)
                    }
                }
            )
        }
    }

    fun selectChartCategory(category: GoldCategory) {
        selectedCategory.value = category
    }

    fun selectTimeframe(timeframe: ChartTimeframe) {
        selectedTimeframe.value = timeframe
    }

    fun createTargetAlert(
        category: GoldCategory,
        condition: AlertCondition,
        targetPricePerVoriBdt: Long,
        label: String,
        isRecurring: Boolean
    ) {
        if (targetPricePerVoriBdt <= 0L) return
        viewModelScope.launch {
            repository.addTargetAlert(
                category = category,
                condition = condition,
                targetPricePerVoriBdt = targetPricePerVoriBdt,
                label = label,
                isRecurring = isRecurring
            )
            snackbarMessage.value = UiMessage("Target alert saved for ${category.shortLabel} Gold")
        }
    }

    fun toggleTargetAlert(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleTargetAlert(id, enabled)
        }
    }

    fun deleteTargetAlert(id: Long) {
        val deleted = uiState.value.targetAlerts.firstOrNull { it.id == id }
        viewModelScope.launch {
            repository.deleteTargetAlert(id)
            snackbarMessage.value = UiMessage("Target alert deleted", undoDeletedAlert = deleted)
        }
    }

    fun undoDeleteTargetAlert(alert: TargetAlert) {
        viewModelScope.launch { repository.restoreTargetAlert(alert) }
    }

    fun setNotifyOnPriceUp(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyOnPriceUp(enabled) }
    }

    fun setNotifyOnPriceDown(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyOnPriceDown(enabled) }
    }

    fun setMinMovementThreshold(bdt: Long) {
        viewModelScope.launch { repository.setMinMovementThreshold(bdt) }
    }

    fun setCheckIntervalMinutes(minutes: Long) {
        viewModelScope.launch {
            repository.setCheckIntervalMinutes(minutes)
            WorkScheduler.schedulePeriodicMonitor(getApplication(), minutes)
            snackbarMessage.value = UiMessage("Background check interval set to ${minutes}m")
        }
    }

    fun setThemeMode(mode: GoldThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            repository.sendTestNotification()
            snackbarMessage.value = UiMessage("Test notification sent")
        }
    }

    fun clearAlertEvents() {
        viewModelScope.launch { repository.clearAlertEvents() }
    }

    fun markEventsRead() {
        viewModelScope.launch { repository.markAllEventsRead() }
    }

    fun consumeMessage() {
        snackbarMessage.value = null
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val app = application as SonarDorApp
            return SonarDorViewModel(application, app.container.goldRepository) as T
        }
    }
}
