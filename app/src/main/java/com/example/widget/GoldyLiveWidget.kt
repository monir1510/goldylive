package com.example.widget

import com.example.domain.model.SyncStatus
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.SonarDorApp
import com.example.domain.format.BdtFormatter
import com.example.domain.model.GoldCategory
import com.example.domain.model.GoldPriceItem
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldDarkColorScheme
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldLightColorScheme
import com.example.worker.WorkScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * GoldyLive home-screen widget: the 22K BAJUS price per Vori and its last move.
 * Bigger sizes add a refresh button and the other three categories.
 * Text only (no bitmaps), so it stays far below the RemoteViews bitmap memory cap.
 */
class GoldyLiveWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, WIDE, TALL))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as SonarDorApp).container.goldRepository
        provideContent {
            // Collected inside the session so updateAll() during an active session shows new prices.
            val prices by repository.currentPrices.collectAsState(initial = null)
            val prefs by repository.preferences.collectAsState(initial = null)
            // Same sync state machine as the app's status pill (the widget never shows "syncing").
            val status = SyncStatus.of(
                isSyncing = false,
                hasData = !prices.isNullOrEmpty(),
                lastSuccessMillis = prefs?.lastSyncMillis ?: 0L,
                failure = prefs?.lastSyncFailure
            )
            GlanceTheme(colors = ColorProviders(light = GoldLightColorScheme, dark = GoldDarkColorScheme)) {
                WidgetContent(prices, status)
            }
        }
    }

    companion object {
        val SMALL = DpSize(110.dp, 50.dp)
        val MEDIUM = DpSize(170.dp, 110.dp)
        val WIDE = DpSize(250.dp, 110.dp)
        val TALL = DpSize(250.dp, 220.dp)
    }
}

class GoldyLiveWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GoldyLiveWidget()
}

/** Refresh button: runs the same one-off BAJUS check as "Check now". Zero-arg for Glance/R8. */
class RefreshGoldAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WorkScheduler.triggerImmediateCheck(context)
    }
}

private val heroBg = ColorProvider(day = GoldLight.hero, night = GoldDark.hero)
private val onHero = ColorProvider(day = GoldLight.onHero, night = GoldDark.onHero)
private val accent = ColorProvider(day = GoldLight.heroAccent, night = GoldDark.heroAccent)
private val muted = ColorProvider(day = GoldLight.onSurfaceVariant, night = GoldDark.onSurfaceVariant)
private val upBg = ColorProvider(day = GoldLight.upContainer, night = GoldDark.upContainer)
private val onUpBg = ColorProvider(day = GoldLight.onUpContainer, night = GoldDark.onUpContainer)
private val downBg = ColorProvider(day = GoldLight.downContainer, night = GoldDark.downContainer)
private val onDownBg = ColorProvider(day = GoldLight.onDownContainer, night = GoldDark.onDownContainer)

@Composable
private fun WidgetContent(prices: List<GoldPriceItem>?, status: SyncStatus) {
    val size = LocalSize.current
    val gold22 = prices?.firstOrNull { it.category == GoldCategory.GOLD_22K }
    Box(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(24.dp)
            .background(heroBg)
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        when {
            gold22 == null -> Text(
                LocalContext.current.getString(com.example.R.string.widget_loading),
                style = TextStyle(color = muted, fontSize = 14.sp)
            )
            size.width < GoldyLiveWidget.MEDIUM.width || size.height < GoldyLiveWidget.MEDIUM.height -> Compact(gold22)
            else -> Column(GlanceModifier.fillMaxSize()) {
                val narrow = size.width < GoldyLiveWidget.WIDE.width
                Header(gold22, narrow, status)
                Spacer(GlanceModifier.height(4.dp))
                HeroPrice(gold22, narrow)
                Spacer(GlanceModifier.height(6.dp))
                Trend(gold22)
                if (size.height >= GoldyLiveWidget.TALL.height && prices != null) {
                    Spacer(GlanceModifier.height(10.dp))
                    prices.filter { it.category != GoldCategory.GOLD_22K }.forEach { OtherRow(it) }
                }
            }
        }
    }
}

@Composable
private fun Compact(item: GoldPriceItem) {
    Column {
        Text("22K • ৳/Vori", style = TextStyle(color = muted, fontSize = 12.sp, fontWeight = FontWeight.Medium))
        Text(
            BdtFormatter.formatBdt(item.pricePerVoriBdt),
            style = TextStyle(color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
    }
}

@Composable
private fun Header(item: GoldPriceItem, narrow: Boolean, status: SyncStatus) {
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(GlanceModifier.defaultWeight()) {
            Text(if (narrow) "22K Gold" else "GoldyLive • 22 Karat Gold", style = TextStyle(color = onHero, fontSize = 13.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            Text(
                (if (status is SyncStatus.Cached) "Offline • " else if (narrow) "" else "Updated ") +
                    SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH).format(Date(item.fetchedAtMillis)),
                style = TextStyle(color = muted, fontSize = 11.sp),
                maxLines = 1
            )
        }
        Box(
            GlanceModifier
                .size(40.dp)
                .cornerRadius(20.dp)
                .background(GlanceTheme.colors.secondaryContainer)
                .clickable(actionRunCallback<RefreshGoldAction>())
                .semantics { contentDescription = "Refresh live rates" },
            contentAlignment = Alignment.Center
        ) {
            Text("↻", style = TextStyle(color = GlanceTheme.colors.onSecondaryContainer, fontSize = 20.sp, fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun HeroPrice(item: GoldPriceItem, narrow: Boolean) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            BdtFormatter.formatBdt(item.pricePerVoriBdt),
            style = TextStyle(color = accent, fontSize = if (narrow) 26.sp else 32.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
        if (narrow) return@Row
        Spacer(GlanceModifier.width(4.dp))
        Text("/ Vori", style = TextStyle(color = muted, fontSize = 13.sp), modifier = GlanceModifier.padding(bottom = 5.dp))
    }
}

@Composable
private fun Trend(item: GoldPriceItem) {
    val d = item.changePerVoriBdt
    if (d == 0L) {
        Text("— No change", style = TextStyle(color = muted, fontSize = 12.sp, fontWeight = FontWeight.Medium))
        return
    }
    val up = d > 0
    val label = (if (up) "↑ " else "↓ ") + BdtFormatter.formatSignedDelta(d) +
        (if (item.changePercent != 0.0) " (${BdtFormatter.formatPercent(item.changePercent)})" else "")
    Box(
        GlanceModifier.cornerRadius(8.dp).background(if (up) upBg else downBg).padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(label, style = TextStyle(color = if (up) onUpBg else onDownBg, fontSize = 12.sp, fontWeight = FontWeight.Medium), maxLines = 1)
    }
}

@Composable
private fun OtherRow(item: GoldPriceItem) {
    val d = item.changePerVoriBdt
    Row(GlanceModifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(item.category.displayName, style = TextStyle(color = onHero, fontSize = 13.sp), modifier = GlanceModifier.defaultWeight(), maxLines = 1)
        Text(BdtFormatter.formatBdt(item.pricePerVoriBdt), style = TextStyle(color = onHero, fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 1)
        if (d != 0L) {
            Spacer(GlanceModifier.width(6.dp))
            Text(if (d > 0) "↑" else "↓", style = TextStyle(color = if (d > 0) onUpBg else onDownBg, fontSize = 13.sp, fontWeight = FontWeight.Bold))
        }
    }
}
