package com.example.ui.screens

import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppCategory
import com.example.data.CardDensity
import com.example.data.InstalledApp
import com.example.data.MediaShowcaseItem
import com.example.data.PrayerTimesInfo
import com.example.data.TileStyle
import com.example.data.UiState
import com.example.data.WallpaperPreset
import com.example.data.WeatherInfo
import com.example.ui.LauncherHomeData
import com.example.ui.components.AppIconBadge
import com.example.ui.components.BundledArtwork
import com.example.ui.components.LivingRoomWidgetsStrip
import com.example.ui.components.TvFocusableSurface
import com.example.ui.theme.LocalVistaTokens

@Composable
fun HomeScreen(
    data: LauncherHomeData,
    highlightedMedia: MediaShowcaseItem,
    selectedCategory: AppCategory,
    clockText: String,
    dateText: String,
    clockEpoch: Long,
    weatherState: UiState<WeatherInfo>,
    prayerState: UiState<PrayerTimesInfo>,
    sessionMinutes: Int,
    isCompact: Boolean,
    onSelectCategory: (AppCategory) -> Unit,
    onHighlightMedia: (MediaShowcaseItem) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onToggleBlockApp: (String) -> Unit,
    onOpenVoiceSearch: () -> Unit,
    onOpenScreensaver: () -> Unit,
    onSaveFamilyNote: (String) -> Unit,
    onUpdateWeatherPrayerSettings: (city: String, country: String, tempUnitC: Boolean, methodId: Int) -> Unit,
    onRefreshWeatherPrayer: () -> Unit,
    onSystemAction: (action: String, label: String) -> Unit,
    onOpenTvSystem: () -> Unit,
    onRefreshApps: () -> Unit
) {
    val profile = data.activeProfile
    val settings = data.settings
    val tokens = LocalVistaTokens.current
    val wallpaper = WallpaperPreset.fromId(profile.wallpaperId)
    val density = CardDensity.fromRaw(profile.cardDensity)
    val tileStyle = TileStyle.fromRaw(profile.tileStyle)
    val columns = if (isCompact) profile.gridColumnsInt.coerceAtMost(3) else profile.gridColumnsInt

    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }

    val filteredApps = remember(data.installedApps, selectedCategory, profile.pinnedApps) {
        val base = when (selectedCategory) {
            AppCategory.ALL -> data.installedApps
            AppCategory.PINNED -> data.installedApps.filter { it.packageName in profile.pinnedApps }
            else -> data.installedApps.filter { it.category == selectedCategory }
        }
        val pinnedSet = profile.pinnedApps.toSet()
        base.sortedWith(
            compareByDescending<InstalledApp> { it.packageName in pinnedSet }
                .thenBy { profile.pinnedApps.indexOf(it.packageName).takeIf { i -> i >= 0 } ?: Int.MAX_VALUE }
                .thenBy { it.label.lowercase() }
        )
    }

    val chunkedRows = remember(filteredApps, columns) {
        filteredApps.chunked(columns.coerceAtLeast(1))
    }

    val horizontalPad = if (isCompact) 16.dp else 24.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Hero Spotlight Banner
        item(key = "hero_banner") {
            HeroSpotlightBanner(
                wallpaper = wallpaper,
                media = highlightedMedia,
                ambientEffects = settings.ambientEffects,
                isCompact = isCompact,
                onOpenVoiceSearch = onOpenVoiceSearch,
                onOpenScreensaver = onOpenScreensaver,
                modifier = Modifier.padding(horizontal = horizontalPad)
            )
        }

        // Living Room Widgets Strip
        if (profile.showWidgets && profile.enabledWidgets.isNotEmpty()) {
            item(key = "widgets_strip") {
                LivingRoomWidgetsStrip(
                    enabledWidgets = profile.enabledWidgets,
                    clockText = clockText,
                    dateText = dateText,
                    clockEpoch = clockEpoch,
                    use24hClock = settings.defaultClock24h,
                    telemetry = data.telemetry,
                    familyNote = settings.familyNote,
                    weatherState = weatherState,
                    prayerState = prayerState,
                    weatherCity = settings.weatherCity,
                    weatherCountry = settings.weatherCountry,
                    tempUnitC = settings.tempUnitC,
                    prayerMethod = settings.prayerMethod.toInt(),
                    sessionMinutes = sessionMinutes,
                    dailyLimitMinutes = profile.dailyLimitInt,
                    onSaveFamilyNote = onSaveFamilyNote,
                    onUpdateWeatherPrayerSettings = onUpdateWeatherPrayerSettings,
                    onRefreshWeatherPrayer = onRefreshWeatherPrayer,
                    onSystemAction = onSystemAction,
                    onOpenTvSystem = onOpenTvSystem,
                    onOpenScreensaver = onOpenScreensaver,
                    modifier = Modifier.padding(horizontal = horizontalPad)
                )
            }
        }

        // Continue Watching / Featured Shelf
        if (profile.showContinueWatching && data.showcaseItems.isNotEmpty()) {
            item(key = "continue_watching") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPad),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Featured Showcase",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Max ${profile.maxRating}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = horizontalPad),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(data.showcaseItems, key = { it.id }) { item ->
                            ShowcaseCard(
                                item = item,
                                selected = item.id == highlightedMedia.id,
                                cardWidthDp = if (isCompact) 232 else 272,
                                cardHeightDp = (146 * density.heightMultiplier).toInt(),
                                onFocusOrClick = { onHighlightMedia(item) }
                            )
                        }
                    }
                }
            }
        }

        // App Grid Header + Category Chips
        item(key = "apps_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Your Apps",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${filteredApps.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    TextButton(
                        onClick = onRefreshApps,
                        modifier = Modifier.testTag("refresh_apps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh apps",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Refresh")
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = horizontalPad),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AppCategory.entries) { category ->
                        val active = selectedCategory == category
                        TvFocusableSurface(
                            onClick = { onSelectCategory(category) },
                            shape = RoundedCornerShape(50),
                            containerColor = if (active) MaterialTheme.colorScheme.primary
                            else tokens.glassSurface,
                            focusedContainerColor = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusScale = 1.05f,
                            modifier = Modifier.testTag("category_chip_${category.name.lowercase()}")
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Empty State or Grid Rows
        if (chunkedRows.isEmpty()) {
            item(key = "empty_apps") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = tokens.glassSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (selectedCategory == AppCategory.PINNED) "No pinned apps yet"
                            else "No matching apps found",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (selectedCategory == AppCategory.PINNED) {
                                "Long-press an app tile or press Menu on your remote to pin it here."
                            } else {
                                "Switch back to All to view every app installed on this device."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(chunkedRows.size, key = { "app_row_$it" }) { rowIndex ->
                val rowApps = chunkedRows[rowIndex]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    rowApps.forEach { app ->
                        AppGridTile(
                            app = app,
                            tileStyle = tileStyle,
                            density = density,
                            showLabel = profile.showLabels,
                            pinned = app.packageName in profile.pinnedApps,
                            blocked = settings.parentalEnabled && app.packageName in profile.blockedApps,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { contextMenuApp = app },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(columns - rowApps.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    contextMenuApp?.let { app ->
        val pinned = app.packageName in profile.pinnedApps
        val blocked = app.packageName in profile.blockedApps
        AlertDialog(
            onDismissRequest = { contextMenuApp = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconBadge(app = app, modifier = Modifier.size(36.dp))
                    Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            text = {
                Text(
                    text = "${app.category.label} app • ${app.packageName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onLaunchApp(app)
                        contextMenuApp = null
                    }
                ) {
                    Text("Open")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = {
                            onTogglePinApp(app.packageName)
                            contextMenuApp = null
                        }
                    ) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (pinned) "Unpin" else "Pin")
                    }
                    TextButton(
                        onClick = {
                            onToggleBlockApp(app.packageName)
                            contextMenuApp = null
                        }
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (blocked) "Unblock" else "Block")
                    }
                }
            }
        )
    }
}

@Composable
private fun HeroSpotlightBanner(
    wallpaper: WallpaperPreset,
    media: MediaShowcaseItem,
    ambientEffects: Boolean,
    isCompact: Boolean,
    onOpenVoiceSearch: () -> Unit,
    onOpenScreensaver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVistaTokens.current
    val bannerHeight = if (isCompact) 216.dp else 258.dp
    val artworkRes = wallpaper.drawableRes ?: media.imageRes
    val showImage = wallpaper != WallpaperPreset.MINIMAL

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bannerHeight)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    )
                )
            )
    ) {
        if (showImage) {
            Crossfade(
                targetState = if (ambientEffects) media.imageRes else artworkRes,
                label = "hero_artwork"
            ) { resId ->
                BundledArtwork(
                    resId = resId,
                    contentDescription = media.title,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            tokens.heroScrimStart,
                            tokens.heroScrimStart.copy(alpha = 0.72f),
                            tokens.heroScrimEnd
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = if (isCompact) 20.dp else 30.dp, vertical = 20.dp)
                .fillMaxWidth(if (isCompact) 0.94f else 0.62f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
            ) {
                Text(
                    text = "${media.category.uppercase()}  •  ${media.rating.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Text(
                text = media.title,
                style = if (isCompact) MaterialTheme.typography.headlineLarge
                else MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = media.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenScreensaver,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("hero_ambient_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ambient View")
                }
                OutlinedButton(
                    onClick = onOpenVoiceSearch,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("hero_voice_button")
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Voice")
                }
            }
        }
    }
}

@Composable
private fun ShowcaseCard(
    item: MediaShowcaseItem,
    selected: Boolean,
    cardWidthDp: Int,
    cardHeightDp: Int,
    onFocusOrClick: () -> Unit
) {
    val tokens = LocalVistaTokens.current
    TvFocusableSurface(
        onClick = onFocusOrClick,
        onFocused = onFocusOrClick,
        shape = RoundedCornerShape(20.dp),
        borderWidth = if (selected) 2.5.dp else 2.dp,
        modifier = Modifier
            .width(cardWidthDp.dp)
            .height(cardHeightDp.dp)
            .testTag("showcase_card_${item.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BundledArtwork(
                resId = item.imageRes,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, tokens.heroScrimStart.copy(alpha = 0.92f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { item.progress },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.24f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}

@Composable
private fun AppGridTile(
    app: InstalledApp,
    tileStyle: TileStyle,
    density: CardDensity,
    showLabel: Boolean,
    pinned: Boolean,
    blocked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = remember(app.accentHex) { Color(app.accentHex) }
    val tileHeight = when (tileStyle) {
        TileStyle.BANNER -> (112 * density.heightMultiplier).dp
        TileStyle.ROUNDED -> (116 * density.heightMultiplier).dp
        TileStyle.MINIMAL -> (96 * density.heightMultiplier).dp
    }
    val shape = when (tileStyle) {
        TileStyle.BANNER -> RoundedCornerShape(18.dp)
        TileStyle.ROUNDED -> RoundedCornerShape(26.dp)
        TileStyle.MINIMAL -> RoundedCornerShape(14.dp)
    }
    val baseColor = when (tileStyle) {
        TileStyle.BANNER -> MaterialTheme.colorScheme.surfaceContainer
        TileStyle.ROUNDED -> accent.copy(alpha = 0.16f)
        TileStyle.MINIMAL -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TvFocusableSurface(
            onClick = onClick,
            onLongClick = onLongClick,
            shape = shape,
            containerColor = baseColor,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .height(tileHeight)
                .testTag("app_tile_${app.packageName}")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (tileStyle == TileStyle.BANNER) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent)
                                )
                            )
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    AppIconBadge(
                        app = app,
                        modifier = Modifier.size(if (density == CardDensity.CINEMA) 52.dp else 44.dp),
                        cornerRadiusDp = if (tileStyle == TileStyle.ROUNDED) 18 else 12
                    )
                }

                if (pinned) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(16.dp)
                    )
                }
                if (blocked) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Parental locked",
                                tint = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showLabel) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
