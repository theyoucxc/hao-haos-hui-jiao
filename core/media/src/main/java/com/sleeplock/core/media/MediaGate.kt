package com.sleeplock.core.media

/**
 * 到点动作出口：尽力暂停全局媒体，然后通知封锁流程。
 */
fun interface MediaPauseAction {
    /** 尽力暂停当前播放中的媒体（全局 MEDIA_PAUSE 键/媒体按钮广播）。 */
    fun pauseAllBestEffort(): Boolean
}

object MediaGate {
    private var pauseAction: MediaPauseAction? = null

    /** 到点后要继续执行的封锁动作（由 app 注册：息屏锁屏 + 拦截页）。 */
    var onHandoffExpired: (() -> Unit)? = null

    fun installPauseAction(action: MediaPauseAction) {
        pauseAction = action
    }

    /** 接力到期：暂停媒体（成败皆继续）并触发封锁。 */
    fun expireHandoff() {
        pauseAction?.pauseAllBestEffort()
        onHandoffExpired?.invoke()
    }
}