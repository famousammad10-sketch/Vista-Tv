package com.example.ui.components

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InstalledApp
import com.example.data.UserProfile
import com.example.ui.theme.LocalVistaTokens

@Composable
fun QuickSwitcherOverlay(
    profiles: List<UserProfile>,
    activeProfile: UserProfile,
    installedApps: List<InstalledApp>,
    onLaunchApp: (InstalledApp) -> Unit,
    onSwitchProfile: (UserProfile) -> Unit,
    onSystemAction: (action: String, label: String) -> Unit,
    onOpenScreensaver: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val recentApps = remember(installedApps, activeProfile.recentApps) {
        val byPkg = installedApps.associateBy { it.packageName }
        val fromHistory = activeProfile.recentApps.mapNotNull { byPkg[it] }
        if (fromHistory.isNotEmpty()) fromHistory else installedApps.take(6)
    }
    val tokens = LocalVistaTokens.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(onClick = onDismiss)
            .safeDrawingPadding()
            .padding(20.dp)
            .testTag("quick_switcher_overlay"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 8.dp,
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Quick App Switcher",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_quick_switcher_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close quick switcher")
                    }
                }

                // Recent Apps Strip
                Text(
                    text = if (activeProfile.recentApps.isNotEmpty()) "Recently Opened" else "Suggested Apps",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (recentApps.isEmpty()) {
                    Text(
                        text = "No launchable apps detected on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentApps, key = { it.packageName }) { app ->
                            TvFocusableSurface(
                                onClick = { onLaunchApp(app) },
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .width(136.dp)
                                    .height(106.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    AppIconBadge(app = app, modifier = Modifier.size(44.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Instant Profile Switcher
                Text(
                    text = "Switch Profile",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(profiles, key = { it.id }) { profile ->
                        val isActive = profile.id == activeProfile.id
                        TvFocusableSurface(
                            onClick = { onSwitchProfile(profile) },
                            shape = RoundedCornerShape(50),
                            containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer else tokens.glassSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ProfileAvatarCircle(
                                    avatarColorHex = profile.avatarColor,
                                    avatarIconKey = profile.avatarIcon,
                                    contentDescription = profile.name,
                                    sizeDp = 32
                                )
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // System Shortcuts
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        SwitcherActionChip(Icons.Rounded.Wifi, "Wi-Fi") {
                            onSystemAction(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi")
                        }
                    }
                    item {
                        SwitcherActionChip(Icons.Rounded.DisplaySettings, "Display") {
                            onSystemAction(Settings.ACTION_DISPLAY_SETTINGS, "Display")
                        }
                    }
                    item {
                        SwitcherActionChip(Icons.Rounded.VolumeUp, "Audio") {
                            onSystemAction(Settings.ACTION_SOUND_SETTINGS, "Audio")
                        }
                    }
                    item {
                        SwitcherActionChip(Icons.Rounded.Bluetooth, "Bluetooth") {
                            onSystemAction(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth")
                        }
                    }
                    item {
                        SwitcherActionChip(Icons.Rounded.NightsStay, "Ambient") {
                            onOpenScreensaver()
                        }
                    }
                    item {
                        SwitcherActionChip(Icons.Rounded.Settings, "TV Settings") {
                            onSystemAction(Settings.ACTION_SETTINGS, "TV Settings")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitcherActionChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    TvFocusableSurface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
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
