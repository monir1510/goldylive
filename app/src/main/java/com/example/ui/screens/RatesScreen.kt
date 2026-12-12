@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example.ui.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import com.example.domain.model.SyncErrorKind
import com.example.domain.model.SyncFailure
import com.example.domain.model.SyncStatus
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.domain.format.BdtFormatter
import com.example.domain.model.GoldCategory
import com.example.domain.model.GoldPriceItem
import com.example.ui.MainUiState
import com.example.ui.components.CategoryTile
import com.example.ui.components.GoldButton
import com.example.ui.components.GoldButtonStyle
import com.example.ui.components.GoldStatusPill
import com.example.ui.components.GroupedGap
import com.example.ui.components.SetupBanner
import com.example.ui.SetupStep
import com.example.ui.components.SectionTitle
import com.example.ui.components.TrendBadge
import com.example.ui.components.groupedShape
import com.example.ui.components.shareGoldPrice
import com.example.ui.theme.GoldLoadingIndicator
import com.example.ui.theme.GoldMotion
import com.example.ui.theme.GoldType
import com.example.ui.theme.HeroBurst
import com.example.ui.theme.LocalGoldSemanticColors
import com.example.ui.theme.RollingPriceText
import com.example.ui.theme.Spacing
import com.example.ui.theme.enterRise
import com.example.ui.theme.popIn
import kotlinx.coroutines.launch

@Composable
fun RatesScreen(
    uiState: MainUiState,
    setupStep: SetupStep,
    onRequestNotificationPermission: () -> Unit,
    onAllowBackgroundChecks: () -> Unit,
    onRefreshClick: () -> Unit,
    onOpenChartForCategory: (GoldCategory) -> Unit,
    onOpenCreateAlertForCategory: (GoldCategory) -> Unit,
    onOpenCalculatorForCategory: (GoldCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val headline22k = uiState.rates.firstOrNull { it.category == GoldCategory.GOLD_22K } ?: uiState.rates.firstOrNull()
    val secondaryRates = uiState.rates.filter { it.category != headline22k?.category }
    val context = LocalContext.current

    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        RatesTopBar(uiState, onRefreshClick, Modifier.widthIn(max = 680.dp))
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, top = Spacing.xs, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            if (setupStep != SetupStep.DONE) {
                item(key = "banner") { SetupBanner(setupStep, onRequestNotificationPermission, onAllowBackgroundChecks, Modifier.enterRise(0)) }
            }

            val status = uiState.syncStatus
            if (uiState.rates.isEmpty()) {
                item(key = "state") {
                    RatesStateCard(
                        status = status,
                        onRetry = onRefreshClick,
                        modifier = Modifier.enterRise(1, expressive = true)
                    )
                }
            } else {
                if (headline22k != null) {
                    item(key = "hero") {
                        HeroPriceCard(
                            item = headline22k,
                            onViewChart = { onOpenChartForCategory(headline22k.category) },
                            onSetTarget = { onOpenCreateAlertForCategory(headline22k.category) },
                            onOpenCalculator = { onOpenCalculatorForCategory(headline22k.category) },
                            onShare = { context.shareGoldPrice(headline22k) },
                            modifier = Modifier.enterRise(1, expressive = true)
                        )
                    }
                }
                item(key = "title") {
                    SectionTitle("Gold categories (BDT / Vori)", Modifier.enterRise(2), supporting = stringResource(R.string.unit_vori_note))
                }
                item(key = "rows") {
                    Column(verticalArrangement = Arrangement.spacedBy(GroupedGap)) {
                        secondaryRates.forEachIndexed { index, rate ->
                            RateRow(
                                item = rate,
                                shape = groupedShape(index, secondaryRates.size),
                                onOpenChart = { onOpenChartForCategory(rate.category) },
                                onSetTarget = { onOpenCreateAlertForCategory(rate.category) },
                                onCalculator = { onOpenCalculatorForCategory(rate.category) },
                                onShare = { context.shareGoldPrice(rate) },
                                modifier = Modifier.enterRise(3 + index)
                            )
                        }
                    }
                }
                item(key = "footer") {
                    SourceFooter(
                        bajusLabel = headline22k?.bajusUpdatedLabel,
                        lastSyncMillis = uiState.preferences.lastSyncMillis,
                        failure = (status as? SyncStatus.Cached)?.failure,
                        modifier = Modifier.enterRise(3 + secondaryRates.size)
                    )
                }
            }
        }
    }
}

@Composable
private fun RatesTopBar(uiState: MainUiState, onRefreshClick: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val spin = remember { Animatable(0f) }
    Row(
        modifier = modifier.fillMaxWidth().padding(start = Spacing.l, end = Spacing.s, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s)
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.app_name), style = GoldType.wordmark, color = MaterialTheme.colorScheme.primary, maxLines = 1)
            Text(stringResource(R.string.app_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val status = uiState.syncStatus
        GoldStatusPill(status)
        var aboutOpen by rememberSaveable { mutableStateOf(false) }
        IconButton(onClick = { aboutOpen = true }, modifier = Modifier.size(48.dp).testTag("about_button")) {
            Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.about_open), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (aboutOpen) {
            AboutDialog(onDismiss = { aboutOpen = false })
        }
        FilledTonalIconButton(
            onClick = {
                scope.launch { spin.snapTo(0f); spin.animateTo(1f, GoldMotion.expressiveDefault()) }
                onRefreshClick()
            },
            enabled = !status.isSyncing,
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier.size(48.dp).testTag("refresh_rates_button"),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.primary,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        ) {
            if (status.isSyncing) {
                GoldLoadingIndicator(Modifier.size(28.dp), container = MaterialTheme.colorScheme.surfaceContainerHigh)
            } else {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.refresh_rates),
                    modifier = Modifier.graphicsLayer { rotationZ = spin.value * 360f }
                )
            }
        }
    }
}

@Composable
private fun HeroPriceCard(
    item: GoldPriceItem,
    onViewChart: () -> Unit,
    onSetTarget: () -> Unit,
    onOpenCalculator: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gold = LocalGoldSemanticColors.current
    val largeFont = LocalDensity.current.fontScale > 1.3f
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClickLabel = "View chart", onClick = onViewChart)
            .testTag("hero_22k_card"),
        color = gold.hero,
        shape = RoundedCornerShape(28.dp)
    ) {
        Box {
            HeroBurst(gold.heroShape, Modifier.align(Alignment.TopEnd).offset(x = 110.dp, y = (-110).dp).size(230.dp))
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Paid, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.gold_only_badge), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp).offset(x = 8.dp).testTag("share_${item.category.id}")) {
                        Icon(Icons.Rounded.Share, "Share ${item.category.displayName} price", tint = gold.onHeroVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(item.category.displayName, style = MaterialTheme.typography.titleMedium, color = gold.onHero)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RollingPriceText(
                        BdtFormatter.formatBdt(item.pricePerVoriBdt),
                        style = if (largeFont) GoldType.heroPrice.copy(fontSize = GoldType.heroPrice.fontSize * 0.8f) else GoldType.heroPrice,
                        color = gold.heroAccent,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    Text("/ Vori", style = MaterialTheme.typography.titleMedium, color = gold.onHeroVariant, modifier = Modifier.align(Alignment.Bottom).padding(bottom = 8.dp))
                }
                Spacer(Modifier.height(4.dp))
                TrendBadge(item.changePerVoriBdt, item.changePercent, animateIn = true)
                Spacer(Modifier.height(8.dp))
                Text(
                    "${item.category.purityDescription} • ${BdtFormatter.formatBdt(item.pricePerGramBdt.toLong())}/gram",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = gold.onHeroVariant
                )
                Spacer(Modifier.height(16.dp))
                // Side by side only when both labels fit (about 360dp of card); otherwise stacked.
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                val twoUp = !largeFont && maxWidth >= 360.dp
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s),
                    maxItemsInEachRow = if (twoUp) 2 else 1
                ) {
                    GoldButton(
                        stringResource(R.string.set_target_alert), onSetTarget,
                        Modifier.weight(1f).testTag("hero_set_target_button"),
                        icon = Icons.Rounded.AddAlert, large = true
                    )
                    GoldButton(
                        stringResource(R.string.vori_calculator), onOpenCalculator,
                        Modifier.weight(1f).testTag("hero_calculator_button"),
                        style = GoldButtonStyle.Tonal, icon = Icons.Rounded.Calculate, large = true
                    )
                }
                }
            }
        }
    }
}

@Composable
private fun RateRow(
    item: GoldPriceItem,
    shape: androidx.compose.ui.graphics.Shape,
    onOpenChart: () -> Unit,
    onSetTarget: () -> Unit,
    onCalculator: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClickLabel = "View chart", onClick = onOpenChart)
            .testTag("gold_card_${item.category.id}"),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = shape
    ) {
        Row(Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            CategoryTile(item.category)
            Spacer(Modifier.size(Spacing.l))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.category.displayName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(item.category.purityDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                    Text(BdtFormatter.formatBdt(item.pricePerVoriBdt), style = GoldType.priceRow, color = MaterialTheme.colorScheme.onSurface)
                    Text("/ Vori", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.Bottom).padding(bottom = 3.dp))
                }
                TrendBadge(item.changePerVoriBdt, item.changePercent, Modifier.padding(top = 2.dp), animateIn = true)
            }
            IconButton(onClick = onSetTarget, modifier = Modifier.size(48.dp).testTag("quick_alert_${item.category.id}")) {
                Icon(Icons.Rounded.AddAlert, "Set target alert for ${item.category.displayName}", tint = MaterialTheme.colorScheme.primary)
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp).testTag("more_${item.category.id}")) {
                    Icon(Icons.Rounded.MoreVert, "More actions for ${item.category.displayName}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, shape = RoundedCornerShape(16.dp), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    DropdownMenuItem(text = { Text("Share price") }, leadingIcon = { Icon(Icons.Rounded.Share, null) }, onClick = { menuOpen = false; onShare() }, modifier = Modifier.testTag("share_${item.category.id}"))
                    DropdownMenuItem(text = { Text(stringResource(R.string.vori_calculator)) }, leadingIcon = { Icon(Icons.Rounded.Calculate, null) }, onClick = { menuOpen = false; onCalculator() })
                    DropdownMenuItem(text = { Text("View chart") }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ShowChart, null) }, onClick = { menuOpen = false; onOpenChart() })
                }
            }
        }
    }
}

@Composable
private fun RatesStateCard(status: SyncStatus, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            // Only shown with nothing cached: Unavailable gets the error card, every other state
            // (FirstLoad, or NotSynced just before the launch sync starts) the loading card.
            if (status !is SyncStatus.Unavailable) {
                GoldLoadingIndicator(Modifier.size(56.dp))
                Text("Fetching live BAJUS gold rates...", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("Connecting to bajus.org/gold-price and converting rates to BDT per Vori.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val failure = status.failure
                Box(
                    Modifier.size(64.dp).popIn(160).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (failure.kind == SyncErrorKind.OFFLINE) Icons.Rounded.WifiOff else Icons.Rounded.CloudOff, null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(30.dp))
                }
                Text(failure.kind.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(failure.kind.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (failure.rawMessage.isNotBlank()) ErrorDetails(failure.rawMessage)
                GoldButton(stringResource(R.string.retry_sync), onRetry, Modifier.testTag("retry_sync_button"), icon = Icons.Rounded.Refresh)
            }
        }
    }
}

@Composable
private fun ErrorDetails(raw: String) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        TextButton(onClick = { open = !open }) {
            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text(stringResource(if (open) R.string.hide_details else R.string.show_details))
        }
        AnimatedVisibility(open, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Text(
                raw,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(12.dp)
            )
        }
    }
}

/** Independence disclaimer, data source and privacy summary, with links to the policy and code. */
@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val privacyUrl = stringResource(R.string.privacy_policy_url)
    val sourceUrl = stringResource(R.string.source_code_url)
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("about_dialog"),
        icon = { Icon(Icons.Rounded.Info, null) },
        title = { Text(stringResource(R.string.about_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelLarge)
                Text(stringResource(R.string.about_disclaimer), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.about_source), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.about_privacy), style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    TextButton(onClick = { runCatching { uriHandler.openUri(privacyUrl) } }) {
                        Text(stringResource(R.string.about_privacy_policy))
                    }
                    TextButton(onClick = { runCatching { uriHandler.openUri(sourceUrl) } }) {
                        Text(stringResource(R.string.about_source_code))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.about_close)) }
        }
    )
}

@Composable
private fun SourceFooter(bajusLabel: String?, lastSyncMillis: Long, failure: SyncFailure?, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text("Last synced: ${BdtFormatter.formatTimestamp(lastSyncMillis)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            if (!bajusLabel.isNullOrBlank()) {
                Text("BAJUS Notice: $bajusLabel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            if (failure != null) {
                Text("Latest sync issue: ${failure.kind.title}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                ErrorDetails(failure.rawMessage)
            }
            Text(stringResource(R.string.source_disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
