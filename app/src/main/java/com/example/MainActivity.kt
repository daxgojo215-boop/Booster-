package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.TurboSettings
import com.example.ui.ApexViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.GpuLabScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.theme.ApexGpuTheme
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.HyperLime
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnCyan
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.TextMuted

enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    COCKPIT("cockpit", R.string.nav_cockpit, Icons.Filled.Bolt, Icons.Outlined.Bolt),
    GPU_LAB("gpu_lab", R.string.nav_gpu_lab, Icons.Filled.Speed, Icons.Outlined.Speed),
    GAMES("games", R.string.nav_games, Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    HISTORY("history", R.string.nav_specs, Icons.Filled.Analytics, Icons.Outlined.Analytics),
}

class MainActivity : ComponentActivity() {

    private val viewModel: ApexViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val turboSettings by viewModel.turboSettings.collectAsStateWithLifecycle()
            val benchmarks by viewModel.benchmarks.collectAsStateWithLifecycle()
            val gameProfiles by viewModel.gameProfiles.collectAsStateWithLifecycle()

            LaunchedEffect(turboSettings) {
                applyWindowPerformanceHints(turboSettings)
            }

            ApexGpuTheme {
                ApexGpuRoot(
                    uiState = uiState,
                    turboSettings = turboSettings,
                    benchmarks = benchmarks,
                    gameProfiles = gameProfiles,
                    viewModel = viewModel,
                )
            }
        }
    }

    private fun applyWindowPerformanceHints(settings: TurboSettings) {
        val active = settings.isTurboEnabled
        if (active && settings.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val attrs = window.attributes
            attrs.preferredDisplayModeId = if (active && settings.preferMaxRefreshRate) {
                viewModel.getBestDisplayModeId() ?: 0
            } else {
                0
            }
            window.attributes = attrs
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                window.setSustainedPerformanceMode(active && settings.enableSustainedPerf)
            }
        }
    }
}

@Composable
private fun ApexGpuRoot(
    uiState: com.example.ui.MainUiState,
    turboSettings: TurboSettings,
    benchmarks: List<com.example.data.local.BenchmarkEntity>,
    gameProfiles: List<com.example.data.local.GameProfileEntity>,
    viewModel: ApexViewModel,
) {
    var currentTab by rememberSaveable { mutableStateOf(AppTab.COCKPIT) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (currentTab != AppTab.COCKPIT && !uiState.isFullscreenArena) {
        BackHandler { currentTab = AppTab.COCKPIT }
    }

    val hideChrome = uiState.isFullscreenArena

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = GunmetalElevated,
                        contentColor = ElectricCyan,
                    )
                }
            },
            bottomBar = {
                if (!isExpanded && !hideChrome) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes).uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            letterSpacing = 0.6.sp,
                                        ),
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = if (turboSettings.isTurboEnabled) HyperLime else ElectricCyan,
                                    selectedTextColor = if (turboSettings.isTurboEnabled) HyperLime else ElectricCyan,
                                    indicatorColor = (if (turboSettings.isTurboEnabled) HyperLime else ElectricCyan).copy(alpha = 0.14f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpanded && !hideChrome) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.14f),
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted,
                                ),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (hideChrome) Modifier
                            else Modifier.widthIn(max = 720.dp),
                        )

                    when (currentTab) {
                        AppTab.COCKPIT -> DashboardScreen(
                            uiState = uiState,
                            turboSettings = turboSettings,
                            onToggleBoost = viewModel::toggleTurboBoost,
                            onToggleDnd = viewModel::toggleDndNow,
                            onUpdateOption = viewModel::updateTurboOption,
                            onOpenGpuLab = { currentTab = AppTab.GPU_LAB },
                            onOpenGames = { currentTab = AppTab.GAMES },
                            modifier = contentModifier,
                        )
                        AppTab.GPU_LAB -> GpuLabScreen(
                            uiState = uiState,
                            onSelectTier = viewModel::selectGpuTier,
                            onStartTimed = viewModel::startTimedBenchmark,
                            onStartContinuous = viewModel::startContinuousStress,
                            onStop = { viewModel.stopBenchmark(saveIfLongEnough = true) },
                            onSetFullscreen = viewModel::setFullscreenArena,
                            onStatsUpdate = viewModel::onLiveGpuStats,
                            onGpuInfoDetected = viewModel::onGpuInfoDetected,
                            onDismissSavedBanner = viewModel::dismissSavedBanner,
                            modifier = contentModifier,
                        )
                        AppTab.GAMES -> GamesScreen(
                            uiState = uiState,
                            gameProfiles = gameProfiles,
                            onRefreshApps = viewModel::loadApps,
                            onBoostAndLaunch = viewModel::boostAndLaunchApp,
                            onSaveProfile = viewModel::saveGameProfile,
                            onOpenAppSettings = viewModel.appLauncher::openAppSettings,
                            onOpenDisplaySettings = viewModel.appLauncher::openDisplaySettings,
                            onOpenBatterySettings = viewModel.appLauncher::openBatterySaverSettings,
                            modifier = contentModifier,
                        )
                        AppTab.HISTORY -> HistoryScreen(
                            uiState = uiState,
                            benchmarks = benchmarks,
                            onDeleteBenchmark = viewModel::deleteBenchmark,
                            onClearAll = viewModel::clearAllBenchmarks,
                            modifier = contentModifier,
                        )
                    }
                }
            }
        }
    }
}
