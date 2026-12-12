package io.github.artcraftandroid.procraft.zh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The words shown in Chinese: the table, its patterns, and what it leaves as it is. */
class ZhTest {
    @Test
    fun wordsComeOutInChinese() {
        assertEquals("圖庫", zh("Gallery"))
        assertEquals("鎖定透明像素", zh("Alpha Lock"))
        assertEquals("剪裁遮色片", zh("Clipping Mask"))
        assertEquals("快速填色", zh("ColorDrop"))
        assertEquals("線條平滑", zh("StreamLine"))
        assertEquals("複製", zh("Copy"))
        assertEquals("建立複本", zh("Duplicate"))
        assertEquals("擴充功能", zh("Plugins"))
        assertEquals("無法讀取此擴充筆刷。", zh("This plugin's brushes can't be read."))
        assertEquals("速選選單", zh("QuickMenu"))
        assertEquals("素描", zh("Sketching"))
    }

    @Test
    fun patternsPutBackWhatTheyMatched() {
        assertEquals("圖層 3", zh("Layer 3"))
        assertEquals("刪除「貓」？", zh("Delete “貓”?"))
        assertEquals("版本 1.2.0", zh("Version 1.2.0"))
        assertEquals("此畫布最多可容納 24 個圖層。", zh("This canvas holds at most 24 layers."))
    }

    @Test
    fun aNumberPlaceTakesOnlyANumber() {
        // "Layer {d0}" is for the names new layers get: a name typed after it stays as it is
        assertEquals("Layer cake", zh("Layer cake"))
    }

    @Test
    fun theMostParticularPatternWins() {
        assertEquals("網路：a.com，另有 2 個", zh("Network: a.com and 2 more"))
        assertEquals("網路：a.com", zh("Network: a.com"))
    }

    @Test
    fun aPlaceMarkedSoIsTranslatedInItsTurn() {
        assertEquals("已修正為圓形", zh("Snapped to a circle"))
        assertEquals("灰調紅色", zh("Grayish Red"))
        assertEquals("刪除 3 件作品？", zh("Delete 3 artworks?"))
    }

    @Test
    fun aTitleAndMessageOnTheirOwnLinesAreEachTranslated() {
        assertEquals("清除影片？\n此動作無法還原。", zh("Purge Video?\nThis can't be undone."))
        // a place stays within its line: the title isn't swallowed into the first pattern's place
        assertEquals(
            "檔案對 Pens 來說太大\n這個檔案對這台裝置上的 Pens 來說太大。因此改用內建讀取器輸入其中的筆刷，看起來可能會稍有不同。Pens 仍保持開啟。",
            zh(
                "File too big for Pens\nThis file is too big for Pens on this device. Its brushes came in with the built-in " +
                    "reader instead, so they may look a little different. Pens is still on.",
            ),
        )
    }

    @Test
    fun aPartTheTableDoesNotHoldKeepsThePatternOff() {
        // "Light {0}" is for a palette's colours, not a layer someone named
        assertEquals("淺藍色", zh("Light Blue"))
        assertEquals("Light rays", zh("Light rays"))
    }

    @Test
    fun whatTheTableDoesNotHoldStaysAsItIs() {
        assertEquals("My sketch", zh("My sketch"))
        assertEquals("42%", zh("42%"))
        assertEquals("", zh(""))
        assertEquals(null, zh(null as String?))
    }

    @Test
    fun aBlendModeIsNamedAsAMode() {
        assertEquals("濾色", zhBlend("Screen"))
        assertEquals("螢幕", zh("Screen"))
        assertEquals("增加", zhBlend("Add"))
        assertEquals("加入", zh("Add"))
        assertEquals("色彩增值", zhBlend("Multiply"))
    }

    @Test
    fun chineseIsToldFromOtherText() {
        // drawn without the tracking Inter has, in Taiwan's forms
        assertTrue(hasChinese("圖層 3"))
        assertTrue(hasChinese("「"))
        assertTrue(!hasChinese("Layer 3"))
        assertTrue(!hasChinese("42% · 1920 × 1080px"))
    }

    @Test
    fun everyLineOfTheTableReads() {
        var part = 1
        val seen = HashMap<String, String>()
        while (true) {
            val name = "zh_tw/${part++}.txt"
            val stream = javaClass.classLoader!!.getResourceAsStream(name) ?: break
            stream.bufferedReader(Charsets.UTF_8).readLines().forEachIndexed { i, line ->
                if (line.isBlank() || line.startsWith("#")) return@forEachIndexed
                val at = line.indexOf(" ⇒ ")
                assertTrue("$name:${i + 1} has no ⇒: $line", at > 0)
                val en = line.substring(0, at)
                val zh = line.substring(at + 3)
                assertTrue("$name:${i + 1} says nothing in Chinese", zh.isNotBlank())
                seen[en]?.let { assertEquals("$name:${i + 1} says “$en” two ways", it, zh) }
                seen[en] = zh
            }
        }
        assertTrue("the table has its parts", part > 5)
    }
}
