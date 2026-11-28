package com.teslaflyingsim.app.data

import android.content.Context
import com.teslaflyingsim.app.model.CarCustomization
import com.teslaflyingsim.app.model.FlightKitStyle
import com.teslaflyingsim.app.model.GameSettings
import com.teslaflyingsim.app.model.GraphicsQuality
import com.teslaflyingsim.app.model.SpoilerStyle
import com.teslaflyingsim.app.model.TimeOfDayMode
import com.teslaflyingsim.app.model.WeatherType
import com.teslaflyingsim.app.model.WheelStyle

class GameStorage(context: Context) {
    private val prefs = context.getSharedPreferences("tesla_flying_sim_prefs", Context.MODE_PRIVATE)

    fun loadCustomization(): CarCustomization {
        return CarCustomization(
            bodyColorArgb = prefs.getLong("bodyColorArgb", 0xFFD92323),
            bodyColorName = prefs.getString("bodyColorName", "Racing Red") ?: "Racing Red",
            wheelStyle = enumValueOrDefault(prefs.getString("wheelStyle", null), WheelStyle.TURBINE),
            wheelColorArgb = prefs.getLong("wheelColorArgb", 0xFF27272A),
            windowTint = prefs.getFloat("windowTint", 0.28f),
            headlightColorArgb = prefs.getLong("headlightColorArgb", 0xFFE0F2FE),
            interiorColorArgb = prefs.getLong("interiorColorArgb", 0xFF1E293B),
            spoilerStyle = enumValueOrDefault(prefs.getString("spoilerStyle", null), SpoilerStyle.LIP),
            flightKit = enumValueOrDefault(prefs.getString("flightKit", null), FlightKitStyle.FOLDING_WINGS),
        )
    }

    fun saveCustomization(c: CarCustomization) {
        prefs.edit()
            .putLong("bodyColorArgb", c.bodyColorArgb)
            .putString("bodyColorName", c.bodyColorName)
            .putString("wheelStyle", c.wheelStyle.name)
            .putLong("wheelColorArgb", c.wheelColorArgb)
            .putFloat("windowTint", c.windowTint)
            .putLong("headlightColorArgb", c.headlightColorArgb)
            .putLong("interiorColorArgb", c.interiorColorArgb)
            .putString("spoilerStyle", c.spoilerStyle.name)
            .putString("flightKit", c.flightKit.name)
            .apply()
    }

    fun loadSettings(): GameSettings {
        return GameSettings(
            graphicsQuality = enumValueOrDefault(prefs.getString("graphicsQuality", null), GraphicsQuality.HIGH),
            weather = enumValueOrDefault(prefs.getString("weather", null), WeatherType.SUNNY),
            timeOfDay = enumValueOrDefault(prefs.getString("timeOfDay", null), TimeOfDayMode.DAY),
            audioEnabled = prefs.getBoolean("audioEnabled", true),
            masterVolume = prefs.getFloat("masterVolume", 0.78f),
            steeringSensitivity = prefs.getFloat("steeringSensitivity", 1.0f),
            autoHoverAssist = prefs.getBoolean("autoHoverAssist", true),
            samsungBatterySaver = prefs.getBoolean("samsungBatterySaver", false),
        )
    }

    fun saveSettings(s: GameSettings) {
        prefs.edit()
            .putString("graphicsQuality", s.graphicsQuality.name)
            .putString("weather", s.weather.name)
            .putString("timeOfDay", s.timeOfDay.name)
            .putBoolean("audioEnabled", s.audioEnabled)
            .putFloat("masterVolume", s.masterVolume)
            .putFloat("steeringSensitivity", s.steeringSensitivity)
            .putBoolean("autoHoverAssist", s.autoHoverAssist)
            .putBoolean("samsungBatterySaver", s.samsungBatterySaver)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, fallback: T): T {
        if (raw == null) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
