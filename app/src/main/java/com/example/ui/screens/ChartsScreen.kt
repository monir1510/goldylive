@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.example.ui.screens

import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.format.BdtFormatter
import com.example.domain.model.ChartTimeframe
import com.example.domain.model.GoldCategory
import com.example.domain.model.PricePoint
import com.example.domain.model.TargetAlert
import com.example.ui.MainUiState
import com.example.ui.components.GoldButton
import com.example.ui.components.GoldButtonStyle
import com.example.ui.components.GoldFilterChip
import com.example.ui.components.GroupedGap
import com.example.ui.components.SectionTitle
import com.example.ui.components.TrendBadge
import com.example.ui.components.groupedShape
import com.example.ui.theme.GoldMotion
import com.example.ui.theme.GoldType
import com.example.ui.theme.LocalGoldSemanticColors
import com.example.ui.theme.Spacing
import com.example.ui.theme.enterRise
import com.example.ui.theme.rememberReduceMotion
import kotlin.math.roundToInt

@Composable
fun ChartsScreen(
    uiState: MainUiState,
    onSelectCategory: (GoldCategory) -> Unit,
    onSelectTimeframe: (ChartTimeframe) -> Unit,
    onSyncNow: () -> Unit,
    onSetTargetForSelected: (GoldCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedCategory = uiState.selectedChartCategory
    val points = uiState.filteredChartPoints
    val activeTargets = remember(uiState.targetAlerts, selectedCategory) {
        uiState.targetAlerts.filter { it.isEnabled && it.category == selectedCategory }
    }
    val currentPriceItem = uiState.rates.firstOrNull { it.category == selectedCategory }
    var scrubbedIndex by remember(points) { mutableStateOf<Int?>(null) }
    val activePoint = scrubbedIndex?.let { points.getOrNull(it) } ?: points.lastOrNull()
    val periodHigh = remember(points) { points.maxOfOrNull { it.pricePerVoriBdt } }
    val periodLow = remember(points) { points.minOfOrNull { it.pricePerVoriBdt } }
    val periodDelta = remember(points) { if (points.size >= 2) points.last().pricePerVoriBdt - points.first().pricePerVoriBdt else 0L }
    val periodPercent = remember(points) {
        val first = points.firstOrNull()?.pricePerVoriBdt ?: 0L
        if (points.size >= 2 && first != 0L) periodDelta * 100.0 / first else null
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.s, bottom = Spacing.xl)
        ) {
            // Explicit spacing: 12dp between blocks, 2dp inside the grouped snapshot list.
            item(key = "header") {
                Column(Modifier.padding(top = Spacing.s).enterRise(0)) {
                    Text("Price history charts", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.semantics { heading() })
                    Text("Historical BDT / Vori movements from BAJUS", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item(key = "chips") {
                FlowRow(Modifier.padding(top = Spacing.m).enterRise(1), horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    GoldCategory.entries.forEach { cat ->
                        GoldFilterChip(selectedCategory == cat, cat.shortLabel, { onSelectCategory(cat) }, Modifier.testTag("chart_category_${cat.id}"))
                    }
                }
            }
            item(key = "timeframes") {
                ConnectedTimeframeGroup(uiState.selectedTimeframe, onSelectTimeframe, Modifier.padding(top = Spacing.m).enterRise(2))
            }
            item(key = "chart") {
                Surface(Modifier.padding(top = Spacing.m).fillMaxWidth().enterRise(3, expressive = true), color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(28.dp)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                            Column {
                                Text(
                                    "${selectedCategory.displayName} • ${if (scrubbedIndex != null) "Selected snapshot" else "Latest recorded"}",
                                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val headlinePrice = activePoint?.pricePerVoriBdt ?: currentPriceItem?.pricePerVoriBdt
                                Text(
                                    if (headlinePrice != null) "${BdtFormatter.formatBdt(headlinePrice)} / Vori" else "No snapshots yet",
                                    style = GoldType.priceRow.copy(fontSize = GoldType.priceRow.fontSize * 1.15f),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (activePoint != null) {
                                    Text(BdtFormatter.formatTimestamp(activePoint.recordedAtMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (points.size >= 2) TrendBadge(periodDelta, periodPercent, animateIn = true)
                        }

                        if (points.isEmpty()) {
                            Column(Modifier.fillMaxWidth().height(210.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Icon(Icons.Rounded.Timeline, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                                Spacer(Modifier.height(Spacing.s))
                                Text("No BAJUS snapshots logged yet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.height(Spacing.m))
                                GoldButton(stringResource(R.string.sync_now), onSyncNow, icon = Icons.Rounded.Refresh)
                            }
                        } else {
                            GoldAreaChart(
                                points = points,
                                targets = activeTargets,
                                scrubbedIndex = scrubbedIndex,
                                onScrubIndexChange = { scrubbedIndex = it },
                                animationKey = selectedCategory to uiState.selectedTimeframe,
                                modifier = Modifier.fillMaxWidth().height(220.dp).testTag("gold_history_chart")
                            )
                            if (points.size >= 2) {
                                val gold = LocalGoldSemanticColors.current
                                Text(
                                    BdtFormatter.describeTrend(periodDelta, periodPercent, uiState.selectedTimeframe.label),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = when {
                                        periodDelta > 0 -> gold.priceUp
                                        periodDelta < 0 -> gold.priceDown
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.testTag("chart_trend_summary")
                                )
                            }
                            Text(
                                if (points.size == 1) "History grows automatically with each BAJUS sync."
                                else "Drag or tap along the chart to inspect individual BDT / Vori snapshots.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                                GoldButton(
                                    stringResource(R.string.set_target_alert), { onSetTargetForSelected(selectedCategory) },
                                    Modifier.testTag("chart_set_target_button"), style = GoldButtonStyle.Tonal, icon = Icons.Rounded.AddAlert
                                )
                                if (points.size == 1) {
                                    GoldButton("Sync", onSyncNow, style = GoldButtonStyle.Outlined, icon = Icons.Rounded.Refresh)
                                }
                            }
                        }
                    }
                }
            }

            if (points.isNotEmpty()) {
                item(key = "stats") {
                    Row(Modifier.padding(top = Spacing.m).fillMaxWidth().enterRise(4), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        StatTile("Period high", periodHigh?.let { BdtFormatter.formatBdt(it) } ?: "—", Modifier.weight(1f))
                        StatTile("Period low", periodLow?.let { BdtFormatter.formatBdt(it) } ?: "—", Modifier.weight(1f))
                        StatTile("Snapshots", points.size.toString(), Modifier.weight(1f))
                    }
                }
                item(key = "snapTitle") { SectionTitle("Recorded BAJUS snapshots", Modifier.padding(bottom = Spacing.m).enterRise(5)) }
                val reversed = points.asReversed()
                itemsIndexed(reversed, key = { _, p -> p.id }) { i, point ->
                    SnapshotRow(point, groupedShape(i, reversed.size), Modifier.padding(top = if (i == 0) 0.dp else GroupedGap).enterRise(6 + i))
                }
            }
        }
    }
}

/** Official M3 Expressive connected button group; the selected button morphs to a pill. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectedTimeframeGroup(selected: ChartTimeframe, onSelect: (ChartTimeframe) -> Unit, modifier: Modifier = Modifier) {
    val items = ChartTimeframe.entries
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        items.forEachIndexed { i, tf ->
            val isSel = tf == selected
            ToggleButton(
                checked = isSel,
                onCheckedChange = { onSelect(tf) },
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .semantics { role = Role.RadioButton; contentDescription = "Timeframe ${tf.label}" }
                    .testTag("chart_timeframe_${tf.label}")
            ) {
                Text(tf.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

@Composable
private fun GoldAreaChart(
    points: List<PricePoint>,
    targets: List<TargetAlert>,
    scrubbedIndex: Int?,
    onScrubIndexChange: (Int?) -> Unit,
    animationKey: Any,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val targetColor = MaterialTheme.colorScheme.tertiary
    val onTargetColor = MaterialTheme.colorScheme.onTertiary
    val density = LocalDensity.current
    val reduce = rememberReduceMotion()

    // The line draws itself in whenever the category or timeframe changes.
    val draw = remember(animationKey) { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(animationKey) { draw.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }

    val allValues = buildList {
        points.forEach { add(it.pricePerVoriBdt) }
        targets.forEach { add(it.targetPricePerVoriBdt) }
    }
    val rawMin = allValues.minOrNull() ?: 0L
    val rawMax = allValues.maxOrNull() ?: 0L
    val span = (rawMax - rawMin).coerceAtLeast(1000L)
    val minY = (rawMin - (span * 0.15)).toLong()
    val maxY = (rawMax + (span * 0.15)).toLong()
    val rangeY = (maxY - minY).coerceAtLeast(1L).toFloat()

    val textPx = with(density) { 12.dp.toPx() }
    val axisPaint = remember(labelColor, textPx) { Paint().apply { color = labelColor.toArgb(); textSize = textPx; isAntiAlias = true } }
    val flagPaint = remember(onTargetColor, textPx) { Paint().apply { color = onTargetColor.toArgb(); textSize = textPx * 0.95f; isAntiAlias = true; isFakeBoldText = true } }
    val leftPad = with(density) { 56.dp.toPx() }
    val rightPad = with(density) { 8.dp.toPx() }

    fun indexAt(x: Float, width: Float): Int {
        val chartW = (width - leftPad - rightPad).coerceAtLeast(1f)
        val norm = ((x - leftPad) / chartW).coerceIn(0f, 1f)
        return (norm * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
    }

    Canvas(
        modifier
            .semantics { contentDescription = "Price chart with ${points.size} snapshots" }
            .pointerInput(points) {
                if (points.size < 2) return@pointerInput
                detectTapGestures(onTap = { onScrubIndexChange(indexAt(it.x, size.width.toFloat())) })
            }
            .pointerInput(points) {
                if (points.size < 2) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = { onScrubIndexChange(null) },
                    onDragCancel = { onScrubIndexChange(null) },
                    onHorizontalDrag = { change, _ -> onScrubIndexChange(indexAt(change.position.x, size.width.toFloat())) }
                )
            }
    ) {
        val topPad = 12.dp.toPx()
        val bottomPad = 24.dp.toPx()
        val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        fun yFor(price: Long) = topPad + chartH * (1f - (price - minY).toFloat() / rangeY)

        for (i in 0..3) {
            val ratio = i / 3f
            val y = topPad + chartH * ratio
            drawLine(gridColor, Offset(leftPad, y), Offset(size.width - rightPad, y), strokeWidth = 1.dp.toPx())
            drawContext.canvas.nativeCanvas.drawText(BdtFormatter.formatCompactAxis((maxY - rangeY * ratio).toLong()), 0f, y + textPx / 3, axisPaint)
        }

        val coords = if (points.size == 1) listOf(Offset(leftPad + chartW * 0.5f, yFor(points[0].pricePerVoriBdt)))
        else points.mapIndexed { idx, pt -> Offset(leftPad + idx.toFloat() / (points.size - 1) * chartW, yFor(pt.pricePerVoriBdt)) }

        if (coords.size >= 2) {
            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]; val curr = coords[i]; val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            val areaPath = Path().apply {
                addPath(linePath); lineTo(coords.last().x, topPad + chartH); lineTo(coords.first().x, topPad + chartH); close()
            }
            val revealX = leftPad + chartW * draw.value
            clipRect(right = revealX + 2f) {
                drawPath(areaPath, Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)), startY = topPad, endY = topPad + chartH))
            }
            val measure = PathMeasure().apply { setPath(linePath, false) }
            val partial = Path()
            measure.getSegment(0f, measure.length * draw.value, partial, true)
            drawPath(partial, lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        // Target lines: copper (tertiary), dashed, with a flag label.
        targets.forEach { target ->
            val ty = yFor(target.targetPricePerVoriBdt)
            drawLine(targetColor, Offset(leftPad, ty), Offset(size.width - rightPad, ty), strokeWidth = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx())))
            val label = "Target ${BdtFormatter.formatCompactAxis(target.targetPricePerVoriBdt)}"
            val w = flagPaint.measureText(label) + 16.dp.toPx()
            val h = 20.dp.toPx()
            val fx = size.width - rightPad - w
            val fy = (ty - h / 2).coerceIn(0f, size.height - h)
            drawRoundRect(targetColor, Offset(fx, fy), Size(w, h), CornerRadius(h / 2))
            drawContext.canvas.nativeCanvas.drawText(label, fx + 8.dp.toPx(), fy + h / 2 + textPx / 3, flagPaint)
        }

        if (draw.value >= 0.99f) {
            if (coords.size <= 12) coords.forEach { pt ->
                drawCircle(lineColor, 4.dp.toPx(), pt); drawCircle(surfaceColor, 2.dp.toPx(), pt)
            }
            coords.getOrNull(scrubbedIndex ?: coords.lastIndex)?.let { hl ->
                if (scrubbedIndex != null) drawLine(lineColor.copy(alpha = 0.6f), Offset(hl.x, topPad), Offset(hl.x, topPad + chartH), strokeWidth = 1.5.dp.toPx())
                drawCircle(lineColor.copy(alpha = 0.22f), 10.dp.toPx(), hl)
                drawCircle(lineColor, 5.dp.toPx(), hl)
                drawCircle(surfaceColor, 2.dp.toPx(), hl)
            }
        }

        if (points.isNotEmpty()) {
            val baseY = size.height - 4.dp.toPx()
            drawContext.canvas.nativeCanvas.drawText(BdtFormatter.formatShortDate(points.first().recordedAtMillis), leftPad, baseY, axisPaint)
            if (points.size >= 2) {
                val last = BdtFormatter.formatShortDate(points.last().recordedAtMillis)
                drawContext.canvas.nativeCanvas.drawText(last, (size.width - rightPad - axisPaint.measureText(last)).coerceAtLeast(leftPad + 80f), baseY, axisPaint)
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = GoldType.priceStat.copy(fontSize = GoldType.priceStat.fontSize * 0.9f), color = MaterialTheme.colorScheme.onSurface, maxLines = 2)
        }
    }
}

@Composable
private fun SnapshotRow(point: PricePoint, shape: androidx.compose.ui.graphics.Shape, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainer, shape = shape) {
        Row(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(BdtFormatter.formatTimestamp(point.recordedAtMillis), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text("${point.category.shortLabel} Gold • BDT / Vori", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(BdtFormatter.formatBdt(point.pricePerVoriBdt), style = GoldType.priceStat, color = MaterialTheme.colorScheme.onSurface)
                TrendBadge(point.deltaFromPreviousBdt)
            }
        }
    }
}
