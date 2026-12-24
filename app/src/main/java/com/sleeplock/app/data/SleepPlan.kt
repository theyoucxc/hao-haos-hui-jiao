package com.sleeplock.app.data

import android.content.ContentValues

/**
 * 作息计划。repeatMask 为周重复位掩码：bit0=周一 … bit6=周日；0 表示每天。
 * mediaMode：0 关闭后不接力；1 定时接力；2 播完本集（仅自家播放器）。
 */
data class SleepPlan(
    val id: Long = 0L,
    val name: String = "作息",
    val hour: Int = 23,
    val minute: Int = 0,
    val repeatMask: Int = 0,
    val remindMinutes: Int = 10,
    val enabled: Boolean = true,
    val vibration: Boolean = false,
    val mediaMode: Int = 0,
    val mediaSeconds: Int = 1800,
) {
    fun toContentValues(): ContentValues = ContentValues().apply {
        put("name", name)
        put("hour", hour)
        put("minute", minute)
        put("repeat_mask", repeatMask)
        put("remind_minutes", remindMinutes)
        put("enabled", if (enabled) 1 else 0)
        put("vibration", if (vibration) 1 else 0)
        put("media_mode", mediaMode)
        put("media_seconds", mediaSeconds)
    }

    fun matchesDay(dayIndexFromMonday: Int): Boolean =
        repeatMask == 0 || ((repeatMask shr dayIndexFromMonday) and 1) == 1

    companion object {
        const val MEDIA_OFF = 0
        const val MEDIA_TIMED = 1
        const val MEDIA_AFTER_TRACK = 2
    }
}