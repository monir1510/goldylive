package com.example.ui.components

import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.SetupStep
import androidx.compose.ui.semantics.stateDescription
import com.example.domain.model.SyncStatus
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.format.BdtFormatter
import com.example.domain.model.AlertCondition
import com.example.domain.model.GoldCategory
import com.example.domain.model.GoldPriceItem
import com.example.ui.theme.GoldType
import com.example.ui.theme.LocalGoldSemanticColors
import com.example.ui.theme.PulsingDot
import com.example.ui.theme.RollingPriceText
import com.example.ui.theme.Spacing
import com.example.ui.theme.popIn

// ---------------------------------------------------------------------------------------------
// Buttons: M3 Expressive pills whose corners tighten while pressed.
// ---------------------------------------------------------------------------------------------

enum class GoldButtonStyle { Filled, Tonal, Outlined }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GoldButtonStyle = GoldButtonStyle.Filled,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    large: Boolean = false
) {
    // Official M3 Expressive press morph: round at rest, squarer while pressed.
    val shapes = ButtonDefaults.shapes()
    val height = if (large) 56.dp else 48.dp
    val padding = PaddingValues(horizontal = if (large) 24.dp else 20.dp)
    val content: @Composable RowScope.() -> Unit = {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(if (large) 22.dp else 18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text, style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val m = modifier.heightIn(min = height)
    when (style) {
        GoldButtonStyle.Filled -> Button(onClick = onClick, shapes = shapes, modifier = m, enabled = enabled, contentPadding = padding, content = content)
        GoldButtonStyle.Tonal -> FilledTonalButton(onClick = onClick, shapes = shapes, modifier = m, enabled = enabled, contentPadding = padding, content = content)
        GoldButtonStyle.Outlined -> OutlinedButton(onClick = onClick, shapes = shapes, modifier = m, enabled = enabled, contentPadding = padding, content = content)
    }
}

// ---------------------------------------------------------------------------------------------
// Grouped list: 2dp gaps, 16dp outer corners, 4dp inner corners.
// ---------------------------------------------------------------------------------------------

fun groupedShape(index: Int, count: Int, outer: Dp = 16.dp, inner: Dp = 4.dp): Shape = RoundedCornerShape(
    topStart = if (index == 0) outer else inner,
    topEnd = if (index == 0) outer else inner,
    bottomStart = if (index == count - 1) outer else inner,
    bottomEnd = if (index == count - 1) outer else inner
)

val GroupedGap = 2.dp

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null, supporting: String? = null) {
    Row(
        modifier = modifier.fillMaxWidth().padding(top = Spacing.m, start = Spacing.xs, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            if (supporting != null) {
                Text(supporting, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        trailing?.invoke()
    }
}

/** Two- or three-letter category tile used as a list-row leading element. */
@Composable
fun CategoryTile(category: GoldCategory, modifier: Modifier = Modifier, container: Color = MaterialTheme.colorScheme.primaryContainer, content: Color = MaterialTheme.colorScheme.onPrimaryContainer) {
    Box(
        // Min 48dp, but grows with large text so the label is never clipped.
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(container)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (category == GoldCategory.TRADITIONAL) "SON" else category.shortLabel,
            style = MaterialTheme.typography.labelLarge,
            color = content,
            maxLines = 1,
            softWrap = false
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Trend + status
// ---------------------------------------------------------------------------------------------

/** Green up / red down always with arrow icon + signed text. No change is a quiet label. */
@Composable
fun TrendBadge(
    deltaBdt: Long,
    percent: Double? = null,
    modifier: Modifier = Modifier,
    animateIn: Boolean = false
) {
    val gold = LocalGoldSemanticColors.current
    val m = if (animateIn) modifier.popIn(delayMillis = 480) else modifier
    if (deltaBdt == 0L) {
        Row(m.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Rounded.Remove, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            Text("No change", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        return
    }
    val up = deltaBdt > 0
    val text = if (percent != null && percent != 0.0) {
        "${BdtFormatter.formatSignedDelta(deltaBdt)} (${BdtFormatter.formatPercent(percent)})"
    } else BdtFormatter.formatSignedDelta(deltaBdt)
    Row(
        modifier = m
            .clip(RoundedCornerShape(8.dp))
            .background(if (up) gold.priceUpContainer else gold.priceDownContainer)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val fg = if (up) gold.onPriceUpContainer else gold.onPriceDownContainer
        Icon(if (up) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward, null, tint = fg, modifier = Modifier.size(14.dp))
        // Wraps (amount, then percent) at large text sizes instead of clipping.
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = fg)
    }
}

/** Top-bar pill for the sync state machine. Its label is also the TalkBack/automation state description. */
@Composable
fun GoldStatusPill(
    status: SyncStatus,
    modifier: Modifier = Modifier
) {
    val gold = LocalGoldSemanticColors.current
    val cs = MaterialTheme.colorScheme
    data class P(val container: Color, val content: Color, val dot: Color, val label: String, val pulse: Boolean)
    val p = when (status) {
        SyncStatus.FirstLoad, is SyncStatus.Refreshing -> P(cs.surfaceContainerHigh, cs.onSurface, cs.primary, "Syncing", false)
        is SyncStatus.Unavailable -> P(cs.errorContainer, cs.onErrorContainer, cs.error, "Offline", false)
        is SyncStatus.Cached -> P(cs.tertiaryContainer, cs.onTertiaryContainer, cs.tertiary, "Cached", false)
        is SyncStatus.Live -> P(cs.surfaceContainerHigh, cs.onSurface, gold.priceUp, "BAJUS live", true)
        SyncStatus.NotSynced -> P(cs.surfaceContainerHigh, cs.onSurface, cs.onSurfaceVariant, "Ready", false)
    }
    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) { stateDescription = p.label }
            .testTag("sync_status_pill")
            .clip(CircleShape)
            .background(p.container)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PulsingDot(p.dot, pulse = p.pulse)
        Text(p.label, style = MaterialTheme.typography.labelMedium, color = p.content, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------------------------
// Setup banners: short text, full explanation behind "Why?".
// ---------------------------------------------------------------------------------------------

/** The banner for the current [SetupStep]; nothing once setup is done. */
@Composable
fun SetupBanner(step: SetupStep, onRequestNotifications: () -> Unit, onAllowBackgroundChecks: () -> Unit, modifier: Modifier = Modifier) {
    when (step) {
        SetupStep.NOTIFICATIONS -> NotificationPermissionBanner(onRequestNotifications, modifier)
        SetupStep.BACKGROUND_CHECKS -> BackgroundChecksBanner(onAllowBackgroundChecks, modifier)
        SetupStep.DONE -> Unit
    }
}

@Composable
fun NotificationPermissionBanner(onRequestPermission: () -> Unit, modifier: Modifier = Modifier) {
    AlertSetupBanner(
        icon = Icons.Rounded.NotificationsActive,
        title = stringResource(R.string.enable_alerts_title),
        short = stringResource(R.string.enable_alerts_short),
        why = stringResource(R.string.enable_alerts_desc),
        actionLabel = stringResource(R.string.enable_alerts_cta),
        actionTestTag = "grant_notifications_button",
        onAction = onRequestPermission,
        modifier = modifier
    )
}

@Composable
fun BackgroundChecksBanner(onAllowBackground: () -> Unit, modifier: Modifier = Modifier) {
    AlertSetupBanner(
        icon = Icons.Rounded.BatteryAlert,
        title = stringResource(R.string.background_checks_title),
        short = stringResource(R.string.background_checks_short),
        why = stringResource(R.string.background_checks_desc),
        actionLabel = stringResource(R.string.background_checks_cta),
        actionTestTag = "allow_background_checks_button",
        onAction = onAllowBackground,
        modifier = modifier
    )
}

@Composable
private fun AlertSetupBanner(
    icon: ImageVector,
    title: String,
    short: String,
    why: String,
    actionLabel: String,
    actionTestTag: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showWhy by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(short, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AnimatedVisibility(showWhy, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        Text(why, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { showWhy = !showWhy }) {
                    Text(stringResource(if (showWhy) R.string.banner_hide else R.string.banner_why))
                }
                Spacer(Modifier.width(4.dp))
                GoldButton(actionLabel, onAction, Modifier.testTag(actionTestTag), style = GoldButtonStyle.Tonal)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Chips without hairline borders (tonal when selected, check icon for state not by color alone)
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoldFilterChip(selected: Boolean, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        modifier = modifier.heightIn(min = 40.dp),
        shape = RoundedCornerShape(8.dp),
        leadingIcon = if (selected) {
            { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp)) }
        } else null,
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = Color.Transparent
        ),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    )
}

// ---------------------------------------------------------------------------------------------
// New target sheet: content scrolls, Cancel / Save stay pinned above the keyboard.
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CreateTargetAlertSheet(
    initialCategory: GoldCategory,
    rates: List<GoldPriceItem>,
    onDismiss: () -> Unit,
    onConfirm: (GoldCategory, AlertCondition, Long, String, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var selectedCondition by remember { mutableStateOf(AlertCondition.BELOW_OR_EQUAL) }
    val currentRateForCategory = remember(selectedCategory, rates) {
        rates.firstOrNull { it.category == selectedCategory }?.pricePerVoriBdt
    }
    var priceInput by remember(initialCategory) {
        mutableStateOf(rates.firstOrNull { it.category == initialCategory }?.pricePerVoriBdt?.toString() ?: "")
    }
    var noteInput by remember { mutableStateOf("") }
    var isRecurring by remember { mutableStateOf(false) }
    val parsedTarget = priceInput.toLongOrNull() ?: 0L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier.fillMaxWidth().imePadding()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.l)
            ) {
                // Expressive header: copper target disc + title.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    Box(
                        Modifier.size(48.dp).popIn(80).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AddAlert, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    Text(
                        "New target price alert",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text("Select gold category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        GoldCategory.entries.forEach { cat ->
                            GoldFilterChip(selectedCategory == cat, cat.shortLabel, onClick = {
                                selectedCategory = cat
                                val catRate = rates.firstOrNull { it.category == cat }?.pricePerVoriBdt
                                if (catRate != null && priceInput.isBlank()) priceInput = catRate.toString()
                            })
                        }
                    }
                    if (currentRateForCategory != null) {
                        Text(
                            "Current ${selectedCategory.shortLabel} rate: ${BdtFormatter.formatBdt(currentRateForCategory)} / Vori",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Official M3 Expressive connected button group.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                    val conds = AlertCondition.entries
                    conds.forEachIndexed { i, cond ->
                        ToggleButton(
                            checked = selectedCondition == cond,
                            onCheckedChange = { selectedCondition = cond },
                            shapes = when (i) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                conds.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            colors = ToggleButtonDefaults.colors(
                                checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 56.dp).semantics { role = Role.RadioButton }
                        ) {
                            Text("${cond.symbol} ${cond.label}", maxLines = 2, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                        }
                    }
                }

                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { raw -> priceInput = raw.filter { it.isDigit() } },
                    label = { Text("Target price (BDT per Vori)") },
                    prefix = { Text("৳ ") },
                    suffix = { Text("/ Vori") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    textStyle = GoldType.priceStat,
                    modifier = Modifier.fillMaxWidth().testTag("target_price_input")
                )

                if (currentRateForCategory != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        listOf(-5000L, -2000L, 2000L, 5000L).forEach { delta ->
                            val suggested = (currentRateForCategory + delta).coerceAtLeast(1000L)
                            GoldFilterChip(
                                selected = priceInput == suggested.toString(),
                                label = BdtFormatter.formatSignedDelta(delta),
                                onClick = {
                                    priceInput = suggested.toString()
                                    selectedCondition = if (delta < 0) AlertCondition.BELOW_OR_EQUAL else AlertCondition.ABOVE_OR_EQUAL
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Alert label (optional)") },
                    placeholder = { Text("e.g. Buying target for wedding jewelry") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("target_label_input")
                )

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Recurring alert", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("Keep alert active after firing (6h cooldown)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(Spacing.m))
                    GoldSwitch(isRecurring, { isRecurring = it })
                }
                Spacer(Modifier.size(Spacing.s))
            }

            // Sticky action bar (stays above the keyboard thanks to imePadding).
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).navigationBarsPadding().padding(horizontal = Spacing.l, vertical = Spacing.m),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GoldButton("Cancel", onDismiss, style = GoldButtonStyle.Outlined)
                GoldButton(
                    "Save alert",
                    onClick = { if (parsedTarget > 0L) onConfirm(selectedCategory, selectedCondition, parsedTarget, noteInput, isRecurring) },
                    enabled = parsedTarget > 0L,
                    modifier = Modifier.testTag("save_target_alert_button")
                )
            }
        }
    }
}

@Composable
fun GoldSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        thumbContent = if (checked) {
            { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
        } else null
    )
}

// ---------------------------------------------------------------------------------------------
// Vori calculator: 3 fields + a color-blocked, expressive result.
// ---------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoriCalculatorSheet(
    rates: List<GoldPriceItem>,
    initialCategory: GoldCategory,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    var voriText by remember { mutableStateOf("1") }
    var anaText by remember { mutableStateOf("0") }
    var rottiText by remember { mutableStateOf("0") }

    val selectedRate = rates.firstOrNull { it.category == selectedCategory }
    val voriVal = voriText.toDoubleOrNull() ?: 0.0
    val anaVal = anaText.toDoubleOrNull() ?: 0.0
    val rottiVal = rottiText.toDoubleOrNull() ?: 0.0
    val totalVori = BdtFormatter.voriAnaRottiToVori(voriVal, anaVal, rottiVal)
    val totalGrams = totalVori * GoldCategory.GRAMS_PER_VORI
    val totalBdt = selectedRate?.let { BdtFormatter.calculateTotalBdtForWeight(it.pricePerVoriBdt, voriVal, anaVal, rottiVal) } ?: 0L

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.l)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Box(
                    Modifier.size(48.dp).popIn(80).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.Calculate, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
                Text("Vori & Ana gold calculator", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                GoldCategory.entries.forEach { cat -> GoldFilterChip(selectedCategory == cat, cat.shortLabel, { selectedCategory = cat }) }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                listOf(
                    Triple("Vori", voriText) { v: String -> voriText = v },
                    Triple("Ana (1/16)", anaText) { v: String -> anaText = v },
                    Triple("Rotti (1/6)", rottiText) { v: String -> rottiText = v }
                ).forEach { (label, value, set) ->
                    OutlinedTextField(
                        value = value,
                        onValueChange = { v -> set(v.filter { it.isDigit() || it == '.' }) },
                        label = { Text(label, maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Color-blocked result: the calculator's hero moment.
            val gold = LocalGoldSemanticColors.current
            Surface(Modifier.fillMaxWidth(), color = gold.hero, shape = RoundedCornerShape(28.dp)) {
                Column(Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text("${selectedCategory.displayName} value", style = MaterialTheme.typography.titleSmall, color = gold.onHeroVariant)
                    if (selectedRate != null) {
                        RollingPriceText(BdtFormatter.formatBdt(totalBdt), GoldType.heroPrice.copy(fontSize = GoldType.heroPrice.fontSize * 0.82f), gold.heroAccent)
                    } else {
                        Text("Sync rates first", style = MaterialTheme.typography.headlineSmall, color = gold.heroAccent)
                    }
                    Text(
                        String.format(java.util.Locale.US, "%.3f Vori • %.2f grams (Excludes making charge & 5%% VAT)", totalVori, totalGrams),
                        style = MaterialTheme.typography.bodyMedium,
                        color = gold.onHeroVariant
                    )
                }
            }
            Spacer(Modifier.size(Spacing.s))
        }
    }
}
