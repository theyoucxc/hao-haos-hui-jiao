package com.sleeplock.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeplock.app.AppServices
import com.sleeplock.app.data.SleepPlan
import com.sleeplock.core.media.HandoffPolicy
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    var plans by remember { mutableStateOf<List<SleepPlan>>(emptyList()) }

    LaunchedEffect(AppServices.planVersion.value) {
        plans = AppServices.db.plans()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🌙", fontSize = 28.sp)
            Spacer(Modifier.width(8.dp))
            Text("该睡了", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(
                LocalDate.now().format(DateTimeFormatter.ofPattern("M月d日")),
                color = Color.Gray,
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.height(16.dp))
        StreakCard()
        Spacer(Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("作息计划", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { onNavigate("plan") }) { Text("+ 添加") }
        }
        Spacer(Modifier.height(8.dp))

        if (plans.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Text(
                    "还没有作息计划，点右上角添加\n设定关闭时间后，到点会自动息屏锁机",
                    Modifier.padding(20.dp),
                    color = Color.Gray,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
            }
        } else {
            plans.forEach { plan ->
                PlanRow(
                    plan = plan,
                    onClick = { onNavigate("plan/" + plan.id) },
                    onToggle = {
                        AppServices.db.upsertPlan(plan.copy(enabled = !plan.enabled))
                        AppServices.rescheduleAll()
                        AppServices.planVersion.value++
                    },
                )
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(24.dp))
        HandoffBanner(onCancel = { AppServices.cancelHandoff() })
        Spacer(Modifier.height(16.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NavButton("设置", { onNavigate("settings") })
            NavButton("词库", { onNavigate("words") })
            NavButton("媒体接力", { onNavigate("media") })
            NavButton("报告", { onNavigate("report") })
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StreakCard() {
    var streak by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        var day = LocalDate.now()
        var s = 0
        for (i in 0..29) {
            val evs = AppServices.db.eventsForDate(day.toString())
            val ok = evs.any { it.type == "success" }
            val bad = evs.any { it.type == "emergency" || it.type == "breach" }
            if (ok && !bad) {
                s++
                day = day.minusDays(1)
            } else {
                break
            }
        }
        streak = s
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1B2E)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("🔥", fontSize = 30.sp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text("连续达标 " + streak + " 天", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("每完成一晚任务 +1；破戒清零", color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun PlanRow(plan: SleepPlan, onClick: () -> Unit, onToggle: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.clickable(onClick = onClick)
                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "%02d:%02d".format(plan.hour, plan.minute),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    plan.name + " · " + repeatText(plan.repeatMask) + " · 提前 " + plan.remindMinutes + " 分钟提醒",
                    color = Color.Gray,
                    fontSize = 12.sp,
                )
            }
            Switch(checked = plan.enabled, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
private fun HandoffBanner(onCancel: () -> Unit) {
    val handoff = AppServices.currentHandoff
    if (handoff == null) return
    var desc by remember { mutableStateOf("") }
    LaunchedEffect(handoff) {
        while (true) {
            desc = when (val policy = handoff.policy) {
                is HandoffPolicy.AfterCurrentTrack -> "播完本集后自动关闭"
                is HandoffPolicy.Timed -> {
                    val end = handoff.startedAtMillis + policy.seconds * 1000L
                    val rem = ((end - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
                    "剩余 " + rem / 60 + ":" + (rem % 60).toString().padStart(2, '0')
                }
            }
            delay(1000)
        }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF23243A)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("🎧", fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                "媒体接力中 · " + handoff.platform.name + " · " + desc,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onCancel) { Text("取消") }
        }
    }
}

@Composable
private fun RowScope.NavButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.weight(1f).height(42.dp)) {
        Text(label, fontSize = 13.sp)
    }
}

private fun repeatText(mask: Int): String {
    if (mask == 0) return "每天"
    val names = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    return names.filterIndexed { i, _ -> (mask shr i) and 1 == 1 }.joinToString(" ")
}