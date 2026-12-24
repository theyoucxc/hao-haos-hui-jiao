package com.sleeplock.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** 手写 SQL 数据库：作息计划 + 事件流水（避免 Room/KSP，控体积）。 */
class AppDb(context: Context) : SQLiteOpenHelper(context, "sleeplock.db", null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE sleep_plan (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                hour INTEGER NOT NULL,
                minute INTEGER NOT NULL,
                repeat_mask INTEGER NOT NULL DEFAULT 0,
                remind_minutes INTEGER NOT NULL DEFAULT 10,
                enabled INTEGER NOT NULL DEFAULT 1,
                vibration INTEGER NOT NULL DEFAULT 0,
                media_mode INTEGER NOT NULL DEFAULT 0,
                media_seconds INTEGER NOT NULL DEFAULT 1800
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE event_record (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date_key TEXT NOT NULL,
                type TEXT NOT NULL,
                value INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_event_date ON event_record(date_key)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1 无迁移
    }

    // ---------- plans ----------

    @Synchronized
    fun plans(): List<SleepPlan> {
        val out = mutableListOf<SleepPlan>()
        readableDatabase.rawQuery("SELECT * FROM sleep_plan ORDER BY hour, minute", null).use { c ->
            while (c.moveToNext()) out.add(readPlan(c))
        }
        return out
    }

    @Synchronized
    fun plan(id: Long): SleepPlan? {
        val out = mutableListOf<SleepPlan>()
        readableDatabase.query("sleep_plan", null, "id = ?", arrayOf(id.toString()), null, null, null).use { c ->
            while (c.moveToNext()) out.add(readPlan(c))
        }
        return out.firstOrNull()
    }

    @Synchronized
    fun upsertPlan(plan: SleepPlan): Long {
        val db = writableDatabase
        return if (plan.id > 0L) {
            db.update("sleep_plan", plan.toContentValues(), "id = ?", arrayOf(plan.id.toString()))
            plan.id
        } else {
            db.insert("sleep_plan", null, plan.toContentValues())
        }
    }

    @Synchronized
    fun deletePlan(id: Long) {
        writableDatabase.delete("sleep_plan", "id = ?", arrayOf(id.toString()))
    }

    private fun readPlan(c: Cursor): SleepPlan = SleepPlan(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        name = c.getString(c.getColumnIndexOrThrow("name")),
        hour = c.getInt(c.getColumnIndexOrThrow("hour")),
        minute = c.getInt(c.getColumnIndexOrThrow("minute")),
        repeatMask = c.getInt(c.getColumnIndexOrThrow("repeat_mask")),
        remindMinutes = c.getInt(c.getColumnIndexOrThrow("remind_minutes")),
        enabled = c.getInt(c.getColumnIndexOrThrow("enabled")) == 1,
        vibration = c.getInt(c.getColumnIndexOrThrow("vibration")) == 1,
        mediaMode = c.getInt(c.getColumnIndexOrThrow("media_mode")),
        mediaSeconds = c.getInt(c.getColumnIndexOrThrow("media_seconds")),
    )

    // ---------- events ----------

    @Synchronized
    fun insertEvent(dateKey: String, type: String, value: Int = 0, createdAt: Long = System.currentTimeMillis()) {
        writableDatabase.insert("event_record", null, ContentValues().apply {
            put("date_key", dateKey)
            put("type", type)
            put("value", value)
            put("created_at", createdAt)
        })
    }

    @Synchronized
    fun eventsForDate(dateKey: String): List<EventRecord> {
        val out = mutableListOf<EventRecord>()
        readableDatabase.query(
            "event_record", null, "date_key = ?", arrayOf(dateKey), null, null, "created_at ASC",
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    EventRecord(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        dateKey = c.getString(c.getColumnIndexOrThrow("date_key")),
                        type = c.getString(c.getColumnIndexOrThrow("type")),
                        value = c.getInt(c.getColumnIndexOrThrow("value")),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                    ),
                )
            }
        }
        return out
    }

    @Synchronized
    fun deleteEventsBefore(dateKey: String) {
        writableDatabase.delete("event_record", "date_key < ?", arrayOf(dateKey))
    }

    companion object {
        private const val DB_VERSION = 1
    }
}