package com.sleeplock.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.sleeplock.core.enforce.LockController

/** 无障碍息屏封锁服务：主锁屏通道。用户在系统设置里手动开启。 */
class SleepLockAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        installedService = this
        LockController.install {
            val ok = try {
                performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } catch (t: Throwable) {
                false
            }
            if (ok) true else DeviceAdminHelper.lockNow(this@SleepLockAccessibilityService)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 无需读取窗口内容
    }

    override fun onInterrupt() {
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (installedService === this) installedService = null
        return super.onUnbind(intent)
    }

    companion object {
        private var installedService: SleepLockAccessibilityService? = null

        fun isRunning(): Boolean = installedService != null

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val expected = context.packageName + "/" + SleepLockAccessibilityService::class.java.name
            return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
        }
    }
}