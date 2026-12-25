package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ContentRating
import com.example.data.InstalledApp
import com.example.data.LauncherSettings
import com.example.data.UserProfile
import com.example.ui.components.AppIconBadge
import com.example.ui.theme.LocalVistaTokens
import kotlin.math.roundToInt

@Composable
fun ParentalControlsScreen(
    settings: LauncherSettings,
    activeProfile: UserProfile,
    installedApps: List<InstalledApp>,
    isCompact: Boolean,
    onToggleParentalEnabled: (Boolean) -> Unit,
    onSavePin: (String) -> Unit,
    onSetMaxRating: (ContentRating) -> Unit,
    onSetDailyLimit: (Int) -> Unit,
    onToggleBlockApp: (String) -> Unit,
    onSetClock24h: (Boolean) -> Unit,
    onSetQuickSwitcherEnabled: (Boolean) -> Unit,
    onSetAmbientEffects: (Boolean) -> Unit,
    onSetScreensaverMinutes: (Int) -> Unit
) {
    val horizontalPad = if (isCompact) 16.dp else 24.dp
    val tokens = LocalVistaTokens.current
    val currentRating = ContentRating.fromRaw(activeProfile.maxRating)

    var newPin by remember { mutableStateOf("") }
    var limitSlider by remember(activeProfile.dailyLimitInt) {
        mutableStateOf(activeProfile.dailyLimitInt.toFloat())
    }
    var screensaverSlider by remember(settings.screensaverMinutes) {
        mutableStateOf(settings.screensaverMinutes.toFloat())
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("parental_controls_screen"),
        contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Parental Controls & TV Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Protect \"${activeProfile.name}\" with a hashed PIN, rating caps, and app locks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // PIN & Lock Status
        item {
            SectionCard(icon = Icons.Rounded.Lock, title = "Parental PIN Lock") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ToggleSettingRow(
                        label = "Enforce Parental Lock",
                        subtitle = if (settings.parentalPinHash.isBlank()) {
                            "Set a 4-digit PIN below to activate lock protection."
                        } else {
                            "PIN protects blocked apps, Kids mode exit & these settings."
                        },
                        checked = settings.parentalEnabled,
                        onCheckedChange = onToggleParentalEnabled
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { input ->
                                if (input.length <= 4 && input.all { it.isDigit() }) newPin = input
                            },
                            label = {
                                Text(if (settings.parentalPinHash.isBlank()) "Create 4-digit PIN" else "Change PIN")
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("parental_pin_input")
                        )
                        Button(
                            onClick = {
                                onSavePin(newPin)
                                newPin = ""
                            },
                            enabled = newPin.length == 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("save_pin_button")
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save PIN")
                        }
                    }
                }
            }
        }

        // Content Rating & Daily Screen Time
        item {
            SectionCard(icon = Icons.Rounded.Schedule, title = "Content & Screen Time") {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OptionRow(label = "Max Content Rating (${activeProfile.name})") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ContentRating.entries.forEach { rating ->
                                ChoicePill(
                                    label = rating.label,
                                    selected = currentRating == rating,
                                    onClick = { onSetMaxRating(rating) },
                                    testTag = "rating_${rating.name.lowercase()}"
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Daily Screen Time Limit", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${limitSlider.roundToInt()} min",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = limitSlider,
                            onValueChange = { limitSlider = it },
                            onValueChangeFinished = { onSetDailyLimit(limitSlider.roundToInt()) },
                            valueRange = 15f..720f
                        )
                    }
                }
            }
        }

        // Blocked Apps Manager
        if (installedApps.isNotEmpty()) {
            item {
                SectionCard(icon = Icons.Rounded.Block, title = "Restricted Apps (${activeProfile.blockedApps.size})") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        installedApps.take(18).forEach { app ->
                            val isBlocked = app.packageName in activeProfile.blockedApps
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
                                            text = if (isBlocked) "Requires PIN to open" else "Allowed",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isBlocked) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    ChoicePill(
                                        label = if (isBlocked) "Blocked" else "Allow",
                                        selected = isBlocked,
                                        onClick = { onToggleBlockApp(app.packageName) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Global Launcher Preferences
        item {
            SectionCard(icon = Icons.Rounded.Settings, title = "Launcher Preferences") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ToggleSettingRow(
                        label = "24-Hour Clock",
                        subtitle = "Show time as 14:30 instead of 2:30 PM",
                        checked = settings.defaultClock24h,
                        onCheckedChange = onSetClock24h
                    )
                    ToggleSettingRow(
                        label = "Quick App Switcher",
                        subtitle = "Enable overlay button & Menu key switcher",
                        checked = settings.quickSwitcherEnabled,
                        onCheckedChange = onSetQuickSwitcherEnabled
                    )
                    ToggleSettingRow(
                        label = "Ambient Motion Effects",
                        subtitle = "Crossfade hero wallpaper when browsing showcase cards",
                        checked = settings.ambientEffects,
                        onCheckedChange = onSetAmbientEffects
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Ambient Screensaver Timeout", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${screensaverSlider.roundToInt()} min",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = screensaverSlider,
                            onValueChange = { screensaverSlider = it },
                            onValueChangeFinished = { onSetScreensaverMinutes(screensaverSlider.roundToInt()) },
                            valueRange = 1f..120f
                        )
                    }
                }
            }
        }
    }
}
