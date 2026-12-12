package com.example.domain.format

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object BdtFormatter {

    /**
     * Formats a BDT integer using Bangladeshi lakh/crore comma grouping: e.g. 221966 -> "৳2,21,966".
     */
    fun formatBdt(amount: Long, withSymbol: Boolean = true): String {
        val negative = amount < 0
        val digits = abs(amount).toString()
        val grouped = if (digits.length <= 3) {
            digits
        } else {
            val lastThree = digits.takeLast(3)
            val remaining = digits.dropLast(3)
            val pairs = StringBuilder()
            var index = remaining.length
            while (index > 0) {
                val start = maxOf(0, index - 2)
                if (pairs.isNotEmpty()) {
                    pairs.insert(0, ',')
                }
                pairs.insert(0, remaining.substring(start, index))
                index = start
            }
            "$pairs,$lastThree"
        }
        val sign = if (negative) "-" else ""
        val symbol = if (withSymbol) "৳" else ""
        return "$sign$symbol$grouped"
    }

    fun formatSignedDelta(delta: Long): String {
        return when {
            delta > 0 -> "+${formatBdt(delta)}"
            delta < 0 -> "-${formatBdt(abs(delta))}"
            else -> "৳0"
        }
    }

    fun formatCompactAxis(amount: Long): String {
        return if (amount >= 100_000L) {
            val lakh = amount.toDouble() / 100_000.0
            String.format(Locale.US, "৳%.2fL", lakh)
        } else {
            formatBdt(amount)
        }
    }

    fun formatPercent(percent: Double): String {
        val sign = if (percent > 0.005) "+" else if (percent < -0.005) "-" else ""
        return String.format(Locale.US, "%s%.2f%%", sign, abs(percent))
    }

    /** Plain-language trend, e.g. "Down ৳2,158 (1.00%) over 7D". Mirrors gold-price.bd's change sentence. */
    fun describeTrend(delta: Long, percent: Double?, periodLabel: String): String {
        if (delta == 0L) return "Unchanged over $periodLabel"
        val dir = if (delta > 0) "Up" else "Down"
        val pct = percent?.let { String.format(Locale.US, " (%.2f%%)", abs(it)) } ?: ""
        return "$dir ${formatBdt(abs(delta))}$pct over $periodLabel"
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "Not synced yet"
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatTimeOnly(millis: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.US)
        return sdf.format(Date(millis))
    }

    fun voriAnaRottiToVori(vori: Double, ana: Double, rotti: Double): Double {
        return vori + (ana / 16.0) + (rotti / 96.0)
    }

    fun calculateTotalBdtForWeight(
        pricePerVoriBdt: Long,
        vori: Double,
        ana: Double,
        rotti: Double
    ): Long {
        val totalVori = voriAnaRottiToVori(vori, ana, rotti)
        return (totalVori * pricePerVoriBdt).roundToLong()
    }
}
