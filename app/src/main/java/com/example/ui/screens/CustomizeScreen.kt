package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CardDensity
import com.example.data.InstalledApp
import com.example.data.TileStyle
import com.example.data.UserProfile
import com.example.data.WallpaperPreset
import com.example.data.WidgetId
import com.example.ui.components.AppIconBadge
import com.example.ui.components.BundledArtwork
import com.example.ui.components.TvFocusableSurface
import com.example.ui.theme.LocalVistaTokens
import com.example.ui.theme.TvThemePreset

@Composable
fun CustomizeScreen(
    activeProfile: UserProfile,
    installedApps: List<InstalledApp>,
    isCompact: Boolean,
    onSelectTheme: (TvThemePreset) -> Unit,
    onSelectWallpaper: (WallpaperPreset) -> Unit,
    onSetGridColumns: (Int) -> Unit,
    onSetCardDensity: (CardDensity) -> Unit,
    onSetTileStyle: (TileStyle) -> Unit,
    onSetShowLabels: (Boolean) -> Unit,
    onSetShowContinueWatching: (Boolean) -> Unit,
    onSetShowWidgets: (Boolean) -> Unit,
    onToggleWidget: (WidgetId) -> Unit,
    onTogglePinApp: (String) -> Unit
) {
    val horizontalPad = if (isCompact) 16.dp else 24.dp
    val tokens = LocalVistaTokens.current
    val currentTheme = TvThemePreset.fromId(activeProfile.themeId)
    val currentWallpaper = WallpaperPreset.fromId(activeProfile.wallpaperId)
    val currentDensity = CardDensity.fromRaw(activeProfile.cardDensity)
    val currentTileStyle = TileStyle.fromRaw(activeProfile.tileStyle)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("customize_screen"),
        contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Themes & Grid Layout",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Changes apply live and sync to \"${activeProfile.name}\" in the cloud.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Theme Presets
        item {
            SectionCard(icon = Icons.Rounded.Palette, title = "Living Room Theme") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(TvThemePreset.entries) { preset ->
                        val selected = preset == currentTheme
                        TvFocusableSurface(
                            onClick = { onSelectTheme(preset) },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = preset.swatchBackground,
                            focusedContainerColor = preset.swatchBackground,
                            borderWidth = if (selected) 3.dp else 2.dp,
                            modifier = Modifier
                                .width(190.dp)
                                .height(114.dp)
                                .testTag("theme_preset_${preset.id.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(preset.swatchPrimary)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(preset.swatchSecondary)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        preset.badge?.let { badgeLabel ->
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = preset.swatchPrimary.copy(alpha = if (preset.isLight) 0.14f else 0.2f)
                                            ) {
                                                Text(
                                                    text = badgeLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = preset.swatchPrimary,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = preset.swatchPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Column {
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (preset.isLight) Color(0xFF14181F) else Color(0xFFF8FAFC),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (preset.isLight) Color(0xFF4B5563) else Color(0xFFCBD5E1),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Wallpaper Selector
        item {
            SectionCard(icon = Icons.Rounded.Wallpaper, title = "Hero Wallpaper") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(WallpaperPreset.entries) { wp ->
                        val selected = wp == currentWallpaper
                        TvFocusableSurface(
                            onClick = { onSelectWallpaper(wp) },
                            shape = RoundedCornerShape(16.dp),
                            borderWidth = if (selected) 3.dp else 2.dp,
                            modifier = Modifier
                                .width(156.dp)
                                .height(94.dp)
                                .testTag("wallpaper_${wp.id.lowercase()}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (wp.drawableRes != null) {
                                    BundledArtwork(
                                        resId = wp.drawableRes,
                                        contentDescription = wp.label,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.primaryContainer,
                                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                                    )
                                                )
                                            )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.35f))
                                )
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = wp.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Grid Layout Customization
        item {
            SectionCard(icon = Icons.Rounded.GridView, title = "Grid Layout") {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OptionRow(label = "Columns per Row") {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(3, 4, 5, 6).forEach { col ->
                                val active = activeProfile.gridColumnsInt == col
                                ChoicePill(
                                    label = "$col",
                                    selected = active,
                                    onClick = { onSetGridColumns(col) },
                                    testTag = "grid_cols_$col"
                                )
                            }
                        }
                    }

                    OptionRow(label = "Card Density") {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CardDensity.entries.forEach { d ->
                                ChoicePill(
                                    label = d.label,
                                    selected = currentDensity == d,
                                    onClick = { onSetCardDensity(d) },
                                    testTag = "density_${d.name.lowercase()}"
                                )
                            }
                        }
                    }

                    OptionRow(label = "Tile Style") {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TileStyle.entries.forEach { style ->
                                ChoicePill(
                                    label = style.label,
                                    selected = currentTileStyle == style,
                                    onClick = { onSetTileStyle(style) },
                                    testTag = "tile_style_${style.name.lowercase()}"
                                )
                            }
                        }
                    }

                    ToggleSettingRow(
                        label = "Show App Labels",
                        subtitle = "Display app titles underneath each grid tile",
                        checked = activeProfile.showLabels,
                        onCheckedChange = onSetShowLabels
                    )
                    ToggleSettingRow(
                        label = "Featured Showcase Shelf",
                        subtitle = "Show widescreen continue-watching recommendations",
                        checked = activeProfile.showContinueWatching,
                        onCheckedChange = onSetShowContinueWatching
                    )
                    ToggleSettingRow(
                        label = "Living Room Widgets",
                        subtitle = "Show clock, TV status, family board, and quick controls",
                        checked = activeProfile.showWidgets,
                        onCheckedChange = onSetShowWidgets
                    )
                }
            }
        }

        // Widgets Selection
        item {
            SectionCard(icon = Icons.Rounded.Widgets, title = "Active Widgets") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WidgetId.entries.forEach { widgetId ->
                        val enabled = widgetId.name in activeProfile.enabledWidgets
                        ToggleSettingRow(
                            label = widgetId.label,
                            subtitle = when (widgetId) {
                                WidgetId.WEATHER -> "Live temperature, high/low & humidity via Open-Meteo"
                                WidgetId.PRAYER -> "Next daily prayer countdown & full timetable via Aladhan"
                                WidgetId.CLOCK -> "Live clock, date & one-tap ambient screensaver"
                                WidgetId.SYSTEM -> "Storage usage, Wi-Fi/Ethernet & battery telemetry"
                                WidgetId.NOTE -> "Cloud-synced living room message board"
                                WidgetId.TIME -> "Session timer against daily profile allowance"
                                WidgetId.CONTROLS -> "Quick shortcuts for Wi-Fi, Display, Sound & Bluetooth"
                            },
                            checked = enabled,
                            onCheckedChange = { onToggleWidget(widgetId) }
                        )
                    }
                }
            }
        }

        // Pin / Unpin Apps
        if (installedApps.isNotEmpty()) {
            item {
                SectionCard(icon = Icons.Rounded.PushPin, title = "Pin Favorite Apps (${activeProfile.pinnedApps.size}/24)") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        installedApps.take(16).forEach { app ->
                            val isPinned = app.packageName in activeProfile.pinnedApps
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = tokens.glassSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, tokens.glassBorder.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AppIconBadge(app = app, modifier = Modifier.size(36.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.category.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    ChoicePill(
                                        label = if (isPinned) "Pinned" else "Pin",
                                        selected = isPinned,
                                        onClick = { onTogglePinApp(app.packageName) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    val tokens = LocalVistaTokens.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = tokens.glassSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, tokens.glassBorder.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            content()
        }
    }
}

@Composable
internal fun OptionRow(
    label: String,
    control: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        control()
    }
}

@Composable
internal fun ChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String? = null
) {
    TvFocusableSurface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        containerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        focusedContainerColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        focusScale = 1.05f,
        modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
internal fun ToggleSettingRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
