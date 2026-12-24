package com.sleeplock.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private data class DayStats(
    val lockCount: Int,
    val lateMinutes: Int,
    val breachCount: Int,
    val success: Boolean,
)

private fun dayStats(date: LocalDate): DayStats {
    val evs = AppServices.db.eventsForDate(date.toString())
    return DayStats(
        lockCount = evs.count { it.type == "lock" },
        lateMinutes = evs.filter { it.type == "lock" }.sumOf { it.value },
        breachCount = evs.count { it.type == "emergency" || it.type == "breach" },
        success = evs.any { it.type == "success" },
    )
}

@Composable
fun ReportScreen(onBack: () -> Unit) {
    var today by remember { mutableStateOf(dayStats(LocalDate.now())) }
    var yesterday by remember { mutableStateOf(dayStats(LocalDate.now().minusDays(1))) }
    var streak by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        today = dayStats(LocalDate.now())
        yesterday = dayStats(LocalDate.now().minusDays(1))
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

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← 返回") }
            Spacer(Modifier.width(4.dp))
            Text("睡眠报告", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1B2E))) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🔥", fontSize = 30.sp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("连续达标 " + streak + " 天", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text("完成一晚任务 +1；使用紧急出口或破戒清零", color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        DayCard("今日", LocalDate.now().format(DateTimeFormatter.ofPattern("M月d日")), today)
        Spacer(Modifier.height(12.dp))
        DayCard(
            "昨日",
            LocalDate.now().minusDays(1).format(DateTimeFormatter.ofPattern("M月d日")),
            yesterday,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun DayCard(label: String, dateText: String, stats: DayStats) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Text(dateText, color = Color.Gray, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text(
                    if (stats.success) "✅ 达标" else "未达标",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (stats.success) Color(0xFF66BB6A) else Color(0xFFFF8A80),
                )
            }
            Spacer(Modifier.height(10.dp))
            Text("自动锁定 " + stats.lockCount + " 次 · 晚睡合计 " + stats.lateMinutes + " 分钟", fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text("紧急出口使用 " + stats.breachCount + " 次", fontSize = 13.sp, color = Color.Gray)
        }
    }
}