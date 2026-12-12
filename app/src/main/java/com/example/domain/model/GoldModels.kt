package com.example.domain.model

enum class GoldCategory(
    val id: String,
    val shortLabel: String,
    val displayName: String,
    val purityDescription: String,
    val sortOrder: Int
) {
    GOLD_22K(
        id = "22K",
        shortLabel = "22K",
        displayName = "22 Karat Gold",
        purityDescription = "91.6% Pure • Hallmark",
        sortOrder = 0
    ),
    GOLD_21K(
        id = "21K",
        shortLabel = "21K",
        displayName = "21 Karat Gold",
        purityDescription = "87.5% Pure • Hallmark",
        sortOrder = 1
    ),
    GOLD_18K(
        id = "18K",
        shortLabel = "18K",
        displayName = "18 Karat Gold",
        purityDescription = "75.0% Pure • Hallmark",
        sortOrder = 2
    ),
    TRADITIONAL(
        id = "TRADITIONAL",
        shortLabel = "Traditional",
        displayName = "Traditional Gold",
        purityDescription = "Sonaton Method • Classic",
        sortOrder = 3
    );

    companion object {
        const val GRAMS_PER_VORI = 11.664
        const val ANAS_PER_VORI = 16.0
        const val ROTTIS_PER_ANA = 6.0

        fun fromId(id: String): GoldCategory =
            entries.firstOrNull { it.id == id } ?: GOLD_22K
    }
}

enum class AlertCondition(
    val id: String,
    val symbol: String,
    val label: String
) {
    BELOW_OR_EQUAL(
        id = "BELOW_OR_EQUAL",
        symbol = "≤",
        label = "Drops to or below"
    ),
    ABOVE_OR_EQUAL(
        id = "ABOVE_OR_EQUAL",
        symbol = "≥",
        label = "Rises to or above"
    );

    fun matches(currentPricePerVori: Long, targetPricePerVori: Long): Boolean = when (this) {
        BELOW_OR_EQUAL -> currentPricePerVori <= targetPricePerVori
        ABOVE_OR_EQUAL -> currentPricePerVori >= targetPricePerVori
    }

    companion object {
        fun fromId(id: String): AlertCondition =
            entries.firstOrNull { it.id == id } ?: BELOW_OR_EQUAL
    }
}

enum class ChartTimeframe(val label: String, val durationMillis: Long?) {
    DAY_1("24H", 24L * 60L * 60L * 1000L),
    DAY_7("7D", 7L * 24L * 60L * 60L * 1000L),
    DAY_30("30D", 30L * 24L * 60L * 60L * 1000L),
    YEAR_1("1Y", 365L * 24L * 60L * 60L * 1000L),
    ALL("ALL", null)
}

data class GoldPriceItem(
    val category: GoldCategory,
    val pricePerVoriBdt: Long,
    val pricePerGramBdt: Double,
    val previousPricePerVoriBdt: Long?,
    val changePerVoriBdt: Long,
    val bajusUpdatedLabel: String?,
    val fetchedAtMillis: Long
) {
    val changePercent: Double
        get() {
            val prev = previousPricePerVoriBdt ?: return 0.0
            if (prev <= 0L) return 0.0
            return (changePerVoriBdt.toDouble() / prev.toDouble()) * 100.0
        }
}

data class PricePoint(
    val id: Long,
    val category: GoldCategory,
    val pricePerVoriBdt: Long,
    val deltaFromPreviousBdt: Long,
    val recordedAtMillis: Long,
    val bajusUpdatedLabel: String?
)

data class TargetAlert(
    val id: Long,
    val category: GoldCategory,
    val condition: AlertCondition,
    val targetPricePerVoriBdt: Long,
    val label: String,
    val isEnabled: Boolean,
    val isRecurring: Boolean,
    val lastTriggeredAtMillis: Long?,
    val createdAtMillis: Long
)

data class AlertEvent(
    val id: Long,
    val eventType: String,
    val category: GoldCategory,
    val title: String,
    val message: String,
    val pricePerVoriBdt: Long,
    val deltaBdt: Long,
    val createdAtMillis: Long,
    val isRead: Boolean
)
