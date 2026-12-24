package com.sleeplock.app.service

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** 设备管理员（备用锁屏通道，触发方式与无障碍锁屏相同）。 */
class DeviceAdminReceiver : DeviceAdminReceiver()

object DeviceAdminHelper {

    fun component(context: Context): ComponentName =
        ComponentName(context, DeviceAdminReceiver::class.java)

    fun isActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return dpm.isAdminActive(component(context))
    }

    fun lockNow(context: Context): Boolean {
        if (!isActive(context)) return false
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return try {
            dpm.lockNow()
            true
        } catch (t: Throwable) {
            false
        }
    }

    fun requestActivation(context: Context) {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(context))
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "作为备用锁屏通道；主通道是无障碍服务。")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}