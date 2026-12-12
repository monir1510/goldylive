@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.ui.screens

import com.example.domain.model.status
import com.example.domain.model.TargetAlertStatus
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.format.BdtFormatter
import com.example.domain.model.AlertEvent
import com.example.domain.model.GoldPriceItem
import com.example.domain.model.TargetAlert
import com.example.ui.MainUiState
import com.example.ui.components.CategoryTile
import com.example.ui.components.GoldButton
import com.example.ui.components.GoldButtonStyle
import com.example.ui.components.GoldFilterChip
import com.example.ui.components.GoldSwitch
import com.example.ui.components.GroupedGap
import com.example.ui.components.SetupBanner
import com.example.ui.SetupStep
import com.example.ui.components.SectionTitle
import com.example.ui.components.groupedShape
import com.example.ui.theme.GoldThemeMode
import com.example.ui.theme.GoldType
import com.example.ui.theme.LocalGoldSemanticColors
import com.example.ui.theme.Spacing
import com.example.ui.theme.enterRise
import com.example.ui.theme.popIn
import kotlin.math.abs

@Composable
fun AlertsScreen(
    uiState: MainUiState,
    setupStep: SetupStep,
    onRequestNotificationPermission: () -> Unit,
    onAllowBackgroundChecks: () -> Unit,
    onTogglePriceUp: (Boolean) -> Unit,
    onTogglePriceDown: (Boolean) -> Unit,
    onSelectMinThreshold: (Long) -> Unit,
    onSelectCheckInterval: (Long) -> Unit,
    onRunLiveCheck: () -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenCreateAlert: () -> Unit,
    onToggleTargetAlert: (Long, Boolean) -> Unit,
    onDeleteTargetAlert: (Long) -> Unit,
    onClearEvents: () -> Unit,
    onSelectThemeMode: (GoldThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val ratesByCategory = uiState.rates.associateBy { it.category }
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 40 } }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.s, bottom = 104.dp)
        ) {
            item(key = "header") {
                Column(Modifier.padding(top = Spacing.s).enterRise(0)) {
                    Text("Price alerts & monitor", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                    Text("Up/down movements & personalized Vori targets", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (setupStep != SetupStep.DONE) {
                item(key = "banner") { SetupBanner(setupStep, onRequestNotificationPermission, onAllowBackgroundChecks, Modifier.padding(top = Spacing.m).enterRise(1)) }
            }

            // 1. Targets
            item(key = "targetsTitle") {
                SectionTitle(
                    "Personalized target price points",
                    Modifier.padding(bottom = Spacing.m).enterRise(2),
                    trailing = {
                        Text("${uiState.targetAlerts.count { it.isEnabled }} active", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                )
            }
            if (uiState.targetAlerts.isEmpty()) {
                item(key = "targetsEmpty") {
                    EmptyCard(
                        Icons.Rounded.NotificationsNone,
                        "No target price alerts set",
                        "Tap 'New target' to get notified when 22K, 21K, 18K, or Traditional gold drops below or rises above your exact BDT / Vori target.",
                        Modifier.enterRise(3)
                    )
                }
            } else {
                itemsIndexed(uiState.targetAlerts, key = { _, a -> "target_${a.id}" }) { i, alert ->
                    TargetAlertRow(
                        alert = alert,
                        liveRate = ratesByCategory[alert.category],
                        shape = groupedShape(i, uiState.targetAlerts.size),
                        onToggle = { onToggleTargetAlert(alert.id, it) },
                        onDelete = { onDeleteTargetAlert(alert.id) },
                        modifier = Modifier.animateItem().padding(top = if (i == 0) 0.dp else GroupedGap).enterRise(3 + i)
                    )
                }
            }

            // 2. Alert log
            item(key = "logTitle") {
                SectionTitle(
                    "Alert log",
                    Modifier.padding(top = Spacing.s, bottom = Spacing.m),
                    trailing = { if (uiState.alertEvents.isNotEmpty()) TextButton(onClick = onClearEvents) { Text("Clear") } }
                )
            }
            if (uiState.alertEvents.isEmpty()) {
                item(key = "logEmpty") {
                    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(16.dp)) {
                        Text(
                            "Triggered price increases, drops, and target hits will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(Spacing.l)
                        )
                    }
                }
            } else {
                itemsIndexed(uiState.alertEvents, key = { _, e -> "event_${e.id}" }) { i, event ->
                    AlertEventRow(event, groupedShape(i, uiState.alertEvents.size), Modifier.animateItem().padding(top = if (i == 0) 0.dp else GroupedGap))
                }
            }

            // 3. Movement settings
            item(key = "movement") {
                MovementAlertSettingsCard(
                    uiState, onTogglePriceUp, onTogglePriceDown, onSelectMinThreshold, onSelectCheckInterval,
                    onRunLiveCheck, onSendTestNotification, Modifier.padding(top = Spacing.xl)
                )
            }

            // 4. Appearance
            item(key = "appearance") {
                Surface(Modifier.fillMaxWidth().padding(top = Spacing.m), color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(28.dp)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        Text("Gold theme appearance", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                            GoldThemeMode.entries.forEach { mode ->
                                GoldFilterChip(uiState.preferences.themeMode == mode, mode.label, { onSelectThemeMode(mode) })
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onOpenCreateAlert,
            expanded = fabExpanded,
            icon = { Icon(Icons.Rounded.Add, null) },
            text = { Text(stringResource(R.string.new_target), style = MaterialTheme.typography.labelLarge) },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(Spacing.l)
                .popIn(300)
                .testTag("add_target_alert_button")
        )
    }
}

@Composable
private fun EmptyCard(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Box(Modifier.size(56.dp).popIn(160).clip(CircleShape).background(MaterialTheme.colorScheme.tertiaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(28.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingSwitchRow(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.size(Spacing.m))
        GoldSwitch(checked, onChange, Modifier.testTag(tag))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MovementAlertSettingsCard(
    uiState: MainUiState,
    onTogglePriceUp: (Boolean) -> Unit,
    onTogglePriceDown: (Boolean) -> Unit,
    onSelectMinThreshold: (Long) -> Unit,
    onSelectCheckInterval: (Long) -> Unit,
    onRunLiveCheck: () -> Unit,
    onSendTestNotification: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    val thresholds = listOf(0L to "Any", 500L to "≥ ৳500", 1000L to "≥ ৳1,000", 2000L to "≥ ৳2,000")
    val intervals = listOf(15L to "15m", 30L to "30m", 60L to "1h", 360L to "6h")
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            Text("Automatic up & down alerts", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
            SettingSwitchRow("Notify when Gold goes UP ▲", "Alert when BAJUS announces a price increase", prefs.notifyOnPriceUp, onTogglePriceUp, "switch_notify_up")
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingSwitchRow("Notify when Gold goes DOWN ▼", "Alert when BAJUS announces a price drop", prefs.notifyOnPriceDown, onTogglePriceDown, "switch_notify_down")
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text("Minimum change filter (BDT / Vori)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    thresholds.forEach { (amount, label) -> GoldFilterChip(prefs.minMovementThresholdBdt == amount, label, { onSelectMinThreshold(amount) }) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text("Background check frequency", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    intervals.forEach { (mins, label) -> GoldFilterChip(prefs.checkIntervalMinutes == mins, label, { onSelectCheckInterval(mins) }) }
                }
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                GoldButton("Check now", onRunLiveCheck, Modifier.weight(1f).testTag("run_live_check_button"), style = GoldButtonStyle.Tonal, icon = Icons.Rounded.Refresh)
                GoldButton("Test alert", onSendTestNotification, Modifier.weight(1f).testTag("test_notification_button"), style = GoldButtonStyle.Outlined, icon = Icons.Rounded.NotificationsActive)
            }
        }
    }
}

@Composable
private fun TargetAlertRow(
    alert: TargetAlert,
    liveRate: GoldPriceItem?,
    shape: Shape,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gapText = if (liveRate != null) {
        val diff = liveRate.pricePerVoriBdt - alert.targetPricePerVoriBdt
        val absDiff = BdtFormatter.formatBdt(abs(diff))
        when {
            diff == 0L -> "Currently at exact target!"
            diff > 0L -> "Live is $absDiff above target"
            else -> "Live is $absDiff below target"
        }
    } else "Waiting for live rate"
    val on = alert.isEnabled
    Surface(modifier.fillMaxWidth().testTag("target_alert_card_${alert.id}"), color = MaterialTheme.colorScheme.surfaceContainer, shape = shape) {
        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            CategoryTile(
                alert.category,
                container = if (on) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                content = if (on) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.size(Spacing.l))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(alert.condition.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${BdtFormatter.formatBdt(alert.targetPricePerVoriBdt)} / Vori",
                    style = GoldType.priceStat,
                    color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (alert.label.isNotBlank()) Text(alert.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
                val kindText = if (alert.isRecurring) "Recurring" else "One-time"
                // Lifecycle from domain/model/TargetAlertState.kt; a fired one-time alert no longer looks just "off".
                val (statusText, statusColor) = when (val st = alert.status(System.currentTimeMillis())) {
                    TargetAlertStatus.Armed -> "$gapText • $kindText" to MaterialTheme.colorScheme.onSurfaceVariant
                    TargetAlertStatus.Paused -> "Paused • $gapText" to MaterialTheme.colorScheme.onSurfaceVariant
                    is TargetAlertStatus.Hit -> "Target hit ${BdtFormatter.formatTimestamp(st.atMillis)} • Switch on to re-arm" to MaterialTheme.colorScheme.tertiary
                    is TargetAlertStatus.CoolingDown -> "Fired ${BdtFormatter.formatTimeOnly(st.firedAtMillis)} • Quiet until ${BdtFormatter.formatTimeOnly(st.untilMillis)}" to MaterialTheme.colorScheme.tertiary
                }
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = statusColor, modifier = Modifier.testTag("target_alert_status_${alert.id}"))
            }
            GoldSwitch(alert.isEnabled, onToggle)
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.DeleteOutline, "Delete target alert", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AlertEventRow(event: AlertEvent, shape: Shape, modifier: Modifier = Modifier) {
    val gold = LocalGoldSemanticColors.current
    val cs = MaterialTheme.colorScheme
    val (icon, container, content) = when (event.eventType) {
        "PRICE_UP" -> Triple(Icons.Rounded.ArrowUpward, gold.priceUpContainer, gold.onPriceUpContainer)
        "PRICE_DOWN" -> Triple(Icons.Rounded.ArrowDownward, gold.priceDownContainer, gold.onPriceDownContainer)
        else -> Triple(Icons.Rounded.Flag, cs.tertiaryContainer, cs.onTertiaryContainer)
    }
    Surface(modifier.fillMaxWidth(), color = if (event.isRead) cs.surfaceContainer else cs.surfaceContainerHigh, shape = shape) {
        Row(Modifier.padding(Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(container), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = content, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(event.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                Text(event.message, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                Text(BdtFormatter.formatTimestamp(event.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            if (!event.isRead) Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(cs.primary))
        }
    }
}
