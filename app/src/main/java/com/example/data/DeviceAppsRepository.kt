package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.Log
import android.view.Display
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class DeviceAppsRepository(private val context: Context) {
    private val appContext = context.applicationContext
    private val pm: PackageManager = appContext.packageManager

    suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val ownPackage = appContext.packageName
        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val mobileIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val leanbackResolved = queryActivitiesCompat(leanbackIntent)
        val leanbackPackages = leanbackResolved.mapNotNull { it.activityInfo?.packageName }.toSet()
        val mobileResolved = queryActivitiesCompat(mobileIntent)

        val seen = linkedMapOf<String, InstalledApp>()
        for (info in leanbackResolved + mobileResolved) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == ownPackage || seen.containsKey(pkg)) continue

            val label = try {
                info.loadLabel(pm).toString().ifBlank { pkg }
            } catch (_: Exception) {
                pkg
            }
            val icon = try {
                info.loadIcon(pm)
            } catch (_: Exception) {
                null
            }
            val appInfo = try {
                activityInfo.applicationInfo
            } catch (_: Exception) {
                null
            }
            val category = classifyApp(pkg, label, appInfo)
            val accent = pickAccentColor(pkg)
            seen[pkg] = InstalledApp(
                packageName = pkg,
                label = label,
                category = category,
                icon = icon,
                isLeanback = pkg in leanbackPackages,
                accentHex = accent
            )
        }

        seen.values.sortedWith(
            compareByDescending<InstalledApp> { it.isLeanback }
                .thenBy { it.label.lowercase() }
        )
    }

    private fun queryActivitiesCompat(intent: Intent) = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    } catch (e: Exception) {
        Log.w(TAG, "Unable to query activities for $intent", e)
        emptyList()
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val launchIntent = pm.getLeanbackLaunchIntentForPackage(packageName)
                ?: pm.getLaunchIntentForPackage(packageName)
                ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(launchIntent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Failed to launch $packageName", e)
            false
        }
    }

    fun openSystemSettings(action: String): Boolean {
        return try {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                appContext.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            } catch (e: Exception) {
                Log.w(TAG, "Failed to open settings $action", e)
                false
            }
        }
    }

    fun readTelemetry(): DeviceTelemetry {
        var usedPercent = 0f
        var freeLabel = "—"
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.coerceAtLeast(1L)
            val free = stat.availableBytes.coerceAtLeast(0L)
            usedPercent = ((total - free).toFloat() / total.toFloat()).coerceIn(0f, 1f)
            val freeGb = free / (1024.0 * 1024.0 * 1024.0)
            freeLabel = if (freeGb >= 10.0) {
                "${freeGb.toInt()} GB free"
            } else {
                String.format("%.1f GB free", freeGb)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read storage telemetry", e)
        }

        var networkConnected = false
        var networkLabel = "Offline"
        try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val caps = cm?.getNetworkCapabilities(network)
            if (caps != null) {
                networkConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                networkLabel = when {
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
                    networkConnected -> "Online"
                    else -> "Offline"
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read network telemetry", e)
        }

        var batteryPercent: Int? = null
        try {
            val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) {
                batteryPercent = ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
            }
        } catch (_: Exception) {
            // TVs typically have no battery sensor
        }

        var ramUsedPercent = 0f
        var ramLabel = "—"
        try {
            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val info = ActivityManager.MemoryInfo()
                am.getMemoryInfo(info)
                val totalMb = (info.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
                val usedMb = ((info.totalMem - info.availMem) / (1024L * 1024L)).coerceAtLeast(0L)
                ramUsedPercent = (usedMb.toFloat() / totalMb.toFloat()).coerceIn(0f, 1f)
                ramLabel = "${(ramUsedPercent * 100f).roundToInt()}% RAM"
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read RAM telemetry", e)
        }

        var displayLabel = "—"
        try {
            val dm = appContext.getSystemService(DisplayManager::class.java)
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                val mode = display.mode
                displayLabel = "${mode.physicalHeight}p • ${mode.refreshRate.roundToInt()}Hz"
            }
        } catch (_: Exception) {
            // Optional telemetry
        }

        return DeviceTelemetry(
            storageUsedPercent = usedPercent,
            storageFreeLabel = freeLabel,
            ramUsedPercent = ramUsedPercent,
            ramLabel = ramLabel,
            displayLabel = displayLabel,
            networkLabel = networkLabel,
            networkConnected = networkConnected,
            batteryPercent = batteryPercent
        )
    }

    fun curatedShowcase(): List<MediaShowcaseItem> = listOf(
        MediaShowcaseItem(
            id = "aurora_horizon",
            title = "Aurora Over Lofoten",
            subtitle = "Ambient 4K HDR showcase for your living room wall",
            meta = "4K HDR  •  Atmos  •  Ambient",
            rating = ContentRating.G,
            category = "Ambient",
            imageRes = R.drawable.img_hero_aurora,
            progress = 0.35f
        ),
        MediaShowcaseItem(
            id = "orbital_ring",
            title = "Meridian Station",
            subtitle = "Sci-fi anthology curated for widescreen cinema displays",
            meta = "Dolby Vision  •  Ep 4  •  52m",
            rating = ContentRating.PG13,
            category = "Sci-Fi",
            imageRes = R.drawable.img_media_scifi,
            progress = 0.68f
        ),
        MediaShowcaseItem(
            id = "nordic_fjord",
            title = "Silent Fjords",
            subtitle = "Slow cinema aerial documentary across western Norway",
            meta = "Nature  •  4K  •  1h 14m",
            rating = ContentRating.G,
            category = "Documentary",
            imageRes = R.drawable.img_media_nature,
            progress = 0.22f
        ),
        MediaShowcaseItem(
            id = "midnight_city",
            title = "Rain Above Shibuya",
            subtitle = "Late-night neo-noir soundscape & urban photography",
            meta = "TV-14  •  Cinema  •  44m",
            rating = ContentRating.TV14,
            category = "Drama",
            imageRes = R.drawable.img_media_urban,
            progress = 0.81f
        )
    )

    private fun classifyApp(pkg: String, label: String, appInfo: ApplicationInfo?): AppCategory {
        val hay = "$pkg $label".lowercase()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
            }
        }
        return when {
            listOf(
                "video", "youtube", "netflix", "prime", "disney", "hulu", "max",
                "spotify", "music", "tv", "media", "plex", "kodi", "twitch",
                "movie", "stream", "radio", "podcast", "gallery", "photo", "camera"
            ).any { it in hay } -> AppCategory.MEDIA
            listOf("game", "playgames", "arcade", "chess", "puzzle").any { it in hay } -> AppCategory.GAMES
            else -> AppCategory.TOOLS
        }
    }

    private fun pickAccentColor(pkg: String): Long {
        val palette = listOf(
            0xFF38BDF8L, 0xFFF59E0BL, 0xFF34D399L, 0xFFA78BFAL,
            0xFFFB7185L, 0xFF2DD4BFL, 0xFF60A5FAL, 0xFFFB923CL
        )
        val idx = (pkg.hashCode() and 0x7FFFFFFF) % palette.size
        return palette[idx]
    }

    private companion object {
        const val TAG = "DeviceAppsRepo"
    }
}
