package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdbCommandItem
import com.example.data.AppCategory
import com.example.data.CardDensity
import com.example.data.CloudSyncState
import com.example.data.ContentRating
import com.example.data.DeviceAppsRepository
import com.example.data.DeviceTelemetry
import com.example.data.InstalledApp
import com.example.data.LauncherRepository
import com.example.data.LauncherSettings
import com.example.data.MediaShowcaseItem
import com.example.data.NavTab
import com.example.data.PendingPinChallenge
import com.example.data.PinActionType
import com.example.data.PinSecurity
import com.example.data.PrayerTimesInfo
import com.example.data.ProfileType
import com.example.data.TileStyle
import com.example.data.TvResourcesSnapshot
import com.example.data.TvSystemRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WallpaperPreset
import com.example.data.WeatherInfo
import com.example.data.WeatherPrayerRepository
import com.example.data.WidgetId
import com.example.ui.theme.TvThemePreset
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LauncherHomeData(
    val settings: LauncherSettings,
    val profiles: List<UserProfile>,
    val activeProfile: UserProfile,
    val installedApps: List<InstalledApp>,
    val showcaseItems: List<MediaShowcaseItem>,
    val telemetry: DeviceTelemetry
)

class LauncherViewModel(
    private val repository: LauncherRepository,
    private val deviceRepo: DeviceAppsRepository,
    private val weatherPrayerRepo: WeatherPrayerRepository,
    private val tvSystemRepo: TvSystemRepository,
    private val currentUserId: String,
    private val userDisplayName: String?
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(NavTab.HOME)
    val selectedTab: StateFlow<NavTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow(AppCategory.ALL)
    val selectedCategory: StateFlow<AppCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _showSearchOverlay = MutableStateFlow(false)
    val showSearchOverlay: StateFlow<Boolean> = _showSearchOverlay.asStateFlow()

    private val _showQuickSwitcher = MutableStateFlow(false)
    val showQuickSwitcher: StateFlow<Boolean> = _showQuickSwitcher.asStateFlow()

    private val _showScreensaver = MutableStateFlow(false)
    val showScreensaver: StateFlow<Boolean> = _showScreensaver.asStateFlow()

    private val _parentalUnlockedForSession = MutableStateFlow(false)
    val parentalUnlockedForSession: StateFlow<Boolean> = _parentalUnlockedForSession.asStateFlow()

    private val _pinChallenge = MutableStateFlow<PendingPinChallenge?>(null)
    val pinChallenge: StateFlow<PendingPinChallenge?> = _pinChallenge.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _syncState = MutableStateFlow<CloudSyncState>(CloudSyncState.Syncing)
    val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val _telemetry = MutableStateFlow(deviceRepo.readTelemetry())
    private val _clockEpoch = MutableStateFlow(System.currentTimeMillis())
    val clockEpoch: StateFlow<Long> = _clockEpoch.asStateFlow()

    private val _sessionMinutes = MutableStateFlow(0)
    val sessionMinutes: StateFlow<Int> = _sessionMinutes.asStateFlow()

    private val _weatherState = MutableStateFlow<UiState<WeatherInfo>>(UiState.Loading)
    val weatherState: StateFlow<UiState<WeatherInfo>> = _weatherState.asStateFlow()

    private val _prayerState = MutableStateFlow<UiState<PrayerTimesInfo>>(UiState.Loading)
    val prayerState: StateFlow<UiState<PrayerTimesInfo>> = _prayerState.asStateFlow()

    private val _tvResources = MutableStateFlow(TvResourcesSnapshot())
    val tvResources: StateFlow<TvResourcesSnapshot> = _tvResources.asStateFlow()

    private var lastLoadedLocationKey: String = ""

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val showcaseItems = deviceRepo.curatedShowcase()

    private val _highlightedMedia = MutableStateFlow(showcaseItems.first())
    val highlightedMedia: StateFlow<MediaShowcaseItem> = _highlightedMedia.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val settingsFlow = repository.observeSettings(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Settings stream failed", root)
            _syncState.value = CloudSyncState.Error(root.message ?: "Settings sync error")
            _errorBanner.value = root.message ?: "Unable to sync settings."
            emit(null)
        }

    private val profilesFlow = repository.observeProfiles(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Profiles stream failed", root)
            _syncState.value = CloudSyncState.Error(root.message ?: "Profiles sync error")
            _errorBanner.value = root.message ?: "Unable to sync profiles."
            emit(emptyList())
        }

    val homeState: StateFlow<LauncherHomeData> = combine(
        settingsFlow,
        profilesFlow,
        _installedApps,
        _telemetry
    ) { settingsOrNull, profilesList, apps, telemetry ->
        val settings = settingsOrNull ?: LauncherSettings(userId = currentUserId)
        val fallbackProfile = UserProfile(
            id = "primary",
            userId = currentUserId,
            name = userDisplayName?.trim()?.take(40)?.ifBlank { "Living Room" } ?: "Living Room"
        )
        val safeProfiles = if (profilesList.isEmpty()) listOf(fallbackProfile) else profilesList
        val active = safeProfiles.firstOrNull { it.id == settings.activeProfileId }
            ?: safeProfiles.first()
        if (settingsOrNull != null && profilesList.isNotEmpty() && _syncState.value !is CloudSyncState.Error) {
            _syncState.value = CloudSyncState.Synced
        }
        val maxRank = ContentRating.fromRaw(active.maxRating).rank
        val filteredShowcase = showcaseItems.filter { it.rating.rank <= maxRank }
            .ifEmpty { showcaseItems.take(1) }
        LauncherHomeData(
            settings = settings,
            profiles = safeProfiles,
            activeProfile = active,
            installedApps = apps,
            showcaseItems = filteredShowcase,
            telemetry = telemetry
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = LauncherHomeData(
            settings = LauncherSettings(userId = currentUserId),
            profiles = listOf(UserProfile(id = "primary", userId = currentUserId)),
            activeProfile = UserProfile(id = "primary", userId = currentUserId),
            installedApps = emptyList(),
            showcaseItems = showcaseItems,
            telemetry = DeviceTelemetry()
        )
    )

    init {
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Syncing
            val initResult = repository.ensureInitialData(currentUserId, userDisplayName)
            initResult.onSuccess {
                _syncState.value = CloudSyncState.Synced
                _errorBanner.value = null
            }.onFailure { err ->
                _syncState.value = CloudSyncState.Error(err.message ?: "Cloud setup failed")
                _errorBanner.value = err.message ?: "Cloud sync temporarily unavailable."
            }
        }
        refreshDeviceApps()
        refreshTvResources()
        observeWeatherPrayerConfig()
        startClockAndTelemetryLoop()
    }

    private fun observeWeatherPrayerConfig() {
        viewModelScope.launch {
            homeState.collect { data ->
                val city = data.settings.weatherCity.ifBlank { "London" }
                val country = data.settings.weatherCountry.ifBlank { "UK" }
                val method = data.settings.prayerMethod.toInt().coerceIn(0, 15)
                val key = "$city|$country|$method"
                if (key != lastLoadedLocationKey) {
                    lastLoadedLocationKey = key
                    refreshWeatherAndPrayer(city, country, method)
                }
            }
        }
    }

    fun refreshWeatherAndPrayer(
        city: String = homeState.value.settings.weatherCity.ifBlank { "London" },
        country: String = homeState.value.settings.weatherCountry.ifBlank { "UK" },
        methodId: Int = homeState.value.settings.prayerMethod.toInt().coerceIn(0, 15)
    ) {
        viewModelScope.launch {
            _weatherState.value = UiState.Loading
            weatherPrayerRepo.fetchWeather(city)
                .onSuccess { _weatherState.value = UiState.Success(it) }
                .onFailure { err ->
                    _weatherState.value = UiState.Error(err.message ?: "Weather unavailable")
                }
        }
        viewModelScope.launch {
            _prayerState.value = UiState.Loading
            weatherPrayerRepo.fetchPrayerTimes(city, country, methodId)
                .onSuccess { _prayerState.value = UiState.Success(it) }
                .onFailure { err ->
                    _prayerState.value = UiState.Error(err.message ?: "Prayer times unavailable")
                }
        }
    }

    fun updateWeatherAndPrayerSettings(
        city: String,
        country: String,
        tempUnitC: Boolean,
        prayerMethod: Int
    ) {
        val cleanCity = city.trim().take(80).ifBlank { "London" }
        val cleanCountry = country.trim().take(80).ifBlank { "UK" }
        val safeMethod = prayerMethod.coerceIn(0, 15)
        lastLoadedLocationKey = "$cleanCity|$cleanCountry|$safeMethod"
        mutateSettings(
            mapOf(
                "weatherCity" to cleanCity,
                "weatherCountry" to cleanCountry,
                "tempUnitC" to tempUnitC,
                "prayerMethod" to safeMethod.toLong()
            )
        ) {
            _messages.tryEmit("Updated location to $cleanCity")
        }
        refreshWeatherAndPrayer(cleanCity, cleanCountry, safeMethod)
    }

    private fun startClockAndTelemetryLoop() {
        viewModelScope.launch {
            var tickCount = 0
            while (true) {
                delay(1000L)
                _clockEpoch.value = System.currentTimeMillis()
                tickCount++
                if (tickCount % 15 == 0) {
                    _telemetry.value = deviceRepo.readTelemetry()
                    _tvResources.value = tvSystemRepo.readTvResources()
                }
                if (tickCount % 60 == 0) {
                    _sessionMinutes.value += 1
                }
            }
        }
    }

    fun refreshDeviceApps() {
        viewModelScope.launch {
            _installedApps.value = deviceRepo.loadInstalledApps()
            _telemetry.value = deviceRepo.readTelemetry()
        }
    }

    fun refreshTvResources() {
        viewModelScope.launch {
            _tvResources.value = tvSystemRepo.readTvResources()
        }
    }

    fun buildDefaultHomeIntent() = tvSystemRepo.buildDefaultHomeIntent()

    fun getAdbCommands(): List<AdbCommandItem> {
        val stockPkg = _tvResources.value.otherLaunchers
            .firstOrNull { it.isKnownStockTvLauncher && it.isEnabled }?.packageName
            ?: _tvResources.value.otherLaunchers.firstOrNull { it.isDefault }?.packageName
            ?: _tvResources.value.otherLaunchers.firstOrNull()?.packageName
        return tvSystemRepo.buildAdbCommands(stockPkg)
    }

    fun openHomeSettings() {
        if (!tvSystemRepo.openHomeSettings()) {
            _messages.tryEmit("Home settings unavailable on this device")
        }
    }

    fun openAppInfo(packageName: String) {
        if (!tvSystemRepo.openAppInfo(packageName)) {
            _messages.tryEmit("Unable to open App Info")
        }
    }

    fun openTvInput(inputId: String) {
        if (!tvSystemRepo.openTvInput(inputId)) {
            _messages.tryEmit("Unable to switch TV input")
        }
    }

    fun adjustVolume(delta: Int) {
        val updated = tvSystemRepo.adjustVolume(delta)
        if (updated != null) {
            _tvResources.value = _tvResources.value.copy(
                volumePercent = updated,
                audioMuted = updated == 0
            )
        }
    }

    fun showMessage(text: String) {
        _messages.tryEmit(text)
    }

    fun syncNow() {
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Syncing
            _errorBanner.value = null
            val res = repository.ensureInitialData(currentUserId, userDisplayName)
            refreshDeviceApps()
            res.onSuccess {
                _syncState.value = CloudSyncState.Synced
                _messages.tryEmit("Cloud settings & profiles synced")
            }.onFailure { err ->
                _syncState.value = CloudSyncState.Error(err.message ?: "Sync failed")
                _messages.tryEmit("Sync error: ${err.message ?: "Try again"}")
            }
        }
    }

    fun selectTab(tab: NavTab) {
        val current = homeState.value
        val requiresPin = tab == NavTab.PARENTAL &&
            current.settings.parentalEnabled &&
            current.settings.parentalPinHash.isNotBlank() &&
            !_parentalUnlockedForSession.value
        if (requiresPin) {
            _pinError.value = null
            _pinChallenge.value = PendingPinChallenge(
                actionType = PinActionType.OPEN_PARENTAL_SETTINGS,
                title = "Parental Controls Locked",
                subtitle = "Enter your 4-digit PIN to modify restrictions."
            )
            return
        }
        _selectedTab.value = tab
    }

    fun selectCategory(category: AppCategory) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openSearchOverlay() {
        _showQuickSwitcher.value = false
        _showSearchOverlay.value = true
    }

    fun closeSearchOverlay() {
        _showSearchOverlay.value = false
    }

    fun toggleQuickSwitcher() {
        _showSearchOverlay.value = false
        _showQuickSwitcher.value = !_showQuickSwitcher.value
    }

    fun closeQuickSwitcher() {
        _showQuickSwitcher.value = false
    }

    fun openScreensaver() {
        _showQuickSwitcher.value = false
        _showSearchOverlay.value = false
        _showScreensaver.value = true
    }

    fun dismissScreensaver() {
        _showScreensaver.value = false
    }

    fun highlightMedia(item: MediaShowcaseItem) {
        _highlightedMedia.value = item
    }

    fun dismissPinChallenge() {
        _pinChallenge.value = null
        _pinError.value = null
    }

    fun submitPin(pin: String) {
        val challenge = _pinChallenge.value ?: return
        val settings = homeState.value.settings
        val ok = PinSecurity.verifyPin(
            candidate = pin,
            salt = settings.parentalPinSalt,
            expectedHash = settings.parentalPinHash
        )
        if (!ok) {
            _pinError.value = "Incorrect PIN. Please try again."
            return
        }
        _pinChallenge.value = null
        _pinError.value = null
        when (challenge.actionType) {
            PinActionType.OPEN_PARENTAL_SETTINGS -> {
                _parentalUnlockedForSession.value = true
                _selectedTab.value = NavTab.PARENTAL
            }
            PinActionType.UNLOCK_APP -> {
                challenge.targetPackage?.let { launchAppInternal(it) }
            }
            PinActionType.SWITCH_PROFILE -> {
                challenge.targetProfileId?.let { switchProfileInternal(it) }
            }
            PinActionType.VERIFY_TO_DISABLE -> {
                _parentalUnlockedForSession.value = true
                mutateSettings(mapOf("parentalEnabled" to false)) {
                    _messages.tryEmit("Parental controls turned off")
                }
            }
        }
    }

    fun requestLaunchApp(app: InstalledApp) {
        val data = homeState.value
        val active = data.activeProfile
        val blocked = app.packageName in active.blockedApps
        val pinRequired = data.settings.parentalEnabled &&
            data.settings.parentalPinHash.isNotBlank() &&
            blocked
        if (pinRequired) {
            _pinError.value = null
            _pinChallenge.value = PendingPinChallenge(
                actionType = PinActionType.UNLOCK_APP,
                title = "Restricted App",
                subtitle = "Enter your PIN to open ${app.label}.",
                targetPackage = app.packageName
            )
            return
        }
        if (blocked && data.settings.parentalEnabled) {
            _messages.tryEmit("${app.label} is blocked for ${active.name}")
            return
        }
        launchAppInternal(app.packageName)
    }

    private fun launchAppInternal(packageName: String) {
        val launched = deviceRepo.launchApp(packageName)
        if (!launched) {
            _messages.tryEmit("Unable to launch app on this device")
            return
        }
        _showQuickSwitcher.value = false
        _showSearchOverlay.value = false
        val active = homeState.value.activeProfile
        val updatedRecent = (listOf(packageName) + active.recentApps.filter { it != packageName }).take(12)
        mutateActiveProfile(mapOf("recentApps" to updatedRecent))
    }

    fun openSystemAction(action: String, label: String) {
        val ok = deviceRepo.openSystemSettings(action)
        if (!ok) {
            _messages.tryEmit("Could not open $label")
        }
    }

    fun requestSwitchProfile(profile: UserProfile) {
        val data = homeState.value
        val currentIsRestricted = ProfileType.fromRaw(data.activeProfile.profileType) == ProfileType.KIDS
        val targetIsAdult = ProfileType.fromRaw(profile.profileType) == ProfileType.ADULT
        val gate = currentIsRestricted &&
            targetIsAdult &&
            data.settings.parentalEnabled &&
            data.settings.parentalPinHash.isNotBlank() &&
            !_parentalUnlockedForSession.value
        if (gate) {
            _pinError.value = null
            _pinChallenge.value = PendingPinChallenge(
                actionType = PinActionType.SWITCH_PROFILE,
                title = "Switch to ${profile.name}",
                subtitle = "Enter parental PIN to exit Kids mode.",
                targetProfileId = profile.id
            )
            return
        }
        switchProfileInternal(profile.id)
    }

    private fun switchProfileInternal(profileId: String) {
        _parentalUnlockedForSession.value = false
        _showQuickSwitcher.value = false
        mutateSettings(mapOf("activeProfileId" to profileId)) {
            val targetName = homeState.value.profiles.firstOrNull { it.id == profileId }?.name ?: "profile"
            _messages.tryEmit("Switched to $targetName")
        }
    }

    fun createProfile(
        name: String,
        avatarColor: String,
        avatarIcon: String,
        profileType: ProfileType,
        themePreset: TvThemePreset,
        wallpaperPreset: WallpaperPreset,
        gridColumns: Int,
        maxRating: ContentRating,
        dailyLimitMinutes: Int
    ) {
        val clean = name.trim()
        if (clean.isEmpty() || clean.length > 40) {
            _messages.tryEmit("Profile name must be 1 to 40 characters.")
            return
        }
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Syncing
            val res = repository.createProfile(
                name = clean,
                avatarColor = avatarColor,
                avatarIcon = avatarIcon,
                profileType = profileType,
                themeId = themePreset.id,
                wallpaperId = wallpaperPreset.id,
                gridColumns = gridColumns,
                maxRating = maxRating,
                dailyLimitMinutes = dailyLimitMinutes
            )
            res.onSuccess { newId ->
                _syncState.value = CloudSyncState.Synced
                repository.updateSettings(mapOf("activeProfileId" to newId))
                _messages.tryEmit("Created profile \"$clean\"")
            }.onFailure { err ->
                _syncState.value = CloudSyncState.Error(err.message ?: "Create failed")
                _messages.tryEmit(err.message ?: "Failed to create profile")
            }
        }
    }

    fun updateProfileMeta(
        profileId: String,
        name: String,
        profileType: ProfileType,
        avatarColor: String,
        avatarIcon: String
    ) {
        val clean = name.trim()
        if (clean.isEmpty() || clean.length > 40) {
            _messages.tryEmit("Profile name must be 1 to 40 characters.")
            return
        }
        mutateProfileById(
            profileId,
            mapOf(
                "name" to clean,
                "profileType" to profileType.name,
                "avatarColor" to avatarColor,
                "avatarIcon" to avatarIcon
            )
        ) {
            _messages.tryEmit("Updated profile \"$clean\"")
        }
    }

    fun deleteProfile(profile: UserProfile) {
        val all = homeState.value.profiles
        if (all.size <= 1) {
            _messages.tryEmit("At least one profile must remain.")
            return
        }
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Syncing
            val res = repository.deleteProfile(profile.id)
            res.onSuccess {
                _syncState.value = CloudSyncState.Synced
                if (homeState.value.activeProfile.id == profile.id) {
                    val fallback = all.firstOrNull { it.id != profile.id }?.id
                    if (fallback != null) {
                        repository.updateSettings(mapOf("activeProfileId" to fallback))
                    }
                }
                _messages.tryEmit("Deleted profile \"${profile.name}\"")
            }.onFailure { err ->
                _syncState.value = CloudSyncState.Error(err.message ?: "Delete failed")
                _messages.tryEmit(err.message ?: "Failed to delete profile")
            }
        }
    }

    fun setTheme(preset: TvThemePreset) = mutateActiveProfile(mapOf("themeId" to preset.id))
    fun setWallpaper(preset: WallpaperPreset) = mutateActiveProfile(mapOf("wallpaperId" to preset.id))
    fun setGridColumns(cols: Int) = mutateActiveProfile(mapOf("gridColumns" to cols.coerceIn(3, 6).toLong()))
    fun setCardDensity(density: CardDensity) = mutateActiveProfile(mapOf("cardDensity" to density.name))
    fun setTileStyle(style: TileStyle) = mutateActiveProfile(mapOf("tileStyle" to style.name))
    fun setShowLabels(show: Boolean) = mutateActiveProfile(mapOf("showLabels" to show))
    fun setShowContinueWatching(show: Boolean) = mutateActiveProfile(mapOf("showContinueWatching" to show))
    fun setShowWidgets(show: Boolean) = mutateActiveProfile(mapOf("showWidgets" to show))

    fun toggleWidget(widgetId: WidgetId) {
        val current = homeState.value.activeProfile.enabledWidgets
        val updated = if (widgetId.name in current) {
            current.filter { it != widgetId.name }
        } else {
            (current + widgetId.name).take(8)
        }
        mutateActiveProfile(mapOf("enabledWidgets" to updated))
    }

    fun togglePinnedApp(packageName: String) {
        val current = homeState.value.activeProfile.pinnedApps
        val updated = if (packageName in current) {
            current.filter { it != packageName }
        } else {
            if (current.size >= 24) {
                _messages.tryEmit("Maximum 24 pinned apps reached.")
                return
            }
            current + packageName
        }
        mutateActiveProfile(mapOf("pinnedApps" to updated))
    }

    fun toggleBlockedApp(packageName: String) {
        val current = homeState.value.activeProfile.blockedApps
        val updated = if (packageName in current) {
            current.filter { it != packageName }
        } else {
            if (current.size >= 50) {
                _messages.tryEmit("Maximum 50 blocked apps reached.")
                return
            }
            current + packageName
        }
        mutateActiveProfile(mapOf("blockedApps" to updated))
    }

    fun setMaxRating(rating: ContentRating) = mutateActiveProfile(mapOf("maxRating" to rating.name))
    fun setDailyLimitMinutes(minutes: Int) =
        mutateActiveProfile(mapOf("dailyLimitMinutes" to minutes.coerceIn(15, 720).toLong()))

    fun saveParentalPin(newPin: String) {
        if (!PinSecurity.isValidPinFormat(newPin)) {
            _messages.tryEmit("PIN must be exactly 4 digits.")
            return
        }
        val salt = PinSecurity.generateSalt()
        val hash = PinSecurity.hashPin(newPin, salt)
        _parentalUnlockedForSession.value = true
        mutateSettings(
            mapOf(
                "parentalPinSalt" to salt,
                "parentalPinHash" to hash,
                "parentalEnabled" to true
            )
        ) {
            _messages.tryEmit("Parental PIN saved & lock enabled")
        }
    }

    fun toggleParentalEnabled(enabled: Boolean) {
        val settings = homeState.value.settings
        if (enabled && settings.parentalPinHash.isBlank()) {
            _messages.tryEmit("Set a 4-digit PIN first to enable parental lock.")
            return
        }
        if (!enabled && settings.parentalPinHash.isNotBlank() && !_parentalUnlockedForSession.value) {
            _pinError.value = null
            _pinChallenge.value = PendingPinChallenge(
                actionType = PinActionType.VERIFY_TO_DISABLE,
                title = "Disable Parental Lock",
                subtitle = "Enter your current 4-digit PIN to confirm."
            )
            return
        }
        mutateSettings(mapOf("parentalEnabled" to enabled)) {
            _messages.tryEmit(if (enabled) "Parental controls enabled" else "Parental controls disabled")
        }
    }

    fun setClock24h(use24h: Boolean) = mutateSettings(mapOf("defaultClock24h" to use24h))
    fun setQuickSwitcherEnabled(enabled: Boolean) = mutateSettings(mapOf("quickSwitcherEnabled" to enabled))
    fun setAmbientEffects(enabled: Boolean) = mutateSettings(mapOf("ambientEffects" to enabled))
    fun setScreensaverMinutes(minutes: Int) =
        mutateSettings(mapOf("screensaverMinutes" to minutes.coerceIn(1, 120).toLong()))

    fun saveFamilyNote(note: String) {
        val clean = note.trim().take(240)
        mutateSettings(mapOf("familyNote" to clean)) {
            _messages.tryEmit("Family board updated & synced")
        }
    }

    private fun mutateActiveProfile(updates: Map<String, Any>, onDone: (() -> Unit)? = null) {
        mutateProfileById(homeState.value.activeProfile.id, updates, onDone)
    }

    private fun mutateProfileById(
        profileId: String,
        updates: Map<String, Any>,
        onDone: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Syncing
            val res = repository.updateProfile(profileId, updates)
            res.onSuccess {
                _syncState.value = CloudSyncState.Synced
                onDone?.invoke()
            }.onFailure { err ->
                _syncState.value = CloudSyncState.Error(err.message ?: "Update failed")
                _messages.tryEmit(err.message ?: "Unable to sync profile changes")
            }
        }
    }

    private fun mutateSettings(updates: Map<String, Any>, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            _syncState.value = CloudSyncState.Syncing
            val res = repository.updateSettings(updates)
            res.onSuccess {
                _syncState.value = CloudSyncState.Synced
                onDone?.invoke()
            }.onFailure { err ->
                _syncState.value = CloudSyncState.Error(err.message ?: "Update failed")
                _messages.tryEmit(err.message ?: "Unable to sync settings")
            }
        }
    }

    fun formatClock(epochMillis: Long, use24h: Boolean): String {
        val pattern = if (use24h) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochMillis))
    }

    fun formatDate(epochMillis: Long): String =
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(epochMillis))

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "LauncherVM"
    }
}
