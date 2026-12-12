package com.example

import com.example.domain.model.GoldCategory
import com.example.domain.model.GoldPriceItem
import com.example.ui.components.buildGoldShareText
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoldShareTextTest {
    private fun item(change: Long, prev: Long?) = GoldPriceItem(
        category = GoldCategory.GOLD_22K,
        pricePerVoriBdt = 219_808,
        pricePerGramBdt = 18_845.0,
        previousPricePerVoriBdt = prev,
        changePerVoriBdt = change,
        bajusUpdatedLabel = null,
        fetchedAtMillis = 1_794_582_108_440
    )

    @Test
    fun includesPriceAndGramRate() {
        val text = buildGoldShareText(item(0, null))
        assertTrue(text.contains("22 Karat Gold: ৳2,19,808 / Vori"))
        assertTrue(text.contains("৳18,845 / gram"))
        assertFalse(text.contains("Change:"))
    }

    @Test
    fun includesChangeWhenPriceMoved() {
        val text = buildGoldShareText(item(-3_000, 222_808))
        assertTrue(text.contains("Change: -৳3,000"))
        assertTrue(text.contains("%"))
    }
}
