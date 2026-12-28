package com.example.data

import android.graphics.drawable.Drawable

enum class GpuLoadTier(
    val id: String,
    val label: String,
    val shortLabel: String,
    val raymarchSteps: Int,
    val particleCount: Int,
    val overdrawPasses: Int,
    val scoreWeight: Float,
    val description: String,
) {
    ECO(
        id = "eco",
        label = "Eco Pulse",
        shortLabel = "ECO",
        raymarchSteps = 12,
        particleCount = 1200,
        overdrawPasses = 1,
        scoreWeight = 1.0f,
        description = "Baseline smoothness check with minimal thermal load",
    ),
    BOOST(
        id = "boost",
        label = "Turbo Shader",
        shortLabel = "BOOST",
        raymarchSteps = 26,
        particleCount = 3600,
        overdrawPasses = 2,
        scoreWeight = 2.2f,
        description = "Balanced gaming load simulating modern 3D effects",
    ),
    EXTREME(
        id = "extreme",
        label = "Extreme Core",
        shortLabel = "EXTREME",
        raymarchSteps = 44,
        particleCount = 7200,
        overdrawPasses = 3,
        scoreWeight = 4.0f,
        description = "Heavy shader ALU + additive overdraw stress pass",
    ),
    ULTRA_MAX(
        id = "ultra",
        label = "Ultra GPU Max",
        shortLabel = "MAX",
        raymarchSteps = 64,
        particleCount = 12000,
        overdrawPasses = 5,
        scoreWeight = 6.5f,
        description = "Peak volumetric fragment math to push the GPU hard",
    );

    companion object {
        fun fromId(id: String): GpuLoadTier = entries.firstOrNull { it.id == id } ?: BOOST
    }
}

enum class GameProfileMode(val id: String, val label: String) {
    ECO("eco", "Battery Save"),
    BALANCED("balanced", "Balanced"),
    PERFORMANCE("performance", "Performance"),
    MAX_PREP("max", "Max Prep");

    companion object {
        fun fromId(id: String): GameProfileMode = entries.firstOrNull { it.id == id } ?: PERFORMANCE
    }
}

enum class ThermalState(val label: String, val level: Int) {
    NORMAL("Optimal", 0),
    LIGHT("Warm", 1),
    MODERATE("Moderate", 2),
    SEVERE("Throttling", 3),
    CRITICAL("Critical", 4),
    UNKNOWN("Unavailable", -1),
}

data class DeviceTelemetry(
    val usedRamMb: Long = 0L,
    val totalRamMb: Long = 1L,
    val availableRamMb: Long = 0L,
    val isLowMemory: Boolean = false,
    val batteryPercent: Int = 0,
    val batteryTempC: Float = 0f,
    val batteryVoltageMv: Int = 0,
    val isCharging: Boolean = false,
    val thermalState: ThermalState = ThermalState.NORMAL,
    val currentRefreshHz: Float = 60f,
    val maxSupportedRefreshHz: Float = 60f,
    val availableStorageGb: Float = 0f,
    val totalStorageGb: Float = 1f,
    val cpuCores: Int = 1,
    val sustainedPerfSupported: Boolean = false,
    val isDndPolicyGranted: Boolean = false,
    val isDndEnabled: Boolean = false,
    val isPowerSaveMode: Boolean = false,
    val gpuRenderer: String = "Querying GPU…",
    val gpuVendor: String = "OpenGL ES",
    val gpuVersion: String = "",
) {
    val ramUsageFraction: Float
        get() = (usedRamMb.toFloat() / totalRamMb.coerceAtLeast(1L)).coerceIn(0f, 1f)

    val ramUsagePercent: Int
        get() = (ramUsageFraction * 100f).toInt()

    val storageUsageFraction: Float
        get() = ((totalStorageGb - availableStorageGb) / totalStorageGb.coerceAtLeast(0.1f)).coerceIn(0f, 1f)

    val readinessScore: Int
        get() {
            var score = 100
            // Penalize high RAM usage
            if (ramUsagePercent > 80) score -= 24
            else if (ramUsagePercent > 65) score -= 12
            else if (ramUsagePercent > 50) score -= 5
            // Penalize high temperature
            if (batteryTempC >= 43f) score -= 30
            else if (batteryTempC >= 39f) score -= 15
            else if (batteryTempC >= 36f) score -= 6
            // Penalize thermal throttling
            when (thermalState) {
                ThermalState.MODERATE -> score -= 12
                ThermalState.SEVERE -> score -= 25
                ThermalState.CRITICAL -> score -= 40
                else -> {}
            }
            // Penalize power save or low battery
            if (isPowerSaveMode) score -= 15
            if (!isCharging && batteryPercent in 1..19) score -= 15
            return score.coerceIn(10, 100)
        }
}

data class HardwareSpecs(
    val model: String = "",
    val manufacturer: String = "",
    val androidVersion: String = "",
    val apiLevel: Int = 0,
    val hardware: String = "",
    val socModel: String = "",
    val abis: String = "",
    val cpuCores: Int = 0,
    val displayResolution: String = "",
    val supportedRefreshRates: String = "",
    val hasVulkanSupport: Boolean = false,
    val sustainedPerfSupported: Boolean = false,
    val gpuRenderer: String = "Querying…",
    val gpuVendor: String = "",
    val gpuVersion: String = "",
    val totalRamGb: Float = 0f,
    val totalStorageGb: Float = 0f,
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isGame: Boolean,
    val icon: Drawable?,
    val versionName: String,
)

data class GpuLiveStats(
    val fps: Float = 0f,
    val avgFps: Float = 0f,
    val onePercentLowFps: Float = 0f,
    val minFps: Float = 0f,
    val maxFps: Float = 0f,
    val frameTimeMs: Float = 0f,
    val frameDrops: Int = 0,
    val stabilityPercent: Float = 100f,
    val gpuScore: Int = 0,
    val elapsedSec: Float = 0f,
    val totalFrames: Int = 0,
    val fpsHistory: List<Float> = emptyList(),
    val gpuRenderer: String = "",
    val gpuVendor: String = "",
    val gpuVersion: String = "",
)

data class BoostSummary(
    val cacheClearedBytes: Long,
    val ramBeforeMb: Long,
    val ramAfterMb: Long,
    val maxRefreshApplied: Boolean,
    val sustainedModeApplied: Boolean,
    val dndActivated: Boolean,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class TurboSettings(
    val isTurboEnabled: Boolean = false,
    val preferMaxRefreshRate: Boolean = true,
    val keepScreenOn: Boolean = true,
    val enableSustainedPerf: Boolean = true,
    val autoDndOnLaunch: Boolean = false,
)
