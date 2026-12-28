package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameProfileMode
import com.example.data.InstalledAppInfo
import com.example.data.local.GameProfileEntity
import com.example.ui.MainUiState
import com.example.ui.components.CyberCard
import com.example.ui.components.StatusPill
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesScreen(
    uiState: MainUiState,
    gameProfiles: List<GameProfileEntity>,
    onRefreshApps: () -> Unit,
    onBoostAndLaunch: (InstalledAppInfo) -> Unit,
    onSaveProfile: (String, GameProfileMode, Boolean, Boolean, Boolean) -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showGamesOnly by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedForProfile by remember { mutableStateOf<InstalledAppInfo?>(null) }

    val profileMap = remember(gameProfiles) { gameProfiles.associateBy { it.packageName } }

    val filteredApps = remember(uiState.installedApps, showGamesOnly, searchQuery) {
        uiState.installedApps.filter { app ->
            val matchesFilter = !showGamesOnly || app.isGame
            val matchesQuery = searchQuery.isBlank() ||
                app.label.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val gamesCount = remember(uiState.installedApps) { uiState.installedApps.count { it.isGame } }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "GAME DECK",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = OrbitronFamily,
                                letterSpacing = 1.8.sp,
                            ),
                        )
                        Text(
                            text = "$gamesCount games • ${uiState.installedApps.size} installed APKs",
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan),
                        )
                    }
                    IconButton(
                        onClick = onRefreshApps,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(GunmetalElevated)
                            .testTag("refresh_apps_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh installed apps",
                            tint = ElectricCyan,
                        )
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.games_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = ElectricCyan,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = SteelBorder,
                        focusedContainerColor = GunmetalCard,
                        unfocusedContainerColor = GunmetalCard,
                        focusedTextColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("games_search_input"),
                )
            }

            // Segmented Filter
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilterTab(
                        label = "${stringResource(R.string.games_filter_games)} ($gamesCount)",
                        selected = showGamesOnly,
                        onClick = { showGamesOnly = true },
                        accent = HyperLime,
                        testTag = "filter_games_tab",
                        modifier = Modifier.weight(1f),
                    )
                    FilterTab(
                        label = "${stringResource(R.string.games_filter_all)} (${uiState.installedApps.size})",
                        selected = !showGamesOnly,
                        onClick = { showGamesOnly = false },
                        accent = ElectricCyan,
                        testTag = "filter_all_apps_tab",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // System Quick Settings strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SmallShortcutChip(
                        label = "Display Hz",
                        icon = Icons.Filled.DisplaySettings,
                        onClick = onOpenDisplaySettings,
                        modifier = Modifier.weight(1f),
                    )
                    SmallShortcutChip(
                        label = "Battery",
                        icon = Icons.Filled.BatterySaver,
                        onClick = onOpenBatterySettings,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (uiState.isLoadingApps) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            } else if (filteredApps.isEmpty()) {
                item {
                    CyberCard(
                        borderColor = SteelBorder,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(R.drawable.img_empty_games_1798480242345)
                        } else {
                            null
                        }
                        AsyncImage(
                            model = R.drawable.img_empty_games_1798480242345,
                            contentDescription = "No games found illustration",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (showGamesOnly) stringResource(R.string.games_empty_title)
                            else "No Matching APKs",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (showGamesOnly) stringResource(R.string.games_empty_desc)
                            else "Try clearing your search query.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (showGamesOnly) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { showGamesOnly = false },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = OnCyan,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "SHOW ALL APPS",
                                    style = MaterialTheme.typography.labelLarge.copy(color = OnCyan),
                                )
                            }
                        }
                    }
                }
            } else {
                items(filteredApps, key = { it.packageName }) { app ->
                    val profile = profileMap[app.packageName]
                    AppLaunchCard(
                        app = app,
                        profile = profile,
                        onLaunch = { onBoostAndLaunch(app) },
                        onConfigure = { selectedForProfile = app },
                    )
                }
            }
        }

        // Launch Overlay HUD
        uiState.launchOverlayApp?.let { launching ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center,
            ) {
                CyberCard(
                    borderColor = HyperLime,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CircularProgressIndicator(
                            color = HyperLime,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "BOOSTING LAUNCH",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = HyperLime,
                                letterSpacing = 2.sp,
                            ),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = launching.label,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Cache trimmed • Focus checks complete",
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan),
                        )
                    }
                }
            }
        }
    }

    // Per-game Profile Bottom Sheet
    selectedForProfile?.let { app ->
        val existing = profileMap[app.packageName]
        var mode by remember(app.packageName) {
            mutableStateOf(GameProfileMode.fromId(existing?.modeId ?: GameProfileMode.PERFORMANCE.id))
        }
        var enableDnd by remember(app.packageName) { mutableStateOf(existing?.enableDnd ?: false) }
        var maxRefreshPrep by remember(app.packageName) { mutableStateOf(existing?.maxRefreshPrep ?: true) }
        var keepAwake by remember(app.packageName) { mutableStateOf(existing?.keepAwake ?: true) }

        ModalBottomSheet(
            onDismissRequest = { selectedForProfile = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = GunmetalCard,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = app.label, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    StatusPill(
                        text = if (app.isGame) "GAME" else "APP",
                        accentColor = if (app.isGame) HyperLime else ElectricCyan,
                    )
                }

                Text(
                    text = "LAUNCH PROFILE",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GameProfileMode.entries.forEach { option ->
                        val active = mode == option
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { mode = option },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) ElectricCyan.copy(alpha = 0.2f) else ObsidianVoid,
                            border = BorderStroke(1.dp, if (active) ElectricCyan else SteelBorder),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(4.dp)) {
                                Text(
                                    text = option.label.split(" ").first().uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (active) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                SheetToggle("Auto Focus (DND)", "Mute notifications if granted", enableDnd) { enableDnd = it }
                SheetToggle("High Refresh Prep", "Remind window high-Hz mode", maxRefreshPrep) { maxRefreshPrep = it }
                SheetToggle("Keep Screen Awake", "Prevent sleep during session", keepAwake) { keepAwake = it }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onOpenAppSettings(app.packageName)
                            selectedForProfile = null
                        },
                        border = BorderStroke(1.dp, SteelBorder),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("APP INFO", style = MaterialTheme.typography.labelSmall)
                    }
                    Button(
                        onClick = {
                            onSaveProfile(app.packageName, mode, enableDnd, maxRefreshPrep, keepAwake)
                            selectedForProfile = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HyperLime, contentColor = OnLime),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text("SAVE", style = MaterialTheme.typography.labelLarge.copy(color = OnLime))
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun FilterTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else GunmetalCard,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else SteelBorder),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
            )
        }
    }
}

@Composable
private fun SmallShortcutChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = GunmetalElevated,
        border = BorderStroke(1.dp, SteelBorder),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onBackground),
            )
        }
    }
}

@Composable
private fun AppLaunchCard(
    app: InstalledAppInfo,
    profile: GameProfileEntity?,
    onLaunch: () -> Unit,
    onConfigure: () -> Unit,
) {
    val iconBitmap = remember(app.packageName) {
        runCatching { app.icon?.toBitmap(width = 96, height = 96)?.asImageBitmap() }.getOrNull()
    }
    val modeLabel = profile?.let { GameProfileMode.fromId(it.modeId).label } ?: "Performance"

    CyberCard(
        borderColor = if (app.isGame) HyperLime.copy(alpha = 0.35f) else SteelBorder,
        cornerRadius = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid),
                contentAlignment = Alignment.Center,
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.label,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.SportsEsports,
                        contentDescription = app.label,
                        tint = ElectricCyan,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (app.isGame) {
                        StatusPill(text = "GAME", accentColor = HyperLime)
                    }
                }
                Text(
                    text = "v${app.versionName} • $modeLabel" +
                        if ((profile?.launchCount ?: 0) > 0) " • ${profile?.launchCount}×" else "",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (app.isGame) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onConfigure,
                modifier = Modifier.testTag("configure_${app.packageName}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Configure ${app.label}",
                    tint = ElectricCyan,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onLaunch,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (app.isGame) HyperLime else ElectricCyan,
                contentColor = if (app.isGame) OnLime else OnCyan,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("launch_${app.packageName}"),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.boost_and_launch).uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (app.isGame) OnLime else OnCyan,
                ),
            )
        }
    }
}

@Composable
private fun SheetToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = HyperLime,
                uncheckedTrackColor = ObsidianVoid,
                uncheckedBorderColor = SteelBorder,
            ),
        )
    }
}
