package com.sleeplock.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sleeplock.app.ui.HomeScreen
import com.sleeplock.app.ui.InterceptScreen
import com.sleeplock.app.ui.MediaRelayScreen
import com.sleeplock.app.ui.PlanEditScreen
import com.sleeplock.app.ui.ReportScreen
import com.sleeplock.app.ui.SettingsScreen
import com.sleeplock.app.ui.WordImportScreen
import com.sleeplock.app.ui.theme.SleepLockTheme

class MainActivity : ComponentActivity() {

    /** 外部（闹钟/媒体接力到期）触发跳转拦截页的待处理动作。 */
    private val pendingAction = mutableStateOf<String?>(null)

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermission()
        pendingAction.value = intent?.action

        setContent {
            SleepLockTheme {
                val nav = rememberNavController()
                LaunchedEffect(pendingAction.value) {
                    val action = pendingAction.value
                    if (action == ACTION_SHOW_INTERCEPT) {
                        nav.navigate("intercept")
                        pendingAction.value = null
                    }
                }
                NavHost(nav, startDestination = "home") {
                    composable("home") { HomeScreen(onNavigate = { route -> nav.navigate(route) }) }
                    composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }) }
                    composable("words") { WordImportScreen(onBack = { nav.popBackStack() }) }
                    composable("media") { MediaRelayScreen(onBack = { nav.popBackStack() }) }
                    composable("report") { ReportScreen(onBack = { nav.popBackStack() }) }
                    composable("plan") { PlanEditScreen(onDone = { nav.popBackStack() }) }
                    composable("plan/{planId}") { entry ->
                        val planId = entry.arguments?.getString("planId")?.toLongOrNull() ?: 0L
                        PlanEditScreen(planId = planId, onDone = { nav.popBackStack() })
                    }
                    composable("intercept") { InterceptScreen(onFinished = { finish() }) }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_SHOW_INTERCEPT) pendingAction.value = intent.action
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        const val ACTION_SHOW_INTERCEPT = "com.sleeplock.app.action.SHOW_INTERCEPT"
    }
}