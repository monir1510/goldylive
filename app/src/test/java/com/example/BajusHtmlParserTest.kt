package com.example

import com.example.data.remote.BajusHtmlParser
import com.example.domain.format.BdtFormatter
import com.example.domain.model.AlertCondition
import com.example.domain.model.GoldCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BajusHtmlParserTest {

    @Test
    fun `parses gold categories only and excludes silver rows`() {
        val sampleHtml = """
            <html>
              <body>
                <h3>Gold Price</h3>
                <table>
                  <thead>
                    <tr><th>Product</th><th>Description</th><th>Price</th></tr>
                  </thead>
                  <tbody>
                    <tr><td>22 KARAT Gold</td><td>Purest Hallmark Gold</td><td>19030 BDT/GRAM</td></tr>
                    <tr><td>21 KARAT Gold</td><td>Hallmark Gold</td><td>18166 BDT/GRAM</td></tr>
                    <tr><td>18 KARAT Gold</td><td>Hallmark Gold</td><td>15571 BDT/GRAM</td></tr>
                    <tr><td>TRADITIONAL</td><td>Sonaton Gold</td><td>12953 BDT/GRAM</td></tr>
                  </tbody>
                </table>
                <h3>Silver Price</h3>
                <table>
                  <tbody>
                    <tr><td>22 KARAT Silver</td><td>Hallmark Silver</td><td>235 BDT/GRAM</td></tr>
                    <tr><td>21 KARAT Silver</td><td>Hallmark Silver</td><td>225 BDT/GRAM</td></tr>
                  </tbody>
                </table>
              </body>
            </html>
        """.trimIndent()

        val result = BajusHtmlParser.parse(sampleHtml)
        assertEquals(4, result.rates.size)
        assertEquals(GoldCategory.GOLD_22K, result.rates[0].category)
        assertEquals(221966L, result.rates[0].pricePerVoriBdt)
        assertEquals(GoldCategory.GOLD_21K, result.rates[1].category)
        assertEquals(211888L, result.rates[1].pricePerVoriBdt)
        assertEquals(GoldCategory.GOLD_18K, result.rates[2].category)
        assertEquals(GoldCategory.TRADITIONAL, result.rates[3].category)
    }

    @Test
    fun `parses Bengali BAJUS gold table per vori and excludes silver`() {
        val bengaliHtml = """
            <html>
              <body>
                <table>
                  <tr><th>সোনার ধরন</th><th>বাজারের দাম (প্রতি ভরি)</th><th>পুরাতন সোনা</th></tr>
                  <tr><td>২২ ক্যারেট সোনা</td><td>৳২১৯,৮০৯</td><td>৳১৮২,৪৪১</td></tr>
                  <tr><td>২১ ক্যারেট সোনা</td><td>৳২০৯,৮৯৪</td><td>৳১৭৪,২১২</td></tr>
                  <tr><td>১৮ ক্যারেট সোনা</td><td>৳১৮০,২৬৮</td><td>৳১৪৯,৬২২</td></tr>
                  <tr><td>সনাতন পদ্ধতির সোনা</td><td>৳১৪৭,৩১৭</td><td>৳১২২,২৭৩</td></tr>
                </table>
                <table>
                  <tr><th>রুপার ধরন</th><th>বাজারের দাম</th></tr>
                  <tr><td>২২ ক্যারেট রূপা</td><td>৳৩,৫০০</td></tr>
                </table>
                <table>
                  <tr><th>সময়কাল</th><th>দাম / পরিবর্তন</th></tr>
                  <tr><td>গতকাল (Yesterday)</td><td>-৳২,১৫৮ ▼ -০.৯৭%</td></tr>
                  <tr><td>গত ১ সপ্তাহ (7 Days)</td><td>-৳৭,১১৫ ▼ -৩.১৪%</td></tr>
                  <tr><td>গত ৩০ দিন (1 Month)</td><td>-৳৬,৫৯০ ▼ -২.৮%</td></tr>
                </table>
              </body>
            </html>
        """.trimIndent()

        val result = BajusHtmlParser.parse(bengaliHtml)
        assertEquals(4, result.rates.size)
        assertEquals(219809L, result.rates[0].pricePerVoriBdt)
        assertEquals(209894L, result.rates[1].pricePerVoriBdt)
        assertEquals(180268L, result.rates[2].pricePerVoriBdt)
        assertEquals(147317L, result.rates[3].pricePerVoriBdt)
        assertEquals(3, result.gold22kReferenceDeltas.size)
        assertEquals(-2158L, result.gold22kReferenceDeltas.first { it.daysAgo == 1 }.deltaFromTodayBdt)
    }

    @Test
    fun `formats BDT using lakh comma grouping`() {
        assertEquals("৳2,21,966", BdtFormatter.formatBdt(221966L))
        assertEquals("+৳1,750", BdtFormatter.formatSignedDelta(1750L))
        assertEquals("-৳1,283", BdtFormatter.formatSignedDelta(-1283L))
        assertEquals(110983L, BdtFormatter.calculateTotalBdtForWeight(221966L, 0.0, 8.0, 0.0))
    }

    @Test
    fun `alert condition matching works for below and above targets`() {
        assertTrue(AlertCondition.BELOW_OR_EQUAL.matches(218000L, 220000L))
        assertTrue(AlertCondition.BELOW_OR_EQUAL.matches(220000L, 220000L))
        assertFalse(AlertCondition.BELOW_OR_EQUAL.matches(221966L, 220000L))

        assertTrue(AlertCondition.ABOVE_OR_EQUAL.matches(225000L, 222000L))
        assertFalse(AlertCondition.ABOVE_OR_EQUAL.matches(221966L, 222000L))
    }
}
