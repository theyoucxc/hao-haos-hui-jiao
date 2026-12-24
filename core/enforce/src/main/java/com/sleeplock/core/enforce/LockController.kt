package com.sleeplock.core.enforce

/**
 * 息屏锁定出口。主实现是无障碍全局锁屏（GLOBAL_ACTION_LOCK_SCREEN），
 * 备选是 DevicePolicyManager.lockNow()。真实实现由 app 模块注入，core 只定义契约。
 */
fun interface LockAction {
    /** 执行息屏+锁屏，返回是否成功派发。 */
    fun lockNow(): Boolean
}

object LockController {
    private var delegate: LockAction? = null

    fun install(action: LockAction) {
        delegate = action
    }

    fun lockNow(): Boolean {
        val d = delegate ?: return false
        return try {
            d.lockNow()
        } catch (t: Throwable) {
            false
        }
    }
}