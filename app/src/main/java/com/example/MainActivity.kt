@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.example

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.app.ActivityCompat
import android.provider.Settings
import android.content.Intent
import android.app.Activity
import com.example.ui.SetupStep
import com.example.ui.ActiveSheet
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBar
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Paid
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.popIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.GoldCategory
import com.example.ui.SonarDorViewModel
import com.example.ui.components.CreateTargetAlertSheet
import com.example.ui.components.VoriCalculatorSheet
import com.example.ui.navigation.SonarDorRoute
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.ChartsScreen
import com.example.ui.screens.RatesScreen
import com.example.ui.theme.LocalGoldSemanticColors
import com.example.ui.theme.SonarDorTheme
import com.example.worker.BatteryOptimization

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SonarDorViewModel = viewModel(
                factory = SonarDorViewModel.Factory(application)
            )
            SonarDorAppRoot(viewModel = viewModel)
        }
    }
}

private data class NavTabItem(
    val route: SonarDorRoute,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun SonarDorAppRoot(viewModel: SonarDorViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    fun notificationsGranted() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    var hasNotificationPermission by remember { mutableStateOf(notificationsGranted()) }
    // After the user denies twice, Android stops showing the dialog and launch() silently
    // returns "denied". Remember that, so the banner's button opens app notification settings
    // instead of doing nothing.
    var notificationDialogBlocked by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        val activity = context as? Activity
        notificationDialogBlocked = !granted && activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (notificationDialogBlocked) {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Both setup facts are re-read on every resume, so the banner moves on after the user
    // allows something in the system dialog or in Settings.
    var isBackgroundCheckAllowed by remember {
        mutableStateOf(BatteryOptimization.isExempt(context))
    }
    LifecycleResumeEffect(Unit) {
        hasNotificationPermission = notificationsGranted()
        isBackgroundCheckAllowed = BatteryOptimization.isExempt(context)
        onPauseOrDispose { }
    }
    val setupStep = SetupStep.of(hasNotificationPermission, isBackgroundCheckAllowed)
    val allowBackgroundChecks: () -> Unit = {
        BatteryOptimization.requestExemption(context)
    }

    var sheet by rememberSaveable(stateSaver = ActiveSheet.Saver) { mutableStateOf<ActiveSheet>(ActiveSheet.None) }

    val undoLabel = stringResource(R.string.undo)
    val snackbarScope = rememberCoroutineScope()
    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            // Consume first, then show in a scope this effect does not own, so clearing the
            // message does not cancel the snackbar (and its Undo) that is on screen.
            viewModel.consumeMessage()
            snackbarScope.launch {
            val deleted = msg.undoDeletedAlert
            val result = snackbarHostState.showSnackbar(
                message = msg.text,
                actionLabel = if (deleted != null) undoLabel else null,
                duration = if (deleted != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && deleted != null) {
                viewModel.undoDeleteTargetAlert(deleted)
            }
            }
        }
    }

    val navTabs = remember {
        listOf(
            NavTabItem(
                route = SonarDorRoute.Rates,
                labelRes = R.string.nav_rates,
                selectedIcon = Icons.Rounded.Paid,
                unselectedIcon = Icons.Outlined.Paid,
                testTag = "nav_tab_rates"
            ),
            NavTabItem(
                route = SonarDorRoute.Charts,
                labelRes = R.string.nav_charts,
                selectedIcon = Icons.AutoMirrored.Rounded.ShowChart,
                unselectedIcon = Icons.AutoMirrored.Outlined.ShowChart,
                testTag = "nav_tab_charts"
            ),
            NavTabItem(
                route = SonarDorRoute.Alerts,
                labelRes = R.string.nav_alerts,
                selectedIcon = Icons.Rounded.Notifications,
                unselectedIcon = Icons.Outlined.Notifications,
                testTag = "nav_tab_alerts"
            )
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateToTab: (SonarDorRoute) -> Unit = { route ->
        if (route == SonarDorRoute.Alerts) {
            viewModel.markEventsRead()
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    SonarDorTheme(themeMode = uiState.preferences.themeMode) {
        val activity = LocalContext.current as ComponentActivity
        val isDarkTheme = LocalGoldSemanticColors.current.isDark
        // System bar icon contrast must follow the in-app theme, not the OS theme.
        SideEffect {
            val barStyle = if (isDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            }
            activity.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 640.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(12.dp),
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                            actionColor = MaterialTheme.colorScheme.inversePrimary
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        ShortNavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            navTabs.forEach { tab ->
                                val selected = currentDestination?.hasRoute(tab.route::class) == true
                                val badgeCount = if (tab.route == SonarDorRoute.Alerts) uiState.unreadAlertCount else 0
                                ShortNavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (badgeCount > 0) {
                                                    Badge(Modifier.popIn(400)) { Text(badgeCount.toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        }
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = ShortNavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedTextColorTopIconPosition = MaterialTheme.colorScheme.onSurface,
                                        selectedTextColorStartIconPosition = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedIndicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            navTabs.forEach { tab ->
                                val selected = currentDestination?.hasRoute(tab.route::class) == true
                                val badgeCount = if (tab.route == SonarDorRoute.Alerts) uiState.unreadAlertCount else 0
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        BadgedBox(
                                            badge = {
                                                if (badgeCount > 0) {
                                                    Badge(Modifier.popIn(400)) { Text(badgeCount.toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        }
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = SonarDorRoute.Rates,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable<SonarDorRoute.Rates> {
                            RatesScreen(
                                uiState = uiState,
                                setupStep = setupStep,
                                onRequestNotificationPermission = requestNotifications,
                                onAllowBackgroundChecks = allowBackgroundChecks,
                                onRefreshClick = { viewModel.refreshRates(triggerNotifications = true) },
                                onOpenChartForCategory = { category ->
                                    viewModel.selectChartCategory(category)
                                    navigateToTab(SonarDorRoute.Charts)
                                },
                                onOpenCreateAlertForCategory = { category ->
                                    sheet = ActiveSheet.NewTarget(category)
                                },
                                onOpenCalculatorForCategory = { category ->
                                    sheet = ActiveSheet.Calculator(category)
                                }
                            )
                        }

                        composable<SonarDorRoute.Charts> {
                            ChartsScreen(
                                uiState = uiState,
                                onSelectCategory = viewModel::selectChartCategory,
                                onSelectTimeframe = viewModel::selectTimeframe,
                                onSyncNow = { viewModel.refreshRates(triggerNotifications = true) },
                                onSetTargetForSelected = { category ->
                                    sheet = ActiveSheet.NewTarget(category)
                                }
                            )
                        }

                        composable<SonarDorRoute.Alerts> {
                            AlertsScreen(
                                uiState = uiState,
                                setupStep = setupStep,
                                onRequestNotificationPermission = requestNotifications,
                                onAllowBackgroundChecks = allowBackgroundChecks,
                                onTogglePriceUp = viewModel::setNotifyOnPriceUp,
                                onTogglePriceDown = viewModel::setNotifyOnPriceDown,
                                onSelectMinThreshold = viewModel::setMinMovementThreshold,
                                onSelectCheckInterval = viewModel::setCheckIntervalMinutes,
                                onRunLiveCheck = { viewModel.refreshRates(triggerNotifications = true) },
                                onSendTestNotification = {
                                    if (!hasNotificationPermission) {
                                        requestNotifications()
                                    } else {
                                        viewModel.sendTestNotification()
                                    }
                                },
                                onOpenCreateAlert = {
                                    sheet = ActiveSheet.NewTarget(GoldCategory.GOLD_22K)
                                },
                                onToggleTargetAlert = viewModel::toggleTargetAlert,
                                onDeleteTargetAlert = viewModel::deleteTargetAlert,
                                onClearEvents = viewModel::clearAlertEvents,
                                onSelectThemeMode = viewModel::setThemeMode
                            )
                        }
                    }
                }
            }
        }

        when (val open = sheet) {
            ActiveSheet.None -> Unit
            is ActiveSheet.NewTarget -> CreateTargetAlertSheet(
                initialCategory = open.category,
                rates = uiState.rates,
                onDismiss = { sheet = ActiveSheet.None },
                onConfirm = { cat, cond, targetPrice, label, isRecurring ->
                    viewModel.createTargetAlert(cat, cond, targetPrice, label, isRecurring)
                    sheet = ActiveSheet.None
                }
            )
            is ActiveSheet.Calculator -> VoriCalculatorSheet(
                rates = uiState.rates,
                initialCategory = open.category,
                onDismiss = { sheet = ActiveSheet.None }
            )
        }
    }
}
