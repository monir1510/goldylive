package com.example.ui.components

import android.content.Context
import android.content.Intent
import com.example.domain.format.BdtFormatter
import com.example.domain.model.GoldPriceItem

/** Plain-text summary of one gold price card, suitable for messaging apps. */
fun buildGoldShareText(item: GoldPriceItem): String = buildString {
    appendLine("GoldyLive • BAJUS gold price")
    appendLine(
        "${item.category.displayName}: ${BdtFormatter.formatBdt(item.pricePerVoriBdt)} / Vori " +
            "(${BdtFormatter.formatBdt(item.pricePerGramBdt.toLong())} / gram)"
    )
    if (item.changePerVoriBdt != 0L) {
        appendLine(
            "Change: ${BdtFormatter.formatSignedDelta(item.changePerVoriBdt)} " +
                "(${BdtFormatter.formatPercent(item.changePercent)})"
        )
    }
    appendLine("As of ${BdtFormatter.formatTimestamp(item.fetchedAtMillis)}")
    append("Excludes making charge & 5% VAT.")
}

/** Opens the system share sheet with the price summary. */
fun Context.shareGoldPrice(item: GoldPriceItem) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${item.category.displayName} price")
        putExtra(Intent.EXTRA_TEXT, buildGoldShareText(item))
    }
    startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
