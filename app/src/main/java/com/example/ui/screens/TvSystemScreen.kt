package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsInputHdmi
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdbCommandItem
import com.example.data.LauncherCandidate
import com.example.data.TvInputSource
import com.example.data.TvResourcesSnapshot
import com.example.ui.components.TvFocusableSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVistaTokens
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvSystemScreen(
    resources: TvResourcesSnapshot,
    adbCommands: List<AdbCommandItem>,
    buildDefaultHomeIntent: () -> Intent,
    isCompact: Boolean,
    onRefresh: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onOpenTvInput: (String) -> Unit,
    onAdjustVolume: (Int) -> Unit,
    onSystemAction: (action: String, label: String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalVistaTokens.current
    val horizontalPad = if (isCompact) 16.dp else 24.dp

    val defaultHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefresh()
    }

    fun copyToClipboard(label: String, text: String) {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText(label, text))
        onShowMessage("Copied $label to clipboard")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tv_system_screen"),
        contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "TV Setup & Resources",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Set Vista TV as default home, disable the stock launcher, and monitor live hardware data.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        onRefresh()
                        onShowMessage("Refreshed live TV data")
                    },
                    modifier = Modifier.testTag("refresh_tv_resources_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh TV resources",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Default Home & Stock Launcher Control
        item {
            SectionCard(icon = Icons.Rounded.Home, title = "Default Home & Stock Launcher") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Status banner
                    val statusColor = if (resources.isVistaDefaultHome) tokens.successAccent else tokens.warningAccent
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = statusColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (resources.isVistaDefaultHome) Icons.Rounded.CheckCircle
                                else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (resources.isVistaDefaultHome) {
                                        "Vista TV is your active Home launcher"
                                    } else {
                                        "Stock launcher active: ${resources.currentDefaultHomeLabel}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (resources.isVistaDefaultHome) {
                                        "Pressing the Home button on your remote returns directly here."
                                    } else {
                                        "Set Vista TV as default Home, then disable the stock launcher below to reclaim RAM."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Action buttons
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                try {
                                    defaultHomeLauncher.launch(buildDefaultHomeIntent())
                                } catch (_: Exception) {
                                    onOpenHomeSettings()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("set_default_home_button")
                        ) {
                            Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (resources.isVistaDefaultHome) "Manage Default Home" else "Set as Default Home")
                        }
                        OutlinedButton(
                            onClick = onOpenHomeSettings,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("open_home_settings_button")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Home Settings")
                        }
                    }

                    // Detected Launchers List
                    if (resources.otherLaunchers.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Detected Launchers (${resources.otherLaunchers.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            resources.otherLaunchers.forEach { launcher ->
                                LauncherRow(
                                    launcher = launcher,
                                    onOpenAppInfo = { onOpenAppInfo(launcher.packageName) }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "No competing launchers detected on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // ADB / Stock Disable Commands (for locked Google TV / Android TV devices)
        item {
            SectionCard(icon = Icons.Rounded.Terminal, title = "Disable Stock Launcher (ADB)") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Android blocks apps from silently disabling system launchers. On TVs where the Disable button is greyed out in App Info, run these exact commands once over ADB from a PC or phone shell.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    adbCommands.forEach { item ->
                        AdbCommandCard(
                            item = item,
                            onCopy = { copyToClipboard(item.title, item.command) }
                        )
                    }
                    TextButton(
                        onClick = { onSystemAction(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "Developer Options") },
                        modifier = Modifier.testTag("open_dev_options_button")
                    ) {
                        Icon(Icons.Rounded.DeveloperMode, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Developer Options for ADB Debugging")
                    }
                }
            }
        }

        // Live TV Resources: RAM & Storage
        item {
            SectionCard(icon = Icons.Rounded.Memory, title = "Live TV Resources") {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // RAM Meter
                    val ramTint = when {
                        resources.isLowMemory || resources.ramUsedPercent > 0.85f -> MaterialTheme.colorScheme.error
                        resources.ramUsedPercent > 0.7f -> tokens.warningAccent
                        else -> tokens.successAccent
                    }
                    ResourceMeterRow(
                        icon = Icons.Rounded.Memory,
                        title = "System Memory (RAM)",
                        valueText = if (resources.ramTotalMb > 0) {
                            "${resources.ramUsedMb} / ${resources.ramTotalMb} MB"
                        } else "Unavailable",
                        detailText = if (resources.isLowMemory) {
                            "Low memory pressure — disabling stock launcher helps free RAM"
                        } else {
                            "${resources.ramFreeMb} MB available"
                        },
                        progress = resources.ramUsedPercent,
                        tint = ramTint
                    )

                    // Storage Meter
                    val storageTint = if (resources.storageUsedPercent > 0.88f) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.secondary
                    ResourceMeterRow(
                        icon = Icons.Rounded.Storage,
                        title = "Internal Storage",
                        valueText = if (resources.storageTotalGb > 0f) {
                            String.format("%.1f / %.1f GB", resources.storageUsedGb, resources.storageTotalGb)
                        } else "Unavailable",
                        detailText = String.format("%.1f GB free", resources.storageFreeGb),
                        progress = resources.storageUsedPercent,
                        tint = storageTint
                    )

                    // Key hardware spec chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecPill(label = "Display", value = "${resources.resolutionLabel} @ ${resources.refreshRateHz} Hz")
                        SpecPill(
                            label = "Mode",
                            value = if (resources.isLeanbackDevice) "Android TV" else "Handheld / Tablet"
                        )
                        SpecPill(label = "OS", value = "${resources.androidVersion} (API ${resources.sdkInt})")
                        SpecPill(label = "Uptime", value = resources.uptimeLabel)
                        SpecPill(label = "Model", value = resources.deviceModel)
                        resources.hdrLabels.forEach { hdr ->
                            SpecPill(label = "HDR", value = hdr)
                        }
                    }

                    // Network & Audio bar
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, tokens.glassBorder.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Wifi,
                                        contentDescription = "Network",
                                        tint = if (resources.networkConnected) tokens.successAccent else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = resources.networkLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = buildString {
                                                if (resources.downstreamMbps > 0) append("~${resources.downstreamMbps} Mbps")
                                                else append(if (resources.networkConnected) "Connected" else "No active link")
                                                if (resources.isValidated) append(" • Verified")
                                                if (resources.isMetered) append(" • Metered")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { onAdjustVolume(-1) },
                                        modifier = Modifier.testTag("volume_down_button")
                                    ) {
                                        Icon(Icons.Rounded.VolumeDown, contentDescription = "Volume down")
                                    }
                                    Text(
                                        text = if (resources.audioMuted) "Mute" else "${resources.volumePercent}%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = { onAdjustVolume(1) },
                                        modifier = Modifier.testTag("volume_up_button")
                                    ) {
                                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Volume up")
                                    }
                                }
                            }
                            if (resources.outputDevices.isNotEmpty()) {
                                Text(
                                    text = "Audio outputs: ${resources.outputDevices.joinToString(" • ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live TV Inputs (HDMI, Tuner, AV)
        item {
            SectionCard(icon = Icons.Rounded.SettingsInputHdmi, title = "TV & HDMI Inputs") {
                if (resources.tvInputs.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "No HDMI or Tuner passthrough inputs reported by this device. On Android TV hardware, connected sources appear here for one-tap switching.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        resources.tvInputs.forEach { input ->
                            TvInputRow(
                                input = input,
                                onSwitch = { onOpenTvInput(input.inputId) }
                            )
                        }
                    }
                }
            }
        }

        // Quick System Settings Hub
        item {
            SectionCard(icon = Icons.Rounded.Apps, title = "System Controls") {
                val actions = listOf(
                    Triple(Icons.Rounded.DisplaySettings, "Display", Settings.ACTION_DISPLAY_SETTINGS),
                    Triple(Icons.Rounded.VolumeUp, "Sound", Settings.ACTION_SOUND_SETTINGS),
                    Triple(Icons.Rounded.Wifi, "Network", Settings.ACTION_WIFI_SETTINGS),
                    Triple(Icons.Rounded.Storage, "Storage", Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
                    Triple(Icons.Rounded.Apps, "All Apps", Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
                    Triple(Icons.Rounded.AccessibilityNew, "Access.", Settings.ACTION_ACCESSIBILITY_SETTINGS),
                    Triple(Icons.Rounded.Code, "Dev Opts", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
                    Triple(Icons.Rounded.Info, "About", Settings.ACTION_DEVICE_INFO_SETTINGS)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    actions.forEach { (icon, label, action) ->
                        TvFocusableSurface(
                            onClick = { onSystemAction(action, label) },
                            shape = RoundedCornerShape(14.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusScale = 1.05f,
                            modifier = Modifier.testTag("system_shortcut_${label.lowercase().replace(" ", "_").replace(".", "")}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LauncherRow(
    launcher: LauncherCandidate,
    onOpenAppInfo: () -> Unit
) {
    val tokens = LocalVistaTokens.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, tokens.glassBorder.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (launcher.isEnabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tv,
                    contentDescription = null,
                    tint = if (launcher.isEnabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = launcher.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = launcher.packageName,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniTag(
                        text = if (launcher.isEnabled) "Enabled" else "Disabled",
                        tint = if (launcher.isEnabled) tokens.warningAccent else tokens.successAccent
                    )
                    if (launcher.isDefault) {
                        MiniTag(text = "Default", tint = MaterialTheme.colorScheme.primary)
                    }
                    if (launcher.isKnownStockTvLauncher) {
                        MiniTag(text = "Stock TV", tint = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            OutlinedButton(
                onClick = onOpenAppInfo,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("launcher_app_info_${launcher.packageName}")
            ) {
                Text(if (launcher.isEnabled) "Disable" else "Manage", maxLines = 1)
            }
        }
    }
}

@Composable
private fun AdbCommandCard(
    item: AdbCommandItem,
    onCopy: () -> Unit
) {
    val tokens = LocalVistaTokens.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (item.isRollback) tokens.successAccent.copy(alpha = 0.35f)
                else tokens.glassBorder.copy(alpha = 0.4f),
                RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (item.isRollback) tokens.successAccent else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("copy_adb_${item.title.take(12).lowercase().replace(" ", "_")}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy command",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = item.command,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ResourceMeterRow(
    icon: ImageVector,
    title: String,
    valueText: String,
    detailText: String,
    progress: Float,
    tint: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                text = if (valueText == "Unavailable") valueText
                else "$valueText (${(progress * 100f).roundToInt()}%)",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                color = tint
            )
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = tint,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
        Text(
            text = detailText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SpecPill(label: String, value: String) {
    val tokens = LocalVistaTokens.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.border(1.dp, tokens.glassBorder.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniTag(text: String, tint: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.16f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
private fun TvInputRow(
    input: TvInputSource,
    onSwitch: () -> Unit
) {
    val tokens = LocalVistaTokens.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, tokens.glassBorder.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SettingsInputHdmi,
                contentDescription = input.typeLabel,
                tint = if (input.isConnected) tokens.successAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = input.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${input.typeLabel} • ${input.stateLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (input.isConnected) tokens.successAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onSwitch,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("tv_input_${input.inputId}")
            ) {
                Text("Switch")
            }
        }
    }
}
