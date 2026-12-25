package com.example.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar

/**
 * Fetches real live weather from Open-Meteo and daily Islamic prayer times from Aladhan.
 * Both APIs are public and require no API keys.
 */
class WeatherPrayerRepository {

    suspend fun fetchWeather(city: String): Result<WeatherInfo> = withContext(Dispatchers.IO) {
        val cleanCity = city.trim().ifBlank { "London" }
        try {
            val encoded = URLEncoder.encode(cleanCity, "UTF-8")
            val geoJson = httpGetJson(
                "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
            )
            val results = geoJson.optJSONArray("results")
            if (results == null || results.length() == 0) {
                return@withContext Result.failure(IllegalArgumentException("City \"$cleanCity\" not found"))
            }
            val place = results.getJSONObject(0)
            val lat = place.getDouble("latitude")
            val lon = place.getDouble("longitude")
            val resolvedName = place.optString("name", cleanCity)

            val forecastUrl = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,apparent_temperature,relative_humidity_2m,is_day,weather_code,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min" +
                "&timezone=auto&forecast_days=1"
            val forecast = httpGetJson(forecastUrl)
            val current = forecast.getJSONObject("current")
            val daily = forecast.getJSONObject("daily")
            val code = current.optInt("weather_code", 0)
            val isDay = current.optInt("is_day", 1) == 1

            Result.success(
                WeatherInfo(
                    city = resolvedName,
                    tempCelsius = current.optDouble("temperature_2m", 0.0),
                    feelsLikeCelsius = current.optDouble("apparent_temperature", 0.0),
                    highCelsius = daily.optJSONArray("temperature_2m_max")?.optDouble(0) ?: 0.0,
                    lowCelsius = daily.optJSONArray("temperature_2m_min")?.optDouble(0) ?: 0.0,
                    humidityPercent = current.optInt("relative_humidity_2m", 0),
                    windKmh = current.optDouble("wind_speed_10m", 0.0),
                    weatherCode = code,
                    isDaytime = isDay,
                    conditionLabel = decodeWmoWeather(code)
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Weather fetch failed for $cleanCity", e)
            Result.failure(e)
        }
    }

    suspend fun fetchPrayerTimes(
        city: String,
        country: String,
        methodId: Int
    ): Result<PrayerTimesInfo> = withContext(Dispatchers.IO) {
        val cleanCity = city.trim().ifBlank { "London" }
        val cleanCountry = country.trim().ifBlank { "UK" }
        try {
            val encCity = URLEncoder.encode(cleanCity, "UTF-8")
            val encCountry = URLEncoder.encode(cleanCountry, "UTF-8")
            val safeMethod = methodId.coerceIn(0, 15)
            val url = "https://api.aladhan.com/v1/timingsByCity?city=$encCity&country=$encCountry&method=$safeMethod"
            val root = httpGetJson(url)
            val data = root.getJSONObject("data")
            val timings = data.getJSONObject("timings")
            val dateObj = data.optJSONObject("date")
            val hijriObj = dateObj?.optJSONObject("hijri")
            val hijriLabel = if (hijriObj != null) {
                val day = hijriObj.optString("day", "")
                val month = hijriObj.optJSONObject("month")?.optString("en", "") ?: ""
                val year = hijriObj.optString("year", "")
                "$day $month $year".trim()
            } else {
                ""
            }

            val prayers = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").map { name ->
                val raw = cleanTime(timings.optString(name, "00:00"))
                PrayerEntry(
                    name = name,
                    time24 = raw,
                    minutesFromMidnight = toMinutes(raw)
                )
            }
            val sunrise = cleanTime(timings.optString("Sunrise", "--:--"))

            Result.success(
                PrayerTimesInfo(
                    city = cleanCity,
                    country = cleanCountry,
                    hijriDate = hijriLabel,
                    sunrise = sunrise,
                    methodId = safeMethod,
                    entries = prayers
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Prayer times fetch failed for $cleanCity, $cleanCountry", e)
            Result.failure(e)
        }
    }

    private fun httpGetJson(urlString: String): JSONObject {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            return JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }

    private fun cleanTime(raw: String): String = raw.substringBefore(" ").trim().take(5)

    private fun toMinutes(hhmm: String): Int {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    private fun decodeWmoWeather(code: Int): String = when (code) {
        0 -> "Clear"
        1 -> "Mostly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        85, 86 -> "Snow Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Fair"
    }

    companion object {
        private const val TAG = "WeatherPrayerRepo"

        fun findNextPrayer(info: PrayerTimesInfo, nowMillis: Long): Pair<PrayerEntry, Int>? {
            if (info.entries.isEmpty()) return null
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val upcoming = info.entries.firstOrNull { it.minutesFromMidnight > currentMinutes }
            return if (upcoming != null) {
                upcoming to (upcoming.minutesFromMidnight - currentMinutes)
            } else {
                val fajrTomorrow = info.entries.first()
                fajrTomorrow to ((24 * 60 - currentMinutes) + fajrTomorrow.minutesFromMidnight)
            }
        }

        fun formatCountdown(minutes: Int): String {
            val h = minutes / 60
            val m = minutes % 60
            return when {
                h > 0 && m > 0 -> "in ${h}h ${m}m"
                h > 0 -> "in ${h}h"
                else -> "in ${m}m"
            }
        }

        fun formatPrayerTime(time24: String, use24h: Boolean): String {
            if (use24h) return time24
            val parts = time24.split(":")
            val h24 = parts.getOrNull(0)?.toIntOrNull() ?: return time24
            val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
            val amPm = if (h24 >= 12) "PM" else "AM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            return String.format("%d:%02d %s", h12, min, amPm)
        }
    }
}
