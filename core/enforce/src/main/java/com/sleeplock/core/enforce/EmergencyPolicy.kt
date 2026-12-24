package com.sleeplock.core.enforce

/** 紧急出口交互款式。 */
enum class EmergencyStyle(val label: String) {
    BIG_BUTTON("大红按钮"),
    TAP_CORNER("双击角落"),
    SLIDE("滑动解锁"),
}

/**
 * 紧急出口设置。dailyLimit 为每晚可使用次数（默认 3）；
 * showRemaining 控制拦截页是否显示剩余次数（t3 推荐关闭）。
 */
data class EmergencyPolicy(
    val style: EmergencyStyle = EmergencyStyle.BIG_BUTTON,
    val colorArgb: Long = 0xFFE53935L,
    val dailyLimit: Int = 3,
    val showRemaining: Boolean = true,
) {
    companion object {
        val DEFAULT = EmergencyPolicy()
    }
}