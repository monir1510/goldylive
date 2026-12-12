package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/** Cinzel: brand only (GoldyLive wordmark, hero price). */
val CinzelFontFamily = FontFamily(
    Font(R.font.cinzel, FontWeight.Normal),
    Font(R.font.cinzel_bold, FontWeight.Bold)
)

/** Plus Jakarta Sans: all UI text. Real weights, no faux bold. */
val PlusJakartaFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold)
)

private const val TABULAR = "tnum"

private fun sans(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = PlusJakartaFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp
)

/** Brand and price styles that Material's Typography has no slot for. */
object GoldType {
    val wordmark = TextStyle(fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp)
    val heroPrice = TextStyle(fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 52.sp, fontFeatureSettings = TABULAR)
    val priceRow = sans(22, 28, FontWeight.Bold).copy(fontFeatureSettings = TABULAR)
    val priceStat = sans(18, 24, FontWeight.Bold).copy(fontFeatureSettings = TABULAR)
}

val SonarDorTypography = Typography(
    displayLarge = GoldType.heroPrice,
    displaySmall = sans(36, 44, FontWeight.Bold),
    headlineLarge = sans(32, 40, FontWeight.Bold),
    headlineMedium = sans(28, 36, FontWeight.Bold),
    headlineSmall = sans(24, 32, FontWeight.Bold),
    titleLarge = sans(22, 28, FontWeight.Bold),
    titleMedium = sans(16, 24, FontWeight.SemiBold, 0.15),
    titleSmall = sans(14, 20, FontWeight.SemiBold, 0.1),
    bodyLarge = sans(16, 24, FontWeight.Normal, 0.25),
    bodyMedium = sans(14, 20, FontWeight.Normal, 0.15),
    bodySmall = sans(12, 18, FontWeight.Normal, 0.2),
    labelLarge = sans(14, 20, FontWeight.SemiBold, 0.1),
    labelMedium = sans(12, 16, FontWeight.SemiBold, 0.4),
    labelSmall = sans(11, 16, FontWeight.SemiBold, 0.4)
)
