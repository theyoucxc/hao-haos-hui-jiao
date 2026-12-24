package com.sleeplock.app.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeplock.app.AppServices
import com.sleeplock.app.data.SleepPlan

private val WEEK_NAMES = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

@Composable
fun PlanEditScreen(planId: Long = 0L, onDone: () -> Unit) {
    val context = LocalContext.current
    val existing = remember(planId) { if (planId > 0L) AppServices.db.plan(planId) else null }

    var name by remember { mutableStateOf(existing?.name ?: "作息") }
    var hour by remember { mutableIntStateOf(existing?.hour ?: 23) }
    var minute by remember { mutableIntStateOf(existing?.minute ?: 0) }
    var mask by remember { mutableIntStateOf(existing?.repeatMask ?: 0) }
    var everyDay by remember { mutableStateOf((existing?.repeatMask ?: 0) == 0) }
    var remind by remember { mutableIntStateOf(existing?.remindMinutes ?: 10) }
    var vibration by remember { mutableStateOf(existing?.vibration ?: false) }
    var mediaMode by remember { mutableIntStateOf(existing?.mediaMode ?: SleepPlan.MEDIA_OFF) }
    var mediaSeconds by remember { mutableIntStateOf(existing?.mediaSeconds ?: 30 * 60) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun save() {
        AppServices.db.upsertPlan(
            SleepPlan(
                id = planId,
                name = name.ifBlank { "作息" },
                hour = hour,
                minute = minute,
                repeatMask = if (everyDay) 0 else mask,
                remindMinutes = remind,
                enabled = existing?.enabled ?: true,
                vibration = vibration,
                mediaMode = mediaMode,
                mediaSeconds = if (mediaMode == SleepPlan.MEDIA_TIMED) mediaSeconds else 30 * 60,
            ),
        )
        AppServices.rescheduleAll()
        AppServices.planVersion.value++
        onDone()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDone) { Text("← 返回") }
            Spacer(Modifier.width(4.dp))
            Text(if (planId > 0L) "编辑作息" else "新建作息", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("名称") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("自动关闭时间", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = {
                    TimePickerDialog(
                        context,
                        { _, h, m ->
                            hour = h
                            minute = m
                        },
                        hour,
                        minute,
                        true,
                    ).show()
                }) {
                    Text("到点息屏锁机 · " + "%02d:%02d".format(hour, minute), fontSize = 15.sp)
                }
                Spacer(Modifier.height(12.dp))

                Text("重复", fontSize = 13.sp, color = Color.Gray)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = everyDay, onClick = { everyDay = true }, label = { Text("每天") })
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WEEK_NAMES.forEachIndexed { i, w ->
                        FilterChip(
                            selected = !everyDay && (mask shr i) and 1 == 1,
                            onClick = {
                                everyDay = false
                                mask = mask xor (1 shl i)
                            },
                            label = { Text(w) },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("提前提醒", fontWeight = FontWeight.Medium)
                Text(
                    "到点前 " + remind + " 分钟弹通知，不响铃不震动",
                    color = Color.Gray,
                    fontSize = 12.sp,
                )
                Slider(
                    value = remind.toFloat(),
                    onValueChange = { remind = it.toInt() },
                    valueRange = 0f..120f,
                    steps = 23,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("到点轻震动（默认关）", modifier = Modifier.weight(1f))
                    Switch(checked = vibration, onCheckedChange = { vibration = it })
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("关闭后媒体接力", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mediaMode == SleepPlan.MEDIA_OFF,
                        onClick = { mediaMode = SleepPlan.MEDIA_OFF },
                        label = { Text("不接力") },
                    )
                    FilterChip(
                        selected = mediaMode == SleepPlan.MEDIA_TIMED,
                        onClick = { mediaMode = SleepPlan.MEDIA_TIMED },
                        label = { Text("定时") },
                    )
                    FilterChip(
                        selected = mediaMode == SleepPlan.MEDIA_AFTER_TRACK,
                        onClick = { mediaMode = SleepPlan.MEDIA_AFTER_TRACK },
                        label = { Text("播完本集") },
                    )
                }
                if (mediaMode == SleepPlan.MEDIA_TIMED) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 45).forEach { m ->
                            FilterChip(
                                selected = mediaSeconds == m * 60,
                                onClick = { mediaSeconds = m * 60 },
                                label = { Text(m.toString() + " 分钟") },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "媒体接力在「媒体接力」页面手动开始；这里只作默认偏好。",
                    color = Color.Gray,
                    fontSize = 12.sp,
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        if (planId > 0L) {
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("删除此作息", color = Color(0xFFE53935))
            }
            Spacer(Modifier.height(10.dp))
        }
        Button(onClick = { save() }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("保存", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除作息？") },
            text = { Text("删除后今晚不再自动关闭手机。") },
            confirmButton = {
                TextButton(onClick = {
                    AppServices.db.deletePlan(planId)
                    AppServices.rescheduleAll()
                    AppServices.planVersion.value++
                    confirmDelete = false
                    onDone()
                }) { Text("删除", color = Color(0xFFE53935)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
        )
    }
}