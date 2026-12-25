package com.example.data

import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProfileType(val label: String) {
    ADULT("Adult"),
    KIDS("Kids"),
    GUEST("Guest");

    companion object {
        fun fromRaw(raw: String?): ProfileType =
            entries.firstOrNull { it.name == raw } ?: ADULT
    }
}

enum class CardDensity(val label: String, val heightMultiplier: Float) {
    COMPACT("Compact", 0.82f),
    STANDARD("Standard", 1.0f),
    CINEMA("Cinema", 1.22f);

    companion object {
        fun fromRaw(raw: String?): CardDensity =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class TileStyle(val label: String) {
    BANNER("Banner"),
    ROUNDED("Rounded Tile"),
    MINIMAL("Minimal");

    companion object {
        fun fromRaw(raw: String?): TileStyle =
            entries.firstOrNull { it.name == raw } ?: BANNER
    }
}

enum class ContentRating(val label: String, val rank: Int) {
    G("G", 1),
    PG("PG", 2),
    PG13("PG-13", 3),
    TV14("TV-14", 4),
    TVMA("TV-MA", 5);

    companion object {
        fun fromRaw(raw: String?): ContentRating =
            entries.firstOrNull { it.name == raw } ?: TVMA
    }
}

enum class WallpaperPreset(
    val id: String,
    val label: String,
    @DrawableRes val drawableRes: Int?
) {
    AURORA("AURORA", "Aurora Horizon", R.drawable.img_hero_aurora),
    SCIFI("SCIFI", "Orbital Ring", R.drawable.img_media_scifi),
    NATURE("NATURE", "Nordic Fjord", R.drawable.img_media_nature),
    URBAN("URBAN", "Midnight City", R.drawable.img_media_urban),
    MINIMAL("MINIMAL", "Clean Gradient", null);

    companion object {
        fun fromId(raw: String?): WallpaperPreset =
            entries.firstOrNull { it.id == raw } ?: AURORA
    }
}

enum class WidgetId(val label: String) {
    WEATHER("Weather"),
    PRAYER("Prayer Times"),
    CLOCK("Clock & Date"),
    SYSTEM("TV Status"),
    NOTE("Family Board"),
    TIME("Screen Time"),
    CONTROLS("Quick Controls");

    companion object {
        val defaultIds = listOf(
            WEATHER.name,
            PRAYER.name,
            CLOCK.name,
            SYSTEM.name,
            NOTE.name,
            CONTROLS.name
        )
    }
}

@Keep
@IgnoreExtraProperties
data class LauncherSettings(
    @DocumentId val id: String = "global",
    val userId: String = "",
    val activeProfileId: String = "primary",
    val parentalEnabled: Boolean = false,
    val parentalPinHash: String = "",
    val parentalPinSalt: String = "",
    val defaultClock24h: Boolean = false,
    val screensaverMinutes: Long = 15L,
    val quickSwitcherEnabled: Boolean = true,
    val ambientEffects: Boolean = true,
    val familyNote: String = "Movie night at 8 PM!",
    val weatherCity: String = "London",
    val weatherCountry: String = "UK",
    val tempUnitC: Boolean = true,
    val prayerMethod: Long = 2L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WeatherInfo(
    val city: String,
    val tempCelsius: Double,
    val feelsLikeCelsius: Double,
    val highCelsius: Double,
    val lowCelsius: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val isDaytime: Boolean,
    val conditionLabel: String
)

data class PrayerEntry(
    val name: String,
    val time24: String,
    val minutesFromMidnight: Int
)

data class PrayerTimesInfo(
    val city: String,
    val country: String,
    val hijriDate: String,
    val sunrise: String,
    val methodId: Int,
    val entries: List<PrayerEntry>
)

data class PrayerMethodOption(
    val id: Int,
    val shortName: String,
    val fullName: String
)

val PRAYER_METHODS = listOf(
    PrayerMethodOption(2, "ISNA", "Islamic Society of North America"),
    PrayerMethodOption(3, "MWL", "Muslim World League"),
    PrayerMethodOption(4, "Makkah", "Umm al-Qura University, Makkah"),
    PrayerMethodOption(5, "Egypt", "Egyptian General Authority"),
    PrayerMethodOption(1, "Karachi", "Univ. of Islamic Sciences, Karachi"),
    PrayerMethodOption(13, "Diyanet", "Diyanet İşleri Başkanlığı, Turkey")
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Living Room",
    val avatarColor: String = "#F59E0B",
    val avatarIcon: String = "tv",
    val profileType: String = ProfileType.ADULT.name,
    val themeId: String = "OBSIDIAN",
    val wallpaperId: String = WallpaperPreset.AURORA.id,
    val gridColumns: Long = 4L,
    val cardDensity: String = CardDensity.STANDARD.name,
    val tileStyle: String = TileStyle.BANNER.name,
    val maxRating: String = ContentRating.TVMA.name,
    val dailyLimitMinutes: Long = 240L,
    val showLabels: Boolean = true,
    val showContinueWatching: Boolean = true,
    val showWidgets: Boolean = true,
    val pinnedApps: List<String> = emptyList(),
    val blockedApps: List<String> = emptyList(),
    val recentApps: List<String> = emptyList(),
    val enabledWidgets: List<String> = WidgetId.defaultIds,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val gridColumnsInt: Int
        get() = gridColumns.toInt().coerceIn(3, 6)

    val dailyLimitInt: Int
        get() = dailyLimitMinutes.toInt().coerceIn(15, 720)
}

enum class AppCategory(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    MEDIA("Media"),
    GAMES("Games"),
    TOOLS("Tools")
}

data class InstalledApp(
    val packageName: String,
    val label: String,
    val category: AppCategory,
    val icon: Drawable?,
    val isLeanback: Boolean,
    val accentHex: Long
)

data class MediaShowcaseItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val meta: String,
    val rating: ContentRating,
    val category: String,
    @DrawableRes val imageRes: Int,
    val progress: Float
)

data class DeviceTelemetry(
    val storageUsedPercent: Float = 0f,
    val storageFreeLabel: String = "—",
    val ramUsedPercent: Float = 0f,
    val ramLabel: String = "—",
    val displayLabel: String = "—",
    val networkLabel: String = "Offline",
    val networkConnected: Boolean = false,
    val batteryPercent: Int? = null
)

data class LauncherCandidate(
    val packageName: String,
    val label: String,
    val isDefault: Boolean,
    val isSystemApp: Boolean,
    val isEnabled: Boolean,
    val isKnownStockTvLauncher: Boolean
)

data class TvInputSource(
    val inputId: String,
    val label: String,
    val typeLabel: String,
    val stateLabel: String,
    val isConnected: Boolean
)

data class AdbCommandItem(
    val title: String,
    val description: String,
    val command: String,
    val isRollback: Boolean = false
)

data class TvResourcesSnapshot(
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val ramFreeMb: Long = 0L,
    val ramUsedPercent: Float = 0f,
    val isLowMemory: Boolean = false,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val storageFreeGb: Float = 0f,
    val storageUsedPercent: Float = 0f,
    val resolutionLabel: String = "—",
    val refreshRateHz: Int = 60,
    val hdrLabels: List<String> = emptyList(),
    val isLeanbackDevice: Boolean = false,
    val networkLabel: String = "Offline",
    val networkConnected: Boolean = false,
    val isValidated: Boolean = false,
    val isMetered: Boolean = false,
    val downstreamMbps: Int = 0,
    val volumePercent: Int = 0,
    val audioMuted: Boolean = false,
    val outputDevices: List<String> = emptyList(),
    val deviceModel: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val uptimeLabel: String = "—",
    val tvInputs: List<TvInputSource> = emptyList(),
    val isVistaDefaultHome: Boolean = false,
    val currentDefaultHomeLabel: String = "Unknown",
    val currentDefaultHomePackage: String? = null,
    val otherLaunchers: List<LauncherCandidate> = emptyList(),
    val ownComponentName: String = ""
)

sealed interface CloudSyncState {
    data object Syncing : CloudSyncState
    data object Synced : CloudSyncState
    data class Error(val message: String) : CloudSyncState
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class NavTab(val label: String) {
    HOME("Home"),
    CUSTOMIZE("Customize"),
    SYSTEM("TV Setup"),
    PROFILES("Profiles"),
    PARENTAL("Parental")
}

enum class PinActionType {
    UNLOCK_APP,
    SWITCH_PROFILE,
    OPEN_PARENTAL_SETTINGS,
    VERIFY_TO_DISABLE
}

data class PendingPinChallenge(
    val actionType: PinActionType,
    val title: String,
    val subtitle: String,
    val targetPackage: String? = null,
    val targetProfileId: String? = null
)
