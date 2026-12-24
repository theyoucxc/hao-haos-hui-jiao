package com.sleeplock.core.enforce

/**
 * 一晚封锁的宏观状态。
 * IDLE 空闲 → ARMED 已设防（等待关闭时间）→ ACTIVE 封锁中（拦截页生效）
 * → BYPASSED 已解锁（当晚结束）。
 */
enum class BlockadeState { IDLE, ARMED, ACTIVE, BYPASSED }