package com.example.data.remote

import com.example.domain.model.GoldCategory
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.util.Locale
import kotlin.math.roundToLong

data class ParsedGoldCategoryRate(
    val category: GoldCategory,
    val pricePerVoriBdt: Long,
    val pricePerGramBdt: Double
)

data class HistoricalReferenceDelta(
    val daysAgo: Int,
    val deltaFromTodayBdt: Long
)

data class BajusParseResult(
    val rates: List<ParsedGoldCategoryRate>,
    val updatedLabel: String?,
    val sourceName: String = "bajus.org/gold-price",
    val gold22kReferenceDeltas: List<HistoricalReferenceDelta> = emptyList()
)

object BajusHtmlParser {

    private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    private val NUMBER_PATTERN = Regex("""\d[\d,]*(?:\.\d+)?""")
    private val SIGNED_BDT_PATTERN = Regex("""([+-])\s*৳?\s*(\d[\d,]*)""")
    private val UPDATED_PATTERN = Regex(
        """(?:effective|updated|published|date)\s*[:\-]?\s*([A-Za-z0-9,\s/\-]{6,40})""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Parses HTML from https://bajus.org/gold-price (or verified BAJUS mirror HTML) and extracts
     * ONLY gold categories (22K, 21K, 18K, Traditional). Silver rows/tables are explicitly excluded.
     * Prices published per gram are converted to BDT per Vori (1 Vori = 11.664 grams).
     */
    fun parse(html: String, sourceName: String = "bajus.org/gold-price"): BajusParseResult {
        val doc = Jsoup.parse(html)
        val found = linkedMapOf<GoldCategory, ParsedGoldCategoryRate>()

        // 1. Inspect tables first (primary BAJUS and GoldRateBD layout)
        val tables = doc.select("table")
        for (table in tables) {
            if (isSilverSection(table)) continue

            for (row in table.select("tr")) {
                val rowText = normalizeDigits(row.text()).trim()
                if (rowText.isBlank()) continue
                if (containsSilverKeyword(rowText)) continue

                val category = matchGoldCategory(rowText) ?: continue
                if (found.containsKey(category)) continue

                val parsedRate = extractRateFromText(rowText, category) ?: continue
                found[category] = parsedRate
            }
        }

        // 2. Fallback: scan card/list/row blocks if any gold category wasn't found in tables
        if (found.size < GoldCategory.entries.size) {
            val candidates = doc.select("div.card, div.price-item, div.row, li, section")
            for (element in candidates) {
                if (found.size == GoldCategory.entries.size) break
                val text = normalizeDigits(element.ownText().ifBlank { element.text() }).trim()
                if (text.length > 260) continue
                if (containsSilverKeyword(text)) continue

                val category = matchGoldCategory(text) ?: continue
                if (found.containsKey(category)) continue

                val parsedRate = extractRateFromText(text, category) ?: continue
                found[category] = parsedRate
            }
        }

        // 3. Extract optional 22K historical reference deltas (e.g., Yesterday / 7 Days / 30 Days)
        val refDeltas = extract22kReferenceDeltas(tables)

        val bodyText = normalizeDigits(doc.body()?.text().orEmpty())
        val updatedMatch = UPDATED_PATTERN.find(bodyText)
        val updatedLabel = updatedMatch?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.length in 6..40 }

        val sortedRates = found.values.sortedBy { it.category.sortOrder }
        return BajusParseResult(
            rates = sortedRates,
            updatedLabel = updatedLabel,
            sourceName = sourceName,
            gold22kReferenceDeltas = refDeltas
        )
    }

    private fun extract22kReferenceDeltas(tables: List<Element>): List<HistoricalReferenceDelta> {
        val deltas = mutableListOf<HistoricalReferenceDelta>()
        for (table in tables) {
            val text = normalizeDigits(table.text())
            if (containsSilverKeyword(text)) continue
            if (!text.contains("Yesterday", ignoreCase = true) && !text.contains("গতকাল")) continue

            for (row in table.select("tr")) {
                val rowText = normalizeDigits(row.text())
                val daysAgo = when {
                    rowText.contains("Yesterday", ignoreCase = true) || rowText.contains("গতকাল") -> 1
                    rowText.contains("7 Days", ignoreCase = true) || rowText.contains("7 দিন") || rowText.contains("১ সপ্তাহ") -> 7
                    rowText.contains("30 Days", ignoreCase = true) || rowText.contains("30 দিন") || rowText.contains("1 Month", ignoreCase = true) -> 30
                    else -> null
                } ?: continue

                val match = SIGNED_BDT_PATTERN.find(rowText) ?: continue
                val sign = if (match.groupValues[1] == "-") -1L else 1L
                val amount = match.groupValues[2].replace(",", "").toLongOrNull() ?: continue
                deltas.add(HistoricalReferenceDelta(daysAgo = daysAgo, deltaFromTodayBdt = sign * amount))
            }
            if (deltas.isNotEmpty()) break
        }
        return deltas
    }

    private fun isSilverSection(table: Element): Boolean {
        val tableText = normalizeDigits(table.text()).lowercase(Locale.US)
        if (containsSilverKeyword(tableText)) {
            val hasGoldKeyword = tableText.contains("gold") ||
                tableText.contains("স্বর্ণ") ||
                tableText.contains("সোনা")
            if (!hasGoldKeyword) return true
        }
        var prev = table.previousElementSibling()
        var steps = 0
        while (prev != null && steps < 3) {
            val prevText = prev.text()
            if (containsSilverKeyword(prevText) && !prevText.lowercase(Locale.US).contains("gold")) {
                return true
            }
            if (prevText.lowercase(Locale.US).contains("gold") || prevText.contains("সোনা")) {
                return false
            }
            prev = prev.previousElementSibling()
            steps++
        }
        return false
    }

    private fun containsSilverKeyword(text: String): Boolean {
        val lower = text.lowercase(Locale.US)
        return lower.contains("silver") ||
            lower.contains("রূপা") ||
            lower.contains("রুপা") ||
            lower.contains("rupa")
    }

    private fun matchGoldCategory(normalizedText: String): GoldCategory? {
        val lower = normalizedText.lowercase(Locale.US)
        return when {
            lower.contains("22 karat") || lower.contains("22karat") ||
                lower.contains("22k") || lower.contains("22 k") ||
                lower.contains("22 ক্যারেট") || lower.contains("২২ ক্যারেট") -> GoldCategory.GOLD_22K

            lower.contains("21 karat") || lower.contains("21karat") ||
                lower.contains("21k") || lower.contains("21 k") ||
                lower.contains("21 ক্যারেট") || lower.contains("২১ ক্যারেট") -> GoldCategory.GOLD_21K

            lower.contains("18 karat") || lower.contains("18karat") ||
                lower.contains("18k") || lower.contains("18 k") ||
                lower.contains("18 ক্যারেট") || lower.contains("১৮ ক্যারেট") -> GoldCategory.GOLD_18K

            lower.contains("traditional") || lower.contains("sonaton") ||
                lower.contains("সনাতন") -> GoldCategory.TRADITIONAL

            else -> null
        }
    }

    private fun extractRateFromText(rawText: String, category: GoldCategory): ParsedGoldCategoryRate? {
        val cleaned = rawText
            .replace(Regex("""\b(?:22|21|18)\s*(?:karat|k|ক্যারেট)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\d+(?:\.\d+)?\s*%"""), " ")

        val numbers = NUMBER_PATTERN.findAll(cleaned)
            .mapNotNull { it.value.replace(",", "").toDoubleOrNull() }
            .filter { it >= 3000.0 }
            .toList()

        if (numbers.isEmpty()) return null

        val lower = rawText.lowercase(Locale.US)
        val mentionsVori = lower.contains("vori") || lower.contains("bhori") || lower.contains("ভরি")
        val mentionsGram = lower.contains("gram") || lower.contains("গ্রাম") || lower.contains("/gm")

        val explicitVori = numbers.firstOrNull { it >= 65_000.0 }
        val explicitGram = numbers.firstOrNull { it in 3_000.0..64_999.9 }

        return when {
            explicitVori != null -> ParsedGoldCategoryRate(
                category = category,
                pricePerVoriBdt = explicitVori.roundToLong(),
                pricePerGramBdt = explicitGram ?: (explicitVori / GoldCategory.GRAMS_PER_VORI)
            )
            mentionsVori && !mentionsGram -> {
                val vori = numbers.first()
                ParsedGoldCategoryRate(
                    category = category,
                    pricePerVoriBdt = vori.roundToLong(),
                    pricePerGramBdt = vori / GoldCategory.GRAMS_PER_VORI
                )
            }
            else -> {
                val gram = numbers.first()
                ParsedGoldCategoryRate(
                    category = category,
                    pricePerVoriBdt = (gram * GoldCategory.GRAMS_PER_VORI).roundToLong(),
                    pricePerGramBdt = gram
                )
            }
        }
    }

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = BENGALI_DIGITS.indexOf(ch)
            if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
        }
        return sb.toString()
    }
}
