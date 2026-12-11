package com.f7developer.strobeshot.data

import android.content.Context
import android.content.SharedPreferences

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM;

    companion object {
        fun fromStored(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: LIGHT
    }
}

/** User-facing and camera preferences. Small values live here; progression is stored in the versioned save file. */
class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var timerSeconds: Int
        get() = prefs.getInt(KEY_TIMER, 2)
        set(value) = prefs.edit().putInt(KEY_TIMER, value.coerceIn(1, 60)).apply()

    var captureCount: Int
        get() = prefs.getInt(KEY_COUNT, 15)
        set(value) = prefs.edit().putInt(KEY_COUNT, value.coerceIn(2, 40)).apply()

    var shutterSpeedNs: Long
        get() = prefs.getLong(KEY_SHUTTER, 2_000_000L)
        set(value) = prefs.edit().putLong(KEY_SHUTTER, value).apply()

    var isoValue: Int
        get() = prefs.getInt(KEY_ISO, 0)
        set(value) = prefs.edit().putInt(KEY_ISO, value).apply()

    var isFlashEnabled: Boolean
        get() = prefs.getBoolean(KEY_FLASH, false)
        set(value) = prefs.edit().putBoolean(KEY_FLASH, value).apply()

    var isFocusLocked: Boolean
        get() = prefs.getBoolean(KEY_FOCUS_LOCK, false)
        set(value) = prefs.edit().putBoolean(KEY_FOCUS_LOCK, value).apply()

    var isGridEnabled: Boolean
        get() = prefs.getBoolean(KEY_GRID, true)
        set(value) = prefs.edit().putBoolean(KEY_GRID, value).apply()

    var isAwbLocked: Boolean
        get() = prefs.getBoolean(KEY_AWB_LOCK, false)
        set(value) = prefs.edit().putBoolean(KEY_AWB_LOCK, value).apply()

    var isHighFpsVideoMode: Boolean
        get() = prefs.getBoolean(KEY_SENSOR_MODE, true)
        set(value) = prefs.edit().putBoolean(KEY_SENSOR_MODE, value).apply()

    var isFrontCamera: Boolean
        get() = prefs.getBoolean(KEY_FRONT_CAM, false)
        set(value) = prefs.edit().putBoolean(KEY_FRONT_CAM, value).apply()

    var brightnessBoost: Float
        get() = prefs.getFloat(KEY_BRIGHTNESS, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_BRIGHTNESS, value.coerceIn(1f, 4f)).apply()

    var themeMode: ThemeMode
        get() = ThemeMode.fromStored(prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name))
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value.name).apply()

    var onboardingComplete: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_COMPLETE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_COMPLETE, value).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS, value).apply()

    var tactileSoundEnabled: Boolean
        get() = prefs.getBoolean(KEY_TACTILE_SOUND, true)
        set(value) = prefs.edit().putBoolean(KEY_TACTILE_SOUND, value).apply()

    var motionSensitivity: Int
        get() = prefs.getInt(KEY_MOTION_SENSITIVITY, 45)
        set(value) = prefs.edit().putInt(KEY_MOTION_SENSITIVITY, value.coerceIn(10, 120)).apply()

    var fadeEffectName: String
        get() = prefs.getString(KEY_FADE_EFFECT, "FADE_OUT") ?: "FADE_OUT"
        set(value) = prefs.edit().putString(KEY_FADE_EFFECT, value).apply()

    companion object {
        private const val PREFS_NAME = "strobeshot_user_settings"
        private const val KEY_TIMER = "timer_seconds"
        private const val KEY_COUNT = "capture_count"
        private const val KEY_SHUTTER = "shutter_speed_ns"
        private const val KEY_ISO = "iso_value"
        private const val KEY_FLASH = "flash_enabled"
        private const val KEY_FOCUS_LOCK = "focus_locked"
        private const val KEY_GRID = "grid_enabled"
        private const val KEY_AWB_LOCK = "awb_locked"
        private const val KEY_SENSOR_MODE = "high_fps_video_mode"
        private const val KEY_FRONT_CAM = "front_camera"
        private const val KEY_BRIGHTNESS = "brightness_boost"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_ONBOARDING_COMPLETE = "onboarding_complete"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_TACTILE_SOUND = "tactile_sound_enabled"
        private const val KEY_MOTION_SENSITIVITY = "motion_sensitivity"
        private const val KEY_FADE_EFFECT = "fade_effect"
    }
}
