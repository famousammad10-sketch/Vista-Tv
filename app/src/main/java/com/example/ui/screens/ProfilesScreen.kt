package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ContentRating
import com.example.data.ProfileType
import com.example.data.UserProfile
import com.example.data.WallpaperPreset
import com.example.ui.components.ProfileAvatarCircle
import com.example.ui.components.TvFocusableSurface
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalVistaTokens
import com.example.ui.theme.TvThemePreset

private val PROFILE_SWATCHES = listOf(
    "#F59E0B", "#38BDF8", "#34D399", "#A78BFA", "#FB7185", "#2DD4BF"
)

private val PROFILE_ICONS = listOf("tv", "star", "kids", "movie", "person", "livetv")

@Composable
fun ProfilesScreen(
    profiles: List<UserProfile>,
    activeProfile: UserProfile,
    userEmail: String?,
    isCompact: Boolean,
    onSwitchProfile: (UserProfile) -> Unit,
    onCreateProfile: (
        name: String,
        avatarColor: String,
        avatarIcon: String,
        profileType: ProfileType,
        themePreset: TvThemePreset,
        wallpaperPreset: WallpaperPreset,
        gridColumns: Int,
        maxRating: ContentRating,
        dailyLimitMinutes: Int
    ) -> Unit,
    onUpdateProfileMeta: (profileId: String, name: String, profileType: ProfileType, avatarColor: String, avatarIcon: String) -> Unit,
    onDeleteProfile: (UserProfile) -> Unit,
    onSignOut: () -> Unit
) {
    val horizontalPad = if (isCompact) 16.dp else 24.dp
    val tokens = LocalVistaTokens.current

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<UserProfile?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profiles_screen"),
        contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Household Profiles",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Each profile saves its own theme, grid layout, pinned apps & rating cap.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("create_profile_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Profile")
                }
            }
        }

        items(profiles, key = { it.id }) { profile ->
            val isActive = profile.id == activeProfile.id
            TvFocusableSurface(
                onClick = { onSwitchProfile(profile) },
                containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                else tokens.glassSurface,
                borderWidth = if (isActive) 2.5.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_card_${profile.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ProfileAvatarCircle(
                        avatarColorHex = profile.avatarColor,
                        avatarIconKey = profile.avatarIcon,
                        contentDescription = profile.name,
                        sizeDp = 56
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Active profile",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "${ProfileType.fromRaw(profile.profileType).label}  •  ${TvThemePreset.fromId(profile.themeId).displayName}  •  ${profile.gridColumnsInt} cols  •  Max ${profile.maxRating}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { editingProfile = profile },
                        modifier = Modifier.testTag("edit_profile_${profile.id}")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit ${profile.name}")
                    }
                    if (profiles.size > 1) {
                        IconButton(
                            onClick = { onDeleteProfile(profile) },
                            modifier = Modifier.testTag("delete_profile_${profile.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete ${profile.name}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Account & Sign Out
        item {
            Spacer(modifier = Modifier.height(8.dp))
            SectionCard(icon = Icons.Rounded.Person, title = "Cloud Account") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userEmail ?: "Google Account Connected",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Real-time sync active across all devices signed in with this account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign out")
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ProfileEditorDialog(
            title = "Create TV Profile",
            initialName = "",
            initialType = ProfileType.ADULT,
            initialColor = PROFILE_SWATCHES.first(),
            initialIcon = PROFILE_ICONS.first(),
            onDismiss = { showCreateDialog = false },
            onSave = { name, type, color, icon ->
                onCreateProfile(
                    name,
                    color,
                    icon,
                    type,
                    if (type == ProfileType.KIDS) TvThemePreset.EMERALD else TvThemePreset.AURORA,
                    if (type == ProfileType.KIDS) WallpaperPreset.NATURE else WallpaperPreset.SCIFI,
                    if (type == ProfileType.KIDS) 3 else 4,
                    if (type == ProfileType.KIDS) ContentRating.PG else ContentRating.TVMA,
                    if (type == ProfileType.KIDS) 90 else 240
                )
                showCreateDialog = false
            }
        )
    }

    editingProfile?.let { target ->
        ProfileEditorDialog(
            title = "Edit Profile",
            initialName = target.name,
            initialType = ProfileType.fromRaw(target.profileType),
            initialColor = target.avatarColor,
            initialIcon = target.avatarIcon,
            onDismiss = { editingProfile = null },
            onSave = { name, type, color, icon ->
                onUpdateProfileMeta(target.id, name, type, color, icon)
                editingProfile = null
            }
        )
    }
}

@Composable
private fun ProfileEditorDialog(
    title: String,
    initialName: String,
    initialType: ProfileType,
    initialColor: String,
    initialIcon: String,
    onDismiss: () -> Unit,
    onSave: (name: String, type: ProfileType, color: String, icon: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedType by remember { mutableStateOf(initialType) }
    var selectedColor by remember { mutableStateOf(initialColor) }
    var selectedIcon by remember { mutableStateOf(initialIcon) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 40) name = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Profile Tier", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProfileType.entries.forEach { t ->
                            ChoicePill(
                                label = t.label,
                                selected = selectedType == t,
                                onClick = { selectedType = t }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Avatar Color", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PROFILE_SWATCHES.forEach { hex ->
                            val c = parseHexColor(hex)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { selectedColor = hex }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (selectedColor == hex) 3.dp else 0.dp,
                                            color = Color.White,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Avatar Icon", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PROFILE_ICONS.forEach { iconKey ->
                            val chosen = selectedIcon == iconKey
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (chosen) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { selectedIcon = iconKey }
                            ) {
                                ProfileAvatarCircle(
                                    avatarColorHex = selectedColor,
                                    avatarIconKey = iconKey,
                                    contentDescription = iconKey,
                                    sizeDp = 34
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), selectedType, selectedColor, selectedIcon) },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("profile_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
