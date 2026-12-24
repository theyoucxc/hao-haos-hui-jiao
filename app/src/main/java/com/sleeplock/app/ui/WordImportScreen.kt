package com.sleeplock.app.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.sleeplock.core.task.Word
import com.sleeplock.core.task.WordListParser

@Composable
fun WordImportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = AppServices.settings
    var words by remember { mutableStateOf<List<Word>?>(null) }
    var importedCount by remember { mutableIntStateOf(settings.importedWords.size) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@rememberLauncherForActivityResult
            val name = (uri.lastPathSegment ?: "").lowercase()
            val parsed = when {
                name.endsWith(".docx") -> WordListParser.parseDocx(bytes)
                name.endsWith(".csv") -> WordListParser.parseCsv(String(bytes, Charsets.UTF_8))
                else -> WordListParser.parseTxt(String(bytes, Charsets.UTF_8))
            }
            words = parsed
            if (parsed.isEmpty()) {
                Toast.makeText(context, "没有解析到单词，请检查文件格式", Toast.LENGTH_LONG).show()
            }
        } catch (t: Throwable) {
            Toast.makeText(context, "读取失败：" + t.message, Toast.LENGTH_LONG).show()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← 返回") }
            Spacer(Modifier.width(4.dp))
            Text("词库导入", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("已内置 848 个核心单词", fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "支持导入 txt / csv / docx 词表，每行「单词 + 释义」（Tab 或两个以上空格分隔）。" +
                        "导入后会与内置词库合并，拦截页随机抽取。",
                    color = Color.Gray,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = {
                    picker.launch(
                        arrayOf(
                            "text/plain",
                            "text/csv",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        ),
                    )
                }) { Text("选择词表文件") }
                Spacer(Modifier.height(8.dp))
                Text(
                    "当前已导入 " + importedCount + " 个自定义单词",
                    color = Color.Gray,
                    fontSize = 12.sp,
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        val list = words
        if (list != null) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(16.dp)) {
                    Text("解析结果预览（前 10 条 / 共 " + list.size + " 条）", fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    list.take(10).forEach { w ->
                        Text(
                            w.word + "   " + (w.meaning.ifBlank { "（无释义）" }),
                            fontSize = 13.sp,
                            lineHeight = 22.sp,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val newLines = list.map { it -> it.word + "	" + it.meaning }
                                .filter { it.isNotBlank() }
                            if (newLines.isEmpty()) return@Button
                            settings.importedWords = settings.importedWords + newLines
                            AppServices.invalidateWordBank()
                            importedCount = settings.importedWords.size
                            words = null
                            Toast.makeText(context, "已导入 " + newLines.size + " 个单词", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("确认导入") }
                    Spacer(Modifier.height(4.dp))
                    TextButton(onClick = { words = null }) { Text("放弃") }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}