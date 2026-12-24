package com.sleeplock.app.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeplock.app.AppServices
import com.sleeplock.core.enforce.BlockadeState
import com.sleeplock.core.enforce.EmergencyPolicy
import com.sleeplock.core.enforce.EmergencyStyle
import com.sleeplock.core.enforce.LockController
import com.sleeplock.core.task.ChoiceItem
import com.sleeplock.core.task.CustomQuestion
import com.sleeplock.core.task.FillItem
import com.sleeplock.core.task.MathItem
import com.sleeplock.core.task.TaskItem
import com.sleeplock.core.task.WordItem
import com.sleeplock.core.task.TaskSession
import kotlinx.coroutines.delay
import java.time.LocalTime
import kotlin.math.roundToInt

/** 锁屏后的强制拦截页：劝退文案 + 任务 + 再玩5分钟 + 紧急出口。 */
@Composable
fun InterceptScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val engine = AppServices.engine
    val quote = remember { AppServices.quotes.random() }

    var lateMinutes by remember { mutableIntStateOf(0) }
    var session by remember { mutableStateOf<TaskSession?>(null) }
    var showRelax by remember { mutableStateOf(false) }
    var emergencyBlocked by remember { mutableStateOf(false) }
    var nowText by remember { mutableStateOf("") }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (engine.blockadeSession.state != BlockadeState.ACTIVE) {
            engine.startNight(System.currentTimeMillis(), AppServices.baseTier())
            engine.onCloseTimeReached()
        }
        lateMinutes = engine.onUnlockAttempt()
        session = TaskSession.build(
            engine.blockadeSession.tier.taskPolicy(),
            AppServices.wordBank(),
            emptyList<CustomQuestion>(),
        )
        while (true) {
            delay(1000)
            session?.tickSecond()
            tick++
            nowText = LocalTime.now().toString().substring(0, 5)
        }
    }

    // 拦截页不允许返回：只能完成任务、再玩 5 分钟或走紧急出口
    BackHandler { }

    val policy = AppServices.emergencyPolicy()
    val remaining = engine.remainingEmergency(policy)
    val bg = remember(policy.colorArgb) { decodeBackground(AppServices.settings.backgroundImage, context) }
    val snap = session?.snapshot()
    val tier = engine.blockadeSession.tier

    Box(Modifier.fillMaxSize().background(Color(0xFF0F1017))) {
        if (bg != null) {
            Image(bg, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color(0x990F1017)))
        }

        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            Text("该睡了", color = Color(0xFFF5C044), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(20.dp))
            Text(
                quote,
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                lineHeight = 32.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "现在 " + nowText + " · 已晚睡 " + lateMinutes + " 分钟",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(24.dp))

            if (snap == null) {
                Spacer(Modifier.weight(1f))
                CircularProgressIndicator(color = Color(0xFFF5C044))
                Spacer(Modifier.weight(1f))
            } else if (snap.completed) {
                Text(
                    "今晚的全部小任务已搞定",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text("做个好梦 · 晚安", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
            } else {
                Text(
                    "任务 " + (snap.done + 1) + " / " + snap.total + " · 档位 " + tier.level +
                        " · 当前题已答错 " + snap.wrongStreak + " 次",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(10.dp))
                val current = snap.current
                if (current != null) {
                    key(current) {
                        TaskCard(
                            item = current,
                            cooldown = snap.waitSeconds,
                            onSubmit = { raw ->
                                session?.submit(raw)
                                tick++
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = {
                    engine.onTasksCompleted()
                    AppServices.recordEvent("success", 0)
                    onFinished()
                },
                enabled = snap?.completed == true,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF5C044),
                    contentColor = Color(0xFF1A1B2E),
                    disabledContainerColor = Color(0xFF3A3B4E),
                    disabledContentColor = Color(0xFF8A8B99),
                ),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(
                    if (snap?.completed == true) "做任务解锁 · 睡觉" else "做完任务才能解锁",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = { showRelax = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("再玩 5 分钟", color = Color.White, fontSize = 15.sp)
            }
            Spacer(Modifier.height(16.dp))

            EmergencyArea(
                policy = policy,
                remaining = remaining,
                blocked = emergencyBlocked,
                onTrigger = {
                    if (engine.canUseEmergency(policy)) {
                        if (engine.onEmergencyUsed(policy)) {
                            AppServices.recordEvent("emergency", engine.remainingEmergency(policy))
                            onFinished()
                        }
                    } else {
                        emergencyBlocked = true
                    }
                },
            )
            Spacer(Modifier.height(16.dp))
        }

        if (showRelax) {
            CountdownOverlay(seconds = 300, tint = Color(0xFFF5C044)) {
                LockController.lockNow()
                onFinished()
                AppServices.openIntercept(1600L)
            }
        }
    }
}

@Composable
private fun TaskCard(item: TaskItem, cooldown: Int, onSubmit: (String) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1B2E)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                item.prompt,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 26.sp,
            )
            Spacer(Modifier.height(16.dp))
            when (item) {
                is MathItem -> AnswerInput(item.inputHint, cooldown, onSubmit)
                is WordItem ->
                    if (item.options.isNotEmpty() && item.mode == WordItem.Mode.WORD_TO_MEANING) {
                        OptionGrid(item.options, cooldown, onSubmit)
                    } else {
                        AnswerInput(item.inputHint, cooldown, onSubmit)
                    }
                is ChoiceItem -> OptionGrid(item.question.options, cooldown, onSubmit)
                is FillItem -> AnswerInput(item.inputHint, cooldown, onSubmit)
            }
        }
    }
}

@Composable
private fun AnswerInput(hint: String, cooldown: Int, onSubmit: (String) -> Unit) {
    if (cooldown > 0) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("😴", fontSize = 22.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                "答错了，休息 " + cooldown + " 秒再试",
                color = Color(0xFFFFB74D),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        return
    }
    var text by remember { mutableStateOf("") }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        placeholder = { Text(hint, color = Color.White.copy(alpha = 0.4f)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            if (text.isNotBlank()) {
                onSubmit(text.trim())
                text = ""
            }
        }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFFF5C044),
            unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color(0xFFF5C044),
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun OptionGrid(options: List<String>, cooldown: Int, onSubmit: (String) -> Unit) {
    if (cooldown > 0) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("😴", fontSize = 22.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                "答错了，休息 " + cooldown + " 秒再试",
                color = Color(0xFFFFB74D),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        return
    }
    val letters = listOf("A", "B", "C", "D", "E", "F", "G", "H")
    options.forEachIndexed { i, opt ->
        val key = letters.getOrElse(i) { (i + 1).toString() }
        OutlinedButton(
            onClick = { onSubmit(key) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
            Text(key + ". " + opt, color = Color.White, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun EmergencyArea(
    policy: EmergencyPolicy,
    remaining: Int,
    blocked: Boolean,
    onTrigger: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        when (policy.style) {
            EmergencyStyle.BIG_BUTTON -> Box(
                modifier = Modifier.size(84.dp).clip(CircleShape).background(Color(policy.colorArgb.toInt()))
                    .clickable { onTrigger() },
                contentAlignment = Alignment.Center,
            ) {
                Text("紧急出口", color = Color.White, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
            }
            EmergencyStyle.TAP_CORNER -> Box(
                modifier = Modifier.size(64.dp).clip(CircleShape)
                    .background(Color(policy.colorArgb.toInt()).copy(alpha = 0.15f))
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { onTrigger() })
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("双击此处", color = Color(policy.colorArgb.toInt()), fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            EmergencyStyle.SLIDE -> SlideRelease(Color(policy.colorArgb.toInt()), onTrigger)
        }
        if (policy.showRemaining) {
            Spacer(Modifier.height(8.dp))
            Text(
                "今日紧急出口还可使用 " + remaining + " 次",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.sp,
            )
        }
        if (blocked) {
            Spacer(Modifier.height(6.dp))
            Text(
                "今天的紧急出口次数用完了，乖乖睡觉吧",
                color = Color(0xFFFF8A80),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun SlideRelease(color: Color, onTrigger: () -> Unit) {
    var dragX by remember { mutableStateOf(0f) }
    val maxDrag = with(LocalDensity.current) { 220.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(color.copy(alpha = 0.15f))
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        dragX = (dragX + amount).coerceIn(0f, maxDrag)
                    },
                    onDragEnd = {
                        if (dragX >= maxDrag * 0.85f) onTrigger()
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            "滑动解锁紧急出口",
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 14.sp,
            modifier = Modifier.align(Alignment.Center),
        )
        Box(
            modifier = Modifier.offset { IntOffset(dragX.roundToInt(), 0) }
                .padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Text("→", color = Color.White, fontSize = 18.sp)
        }
    }
}

/** 全屏倒计时遮罩：期间不允许取消，结束后自动重锁。 */
@Composable
private fun CountdownOverlay(seconds: Int, tint: Color, onFinished: () -> Unit) {
    var remaining by remember { mutableIntStateOf(seconds) }
    LaunchedEffect(Unit) {
        while (remaining > 0) {
            delay(1000)
            remaining--
        }
        onFinished()
    }
    Box(
        Modifier.fillMaxSize().background(Color(0xE60F1017)).clickable(enabled = false) { },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("再玩 " + formatTime(remaining), color = Color.White, fontSize = 46.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Text("时间一到，手机自动锁屏", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            Text("躺好，闭上眼睛", color = tint, fontSize = 14.sp)
        }
    }
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}

private fun decodeBackground(uriString: String?, context: Context): ImageBitmap? {
    if (uriString.isNullOrBlank()) return null
    return try {
        context.contentResolver.openInputStream(Uri.parse(uriString))?.use { input ->
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            BitmapFactory.decodeStream(input, null, opts)?.asImageBitmap()
        }
    } catch (t: Throwable) {
        null
    }
}