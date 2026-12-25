package com.example.data

import android.app.ActivityManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Display
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Reads live TV/device hardware resources, installed HOME launchers, and TV passthrough inputs
 * using standard zero-root Android SDK APIs.
 */
class TvSystemRepository(context: Context) {
    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager

    suspend fun readTvResources(): TvResourcesSnapshot = withContext(Dispatchers.IO) {
        val ownPackage = appContext.packageName
        val ownComponent = "$ownPackage/com.example.MainActivity"

        // RAM telemetry
        var ramUsedMb = 0L
        var ramTotalMb = 0L
        var ramFreeMb = 0L
        var ramUsedPercent = 0f
        var isLowMemory = false
        try {
            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val memInfo = ActivityManager.MemoryInfo()
                am.getMemoryInfo(memInfo)
                ramTotalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
                ramFreeMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)
                ramUsedMb = (ramTotalMb - ramFreeMb).coerceAtLeast(0L)
                ramUsedPercent = (ramUsedMb.toFloat() / ramTotalMb.toFloat()).coerceIn(0f, 1f)
                isLowMemory = memInfo.lowMemory
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read memory info", e)
        }

        // Storage telemetry
        var storageUsedGb = 0f
        var storageTotalGb = 0f
        var storageFreeGb = 0f
        var storageUsedPercent = 0f
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.coerceAtLeast(1L)
            val free = stat.availableBytes.coerceAtLeast(0L)
            val gbDiv = (1024.0 * 1024.0 * 1024.0).toFloat()
            storageTotalGb = total / gbDiv
            storageFreeGb = free / gbDiv
            storageUsedGb = (total - free).coerceAtLeast(0L) / gbDiv
            storageUsedPercent = ((total - free).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read storage info", e)
        }

        // Display & HDR telemetry via DisplayManager
        var resolutionLabel = "—"
        var refreshRateHz = 60
        var hdrLabels = emptyList<String>()
        try {
            val dm = appContext.getSystemService(DisplayManager::class.java)
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                val mode = display.mode
                resolutionLabel = "${mode.physicalWidth} × ${mode.physicalHeight}"
                refreshRateHz = mode.refreshRate.roundToInt().coerceAtLeast(1)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    @Suppress("DEPRECATION")
                    val hdrTypes = display.hdrCapabilities?.supportedHdrTypes ?: IntArray(0)
                    hdrLabels = hdrTypes.toList().mapNotNull { hdrType ->
                        when (hdrType) {
                            Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
                            Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
                            Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
                            Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
                            else -> null
                        }
                    }.distinct()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read display info", e)
        }

        val isLeanbackDevice = try {
            pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        } catch (_: Exception) {
            false
        }

        // Network telemetry
        var networkConnected = false
        var networkLabel = "Offline"
        var isValidated = false
        var isMetered = false
        var downstreamMbps = 0
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val caps = cm?.getNetworkCapabilities(network)
            if (caps != null) {
                networkConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                isMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                downstreamMbps = (caps.linkDownstreamBandwidthKbps / 1000).coerceAtLeast(0)
                networkLabel = when {
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                    networkConnected -> "Online"
                    else -> "Offline"
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read network capabilities", e)
        }

        // Audio telemetry
        var volumePercent = 0
        var audioMuted = false
        var outputDevices = emptyList<String>()
        try {
            val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            if (audio != null) {
                val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
                volumePercent = ((curVol * 100f) / maxVol.toFloat()).roundToInt()
                audioMuted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    audio.isStreamMute(AudioManager.STREAM_MUSIC) || curVol == 0
                } else {
                    curVol == 0
                }
                outputDevices = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                    .mapNotNull { describeAudioDevice(it) }
                    .distinct()
                    .take(4)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read audio outputs", e)
        }

        // TV passthrough inputs (HDMI, Tuner, Composite, etc.)
        val tvInputs = readTvInputs()

        // Home launcher detection
        val (isDefault, defaultLabel, defaultPkg, otherLaunchers) = inspectHomeLaunchers(ownPackage)

        // Device details
        val manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.orEmpty()
        val deviceModel = listOf(manufacturer, model).filter { it.isNotBlank() }.joinToString(" ")
        val uptimeLabel = formatUptime(SystemClock.elapsedRealtime())

        TvResourcesSnapshot(
            ramUsedMb = ramUsedMb,
            ramTotalMb = ramTotalMb,
            ramFreeMb = ramFreeMb,
            ramUsedPercent = ramUsedPercent,
            isLowMemory = isLowMemory,
            storageUsedGb = storageUsedGb,
            storageTotalGb = storageTotalGb,
            storageFreeGb = storageFreeGb,
            storageUsedPercent = storageUsedPercent,
            resolutionLabel = resolutionLabel,
            refreshRateHz = refreshRateHz,
            hdrLabels = hdrLabels,
            isLeanbackDevice = isLeanbackDevice,
            networkLabel = networkLabel,
            networkConnected = networkConnected,
            isValidated = isValidated,
            isMetered = isMetered,
            downstreamMbps = downstreamMbps,
            volumePercent = volumePercent,
            audioMuted = audioMuted,
            outputDevices = outputDevices,
            deviceModel = deviceModel.ifBlank { "Android Device" },
            androidVersion = "Android ${Build.VERSION.RELEASE ?: ""}".trim(),
            sdkInt = Build.VERSION.SDK_INT,
            uptimeLabel = uptimeLabel,
            tvInputs = tvInputs,
            isVistaDefaultHome = isDefault,
            currentDefaultHomeLabel = defaultLabel,
            currentDefaultHomePackage = defaultPkg,
            otherLaunchers = otherLaunchers,
            ownComponentName = ownComponent
        )
    }

    private fun readTvInputs(): List<TvInputSource> {
        return try {
            val tvManager = appContext.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
                ?: return emptyList()
            tvManager.tvInputList
                .filter { it.isPassthroughInput || it.type == TvInputInfo.TYPE_TUNER }
                .map { info ->
                    val label = try {
                        info.loadLabel(appContext)?.toString()?.ifBlank { info.id } ?: info.id
                    } catch (_: Exception) {
                        info.id
                    }
                    val state = try {
                        tvManager.getInputState(info.id)
                    } catch (_: Exception) {
                        TvInputManager.INPUT_STATE_DISCONNECTED
                    }
                    val (stateLabel, connected) = when (state) {
                        TvInputManager.INPUT_STATE_CONNECTED -> "Connected" to true
                        TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> "Standby" to false
                        else -> "Disconnected" to false
                    }
                    val typeLabel = when (info.type) {
                        TvInputInfo.TYPE_HDMI -> "HDMI"
                        TvInputInfo.TYPE_TUNER -> "Tuner"
                        TvInputInfo.TYPE_COMPOSITE -> "AV"
                        TvInputInfo.TYPE_COMPONENT -> "Component"
                        TvInputInfo.TYPE_DISPLAY_PORT -> "DisplayPort"
                        TvInputInfo.TYPE_VGA -> "VGA"
                        TvInputInfo.TYPE_DVI -> "DVI"
                        else -> "Input"
                    }
                    TvInputSource(
                        inputId = info.id,
                        label = label,
                        typeLabel = typeLabel,
                        stateLabel = stateLabel,
                        isConnected = connected
                    )
                }
                .sortedWith(compareByDescending<TvInputSource> { it.isConnected }.thenBy { it.label })
        } catch (e: Exception) {
            Log.w(TAG, "TV inputs unavailable on this device", e)
            emptyList()
        }
    }

    private data class HomeInspection(
        val isVistaDefault: Boolean,
        val defaultLabel: String,
        val defaultPackage: String?,
        val others: List<LauncherCandidate>
    )

    private fun inspectHomeLaunchers(ownPackage: String): HomeInspection {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val roleHeld = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = appContext.getSystemService(RoleManager::class.java)
                roleManager?.isRoleAvailable(RoleManager.ROLE_HOME) == true &&
                    roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            } catch (_: Exception) {
                false
            }
        } else {
            false
        }

        val resolvedDefault = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        } catch (_: Exception) {
            null
        }
        val defaultPkg = resolvedDefault?.activityInfo?.packageName
        val defaultLabel = try {
            resolvedDefault?.loadLabel(pm)?.toString()?.ifBlank { defaultPkg ?: "System Default" }
                ?: if (roleHeld) "Vista TV" else "Not set"
        } catch (_: Exception) {
            defaultPkg ?: "System Default"
        }

        val isVistaDefault = roleHeld || defaultPkg == ownPackage

        val resolvedAll = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DISABLED_COMPONENTS.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DISABLED_COMPONENTS)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val seen = linkedMapOf<String, LauncherCandidate>()
        for (ri in resolvedAll) {
            val ai = ri.activityInfo ?: continue
            val pkg = ai.packageName ?: continue
            if (pkg == ownPackage || pkg == "android" || seen.containsKey(pkg)) continue
            val appInfo = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(pkg, 0)
                }
            } catch (_: Exception) {
                ai.applicationInfo
            }
            val label = try {
                ri.loadLabel(pm).toString().ifBlank { pkg }
            } catch (_: Exception) {
                pkg
            }
            val isSystem = appInfo != null &&
                ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0)
            val isEnabled = appInfo?.enabled ?: true
            seen[pkg] = LauncherCandidate(
                packageName = pkg,
                label = label,
                isDefault = pkg == defaultPkg,
                isSystemApp = isSystem,
                isEnabled = isEnabled,
                isKnownStockTvLauncher = pkg in KNOWN_STOCK_TV_LAUNCHERS
            )
        }

        // Also check explicitly queried stock TV launcher packages in case they are disabled
        for (knownPkg in KNOWN_STOCK_TV_LAUNCHERS) {
            if (seen.containsKey(knownPkg)) continue
            val appInfo = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(knownPkg, PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(knownPkg, 0)
                }
            } catch (_: Exception) {
                null
            } ?: continue
            val label = try {
                pm.getApplicationLabel(appInfo).toString().ifBlank { knownPkg }
            } catch (_: Exception) {
                knownPkg
            }
            seen[knownPkg] = LauncherCandidate(
                packageName = knownPkg,
                label = label,
                isDefault = knownPkg == defaultPkg,
                isSystemApp = true,
                isEnabled = appInfo.enabled,
                isKnownStockTvLauncher = true
            )
        }

        val sorted = seen.values.sortedWith(
            compareByDescending<LauncherCandidate> { it.isDefault }
                .thenByDescending { it.isKnownStockTvLauncher }
                .thenByDescending { it.isEnabled }
                .thenBy { it.label.lowercase() }
        )

        return HomeInspection(
            isVistaDefault = isVistaDefault,
            defaultLabel = if (isVistaDefault) "Vista TV" else defaultLabel,
            defaultPackage = if (isVistaDefault) ownPackage else defaultPkg,
            others = sorted
        )
    }

    fun buildDefaultHomeIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = appContext.getSystemService(RoleManager::class.java)
                if (roleManager != null &&
                    roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                    !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                ) {
                    return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                }
            } catch (e: Exception) {
                Log.w(TAG, "RoleManager home intent unavailable", e)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openHomeSettings(): Boolean = startSafe(Intent(Settings.ACTION_HOME_SETTINGS)) ||
        startSafe(Intent(Settings.ACTION_SETTINGS))

    fun openAppInfo(packageName: String): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        return startSafe(intent) || startSafe(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS))
    }

    fun openTvInput(inputId: String): Boolean {
        return try {
            val uri = TvContract.buildChannelUriForPassthroughInput(inputId)
            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to switch to TV input $inputId", e)
            false
        }
    }

    fun adjustVolume(delta: Int): Int? {
        return try {
            val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return null
            val direction = if (delta >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = audio.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
            ((cur * 100f) / max.toFloat()).roundToInt()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to adjust volume", e)
            null
        }
    }

    fun buildAdbCommands(stockPackage: String?): List<AdbCommandItem> {
        val targetPkg = stockPackage ?: "com.google.android.apps.tv.launcherx"
        val ownComponent = "${appContext.packageName}/com.example.MainActivity"
        return listOf(
            AdbCommandItem(
                title = "1. Set Vista TV as default Home",
                description = "Assigns Vista TV directly as the TV's home launcher.",
                command = "adb shell cmd package set-home-activity $ownComponent"
            ),
            AdbCommandItem(
                title = "2. Disable stock TV launcher",
                description = "Stops the stock launcher & frees RAM without uninstalling it.",
                command = "adb shell pm disable-user --user 0 $targetPkg"
            ),
            AdbCommandItem(
                title = "Restore stock launcher (Undo)",
                description = "Run this anytime to re-enable the original launcher.",
                command = "adb shell pm enable $targetPkg",
                isRollback = true
            )
        )
    }

    private fun startSafe(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start $intent", e)
            false
        }
    }

    private fun describeAudioDevice(device: AudioDeviceInfo): String? = when (device.type) {
        AudioDeviceInfo.TYPE_HDMI_ARC -> "HDMI ARC"
        AudioDeviceInfo.TYPE_HDMI_EARC -> "HDMI eARC"
        AudioDeviceInfo.TYPE_HDMI -> "HDMI Audio"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB Audio"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Headphones"
        AudioDeviceInfo.TYPE_LINE_DIGITAL -> "Optical / Digital"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "TV Speakers"
        else -> null
    }

    private fun formatUptime(elapsedMs: Long): String {
        val totalMinutes = (elapsedMs / 60_000L).coerceAtLeast(0L)
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val mins = totalMinutes % 60
        return when {
            days > 0 -> "${days}d ${hours}h"
            hours > 0 -> "${hours}h ${mins}m"
            else -> "${mins}m"
        }
    }

    companion object {
        private const val TAG = "TvSystemRepo"

        private val KNOWN_STOCK_TV_LAUNCHERS = setOf(
            "com.google.android.apps.tv.launcherx",
            "com.google.android.tvlauncher",
            "com.android.tv.launcher",
            "com.amazon.tv.launcher",
            "com.mitv.tvhome",
            "com.xiaomi.mitv.tvhome"
        )
    }
}
