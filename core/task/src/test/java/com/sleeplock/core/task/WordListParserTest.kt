package com.sleeplock.core.task

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class WordListParserTest {

    @Test fun parsesTabAndSpaceSeparatedLines() {
        val text = "apple\t苹果\n# comment\nbanana  香蕉\n\ncar\t汽车"
        val words = WordListParser.parseTxt(text)
        assertEquals(3, words.size)
        assertEquals("apple", words[0].word)
        assertEquals("苹果", words[0].meaning)
    }

    @Test fun parsesDocxExtractedText() {
        val xml = "<?xml version=\"1.0\"?><w:document><w:body>" +
            "<w:p><w:r><w:t>apple</w:t></w:r></w:p>" +
            "<w:p><w:r><w:t>苹果</w:t></w:r></w:p>" +
            "<w:p><w:r><w:t>banana</w:t></w:r></w:p>" +
            "<w:p><w:r><w:t>香蕉</w:t></w:r></w:p>" +
            "</w:body></w:document>"
        val bytes = makeDocx(xml)
        val words = WordListParser.parseDocx(bytes)
        assertEquals(2, words.size)
        assertEquals("apple", words[0].word)
        assertEquals("banana", words[1].word)
    }

    @Test fun clipboardOrganizerSkipsNoise() {
        val messy = "第 1 页 共 3 页\napple 苹果\n1. banana 香蕉\n本表来自某背单词软件\ncat   猫"
        val words = WordListParser.organizeClipboard(messy)
        assertTrue(words.size >= 3)
        assertTrue(words.all { it.word.isNotBlank() })
    }

    private fun makeDocx(documentXml: String): ByteArray {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write("<?xml version=\"1.0\"?><Types/>".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("word/document.xml"))
            zip.write(documentXml.toByteArray())
            zip.closeEntry()
        }
        return bos.toByteArray()
    }
}