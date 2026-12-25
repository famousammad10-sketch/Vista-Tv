package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthSessionManager
import com.example.data.DeviceAppsRepository
import com.example.data.LauncherRepository
import com.example.data.NavTab
import com.example.data.TvSystemRepository
import com.example.data.WeatherPrayerRepository
import com.example.ui.LauncherViewModel
import com.example.ui.components.BundledArtwork
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.QuickSwitcherOverlay
import com.example.ui.components.TvFocusableSurface
import com.example.ui.components.VistaTopBar
import com.example.ui.components.VoiceSearchOverlay
import com.example.ui.screens.AmbientScreensaverOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ParentalControlsScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.TvSystemScreen
import com.example.ui.theme.LocalVistaTokens
import com.example.ui.theme.TvThemePreset
import com.example.ui.theme.VistaTvTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VistaTvRootApp()
        }
    }
}

@Composable
private fun VistaTvRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var checkedSilentAuth by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            AuthSessionManager.trySilentSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onSignedIn = {
                    currentUser = Firebase.auth.currentUser
                    checkedSilentAuth = true
                },
                onNoSession = {
                    checkedSilentAuth = true
                }
            )
        }
    }

    val user = currentUser
    if (user == null) {
        VistaTvTheme(themePreset = TvThemePreset.OBSIDIAN) {
            if (!checkedSilentAuth) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                AuthScreen(onSignedIn = { currentUser = Firebase.auth.currentUser })
            }
        }
    } else {
        val uid = user.uid
        key(uid) {
            val viewModel: LauncherViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing"
                        }
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        LauncherViewModel(
                            repository = LauncherRepository(db),
                            deviceRepo = DeviceAppsRepository(app),
                            weatherPrayerRepo = WeatherPrayerRepository(),
                            tvSystemRepo = TvSystemRepository(app),
                            currentUserId = uid,
                            userDisplayName = user.displayName
                        )
                    }
                }
            )
            AuthenticatedLauncherShell(
                viewModel = viewModel,
                userEmail = user.email,
                onSignOut = {
                    AuthSessionManager.signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedLauncherShell(
    viewModel: LauncherViewModel,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val data by viewModel.homeState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val showSearch by viewModel.showSearchOverlay.collectAsStateWithLifecycle()
    val showQuickSwitcher by viewModel.showQuickSwitcher.collectAsStateWithLifecycle()
    val showScreensaver by viewModel.showScreensaver.collectAsStateWithLifecycle()
    val pinChallenge by viewModel.pinChallenge.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val highlightedMedia by viewModel.highlightedMedia.collectAsStateWithLifecycle()
    val clockEpoch by viewModel.clockEpoch.collectAsStateWithLifecycle()
    val sessionMinutes by viewModel.sessionMinutes.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val prayerState by viewModel.prayerState.collectAsStateWithLifecycle()
    val tvResources by viewModel.tvResources.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back from secondary tabs returns to Home
    BackHandler(enabled = selectedTab != NavTab.HOME && !showSearch && !showQuickSwitcher && !showScreensaver && pinChallenge == null) {
        viewModel.selectTab(NavTab.HOME)
    }

    val activeTheme = TvThemePreset.fromId(data.activeProfile.themeId)
    val clockText = remember(clockEpoch, data.settings.defaultClock24h) {
        viewModel.formatClock(clockEpoch, data.settings.defaultClock24h)
    }
    val dateText = remember(clockEpoch) { viewModel.formatDate(clockEpoch) }

    VistaTvTheme(themePreset = activeTheme) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                    )
                )
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyUp) {
                        when (event.key) {
                            Key.Search -> {
                                viewModel.openSearchOverlay()
                                true
                            }
                            Key.Menu -> {
                                if (data.settings.quickSwitcherEnabled) {
                                    viewModel.toggleQuickSwitcher()
                                    true
                                } else false
                            }
                            else -> false
                        }
                    } else false
                }
        ) {
            val isWide = maxWidth >= 700.dp
            val isCompact = !isWide

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWide) {
                        VistaNavigationRail(
                            selectedTab = selectedTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                        ) {
                            VistaTopBar(
                                activeProfile = data.activeProfile,
                                clockText = clockText,
                                syncState = syncState,
                                quickSwitcherEnabled = data.settings.quickSwitcherEnabled,
                                isCompact = isCompact,
                                onOpenVoiceSearch = viewModel::openSearchOverlay,
                                onOpenQuickSwitcher = viewModel::toggleQuickSwitcher,
                                onOpenProfiles = { viewModel.selectTab(NavTab.PROFILES) },
                                onSyncNow = viewModel::syncNow
                            )

                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (selectedTab) {
                                    NavTab.HOME -> HomeScreen(
                                        data = data,
                                        highlightedMedia = highlightedMedia,
                                        selectedCategory = selectedCategory,
                                        clockText = clockText,
                                        dateText = dateText,
                                        clockEpoch = clockEpoch,
                                        weatherState = weatherState,
                                        prayerState = prayerState,
                                        sessionMinutes = sessionMinutes,
                                        isCompact = isCompact,
                                        onSelectCategory = viewModel::selectCategory,
                                        onHighlightMedia = viewModel::highlightMedia,
                                        onLaunchApp = viewModel::requestLaunchApp,
                                        onTogglePinApp = viewModel::togglePinnedApp,
                                        onToggleBlockApp = viewModel::toggleBlockedApp,
                                        onOpenVoiceSearch = viewModel::openSearchOverlay,
                                        onOpenScreensaver = viewModel::openScreensaver,
                                        onSaveFamilyNote = viewModel::saveFamilyNote,
                                        onUpdateWeatherPrayerSettings = viewModel::updateWeatherAndPrayerSettings,
                                        onRefreshWeatherPrayer = { viewModel.refreshWeatherAndPrayer() },
                                        onSystemAction = viewModel::openSystemAction,
                                        onOpenTvSystem = { viewModel.selectTab(NavTab.SYSTEM) },
                                        onRefreshApps = viewModel::refreshDeviceApps
                                    )
                                    NavTab.CUSTOMIZE -> CustomizeScreen(
                                        activeProfile = data.activeProfile,
                                        installedApps = data.installedApps,
                                        isCompact = isCompact,
                                        onSelectTheme = viewModel::setTheme,
                                        onSelectWallpaper = viewModel::setWallpaper,
                                        onSetGridColumns = viewModel::setGridColumns,
                                        onSetCardDensity = viewModel::setCardDensity,
                                        onSetTileStyle = viewModel::setTileStyle,
                                        onSetShowLabels = viewModel::setShowLabels,
                                        onSetShowContinueWatching = viewModel::setShowContinueWatching,
                                        onSetShowWidgets = viewModel::setShowWidgets,
                                        onToggleWidget = viewModel::toggleWidget,
                                        onTogglePinApp = viewModel::togglePinnedApp
                                    )
                                    NavTab.SYSTEM -> TvSystemScreen(
                                        resources = tvResources,
                                        adbCommands = remember(tvResources.otherLaunchers) { viewModel.getAdbCommands() },
                                        buildDefaultHomeIntent = viewModel::buildDefaultHomeIntent,
                                        isCompact = isCompact,
                                        onRefresh = viewModel::refreshTvResources,
                                        onOpenHomeSettings = viewModel::openHomeSettings,
                                        onOpenAppInfo = viewModel::openAppInfo,
                                        onOpenTvInput = viewModel::openTvInput,
                                        onAdjustVolume = viewModel::adjustVolume,
                                        onSystemAction = viewModel::openSystemAction,
                                        onShowMessage = viewModel::showMessage
                                    )
                                    NavTab.PROFILES -> ProfilesScreen(
                                        profiles = data.profiles,
                                        activeProfile = data.activeProfile,
                                        userEmail = userEmail,
                                        isCompact = isCompact,
                                        onSwitchProfile = viewModel::requestSwitchProfile,
                                        onCreateProfile = viewModel::createProfile,
                                        onUpdateProfileMeta = viewModel::updateProfileMeta,
                                        onDeleteProfile = viewModel::deleteProfile,
                                        onSignOut = onSignOut
                                    )
                                    NavTab.PARENTAL -> ParentalControlsScreen(
                                        settings = data.settings,
                                        activeProfile = data.activeProfile,
                                        installedApps = data.installedApps,
                                        isCompact = isCompact,
                                        onToggleParentalEnabled = viewModel::toggleParentalEnabled,
                                        onSavePin = viewModel::saveParentalPin,
                                        onSetMaxRating = viewModel::setMaxRating,
                                        onSetDailyLimit = viewModel::setDailyLimitMinutes,
                                        onToggleBlockApp = viewModel::toggleBlockedApp,
                                        onSetClock24h = viewModel::setClock24h,
                                        onSetQuickSwitcherEnabled = viewModel::setQuickSwitcherEnabled,
                                        onSetAmbientEffects = viewModel::setAmbientEffects,
                                        onSetScreensaverMinutes = viewModel::setScreensaverMinutes
                                    )
                                }
                            }
                        }

                        // Compact floating bottom navigation bar respecting system nav bar insets
                        if (isCompact) {
                            VistaBottomNavBar(
                                selectedTab = selectedTab,
                                onSelectTab = viewModel::selectTab,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Voice & Text Search Overlay
            AnimatedVisibility(visible = showSearch, enter = fadeIn(), exit = fadeOut()) {
                VoiceSearchOverlay(
                    query = searchQuery,
                    installedApps = data.installedApps,
                    showcaseItems = data.showcaseItems,
                    onQueryChange = viewModel::updateSearchQuery,
                    onLaunchApp = viewModel::requestLaunchApp,
                    onSelectShowcase = viewModel::highlightMedia,
                    onDismiss = viewModel::closeSearchOverlay
                )
            }

            // Quick App Switcher Overlay
            AnimatedVisibility(visible = showQuickSwitcher, enter = fadeIn(), exit = fadeOut()) {
                QuickSwitcherOverlay(
                    profiles = data.profiles,
                    activeProfile = data.activeProfile,
                    installedApps = data.installedApps,
                    onLaunchApp = viewModel::requestLaunchApp,
                    onSwitchProfile = viewModel::requestSwitchProfile,
                    onSystemAction = viewModel::openSystemAction,
                    onOpenScreensaver = viewModel::openScreensaver,
                    onDismiss = viewModel::closeQuickSwitcher
                )
            }

            // Ambient Screensaver Overlay
            AnimatedVisibility(visible = showScreensaver, enter = fadeIn(), exit = fadeOut()) {
                AmbientScreensaverOverlay(
                    clockText = clockText,
                    dateText = dateText,
                    familyNote = data.settings.familyNote,
                    onDismiss = viewModel::dismissScreensaver
                )
            }

            // Parental PIN Challenge Dialog
            pinChallenge?.let { challenge ->
                ParentalPinDialog(
                    title = challenge.title,
                    subtitle = challenge.subtitle,
                    errorMessage = pinError,
                    onSubmitPin = viewModel::submitPin,
                    onDismiss = viewModel::dismissPinChallenge
                )
            }
        }
    }
}

private fun navIcon(tab: NavTab, selected: Boolean): ImageVector = when (tab) {
    NavTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    NavTab.CUSTOMIZE -> if (selected) Icons.Rounded.DashboardCustomize else Icons.Outlined.DashboardCustomize
    NavTab.SYSTEM -> if (selected) Icons.Rounded.Tv else Icons.Outlined.Tv
    NavTab.PROFILES -> if (selected) Icons.Rounded.People else Icons.Outlined.People
    NavTab.PARENTAL -> if (selected) Icons.Rounded.Shield else Icons.Outlined.Shield
}

private fun NavTab.compactLabel(): String = when (this) {
    NavTab.HOME -> "Home"
    NavTab.CUSTOMIZE -> "Themes"
    NavTab.SYSTEM -> "TV"
    NavTab.PROFILES -> "Profiles"
    NavTab.PARENTAL -> "Safety"
}

@Composable
private fun VistaNavigationRail(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        header = {
            Spacer(modifier = Modifier.height(10.dp))
            BundledArtwork(
                resId = R.drawable.img_vista_icon,
                contentDescription = "Vista TV",
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.height(10.dp))
        },
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .width(82.dp)
    ) {
        Spacer(modifier = Modifier.weight(1f))
        NavTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = navIcon(tab, selected),
                        contentDescription = tab.label
                    )
                },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun VistaBottomNavBar(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalVistaTokens.current
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = tokens.glassSurface,
        tonalElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, tokens.glassBorder, RoundedCornerShape(26.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                TvFocusableSurface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                    focusedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    borderWidth = 1.5.dp,
                    focusScale = 1.03f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bottom_tab_${tab.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = navIcon(tab, selected),
                            contentDescription = tab.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = tab.compactLabel(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
