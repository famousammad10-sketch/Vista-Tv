package com.example.ui.components

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CloudSyncState
import com.example.data.DeviceTelemetry
import com.example.data.PrayerTimesInfo
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WeatherInfo
import com.example.data.WidgetId
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVistaTokens

@Composable
fun VistaTopBar(
    activeProfile: UserProfile,
    clockText: String,
    syncState: CloudSyncState,
    quickSwitcherEnabled: Boolean,
    isCompact: Boolean,
    onOpenVoiceSearch: () -> Unit,
    onOpenQuickSwitcher: () -> Unit,
    onOpenProfiles: () -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVistaTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isCompact) 16.dp else 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Active Profile Pill
        TvFocusableSurface(
            onClick = onOpenProfiles,
            shape = RoundedCornerShape(50),
            containerColor = tokens.glassSurface,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.testTag("top_profile_button")
        ) {
            Row(
                modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileAvatarCircle(
                    avatarColorHex = activeProfile.avatarColor,
                    avatarIconKey = activeProfile.avatarIcon,
                    contentDescription = activeProfile.name,
                    sizeDp = 34
                )
                Column {
                    Text(
                        text = activeProfile.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isCompact) {
                        Text(
                            text = activeProfile.profileType.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Cloud Sync Indicator Pill
        val (syncIcon, syncLabel, syncTint) = when (syncState) {
            CloudSyncState.Synced -> Triple(Icons.Rounded.CloudDone, "Synced", tokens.successAccent)
            CloudSyncState.Syncing -> Triple(Icons.Rounded.CloudSync, "Syncing", MaterialTheme.colorScheme.primary)
            is CloudSyncState.Error -> Triple(Icons.Rounded.CloudOff, "Retry", MaterialTheme.colorScheme.error)
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = tokens.glassSurface,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .border(1.dp, tokens.glassBorder, RoundedCornerShape(50))
                .clickable(onClick = onSyncNow)
                .testTag("sync_status_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = syncIcon,
                    contentDescription = syncLabel,
                    tint = syncTint,
                    modifier = Modifier.size(18.dp)
                )
                if (!isCompact) {
                    Text(
                        text = syncLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = syncTint
                    )
                }
            }
        }

        // Voice Search Button
        TvFocusableSurface(
            onClick = onOpenVoiceSearch,
            shape = RoundedCornerShape(50),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            focusedContainerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("top_voice_search_button")
        ) { focused ->
            Row(
                modifier = Modifier.padding(horizontal = if (isCompact) 12.dp else 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Voice search",
                    tint = if (focused) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                if (!isCompact) {
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (focused) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Quick App Switcher Button
        if (quickSwitcherEnabled) {
            TvFocusableSurface(
                onClick = onOpenQuickSwitcher,
                shape = RoundedCornerShape(50),
                containerColor = tokens.glassSurface,
                modifier = Modifier.testTag("top_quick_switcher_button")
            ) {
                Box(
                    modifier = Modifier.padding(11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = "Quick switcher",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Live TV Clock
        if (!isCompact) {
            Text(
                text = clockText,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
fun LivingRoomWidgetsStrip(
    enabledWidgets: List<String>,
    clockText: String,
    dateText: String,
    clockEpoch: Long,
    use24hClock: Boolean,
    telemetry: DeviceTelemetry,
    familyNote: String,
    weatherState: UiState<WeatherInfo>,
    prayerState: UiState<PrayerTimesInfo>,
    weatherCity: String,
    weatherCountry: String,
    tempUnitC: Boolean,
    prayerMethod: Int,
    sessionMinutes: Int,
    dailyLimitMinutes: Int,
    onSaveFamilyNote: (String) -> Unit,
    onUpdateWeatherPrayerSettings: (city: String, country: String, tempUnitC: Boolean, methodId: Int) -> Unit,
    onRefreshWeatherPrayer: () -> Unit,
    onSystemAction: (action: String, label: String) -> Unit,
    onOpenTvSystem: () -> Unit,
    onOpenScreensaver: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingNote by remember { mutableStateOf(false) }
    var draftNote by remember(familyNote) { mutableStateOf(familyNote) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showPrayerDialog by remember { mutableStateOf(false) }

    val orderedWidgets = WidgetId.entries.filter { it.name in enabledWidgets }
    if (orderedWidgets.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            orderedWidgets.forEach { widgetId ->
                when (widgetId) {
                    WidgetId.WEATHER -> WeatherWidgetCard(
                        state = weatherState,
                        cityFallback = weatherCity,
                        tempUnitC = tempUnitC,
                        onClick = { showLocationDialog = true }
                    )
                    WidgetId.PRAYER -> PrayerTimesWidgetCard(
                        state = prayerState,
                        cityFallback = weatherCity,
                        clockEpoch = clockEpoch,
                        use24hClock = use24hClock,
                        onClick = { showPrayerDialog = true }
                    )
                    WidgetId.CLOCK -> ClockWidgetCard(
                        clockText = clockText,
                        dateText = dateText,
                        onOpenScreensaver = onOpenScreensaver
                    )
                    WidgetId.SYSTEM -> SystemStatusWidgetCard(
                        telemetry = telemetry,
                        onOpenTvSystem = onOpenTvSystem
                    )
                    WidgetId.NOTE -> FamilyNoteWidgetCard(
                        note = familyNote,
                        onEditClick = {
                            draftNote = familyNote
                            editingNote = true
                        }
                    )
                    WidgetId.TIME -> ScreenTimeWidgetCard(
                        sessionMinutes = sessionMinutes,
                        dailyLimitMinutes = dailyLimitMinutes
                    )
                    WidgetId.CONTROLS -> QuickControlsWidgetCard(
                        onWifi = { onSystemAction(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi") },
                        onDisplay = { onSystemAction(Settings.ACTION_DISPLAY_SETTINGS, "Display") },
                        onSound = { onSystemAction(Settings.ACTION_SOUND_SETTINGS, "Sound") },
                        onBluetooth = { onSystemAction(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth") }
                    )
                }
            }
        }
    }

    if (showPrayerDialog) {
        PrayerTimetableDialog(
            state = prayerState,
            clockEpoch = clockEpoch,
            use24hClock = use24hClock,
            onOpenSettings = {
                showPrayerDialog = false
                showLocationDialog = true
            },
            onRefresh = onRefreshWeatherPrayer,
            onDismiss = { showPrayerDialog = false }
        )
    }

    if (showLocationDialog) {
        WeatherPrayerConfigDialog(
            currentCity = weatherCity,
            currentCountry = weatherCountry,
            currentTempUnitC = tempUnitC,
            currentMethodId = prayerMethod,
            onSave = onUpdateWeatherPrayerSettings,
            onRefresh = onRefreshWeatherPrayer,
            onDismiss = { showLocationDialog = false }
        )
    }

    if (editingNote) {
        AlertDialog(
            onDismissRequest = { editingNote = false },
            title = { Text("Family Board Note") },
            text = {
                OutlinedTextField(
                    value = draftNote,
                    onValueChange = { if (it.length <= 240) draftNote = it },
                    label = { Text("Living room message (synced)") },
                    singleLine = false,
                    maxLines = 4,
                    supportingText = { Text("${draftNote.length}/240") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("family_note_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveFamilyNote(draftNote)
                        editingNote = false
                    },
                    modifier = Modifier.testTag("family_note_save_button")
                ) {
                    Text("Save & Sync")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNote = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ClockWidgetCard(
    clockText: String,
    dateText: String,
    onOpenScreensaver: () -> Unit
) {
    val tokens = LocalVistaTokens.current
    TvFocusableSurface(
        onClick = onOpenScreensaver,
        containerColor = tokens.glassSurface,
        modifier = Modifier
            .width(196.dp)
            .height(108.dp)
            .testTag("widget_clock_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NightsStay,
                    contentDescription = "Ambient mode",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "AMBIENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = clockText,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SystemStatusWidgetCard(
    telemetry: DeviceTelemetry,
    onOpenTvSystem: () -> Unit
) {
    val tokens = LocalVistaTokens.current
    TvFocusableSurface(
        onClick = onOpenTvSystem,
        containerColor = tokens.glassSurface,
        modifier = Modifier
            .width(232.dp)
            .height(108.dp)
            .testTag("widget_system_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (telemetry.networkConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = telemetry.networkLabel,
                        tint = if (telemetry.networkConnected) tokens.successAccent else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = telemetry.networkLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = telemetry.ramLabel.takeIf { it.isNotBlank() && it != "—" }
                        ?: telemetry.displayLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = if (telemetry.ramUsedPercent > 0.85f) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = "Storage",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = telemetry.storageFreeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (telemetry.displayLabel != "—") {
                    Text(
                        text = telemetry.displayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                } else {
                    telemetry.batteryPercent?.let { pct ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryStd,
                                contentDescription = "Battery $pct%",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            LinearProgressIndicator(
                progress = { telemetry.storageUsedPercent },
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun FamilyNoteWidgetCard(
    note: String,
    onEditClick: () -> Unit
) {
    val tokens = LocalVistaTokens.current
    TvFocusableSurface(
        onClick = onEditClick,
        containerColor = tokens.glassSurface,
        modifier = Modifier
            .width(236.dp)
            .height(108.dp)
            .testTag("widget_family_note_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Family board",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "FAMILY BOARD",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit family note",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = note.ifBlank { "Tap to pin a note for the living room" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScreenTimeWidgetCard(
    sessionMinutes: Int,
    dailyLimitMinutes: Int
) {
    val tokens = LocalVistaTokens.current
    val progress = (sessionMinutes.toFloat() / dailyLimitMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tokens.glassSurface,
        modifier = Modifier
            .width(208.dp)
            .height(108.dp)
            .border(1.dp, tokens.glassBorder.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .testTag("widget_screen_time_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = "Screen time",
                    tint = tokens.warningAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "SCREEN TIME",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${sessionMinutes}m / ${dailyLimitMinutes}m",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            LinearProgressIndicator(
                progress = { progress },
                color = if (progress > 0.85f) MaterialTheme.colorScheme.error else tokens.warningAccent,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun QuickControlsWidgetCard(
    onWifi: () -> Unit,
    onDisplay: () -> Unit,
    onSound: () -> Unit,
    onBluetooth: () -> Unit
) {
    val tokens = LocalVistaTokens.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tokens.glassSurface,
        modifier = Modifier
            .height(108.dp)
            .border(1.dp, tokens.glassBorder.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .testTag("widget_controls_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "QUICK CONTROLS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniControlPill(Icons.Rounded.Wifi, "Wi-Fi", onWifi)
                MiniControlPill(Icons.Rounded.DisplaySettings, "Display", onDisplay)
                MiniControlPill(Icons.Rounded.VolumeUp, "Sound", onSound)
                MiniControlPill(Icons.Rounded.Bluetooth, "BT", onBluetooth)
            }
        }
    }
}

@Composable
private fun MiniControlPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    TvFocusableSurface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        focusScale = 1.07f
    ) {
        Column(
            modifier = Modifier
                .width(56.dp)
                .height(56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
