package com.example.system

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.example.data.DeviceTelemetry
import com.example.data.HardwareSpecs
import com.example.data.ThermalState
import java.io.File
import kotlin.math.roundToInt

class SystemTelemetryProvider(private val context: Context) {

    private val activityManager = context.getSystemService(ActivityManager::class.java)
    private val powerManager = context.getSystemService(PowerManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val windowManager = context.getSystemService(WindowManager::class.java)

    fun readTelemetry(gpuRenderer: String, gpuVendor: String, gpuVersion: String): DeviceTelemetry {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val batteryTempC = tempTenths / 10f
        val voltageMv = batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val thermalState = readThermalState()

        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val currentHz = display?.refreshRate ?: 60f
        val maxHz = display?.supportedModes?.maxOfOrNull { it.refreshRate } ?: currentHz

        val (availStorageGb, totalStorageGb) = readStorageGb()

        val sustainedSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            powerManager?.isSustainedPerformanceModeSupported ?: false
        } else {
            false
        }

        val dndGranted = notificationManager?.isNotificationPolicyAccessGranted ?: false
        val dndEnabled = if (dndGranted) {
            val filter = notificationManager?.currentInterruptionFilter
            filter == NotificationManager.INTERRUPTION_FILTER_PRIORITY ||
                filter == NotificationManager.INTERRUPTION_FILTER_NONE ||
                filter == NotificationManager.INTERRUPTION_FILTER_ALARMS
        } else {
            false
        }

        return DeviceTelemetry(
            usedRamMb = usedRamMb,
            totalRamMb = totalRamMb.coerceAtLeast(1L),
            availableRamMb = availRamMb,
            isLowMemory = memInfo.lowMemory,
            batteryPercent = batteryPct,
            batteryTempC = batteryTempC,
            batteryVoltageMv = voltageMv,
            isCharging = isCharging,
            thermalState = thermalState,
            currentRefreshHz = currentHz,
            maxSupportedRefreshHz = maxHz,
            availableStorageGb = availStorageGb,
            totalStorageGb = totalStorageGb.coerceAtLeast(0.1f),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            sustainedPerfSupported = sustainedSupported,
            isDndPolicyGranted = dndGranted,
            isDndEnabled = dndEnabled,
            isPowerSaveMode = powerManager?.isPowerSaveMode ?: false,
            gpuRenderer = gpuRenderer.ifBlank { "Pending GLES Init" },
            gpuVendor = gpuVendor.ifBlank { "OpenGL ES" },
            gpuVersion = gpuVersion,
        )
    }

    fun readHardwareSpecs(gpuRenderer: String, gpuVendor: String, gpuVersion: String): HardwareSpecs {
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024f * 1024f * 1024f)
        val (_, totalStorageGb) = readStorageGb()

        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val supportedRates = display?.supportedModes
            ?.map { it.refreshRate.roundToInt() }
            ?.distinct()
            ?.sorted()
            ?.joinToString(" / ") { "${it}Hz" }
            ?: "60Hz"

        val resolution = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager?.maximumWindowMetrics?.bounds
            if (bounds != null) "${bounds.width()} × ${bounds.height()}" else "Unknown"
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            display?.getRealMetrics(dm)
            "${dm.widthPixels} × ${dm.heightPixels}"
        }

        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN } ?: Build.HARDWARE
        } else {
            Build.HARDWARE
        }

        val hasVulkan = context.packageManager.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
        val sustainedSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            powerManager?.isSustainedPerformanceModeSupported ?: false
        } else {
            false
        }

        return HardwareSpecs(
            model = Build.MODEL,
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            apiLevel = Build.VERSION.SDK_INT,
            hardware = Build.HARDWARE,
            socModel = socModel,
            abis = Build.SUPPORTED_ABIS.joinToString(", "),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            displayResolution = resolution,
            supportedRefreshRates = supportedRates,
            hasVulkanSupport = hasVulkan,
            sustainedPerfSupported = sustainedSupported,
            gpuRenderer = gpuRenderer.ifBlank { "Open the GPU Lab to probe" },
            gpuVendor = gpuVendor,
            gpuVersion = gpuVersion,
            totalRamGb = totalRamGb,
            totalStorageGb = totalStorageGb,
        )
    }

    fun readBestDisplayModeId(): Int? {
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY) ?: return null
        val best = display.supportedModes.maxByOrNull { it.refreshRate * 10000f + (it.physicalWidth * it.physicalHeight) / 1000f }
        return best?.modeId
    }

    fun clearAppCacheAndHintGc(): Long {
        val beforeBytes = folderSize(context.cacheDir)
        deleteChildren(context.cacheDir)
        context.externalCacheDir?.let { deleteChildren(it) }
        System.gc()
        val afterBytes = folderSize(context.cacheDir)
        return (beforeBytes - afterBytes).coerceAtLeast(0L)
    }

    fun setDndEnabled(enabled: Boolean): Boolean {
        val nm = notificationManager ?: return false
        if (!nm.isNotificationPolicyAccessGranted) return false
        return try {
            nm.setInterruptionFilter(
                if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun readBatteryTempC(): Float {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        return tempTenths / 10f
    }

    private fun readThermalState(): ThermalState {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ThermalState.UNKNOWN
        return when (powerManager?.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> ThermalState.NORMAL
            PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT
            PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE
            PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalState.CRITICAL
            else -> ThermalState.UNKNOWN
        }
    }

    private fun readStorageGb(): Pair<Float, Float> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes / (1024f * 1024f * 1024f)
            val avail = stat.availableBytes / (1024f * 1024f * 1024f)
            avail to total
        } catch (_: Exception) {
            0f to 1f
        }
    }

    private fun folderSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var size = 0L
        dir.listFiles()?.forEach { file ->
            size += if (file.isDirectory) folderSize(file) else file.length()
        }
        return size
    }

    private fun deleteChildren(dir: File?) {
        dir?.listFiles()?.forEach { it.deleteRecursively() }
    }
}
