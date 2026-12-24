package com.sleeplock.app.data

import android.content.Context
import com.sleeplock.core.enforce.EmergencyStyle

/** 轻量设置存储（SharedPreferences 封装）。 */
class SettingsStore(context: Context) {

    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var baseTier: Int
        get() = sp.getInt(KEY_TIER, 2)
        set(v) = sp.edit().putInt(KEY_TIER, v).apply()

    var escalationEnabled: Boolean
        get() = sp.getBoolean(KEY_ESCALATION, true)
        set(v) = sp.edit().putBoolean(KEY_ESCALATION, v).apply()

    var emergencyStyle: EmergencyStyle
        get() = EmergencyStyle.entries.getOrElse(sp.getInt(KEY_EMERGENCY_STYLE, 0)) { EmergencyStyle.BIG_BUTTON }
        set(v) = sp.edit().putInt(KEY_EMERGENCY_STYLE, v.ordinal).apply()

    var emergencyColor: Long
        get() = sp.getLong(KEY_EMERGENCY_COLOR, 0xFFE53935L)
        set(v) = sp.edit().putLong(KEY_EMERGENCY_COLOR, v).apply()

    var emergencyLimit: Int
        get() = sp.getInt(KEY_EMERGENCY_LIMIT, 3)
        set(v) = sp.edit().putInt(KEY_EMERGENCY_LIMIT, v.coerceIn(0, 10)).apply()

    var emergencyShowRemaining: Boolean
        get() = sp.getBoolean(KEY_EMERGENCY_SHOW_REMAINING, true)
        set(v) = sp.edit().putBoolean(KEY_EMERGENCY_SHOW_REMAINING, v).apply()

    var backgroundImage: String?
        get() = sp.getString(KEY_BACKGROUND_IMAGE, null)
        set(v) = sp.edit().putString(KEY_BACKGROUND_IMAGE, v).apply()

    var importedWords: Set<String>
        get() = sp.getStringSet(KEY_IMPORTED_WORDS, emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet(KEY_IMPORTED_WORDS, v).apply()

    var handoffDefaultSeconds: Int
        get() = sp.getInt(KEY_HANDOFF_SECONDS, 30 * 60)
        set(v) = sp.edit().putInt(KEY_HANDOFF_SECONDS, v).apply()

    companion object {
        private const val KEY_TIER = "base_tier"
        private const val KEY_ESCALATION = "escalation_enabled"
        private const val KEY_EMERGENCY_STYLE = "emergency_style"
        private const val KEY_EMERGENCY_COLOR = "emergency_color"
        private const val KEY_EMERGENCY_LIMIT = "emergency_limit"
        private const val KEY_EMERGENCY_SHOW_REMAINING = "emergency_show_remaining"
        private const val KEY_BACKGROUND_IMAGE = "background_image"
        private const val KEY_IMPORTED_WORDS = "imported_words"
        private const val KEY_HANDOFF_SECONDS = "handoff_default_seconds"
    }
}