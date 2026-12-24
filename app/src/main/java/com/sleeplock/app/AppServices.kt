package com.sleeplock.app

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import com.sleeplock.app.data.AppDb
import com.sleeplock.app.data.QuoteStore
import com.sleeplock.app.data.SettingsStore
import com.sleeplock.app.service.HandoffNotifier
import com.sleeplock.app.service.MainActivityHooks
import com.sleeplock.app.service.ReminderScheduler
import com.sleeplock.core.enforce.BlockadeEngine
import com.sleeplock.core.enforce.BlockadeTier
import com.sleeplock.core.enforce.EmergencyPolicy
import com.sleeplock.core.enforce.LockController
import com.sleeplock.core.media.HandoffPolicy
import com.sleeplock.core.media.MediaGate
import com.sleeplock.core.media.MediaHandoff
import com.sleeplock.core.media.PlatformLink
import com.sleeplock.core.task.WordBank
import com.sleeplock.core.task.WordListParser
import java.time.LocalDate

/** 应用级服务装配：数据库、设置、文案库、封锁引擎、媒体网关。 */
object AppServices {

    lateinit var context: Context
        private set
    lateinit var db: AppDb
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var quotes: QuoteStore
        private set

    val engine = BlockadeEngine()

    /** UI 数据版本：作息增删改时自增，供界面自动刷新。 */
    val planVersion = androidx.compose.runtime.mutableStateOf(0)

    /** 当前进行中的媒体接力（null 表示无）。 */
    var currentHandoff: MediaHandoff? = null

    fun init(app: Context) {
        context = app.applicationContext
        db = AppDb(context)
        settings = SettingsStore(context)
        quotes = QuoteStore(context)

        val (breach, success) = streakSnapshot()
        engine.setStreaks(breach, success)
        engine.setEscalationEnabled(settings.escalationEnabled)

        MediaGate.installPauseAction {
            pauseAllMedia()
        }
        MediaGate.onHandoffExpired = {
            recordEvent("handoff_end", 0)
            LockController.lockNow()
            openIntercept(1600L)
        }

        ReminderScheduler.ensureChannels(app)
        rescheduleAll()
    }

    // ---------- 拦截页 ----------

    fun openIntercept(delayMs: Long = 1200L) {
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(context, MainActivityHooks.activityClass()).apply {
                action = MainActivityHooks.showInterceptAction()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(intent)
        }, delayMs)
    }

    // ---------- 档位 / 紧急出口 ----------

    fun baseTier(): BlockadeTier = BlockadeTier.byLevel(settings.baseTier)

    fun emergencyPolicy(): EmergencyPolicy = EmergencyPolicy(
        style = settings.emergencyStyle,
        colorArgb = settings.emergencyColor,
        dailyLimit = settings.emergencyLimit,
        showRemaining = settings.emergencyShowRemaining,
    )

    // ---------- 词库 ----------

    private var cachedBank: WordBank? = null

    fun wordBank(): WordBank {
        cachedBank?.let { return it }
        val lines = mutableListOf<String>()
        try {
            context.assets.open("wordlists/core-sample.txt").bufferedReader().use { reader ->
                lines.addAll(reader.readLines())
            }
        } catch (t: Throwable) {
            // 资源缺失时忽略
        }
        val imported = settings.importedWords.joinToString("\n")
        val text = lines.joinToString("\n") + "\n" + imported
        val bank = WordBank(WordListParser.parseTxt(text))
        cachedBank = bank
        return bank
    }

    fun invalidateWordBank() {
        cachedBank = null
    }

    // ---------- 事件 ----------

    fun recordEvent(type: String, value: Int = 0) {
        db.insertEvent(LocalDate.now().toString(), type, value)
    }

    fun recordLockEvent() {
        val late = engine.onUnlockAttempt()
        recordEvent("lock", late)
    }

    /** 从历史推导连续破戒/达标天数（截至昨天）。 */
    fun streakSnapshot(): Pair<Int, Int> {
        var breach = 0
        var success = 0
        var day = LocalDate.now().minusDays(1)
        repeat(30) {
            val events = db.eventsForDate(day.toString())
            val hasSuccess = events.any { it.type == "success" }
            val hasBreach = events.any { it.type == "emergency" || it.type == "breach" }
            when {
                hasBreach -> {
                    breach += 1
                    return@repeat
                }
                hasSuccess -> success += 1
                else -> return@repeat
            }
            day = day.minusDays(1)
        }
        return breach to success
    }

    // ---------- 重建闹钟 ----------

    fun rescheduleAll() {
        ReminderScheduler.rescheduleAll(context)
    }

    fun scheduleHandoff(seconds: Int, platform: PlatformLink, afterTrack: Boolean) {
        ReminderScheduler.cancelHandoff(context)
        val now = System.currentTimeMillis()
        val policy = if (afterTrack) HandoffPolicy.AfterCurrentTrack else HandoffPolicy.Timed(seconds)
        currentHandoff = MediaHandoff(platform, policy, now)
        if (!afterTrack) {
            HandoffNotifier.start(context, seconds)
            ReminderScheduler.scheduleHandoffEnd(context, now + seconds * 1000L)
            ReminderScheduler.scheduleHandoffTick(context, now + seconds * 1000L, now + 60_000L)
        }
    }

    fun cancelHandoff() {
        ReminderScheduler.cancelHandoff(context)
        HandoffNotifier.cancel(context)
        currentHandoff = null
    }

    // ---------- 媒体暂停尽力派发 ----------

    fun pauseAllMedia(): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
            true
        } catch (t: Throwable) {
            false
        }
    }
}