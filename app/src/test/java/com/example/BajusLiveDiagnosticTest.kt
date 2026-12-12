package com.example

import com.example.data.remote.BajusPriceFetcher
import com.example.domain.model.GoldCategory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BajusLiveDiagnosticTest {

    @Test
    fun `fetches live BAJUS gold rates across all 4 gold categories`() = runBlocking {
        val fetcher = BajusPriceFetcher()
        val result = fetcher.fetchLiveGoldPrices()
        assertTrue("Expected live fetch to succeed, got: ${result.exceptionOrNull()}", result.isSuccess)
        val parsed = result.getOrThrow()
        println("LIVE_VERIFIED source=${parsed.sourceName} rates=${parsed.rates} deltas=${parsed.gold22kReferenceDeltas}")
        assertEquals(4, parsed.rates.size)
        assertEquals(
            listOf(
                GoldCategory.GOLD_22K,
                GoldCategory.GOLD_21K,
                GoldCategory.GOLD_18K,
                GoldCategory.TRADITIONAL
            ),
            parsed.rates.map { it.category }
        )
        parsed.rates.forEach { rate ->
            assertTrue("Expected BDT/Vori >= 100,000 for ${rate.category}", rate.pricePerVoriBdt >= 100_000L)
        }
    }
}
