package com.sleeplock.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

class SleepLockApp : Application() {

    override fun onCreate() {
        super.onCreate()
        AppServices.init(this)
        registerBootReceiver()
    }

    private fun registerBootReceiver() {
        val filter = IntentFilter(Intent.ACTION_BOOT_COMPLETED)
        registerReceiver(
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (intent.action == Intent.ACTION_BOOT_COMPLETED) AppServices.rescheduleAll()
                }
            },
            filter,
        )
    }
}