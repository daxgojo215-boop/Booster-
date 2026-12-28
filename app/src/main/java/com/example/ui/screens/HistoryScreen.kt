package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BenchmarkEntity
import com.example.ui.MainUiState
import com.example.ui.components.CyberCard
import com.example.ui.components.FpsSparklineChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HyperLime
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.PlasmaAmber
import com.example.ui.theme.SteelBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    uiState: MainUiState,
    benchmarks: List<BenchmarkEntity>,
    onDeleteBenchmark: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd • HH:mm", Locale.getDefault()) }
    val specs = uiState.specs

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "LOGS & SPECS",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = OrbitronFamily,
                            letterSpacing = 1.8.sp,
                        ),
                    )
                    Text(
                        text = "${benchmarks.size} local GPU benchmarks recorded",
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan),
                    )
                }
                if (benchmarks.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier.testTag("clear_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Clear history",
                            tint = CrimsonAlert,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.clear_history).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(color = CrimsonAlert),
                        )
                    }
                }
            }
        }

        // FPS trend across saved runs
        if (benchmarks.size >= 2) {
            item {
                CyberCard(borderColor = ElectricCyan.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.ShowChart,
                                contentDescription = null,
                                tint = HyperLime,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AVG FPS TREND",
                                style = MaterialTheme.typography.labelLarge.copy(color = HyperLime),
                            )
                        }
                        val best = benchmarks.maxOf { it.score }
                        StatusPill(text = "BEST $best", accentColor = HyperLime)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FpsSparklineChart(
                        samples = benchmarks.reversed().map { it.avgFps },
                        accentColor = HyperLime,
                        targetFps = uiState.telemetry.maxSupportedRefreshHz.coerceAtLeast(60f),
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Benchmark History", trailing = "ON-DEVICE")
        }

        if (benchmarks.isEmpty()) {
            item {
                CyberCard(borderColor = SteelBorder) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Memory,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.no_benchmarks_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.no_benchmarks_desc),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        } else {
            items(benchmarks, key = { it.id }) { item ->
                val tierColor = when (item.tierId) {
                    "eco" -> ElectricCyan
                    "boost" -> HyperLime
                    "extreme" -> PlasmaAmber
                    else -> CrimsonAlert
                }
                CyberCard(borderColor = tierColor.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StatusPill(text = item.tierLabel, accentColor = tierColor)
                                Text(
                                    text = dateFormat.format(Date(item.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "SCORE ${item.score}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = OrbitronFamily,
                                    color = tierColor,
                                ),
                            )
                        }
                        IconButton(
                            onClick = { onDeleteBenchmark(item.id) },
                            modifier = Modifier.testTag("delete_benchmark_${item.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete benchmark log",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SpecMini("AVG", "${"%.1f".format(item.avgFps)} FPS", ElectricCyan)
                        SpecMini("1% LOW", "${"%.1f".format(item.onePercentLowFps)}", PlasmaAmber)
                        SpecMini("STABLE", "${item.stabilityPercent.roundToInt()}%", HyperLime)
                        SpecMini("TEMP", "${"%.1f".format(item.startTempC)}→${"%.1f".format(item.peakTempC)}°", tierColor)
                    }
                }
            }
        }

        // Real Hardware Specifications Card
        item {
            SectionHeader(title = "Hardware Diagnostics", trailing = "DETECTED")
        }

        item {
            CyberCard(borderColor = SteelBorder) {
                SpecRow("Device", "${specs.manufacturer} ${specs.model}")
                SpecRow("Android / API", "Android ${specs.androidVersion} (API ${specs.apiLevel})")
                SpecRow("SoC / Platform", specs.socModel)
                SpecRow("CPU Cores", "${specs.cpuCores} cores (${specs.abis})")
                SpecRow("GPU Renderer", specs.gpuRenderer)
                SpecRow("GPU Vendor", specs.gpuVendor.ifBlank { "OpenGL ES" })
                if (specs.gpuVersion.isNotBlank()) {
                    SpecRow("GLES Version", specs.gpuVersion)
                }
                SpecRow("Vulkan API", if (specs.hasVulkanSupport) "Supported" else "Not detected")
                SpecRow("Sustained Mode", if (specs.sustainedPerfSupported) "Supported" else "OEM locked")
                SpecRow("Display", specs.displayResolution)
                SpecRow("Refresh Rates", specs.supportedRefreshRates)
                SpecRow("Total RAM", "${"%.1f".format(specs.totalRamGb)} GB")
                SpecRow("Internal Storage", "${"%.1f".format(specs.totalStorageGb)} GB", showDivider = false)
            }
        }

        // Transparency card
        item {
            CyberCard(
                borderColor = ElectricCyan.copy(alpha = 0.25f),
                backgroundColor = ElectricCyan.copy(alpha = 0.05f),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.transparency_title),
                        style = MaterialTheme.typography.titleMedium.copy(color = ElectricCyan),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.transparency_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun SpecMini(label: String, value: String, color: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                color = color,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

@Composable
private fun SpecRow(label: String, value: String, showDivider: Boolean = true) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(0.42f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.58f),
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(SteelBorder.copy(alpha = 0.5f)),
            )
        }
    }
}
