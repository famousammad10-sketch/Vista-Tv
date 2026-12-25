package com.example

import com.example.data.ContentRating
import com.example.data.PinSecurity
import com.example.data.PrayerEntry
import com.example.data.PrayerTimesInfo
import com.example.data.WeatherPrayerRepository
import com.example.ui.theme.TvThemePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class VistaTvLogicTest {

    @Test
    fun pinSecurity_hashesAndVerifiesCorrectly() {
        assertTrue(PinSecurity.isValidPinFormat("1234"))
        assertFalse(PinSecurity.isValidPinFormat("12"))
        assertFalse(PinSecurity.isValidPinFormat("abcd"))

        val salt = PinSecurity.generateSalt()
        val hash = PinSecurity.hashPin("4829", salt)
        assertTrue(PinSecurity.verifyPin("4829", salt, hash))
        assertFalse(PinSecurity.verifyPin("0000", salt, hash))
    }

    @Test
    fun prayerFormatting_andNextPrayerCalculation() {
        assertEquals("5:15 AM", WeatherPrayerRepository.formatPrayerTime("05:15", use24h = false))
        assertEquals("12:05 PM", WeatherPrayerRepository.formatPrayerTime("12:05", use24h = false))
        assertEquals("19:45", WeatherPrayerRepository.formatPrayerTime("19:45", use24h = true))
        assertEquals("7:45 PM", WeatherPrayerRepository.formatPrayerTime("19:45", use24h = false))
        assertEquals("in 1h 20m", WeatherPrayerRepository.formatCountdown(80))
        assertEquals("in 2h", WeatherPrayerRepository.formatCountdown(120))
        assertEquals("in 25m", WeatherPrayerRepository.formatCountdown(25))

        val info = PrayerTimesInfo(
            city = "London",
            country = "UK",
            hijriDate = "",
            sunrise = "06:30",
            methodId = 2,
            entries = listOf(
                PrayerEntry("Fajr", "05:00", 300),
                PrayerEntry("Dhuhr", "12:15", 735),
                PrayerEntry("Asr", "15:30", 930),
                PrayerEntry("Maghrib", "18:00", 1080),
                PrayerEntry("Isha", "19:30", 1170)
            )
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 0)
        }
        val next = WeatherPrayerRepository.findNextPrayer(info, cal.timeInMillis)
        assertNotNull(next)
        assertEquals("Asr", next?.first?.name)
        assertEquals(90, next?.second)

        val late = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 0)
        }
        val tomorrowFajr = WeatherPrayerRepository.findNextPrayer(info, late.timeInMillis)
        assertEquals("Fajr", tomorrowFajr?.first?.name)
        assertEquals(360, tomorrowFajr?.second)
    }

    @Test
    fun themes_andContentRatings_resolveSafely() {
        assertEquals(10, TvThemePreset.entries.size)
        assertEquals(TvThemePreset.LIQUID_GLASS, TvThemePreset.fromId("LIQUID_GLASS"))
        assertEquals(TvThemePreset.FROST_LIGHT, TvThemePreset.fromId("FROST_LIGHT"))
        assertEquals(TvThemePreset.LIQUID_GLASS, TvThemePreset.fromId("UNKNOWN_THEME"))
        assertTrue(ContentRating.G.rank < ContentRating.TVMA.rank)
    }
}
