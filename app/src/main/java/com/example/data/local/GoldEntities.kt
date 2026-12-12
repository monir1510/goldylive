package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.AlertCondition
import com.example.domain.model.AlertEvent
import com.example.domain.model.GoldCategory
import com.example.domain.model.GoldPriceItem
import com.example.domain.model.PricePoint
import com.example.domain.model.TargetAlert

@Entity(tableName = "current_gold_prices")
data class CurrentGoldPriceEntity(
    @PrimaryKey val categoryId: String,
    val pricePerVoriBdt: Long,
    val pricePerGramBdt: Double,
    val previousPricePerVoriBdt: Long?,
    val changePerVoriBdt: Long,
    val bajusUpdatedLabel: String?,
    val fetchedAtMillis: Long
) {
    fun toDomain(): GoldPriceItem = GoldPriceItem(
        category = GoldCategory.fromId(categoryId),
        pricePerVoriBdt = pricePerVoriBdt,
        pricePerGramBdt = pricePerGramBdt,
        previousPricePerVoriBdt = previousPricePerVoriBdt,
        changePerVoriBdt = changePerVoriBdt,
        bajusUpdatedLabel = bajusUpdatedLabel,
        fetchedAtMillis = fetchedAtMillis
    )
}

@Entity(
    tableName = "price_history",
    indices = [Index(value = ["categoryId", "recordedAtMillis"])]
)
data class PriceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: String,
    val pricePerVoriBdt: Long,
    val pricePerGramBdt: Double,
    val deltaFromPreviousBdt: Long,
    val recordedAtMillis: Long,
    val bajusUpdatedLabel: String?
) {
    fun toDomain(): PricePoint = PricePoint(
        id = id,
        category = GoldCategory.fromId(categoryId),
        pricePerVoriBdt = pricePerVoriBdt,
        deltaFromPreviousBdt = deltaFromPreviousBdt,
        recordedAtMillis = recordedAtMillis,
        bajusUpdatedLabel = bajusUpdatedLabel
    )
}

@Entity(tableName = "target_alerts")
data class TargetAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: String,
    val condition: String,
    val targetPricePerVoriBdt: Long,
    val label: String,
    val isEnabled: Boolean = true,
    val isRecurring: Boolean = false,
    val lastTriggeredAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): TargetAlert = TargetAlert(
        id = id,
        category = GoldCategory.fromId(categoryId),
        condition = AlertCondition.fromId(condition),
        targetPricePerVoriBdt = targetPricePerVoriBdt,
        label = label,
        isEnabled = isEnabled,
        isRecurring = isRecurring,
        lastTriggeredAtMillis = lastTriggeredAtMillis,
        createdAtMillis = createdAtMillis
    )
}

@Entity(tableName = "alert_events")
data class AlertEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventType: String,
    val categoryId: String,
    val title: String,
    val message: String,
    val pricePerVoriBdt: Long,
    val deltaBdt: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
) {
    fun toDomain(): AlertEvent = AlertEvent(
        id = id,
        eventType = eventType,
        category = GoldCategory.fromId(categoryId),
        title = title,
        message = message,
        pricePerVoriBdt = pricePerVoriBdt,
        deltaBdt = deltaBdt,
        createdAtMillis = createdAtMillis,
        isRead = isRead
    )
}
