package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BenchmarkRepository
import com.example.data.BoostSummary
import com.example.data.DeviceTelemetry
import com.example.data.GameProfileMode
import com.example.data.GpuLiveStats
import com.example.data.GpuLoadTier
import com.example.data.HardwareSpecs
import com.example.data.InstalledAppInfo
import com.example.data.TurboSettings
import com.example.data.local.ApexDatabase
import com.example.data.local.BenchmarkEntity
import com.example.data.local.GameProfileEntity
import com.example.data.local.PreferencesRepository
import com.example.system.AppLauncherManager
import com.example.system.SystemTelemetryProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BenchmarkMode { IDLE, TIMED_30S, CONTINUOUS }

data class MainUiState(
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val specs: HardwareSpecs = HardwareSpecs(),
    val isBoosting: Boolean = false,
    val lastBoostSummary: BoostSummary? = null,
    val selectedTier: GpuLoadTier = GpuLoadTier.ULTRA_MAX,
    val benchmarkMode: BenchmarkMode = BenchmarkMode.IDLE,
    val benchmarkRemainingSec: Int = 30,
    val liveStats: GpuLiveStats = GpuLiveStats(),
    val benchmarkStartTempC: Float = 0f,
    val benchmarkPeakTempC: Float = 0f,
    val lastSavedBenchmark: BenchmarkEntity? = null,
    val isFullscreenArena: Boolean = false,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = false,
    val launchOverlayApp: InstalledAppInfo? = null,
    val statusMessage: String? = null,
)

class ApexViewModel(application: Application) : AndroidViewModel(application) {

    private val telemetryProvider = SystemTelemetryProvider(application)
    val appLauncher = AppLauncherManager(application)
    private val preferences = PreferencesRepository(application)
    private val database = ApexDatabase.getInstance(application)
    private val repository = BenchmarkRepository(database.benchmarkDao(), database.gameProfileDao())

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val turboSettings: StateFlow<TurboSettings> = preferences.turboSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TurboSettings())

    val benchmarks: StateFlow<List<BenchmarkEntity>> = repository.benchmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gameProfiles: StateFlow<List<GameProfileEntity>> = repository.gameProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var cachedGpuRenderer = ""
    private var cachedGpuVendor = ""
    private var cachedGpuVersion = ""
    private var benchmarkTimerJob: Job? = null

    init {
        viewModelScope.launch {
            preferences.cachedGpuInfo.collect { (r, v, ver) ->
                if (r.isNotBlank() && cachedGpuRenderer.isBlank()) {
                    cachedGpuRenderer = r
                    cachedGpuVendor = v
                    cachedGpuVersion = ver
                    refreshTelemetryNow()
                }
            }
        }
        startTelemetryLoop()
        loadApps()
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                refreshTelemetryNow()
                delay(1800L)
            }
        }
    }

    fun refreshTelemetryNow() {
        viewModelScope.launch(Dispatchers.IO) {
            val telemetry = telemetryProvider.readTelemetry(
                cachedGpuRenderer,
                cachedGpuVendor,
                cachedGpuVersion,
            )
            val specs = telemetryProvider.readHardwareSpecs(
                cachedGpuRenderer,
                cachedGpuVendor,
                cachedGpuVersion,
            )
            _uiState.update { state ->
                val peakTemp = if (state.benchmarkMode != BenchmarkMode.IDLE) {
                    maxOf(state.benchmarkPeakTempC, telemetry.batteryTempC)
                } else {
                    telemetry.batteryTempC
                }
                state.copy(
                    telemetry = telemetry,
                    specs = specs,
                    benchmarkPeakTempC = peakTemp,
                )
            }
        }
    }

    fun loadApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = withContext(Dispatchers.IO) { appLauncher.loadInstalledApps() }
            _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun onGpuInfoDetected(renderer: String, vendor: String, version: String) {
        if (renderer.isBlank()) return
        if (renderer == cachedGpuRenderer && version == cachedGpuVersion) return
        cachedGpuRenderer = renderer
        cachedGpuVendor = vendor
        cachedGpuVersion = version
        viewModelScope.launch(Dispatchers.IO) {
            preferences.saveGpuInfo(renderer, vendor, version)
        }
        refreshTelemetryNow()
    }

    fun onLiveGpuStats(stats: GpuLiveStats) {
        _uiState.update { state ->
            state.copy(liveStats = stats)
        }
    }

    fun selectGpuTier(tier: GpuLoadTier) {
        _uiState.update { it.copy(selectedTier = tier) }
    }

    fun setFullscreenArena(fullscreen: Boolean) {
        _uiState.update { it.copy(isFullscreenArena = fullscreen) }
    }

    fun toggleTurboBoost() {
        val currentlyEnabled = turboSettings.value.isTurboEnabled
        if (currentlyEnabled) {
            viewModelScope.launch {
                preferences.updateTurboSettings { it.copy(isTurboEnabled = false) }
                if (turboSettings.value.autoDndOnLaunch) {
                    telemetryProvider.setDndEnabled(false)
                }
                _uiState.update { it.copy(statusMessage = "Turbo Mode disabled — standard profile active.") }
                refreshTelemetryNow()
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isBoosting = true, statusMessage = null) }
            val summary = withContext(Dispatchers.IO) {
                val beforeRam = telemetryProvider.readTelemetry(
                    cachedGpuRenderer, cachedGpuVendor, cachedGpuVersion,
                ).availableRamMb
                val cleared = telemetryProvider.clearAppCacheAndHintGc()
                delay(750L)
                val afterTel = telemetryProvider.readTelemetry(
                    cachedGpuRenderer, cachedGpuVendor, cachedGpuVersion,
                )
                val settings = turboSettings.value
                val dndApplied = if (settings.autoDndOnLaunch && afterTel.isDndPolicyGranted) {
                    telemetryProvider.setDndEnabled(true)
                } else {
                    false
                }
                BoostSummary(
                    cacheClearedBytes = cleared,
                    ramBeforeMb = beforeRam,
                    ramAfterMb = afterTel.availableRamMb,
                    maxRefreshApplied = settings.preferMaxRefreshRate,
                    sustainedModeApplied = settings.enableSustainedPerf && afterTel.sustainedPerfSupported,
                    dndActivated = dndApplied,
                )
            }
            preferences.updateTurboSettings { it.copy(isTurboEnabled = true) }
            _uiState.update {
                it.copy(
                    isBoosting = false,
                    lastBoostSummary = summary,
                    statusMessage = "Turbo active • Cache trimmed & high-FPS window hint applied.",
                )
            }
            refreshTelemetryNow()
        }
    }

    fun updateTurboOption(transform: (TurboSettings) -> TurboSettings) {
        viewModelScope.launch {
            preferences.updateTurboSettings(transform)
            refreshTelemetryNow()
        }
    }

    fun toggleDndNow() {
        val telemetry = _uiState.value.telemetry
        if (!telemetry.isDndPolicyGranted) {
            appLauncher.openDndAccessSettings()
            _uiState.update { it.copy(statusMessage = "Grant Do Not Disturb access to enable Focus Mode.") }
            return
        }
        val next = !telemetry.isDndEnabled
        val ok = telemetryProvider.setDndEnabled(next)
        _uiState.update {
            it.copy(
                statusMessage = if (ok) {
                    if (next) "Focus Mode ON — notifications muted." else "Focus Mode OFF."
                } else {
                    "Could not toggle Do Not Disturb."
                },
            )
        }
        refreshTelemetryNow()
    }

    fun getBestDisplayModeId(): Int? = telemetryProvider.readBestDisplayModeId()

    fun startTimedBenchmark() {
        benchmarkTimerJob?.cancel()
        val startTemp = telemetryProvider.readBatteryTempC()
        _uiState.update {
            it.copy(
                benchmarkMode = BenchmarkMode.TIMED_30S,
                benchmarkRemainingSec = 30,
                benchmarkStartTempC = startTemp,
                benchmarkPeakTempC = startTemp,
                lastSavedBenchmark = null,
            )
        }
        benchmarkTimerJob = viewModelScope.launch {
            for (sec in 30 downTo 1) {
                _uiState.update { it.copy(benchmarkRemainingSec = sec) }
                delay(1000L)
            }
            finishAndSaveBenchmark()
        }
    }

    fun startContinuousStress() {
        benchmarkTimerJob?.cancel()
        val startTemp = telemetryProvider.readBatteryTempC()
        _uiState.update {
            it.copy(
                benchmarkMode = BenchmarkMode.CONTINUOUS,
                benchmarkRemainingSec = 0,
                benchmarkStartTempC = startTemp,
                benchmarkPeakTempC = startTemp,
                lastSavedBenchmark = null,
            )
        }
    }

    fun stopBenchmark(saveIfLongEnough: Boolean = true) {
        benchmarkTimerJob?.cancel()
        val state = _uiState.value
        val shouldSave = saveIfLongEnough &&
            state.benchmarkMode == BenchmarkMode.CONTINUOUS &&
            state.liveStats.elapsedSec >= 5f &&
            state.liveStats.totalFrames >= 10
        if (shouldSave) {
            finishAndSaveBenchmark()
        } else {
            _uiState.update {
                it.copy(
                    benchmarkMode = BenchmarkMode.IDLE,
                    benchmarkRemainingSec = 30,
                    isFullscreenArena = false,
                )
            }
        }
    }

    private fun finishAndSaveBenchmark() {
        val state = _uiState.value
        val stats = state.liveStats
        val tier = state.selectedTier
        val entity = BenchmarkEntity(
            timestampMs = System.currentTimeMillis(),
            tierId = tier.id,
            tierLabel = tier.label,
            score = stats.gpuScore.coerceAtLeast(10),
            avgFps = stats.avgFps,
            onePercentLowFps = stats.onePercentLowFps,
            maxFps = stats.maxFps,
            stabilityPercent = stats.stabilityPercent,
            frameDrops = stats.frameDrops,
            durationSec = stats.elapsedSec.toInt().coerceAtLeast(1),
            startTempC = state.benchmarkStartTempC,
            peakTempC = maxOf(state.benchmarkPeakTempC, state.telemetry.batteryTempC),
            gpuRenderer = cachedGpuRenderer.ifBlank { "OpenGL ES GPU" },
        )
        _uiState.update {
            it.copy(
                benchmarkMode = BenchmarkMode.IDLE,
                benchmarkRemainingSec = 30,
                lastSavedBenchmark = entity,
                statusMessage = "Benchmark saved — Score ${entity.score} (${"%.1f".format(entity.avgFps)} FPS)",
            )
        }
        viewModelScope.launch {
            repository.saveBenchmark(entity)
        }
    }

    fun dismissSavedBanner() {
        _uiState.update { it.copy(lastSavedBenchmark = null) }
    }

    fun deleteBenchmark(id: Long) {
        viewModelScope.launch { repository.deleteBenchmark(id) }
    }

    fun clearAllBenchmarks() {
        viewModelScope.launch { repository.clearAllBenchmarks() }
    }

    fun saveGameProfile(
        packageName: String,
        mode: GameProfileMode,
        enableDnd: Boolean,
        maxRefreshPrep: Boolean,
        keepAwake: Boolean,
    ) {
        val existing = gameProfiles.value.firstOrNull { it.packageName == packageName }
        viewModelScope.launch {
            repository.upsertGameProfile(
                GameProfileEntity(
                    packageName = packageName,
                    modeId = mode.id,
                    enableDnd = enableDnd,
                    maxRefreshPrep = maxRefreshPrep,
                    keepAwake = keepAwake,
                    launchCount = existing?.launchCount ?: 0,
                    lastLaunchedMs = existing?.lastLaunchedMs ?: 0L,
                )
            )
        }
    }

    fun boostAndLaunchApp(app: InstalledAppInfo) {
        val profile = gameProfiles.value.firstOrNull { it.packageName == app.packageName }
        viewModelScope.launch {
            _uiState.update { it.copy(launchOverlayApp = app) }
            withContext(Dispatchers.IO) {
                telemetryProvider.clearAppCacheAndHintGc()
                if ((profile?.enableDnd == true || turboSettings.value.autoDndOnLaunch) &&
                    _uiState.value.telemetry.isDndPolicyGranted
                ) {
                    telemetryProvider.setDndEnabled(true)
                }
                repository.upsertGameProfile(
                    GameProfileEntity(
                        packageName = app.packageName,
                        modeId = profile?.modeId ?: GameProfileMode.PERFORMANCE.id,
                        enableDnd = profile?.enableDnd ?: false,
                        maxRefreshPrep = profile?.maxRefreshPrep ?: true,
                        keepAwake = profile?.keepAwake ?: true,
                        launchCount = (profile?.launchCount ?: 0) + 1,
                        lastLaunchedMs = System.currentTimeMillis(),
                    )
                )
                delay(1100L)
            }
            val launched = appLauncher.launchApp(app.packageName)
            _uiState.update {
                it.copy(
                    launchOverlayApp = null,
                    statusMessage = if (launched) "Launched ${app.label}" else "Unable to launch ${app.label}",
                )
            }
            refreshTelemetryNow()
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
