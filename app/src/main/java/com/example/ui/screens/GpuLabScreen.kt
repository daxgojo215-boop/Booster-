package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GpuLiveStats
import com.example.data.GpuLoadTier
import com.example.gpu.GpuStressSurface
import com.example.ui.BenchmarkMode
import com.example.ui.MainUiState
import com.example.ui.components.CyberCard
import com.example.ui.components.FpsSparklineChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GunmetalCard
import com.example.ui.theme.HyperLime
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnCyan
import com.example.ui.theme.OnLime
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.SteelBorder
import kotlin.math.roundToInt

@Composable
fun GpuLabScreen(
    uiState: MainUiState,
    onSelectTier: (GpuLoadTier) -> Unit,
    onStartTimed: () -> Unit,
    onStartContinuous: () -> Unit,
    onStop: () -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
    onStatsUpdate: (GpuLiveStats) -> Unit,
    onGpuInfoDetected: (renderer: String, vendor: String, version: String) -> Unit,
    onDismissSavedBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRunning = uiState.benchmarkMode != BenchmarkMode.IDLE
    val stats = uiState.liveStats
    val tier = uiState.selectedTier
    val fpsColor = when {
        stats.fps >= 50f -> HyperLime
        stats.fps >= 30f -> ElectricCyan
        stats.fps >= 18f -> PlasmaAmber
        else -> CrimsonAlert
    }

    if (uiState.isFullscreenArena) {
        BackHandler { onSetFullscreen(false) }
        Box(modifier = modifier.fillMaxSize().background(ObsidianVoid)) {
            GpuStressSurface(
                tier = tier,
                isRunningStress = isRunning,
                onStatsUpdate = onStatsUpdate,
                onGpuInfoDetected = onGpuInfoDetected,
                modifier = Modifier.fillMaxSize(),
            )
            // Floating HUD top
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianVoid.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, fpsColor.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${stats.fps.roundToInt()}",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = OrbitronFamily,
                                color = fpsColor,
                            ),
                        )
                        Column {
                            Text(
                                text = "FPS",
                                style = MaterialTheme.typography.labelSmall.copy(color = fpsColor),
                            )
                            Text(
                                text = "${"%.1f".format(stats.frameTimeMs)} ms",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        text = if (isRunning) "${tier.shortLabel} LIVE" else "IDLE",
                        accentColor = if (isRunning) CrimsonAlert else ElectricCyan,
                        dotActive = isRunning,
                    )
                    IconButton(
                        onClick = { onSetFullscreen(false) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianVoid.copy(alpha = 0.72f))
                            .testTag("exit_fullscreen_arena_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloseFullscreen,
                            contentDescription = "Exit fullscreen",
                            tint = ElectricCyan,
                        )
                    }
                }
            }

            // Floating HUD bottom
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianVoid.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, SteelBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.BottomCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HudCompactStat("AVG", "${"%.1f".format(stats.avgFps)}", ElectricCyan)
                    HudCompactStat("1% LOW", "${"%.1f".format(stats.onePercentLowFps)}", PlasmaAmber)
                    HudCompactStat("TEMP", "${"%.1f".format(uiState.telemetry.batteryTempC)}°C", HyperLime)
                    Button(
                        onClick = if (isRunning) onStop else onStartContinuous,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) CrimsonAlert else HyperLime,
                            contentColor = if (isRunning) Color.White else OnLime,
                        ),
                    ) {
                        Text(
                            text = if (isRunning) "STOP" else "MAX",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (isRunning) Color.White else OnLime,
                            ),
                        )
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GPU MAX LAB",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = OrbitronFamily,
                            letterSpacing = 1.8.sp,
                        ),
                    )
                    Text(
                        text = uiState.telemetry.gpuRenderer,
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                StatusPill(
                    text = if (uiState.benchmarkMode == BenchmarkMode.TIMED_30S) "${uiState.benchmarkRemainingSec}s LEFT"
                    else if (isRunning) "MAX LOAD"
                    else "STANDBY",
                    accentColor = if (isRunning) CrimsonAlert else ElectricCyan,
                    dotActive = isRunning,
                )
            }
        }

        // Real OpenGL ES 3D Viewport
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 11f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianVoid),
            ) {
                GpuStressSurface(
                    tier = tier,
                    isRunningStress = isRunning,
                    onStatsUpdate = onStatsUpdate,
                    onGpuInfoDetected = onGpuInfoDetected,
                    modifier = Modifier.fillMaxSize(),
                )

                // Top vignette
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(ObsidianVoid.copy(alpha = 0.78f), Color.Transparent),
                            ),
                        )
                        .align(Alignment.TopCenter),
                )

                // Top-left FPS readout
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = "${stats.fps.roundToInt()}",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = OrbitronFamily,
                            fontSize = 38.sp,
                            color = fpsColor,
                        ),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.padding(bottom = 5.dp)) {
                        Text(
                            text = "LIVE FPS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = fpsColor,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = "${"%.1f".format(stats.frameTimeMs)} ms/frame",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.8f)),
                        )
                    }
                }

                // Fullscreen toggle
                IconButton(
                    onClick = { onSetFullscreen(true) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianVoid.copy(alpha = 0.65f))
                        .testTag("fullscreen_arena_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInFull,
                        contentDescription = "Fullscreen GPU arena",
                        tint = ElectricCyan,
                    )
                }

                // Bottom shader telemetry strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianVoid.copy(alpha = 0.72f))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${tier.raymarchSteps} STEPS • ${tier.overdrawPasses}× PASS • ${tier.particleCount} PTS",
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan),
                    )
                    Text(
                        text = "${"%.1f".format(uiState.telemetry.batteryTempC)} °C",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (uiState.telemetry.batteryTempC >= 40f) CrimsonAlert else HyperLime,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }
        }

        // Timed Benchmark Progress
        item {
            AnimatedVisibility(visible = uiState.benchmarkMode == BenchmarkMode.TIMED_30S) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "BENCHMARKING ${tier.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(color = HyperLime),
                        )
                        Text(
                            text = "${30 - uiState.benchmarkRemainingSec} / 30s",
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ((30 - uiState.benchmarkRemainingSec) / 30f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = HyperLime,
                        trackColor = GunmetalCard,
                    )
                }
            }
        }

        // Saved result banner
        item {
            AnimatedVisibility(visible = uiState.lastSavedBenchmark != null) {
                val saved = uiState.lastSavedBenchmark ?: return@AnimatedVisibility
                CyberCard(
                    borderColor = HyperLime.copy(alpha = 0.55f),
                    backgroundColor = HyperLime.copy(alpha = 0.08f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BENCHMARK LOGGED",
                                style = MaterialTheme.typography.labelSmall.copy(color = HyperLime),
                            )
                            Text(
                                text = "SCORE ${saved.score}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = OrbitronFamily,
                                    color = HyperLime,
                                ),
                            )
                            Text(
                                text = "${"%.1f".format(saved.avgFps)} avg FPS • ${"%.1f".format(saved.onePercentLowFps)} 1% low • ${saved.stabilityPercent.roundToInt()}% stable",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onBackground,
                                ),
                            )
                        }
                        OutlinedButton(
                            onClick = onDismissSavedBanner,
                            border = BorderStroke(1.dp, HyperLime.copy(alpha = 0.5f)),
                        ) {
                            Text("OK", color = HyperLime)
                        }
                    }
                }
            }
        }

        // Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isRunning) {
                    Button(
                        onClick = onStop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("stop_benchmark_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAlert,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.stop_benchmark).uppercase(),
                            style = MaterialTheme.typography.labelLarge.copy(color = Color.White),
                        )
                    }
                } else {
                    Button(
                        onClick = onStartTimed,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(52.dp)
                            .testTag("start_benchmark_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = OnCyan,
                        ),
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "30S TEST",
                            style = MaterialTheme.typography.labelLarge.copy(color = OnCyan),
                        )
                    }
                    OutlinedButton(
                        onClick = onStartContinuous,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("continuous_stress_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HyperLime),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HyperLime),
                    ) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "MAX RUN",
                            style = MaterialTheme.typography.labelLarge.copy(color = HyperLime),
                        )
                    }
                }
            }
        }

        // Load Tier Selector
        item {
            SectionHeader(title = "Shader Load Intensity")
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GpuLoadTier.entries.forEach { option ->
                    val selected = option == tier
                    val chipColor = when (option) {
                        GpuLoadTier.ECO -> ElectricCyan
                        GpuLoadTier.BOOST -> HyperLime
                        GpuLoadTier.EXTREME -> PlasmaAmber
                        GpuLoadTier.ULTRA_MAX -> CrimsonAlert
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tier_${option.id}")
                            .clickable { onSelectTier(option) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) chipColor.copy(alpha = 0.2f) else GunmetalCard,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) chipColor else SteelBorder,
                        ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = option.shortLabel,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) chipColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "${tier.label}: ${tier.description}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        // Live FPS Sparkline Graph
        item {
            CyberCard(borderColor = SteelBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "FRAME PACING CURVE",
                        style = MaterialTheme.typography.labelLarge.copy(color = ElectricCyan),
                    )
                    Text(
                        text = if (stats.gpuScore > 0) "SCORE ${stats.gpuScore}" else "READY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = HyperLime,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                FpsSparklineChart(
                    samples = stats.fpsHistory,
                    accentColor = fpsColor,
                    targetFps = uiState.telemetry.maxSupportedRefreshHz.coerceAtLeast(60f),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    HudCompactStat("AVG FPS", "${"%.1f".format(stats.avgFps)}", ElectricCyan)
                    HudCompactStat("1% LOW", "${"%.1f".format(stats.onePercentLowFps)}", PlasmaAmber)
                    HudCompactStat("STABLE", "${stats.stabilityPercent.roundToInt()}%", HyperLime)
                    HudCompactStat("DROPS", "${stats.frameDrops}", if (stats.frameDrops > 5) CrimsonAlert else ElectricCyan)
                }
            }
        }
    }
}

@Composable
private fun HudCompactStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = OrbitronFamily,
                color = color,
                fontSize = 15.sp,
            ),
        )
    }
}
