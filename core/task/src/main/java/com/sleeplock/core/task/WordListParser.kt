package com.sleeplock.core.task

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

/**
 * 词库导入解析：txt / csv / docx 三种格式 + 剪贴板自动整理。
 * 清洗规则：按行提取 → 去页码/页眉/噪音字符 → 解析为“单词 + 释义”。
 * docx 用 zip+正则提取文字（纯 JVM 可测，不依赖 Android XmlPullParser）。
 */
object WordListParser {

    private val WORD_RE = Regex("""^[A-Za-z][A-Za-z'’\-.]*(?:\s+[A-Za-z][A-Za-z'’\-.]*)?$""")
    private val NOISE_RE = Regex("""[0-9①-⑳㈠-㈩一二三四五六七八九十百千]+[.、)）\s]*$""")

    fun parseTxt(text: String): List<Word> =
        text.lines().mapNotNull { line -> parseLine(line) }

    fun parseCsv(text: String): List<Word> =
        text.lines().mapNotNull { line ->
            if (line.isBlank() || line.startsWith("#")) return@mapNotNull null
            val parts = line.trim().split(Regex("""[,\t]""")).map { it.trim() }
            if (parts.size < 2) return@mapNotNull null
            val word = cleanWord(parts[0]) ?: return@mapNotNull null
            Word(word, parts.drop(1).joinToString(" ").take(200))
        }

    /** docx = zip，取 word/document.xml，剥标签后按段落解析。 */
    fun parseDocx(bytes: ByteArray): List<Word> {
        val xml = extractDocxText(bytes) ?: return emptyList()
        val text = xml
            .replace(Regex("""</w:p>"""), "\n")
            .replace(Regex("""<[^>]+>"""), "")
            .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        return parseTxt(text)
    }

    fun extractDocxText(bytes: ByteArray): String? {
        return try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        val out = ByteArrayOutputStream()
                        zip.copyTo(out)
                        return out.toString("UTF-8")
                    }
                    entry = zip.nextEntry
                }
                null
            }
        } catch (e: Exception) { null }
    }

    /** 剪贴板整理：从任意粘贴文本里自动抽出“单词 + 释义”行，忽略页眉/序号/纯说明文字。 */
    fun organizeClipboard(raw: String): List<Word> {
        val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<Word>()
        for (line in lines) {
            if (line.length > 200) continue
            val cleaned = line.replace(NOISE_RE, "").trim()
            val parsed = parseLine(cleaned)
            if (parsed != null) {
                result += parsed
                if (result.size >= 500) break
            }
        }
        return result
    }

    // ---- 内部 ----

    private fun parseLine(rawLine: String): Word? {
        if (rawLine.isBlank() || rawLine.startsWith("#")) return null
        val cleaned = rawLine.trim().removePrefix("﻿")
        if (!cleaned.contains(Regex("""[A-Za-z]"""))) return null

        // 首选 Tab 分隔；其次 2+ 空格；最后尝试“英文 + 中文”粘连（如 apple苹果）
        val parts = cleaned.split(Regex("""\t|\s{2,}""")).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size >= 2) {
            val word = cleanWord(parts[0]) ?: return null
            return Word(word, parts.drop(1).joinToString(" ").take(200))
        }
        val m = Regex("""([A-Za-z][A-Za-z'’\-.]*)\s*([一-鿿].*)""").find(cleaned)
        if (m != null) {
            val word = cleanWord(m.groupValues[1]) ?: return null
            return Word(word, m.groupValues[2].trim().take(200))
        }
        return cleanWord(cleaned)?.let { Word(it, "") }
    }

    private fun cleanWord(raw: String): String? {
        val t = raw.trim().trimEnd('.', '，', ',', ':', '：', '、', ';', '；')
        if (t.isBlank()) return null
        if (!WORD_RE.matches(t)) return null
        return t
    }
}