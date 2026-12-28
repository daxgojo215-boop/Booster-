package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ThermalState
import com.example.data.TurboSettings
import com.example.ui.MainUiState
import com.example.ui.components.CyberCard
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TelemetryGaugeRing
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GunmetalCard
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.HyperLime
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnCyan
import com.example.ui.theme.OnLime
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.SteelBorder
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    turboSettings: TurboSettings,
    onToggleBoost: () -> Unit,
    onToggleDnd: () -> Unit,
    onUpdateOption: ((TurboSettings) -> TurboSettings) -> Unit,
    onOpenGpuLab: () -> Unit,
    onOpenGames: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val telemetry = uiState.telemetry
    val isTurbo = turboSettings.isTurboEnabled
    val accent by animateColorAsState(
        targetValue = if (isTurbo) HyperLime else ElectricCyan,
        label = "turbo_accent",
    )

    val thermalColor = when (telemetry.thermalState) {
        ThermalState.NORMAL -> HyperLime
        ThermalState.LIGHT -> ElectricCyan
        ThermalState.MODERATE -> PlasmaAmber
        ThermalState.SEVERE, ThermalState.CRITICAL -> CrimsonAlert
        ThermalState.UNKNOWN -> ElectricCyan
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero GPU Core Banner with Readiness Ring
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(GunmetalCard),
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_hero_gpu_core_1798480242624)
                } else {
                    null
                }
                AsyncImage(
                    model = R.drawable.img_hero_gpu_core_1798480242624,
                    contentDescription = "Futuristic GPU processor core",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianVoid.copy(alpha = 0.45f),
                                    ObsidianVoid.copy(alpha = 0.88f),
                                    ObsidianVoid.copy(alpha = 0.96f),
                                ),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = OrbitronFamily,
                                    letterSpacing = 2.sp,
                                ),
                            )
                            Text(
                                text = telemetry.gpuRenderer,
                                style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = if (isTurbo) stringResource(R.string.turbo_mode_active)
                            else stringResource(R.string.turbo_mode_idle),
                            accentColor = accent,
                            dotActive = isTurbo,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TelemetryGaugeRing(
                            valuePercent = telemetry.readinessScore,
                            label = "Ready",
                            accentColor = accent,
                            secondaryColor = if (isTurbo) ElectricCyan else HyperLime,
                            size = 132.dp,
                            strokeWidth = 10.dp,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HeroMiniStat(
                                label = "DISPLAY",
                                value = "${telemetry.currentRefreshHz.roundToInt()} / ${telemetry.maxSupportedRefreshHz.roundToInt()} Hz",
                                color = ElectricCyan,
                            )
                            HeroMiniStat(
                                label = "CORES",
                                value = "${telemetry.cpuCores} CPU",
                                color = HyperLime,
                            )
                            HeroMiniStat(
                                label = "TEMP",
                                value = "${"%.1f".format(telemetry.batteryTempC)} °C",
                                color = if (telemetry.batteryTempC >= 40f) CrimsonAlert
                                else if (telemetry.batteryTempC >= 37f) PlasmaAmber
                                else HyperLime,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onToggleBoost,
                        enabled = !uiState.isBoosting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("boost_toggle_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = if (isTurbo) OnLime else OnCyan,
                        ),
                    ) {
                        if (uiState.isBoosting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = OnCyan,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "TUNING PIPELINE…",
                                style = MaterialTheme.typography.labelLarge.copy(color = OnCyan),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTurbo) stringResource(R.string.boost_disable).uppercase()
                                else stringResource(R.string.boost_now).uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (isTurbo) OnLime else OnCyan,
                                    letterSpacing = 1.6.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Boost summary feedback
        item {
            AnimatedVisibility(
                visible = uiState.lastBoostSummary != null && isTurbo,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                val summary = uiState.lastBoostSummary ?: return@AnimatedVisibility
                val clearedKb = summary.cacheClearedBytes / 1024L
                val ramDelta = (summary.ramAfterMb - summary.ramBeforeMb).coerceAtLeast(0L)
                CyberCard(
                    borderColor = HyperLime.copy(alpha = 0.45f),
                    backgroundColor = HyperLime.copy(alpha = 0.08f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "BOOST APPLIED",
                            style = MaterialTheme.typography.labelLarge.copy(color = HyperLime),
                        )
                        StatusPill(
                            text = if (summary.maxRefreshApplied) "MAX HZ HINT" else "STD HZ",
                            accentColor = HyperLime,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Cache trimmed: ${clearedKb} KB • Free RAM Δ: +${ramDelta} MB • Sustained API: ${if (summary.sustainedModeApplied) "ON" else "N/A"}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onBackground,
                        ),
                    )
                }
            }
        }

        // Quick launch hero cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickActionCard(
                    title = "GPU Max Lab",
                    subtitle = "OpenGL 3D Stress",
                    icon = Icons.Filled.Speed,
                    accent = HyperLime,
                    onClick = onOpenGpuLab,
                    testTag = "quick_gpu_lab_card",
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    title = "Game Deck",
                    subtitle = "${uiState.installedApps.size} APKs Ready",
                    icon = Icons.Filled.SportsEsports,
                    accent = ElectricCyan,
                    onClick = onOpenGames,
                    testTag = "quick_games_card",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Live Telemetry 2x2 Grid
        item {
            SectionHeader(title = "Live Telemetry", trailing = "REAL-TIME")
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricTile(
                    title = "Memory RAM",
                    value = "${telemetry.ramUsagePercent}%",
                    subtitle = "${"%.1f".format(telemetry.availableRamMb / 1024f)} GB free",
                    icon = Icons.Filled.Memory,
                    accentColor = if (telemetry.ramUsagePercent > 80) PlasmaAmber else ElectricCyan,
                    progressFraction = telemetry.ramUsageFraction,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    title = "Battery",
                    value = "${telemetry.batteryPercent}%",
                    subtitle = "${"%.1f".format(telemetry.batteryTempC)}°C${if (telemetry.isCharging) " ⚡" else ""}",
                    icon = Icons.Filled.BatteryChargingFull,
                    accentColor = if (telemetry.batteryPercent < 20) CrimsonAlert else HyperLime,
                    progressFraction = telemetry.batteryPercent / 100f,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricTile(
                    title = "Thermal",
                    value = telemetry.thermalState.label,
                    subtitle = if (telemetry.isPowerSaveMode) "Power Save ON" else "Throttle Guard",
                    icon = Icons.Filled.Thermostat,
                    accentColor = thermalColor,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    title = "Storage",
                    value = "${"%.0f".format(telemetry.availableStorageGb)} GB",
                    subtitle = "of ${"%.0f".format(telemetry.totalStorageGb)} GB free",
                    icon = Icons.Filled.Storage,
                    accentColor = ElectricCyan,
                    progressFraction = telemetry.storageUsageFraction,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Real System Boost Options
        item {
            SectionHeader(title = "Performance Pipeline", trailing = "ANDROID API")
        }

        item {
            CyberCard(borderColor = SteelBorder) {
                PipelineToggleRow(
                    title = "Max Refresh Rate Hint",
                    subtitle = "Request ${telemetry.maxSupportedRefreshHz.roundToInt()}Hz display mode for this window",
                    checked = turboSettings.preferMaxRefreshRate,
                    onCheckedChange = { checked ->
                        onUpdateOption { it.copy(preferMaxRefreshRate = checked) }
                    },
                    testTag = "toggle_max_refresh",
                )
                PipelineDivider()
                PipelineToggleRow(
                    title = "Keep Screen Awake",
                    subtitle = "Prevent dimming during GPU runs and gaming",
                    checked = turboSettings.keepScreenOn,
                    onCheckedChange = { checked ->
                        onUpdateOption { it.copy(keepScreenOn = checked) }
                    },
                    testTag = "toggle_keep_awake",
                )
                PipelineDivider()
                PipelineToggleRow(
                    title = "Sustained Performance Mode",
                    subtitle = if (telemetry.sustainedPerfSupported) {
                        "Hardware supported — stabilizes thermal pacing"
                    } else {
                        "Not exposed by this device OEM firmware"
                    },
                    checked = turboSettings.enableSustainedPerf,
                    enabled = telemetry.sustainedPerfSupported,
                    onCheckedChange = { checked ->
                        onUpdateOption { it.copy(enableSustainedPerf = checked) }
                    },
                    testTag = "toggle_sustained_perf",
                )
                PipelineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleDnd() }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.DoNotDisturbOn,
                                contentDescription = null,
                                tint = if (telemetry.isDndEnabled) HyperLime else ElectricCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Do Not Disturb Focus",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Text(
                            text = if (telemetry.isDndPolicyGranted) {
                                if (telemetry.isDndEnabled) "Active — silencing interruptions"
                                else "Tap to mute alerts while gaming"
                            } else {
                                "Tap to grant Android notification policy access"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    StatusPill(
                        text = if (telemetry.isDndEnabled) "ON"
                        else if (telemetry.isDndPolicyGranted) "OFF"
                        else "ALLOW",
                        accentColor = if (telemetry.isDndEnabled) HyperLime else ElectricCyan,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMiniStat(
    label: String,
    value: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ObsidianVoid.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 9.sp,
                ),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = color,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = GunmetalElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = accent),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PipelineToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = if (enabled) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = HyperLime,
                uncheckedTrackColor = ObsidianVoid,
                uncheckedBorderColor = SteelBorder,
            ),
        )
    }
}

@Composable
private fun PipelineDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .height(1.dp)
            .background(SteelBorder.copy(alpha = 0.6f)),
    )
}
