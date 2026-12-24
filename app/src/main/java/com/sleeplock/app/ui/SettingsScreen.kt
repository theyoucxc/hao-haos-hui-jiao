package com.sleeplock.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeplock.app.AppServices
import com.sleeplock.app.service.DeviceAdminHelper
import com.sleeplock.app.service.SleepLockAccessibilityService
import com.sleeplock.core.enforce.EmergencyStyle

private val PRESET_COLORS = listOf(
    0xFFE53935L to "红",
    0xFFFF9800L to "橙",
    0xFF8E24AAL to "紫",
    0xFF1E88E5L to "蓝",
    0xFF43A047L to "绿",
    0xFF757575L to "灰",
)

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = AppServices.settings

    var baseTier by remember { mutableIntStateOf(settings.baseTier) }
    var escalation by remember { mutableStateOf(settings.escalationEnabled) }
    var style by remember { mutableStateOf(settings.emergencyStyle) }
    var color by remember { mutableLongStateOf(settings.emergencyColor) }
    var limit by remember { mutableIntStateOf(settings.emergencyLimit) }
    var showRemaining by remember { mutableStateOf(settings.emergencyShowRemaining) }
    var quotes by remember { mutableStateOf(AppServices.quotes.quotes.toList()) }
    var newQuote by remember { mutableStateOf("") }
    var bgUri by remember { mutableStateOf(settings.backgroundImage) }
    var accEnabled by remember { mutableStateOf(SleepLockAccessibilityService.isEnabled(context)) }
    var dpmActive by remember { mutableStateOf(DeviceAdminHelper.isActive(context)) }

    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (t: Throwable) {
                // 部分文件提供方不支持持久授权，忽略
            }
            settings.backgroundImage = uri.toString()
            bgUri = uri.toString()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← 返回") }
            Spacer(Modifier.width(4.dp))
            Text("设置", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        SectionTitle("任务档位")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TierChip("1 劝退", baseTier == 1) { baseTier = 1; settings.baseTier = 1 }
                    TierChip("2 标准", baseTier == 2) { baseTier = 2; settings.baseTier = 2 }
                    TierChip("3 严格", baseTier == 3) { baseTier = 3; settings.baseTier = 3 }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("按表现递进档位", fontWeight = FontWeight.Medium)
                        Text("连续破戒 2 晚升一档；连续达标 3 晚降一档", color = Color.Gray, fontSize = 12.sp)
                    }
                    Switch(checked = escalation, onCheckedChange = {
                        escalation = it
                        settings.escalationEnabled = it
                        AppServices.engine.setEscalationEnabled(it)
                    })
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        SectionTitle("紧急出口")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("款式", fontSize = 13.sp, color = Color.Gray)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmergencyStyle.entries.forEach { s ->
                        TierChip(s.label, style == s) {
                            style = s
                            settings.emergencyStyle = s
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("颜色", fontSize = 13.sp, color = Color.Gray)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PRESET_COLORS.forEach { (c, _) ->
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(Color(c.toInt()))
                                .then(
                                    if (color == c) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    else Modifier,
                                )
                                .clickable { color = c; settings.emergencyColor = c },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("每晚可用次数", modifier = Modifier.weight(1f))
                    TextButton(onClick = { limit = (limit - 1).coerceAtLeast(0); settings.emergencyLimit = limit }) { Text("−") }
                    Text(limit.toString(), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { limit = (limit + 1).coerceAtMost(10); settings.emergencyLimit = limit }) { Text("+") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("在拦截页显示剩余次数", fontWeight = FontWeight.Medium)
                        Text("严格档位建议关闭，减少依赖", color = Color.Gray, fontSize = 12.sp)
                    }
                    Switch(checked = showRemaining, onCheckedChange = {
                        showRemaining = it
                        settings.emergencyShowRemaining = it
                    })
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        SectionTitle("拦截页背景")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (bgUri != null) "已设置自定义背景图" else "未设置，使用默认深色背景",
                    color = Color.Gray,
                    fontSize = 13.sp,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { bgPicker.launch("image/*") }) { Text("选择图片") }
                    if (bgUri != null) {
                        OutlinedButton(onClick = {
                            settings.backgroundImage = null
                            bgUri = null
                        }) { Text("清除") }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        SectionTitle("锁屏权限（必需）")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (accEnabled) "✅ 无障碍服务已开启" else "❌ 无障碍服务未开启",
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.Medium,
                    )
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }) { Text("去开启") }
                }
                Spacer(Modifier.height(6.dp))
                Text("开启该睡了无障碍后，到点才能自动息屏", color = Color.Gray, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (dpmActive) "✅ 设备管理员已激活（备用通道）" else "设备管理员（备用锁屏通道，可选）",
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                    )
                    if (!dpmActive) {
                        OutlinedButton(onClick = {
                            DeviceAdminHelper.requestActivation(context)
                            dpmActive = DeviceAdminHelper.isActive(context)
                        }) { Text("激活") }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        SectionTitle("拦截文案库")
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                quotes.forEach { q ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("· " + q, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            AppServices.quotes.remove(q)
                            quotes = AppServices.quotes.quotes.toList()
                        }) { Text("删除", color = Color(0xFFE53935)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newQuote,
                        onValueChange = { newQuote = it },
                        placeholder = { Text("新增一条文案", color = Color.Gray) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        if (newQuote.isNotBlank()) {
                            AppServices.quotes.add(newQuote)
                            newQuote = ""
                            quotes = AppServices.quotes.quotes.toList()
                        }
                    }) { Text("添加") }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun TierChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}