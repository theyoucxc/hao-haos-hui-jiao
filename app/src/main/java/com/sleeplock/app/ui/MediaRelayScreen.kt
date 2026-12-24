package com.sleeplock.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeplock.app.AppServices
import com.sleeplock.app.service.LocalPlayerService
import com.sleeplock.core.media.HandoffPolicy
import com.sleeplock.core.media.PlatformLink
import kotlinx.coroutines.delay

@Composable
fun MediaRelayScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var afterTrack by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    var customMin by remember { mutableStateOf("20") }
    var lastPlatform by remember { mutableStateOf<PlatformLink?>(null) }
    var activeDesc by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            LocalPlayerService.play(context, uri)
            Toast.makeText(context, "开始播放本地音视频", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val h = AppServices.currentHandoff
            activeDesc = when {
                h == null -> ""
                h.policy is HandoffPolicy.AfterCurrentTrack -> "已设置：播完本集后自动关闭"
                h.policy is HandoffPolicy.Timed -> {
                    val p = h.policy as HandoffPolicy.Timed
                    val end = h.startedAtMillis + p.seconds * 1000L
                    val rem = ((end - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
                    "接力中 · 剩余 " + rem / 60 + ":" + (rem % 60).toString().padStart(2, '0')
                }
                else -> ""
            }
            delay(1000)
        }
    }

    fun startTimed(seconds: Int, platform: PlatformLink) {
        AppServices.scheduleHandoff(seconds, platform, false)
        activeDesc = platform.name + " · 定时 " + seconds / 60 + " 分钟"
    }

    fun startAfterTrack(platform: PlatformLink) {
        AppServices.scheduleHandoff(0, platform, true)
        activeDesc = platform.name + " · 播完本集后自动关闭"
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← 返回") }
            Spacer(Modifier.width(4.dp))
            Text("媒体接力", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        Text(
            "1. 先打开你想听的 App，播好内容\n2. 关闭手机后 3 分钟内完成接力设置\n3. 到点自动暂停媒体并息屏锁机",
            color = Color.Gray,
            fontSize = 13.sp,
            lineHeight = 20.sp,
        )
        Spacer(Modifier.height(16.dp))

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("关闭模式", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !afterTrack, onClick = { afterTrack = false }, label = { Text("定时关闭") })
                    FilterChip(selected = afterTrack, onClick = { afterTrack = true }, label = { Text("播完本集后关闭") })
                }
                Spacer(Modifier.height(8.dp))
                if (!afterTrack) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = false, onClick = {
                            lastPlatform?.let { startTimed(15 * 60, it) }
                        }, label = { Text("15 分钟") })
                        FilterChip(selected = false, onClick = {
                            lastPlatform?.let { startTimed(30 * 60, it) }
                        }, label = { Text("30 分钟") })
                        FilterChip(selected = false, onClick = {
                            lastPlatform?.let { p ->
                                lastPlatform = p
                                showCustom = true
                            }
                        }, label = { Text("自定义…") })
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("先选下面的平台，再点时长开始接力", color = Color.Gray, fontSize = 12.sp)
                } else {
                    Text("选好平台后播放本地音视频，本集播完自动锁机", color = Color.Gray, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        OutlinedButton(onClick = {
            filePicker.launch(arrayOf("audio/*", "video/*", "application/octet-stream"))
        }) { Text("🎵 播放本地音视频（支持播完本集）") }
        Spacer(Modifier.height(16.dp))

        if (activeDesc.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF23243A))) {
                Row(
                    Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🎧 " + activeDesc, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        AppServices.cancelHandoff()
                        activeDesc = ""
                    }) { Text("取消") }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        SectionTitle("选择平台")
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.height(340.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(PlatformLink.PLATFORMS) { platform ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().clickable {
                        lastPlatform = platform
                        context.startActivity(platform.buildIntent(context))
                        if (afterTrack) startAfterTrack(platform)
                    },
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            (platform.name.take(1) + platform.name.drop(1)),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            platform.packageName ?: "网页版",
                            color = Color.Gray,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showCustom) {
        val platform = lastPlatform
        AlertDialog(
            onDismissRequest = { showCustom = false },
            title = { Text("自定义接力时长") },
            text = {
                OutlinedTextField(
                    value = customMin,
                    onValueChange = { customMin = it.filter { c -> c.isDigit() } },
                    label = { Text("分钟（1 - 720）") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val mins = (customMin.toIntOrNull() ?: 30).coerceIn(1, 720)
                    if (platform != null) startTimed(HandoffPolicy.clampSeconds(mins * 60), platform)
                    showCustom = false
                }) { Text("开始") }
            },
            dismissButton = {
                TextButton(onClick = { showCustom = false }) { Text("取消") }
            },
        )
    }
}