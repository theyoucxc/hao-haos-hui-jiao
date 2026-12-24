package com.sleeplock.app.data

/** 事件流水：type 取值 lock/success/emergency/breach/handoff_end。 */
data class EventRecord(
    val id: Long = 0L,
    val dateKey: String,
    val type: String,
    val value: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)