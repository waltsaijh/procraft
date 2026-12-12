package io.github.artcraftandroid.procraft.zh

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em

/**
 * The app's words in Taiwan's Traditional Chinese, put in as they are shown.
 *
 * The interface and the core (shared with the desktop, the iPad and Pocket) keep their English
 * words, which are also keys: icons are looked up by a blend mode's name, a brush set by its
 * name, and labels are saved with artworks. So nothing is translated where it is made: [Text]
 * and [zh] swap the English for its Chinese as it reaches the screen, from the table in the
 * resources' `zh_tw` folder.
 *
 * Each line of the table is `English ⇒ 中文`, `\n` standing for a new line. A line whose English
 * holds `{0}`, `{1}`… is a pattern: `{0}` matches any text, `{d0}` only a number; in the Chinese,
 * `{0}` puts back what it matched and `{~0}` puts it back translated in its turn. Anything the
 * table doesn't hold shows as it is, and so does a name someone typed.
 */
object Zh {
    /** A pattern, and for each placeholder number the regex group that holds it. */
    private class Pattern(val regex: Regex, val into: String, val group: Map<Int, Int>, val fixed: Int)

    // (before init, which reads the table with them)
    private const val SEPARATOR = " ⇒ "
    private val PLACE = Regex("""\{([d~]?)(\d)\}""")
    private val PUT = Regex("""\{(~?)(\d)\}""")

    private val words = HashMap<String, String>(4096)
    private val patterns = ArrayList<Pattern>()

    // results of the patterns, misses too: a string drawn every frame is worked out once
    private val made = object : LinkedHashMap<String, String>(512, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 2048
    }

    init {
        // the table's parts, zh_tw/1.txt on, read until one is missing
        var part = 1
        while (true) {
            val stream = Zh::class.java.classLoader?.getResourceAsStream("zh_tw/${part++}.txt") ?: break
            stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (line in lines) {
                    if (line.isBlank() || line.startsWith("#")) continue
                    val at = line.indexOf(SEPARATOR)
                    if (at <= 0) continue
                    val en = unescape(line.substring(0, at))
                    val zh = unescape(line.substring(at + SEPARATOR.length))
                    if (PLACE.containsMatchIn(en)) patterns += patternOf(en, zh) else words[en] = zh
                }
            }
        }
        // the most particular first: "Network: {0} and {d1} more" before "Network: {0}"
        patterns.sortByDescending { it.fixed }
    }

    /** [s] in Chinese, or [s] itself where the table has nothing for it. */
    fun t(s: String): String {
        if (s.isEmpty()) return s
        words[s]?.let { return it }
        if (s.none { it in 'A'..'Z' || it in 'a'..'z' }) return s
        synchronized(made) { made[s] }?.let { return it }
        val out = worked(s)
        synchronized(made) { made[s] = out }
        return out
    }

    private fun worked(s: String): String {
        // a word with its spaces or a full stop round it, as some labels are put together
        val trimmed = s.trim()
        if (trimmed.length != s.length && trimmed.isNotEmpty()) {
            words[trimmed]?.let { return s.replace(trimmed, it) }
        }
        for (p in patterns) {
            val m = p.regex.matchEntire(s) ?: continue
            // a part to translate that the table doesn't hold (a name someone typed, as "Light rays"
            // against "Light {0}"): not this pattern's string
            var whole = true
            val out = PUT.replace(p.into) { put ->
                val got = p.group[put.groupValues[2].toInt()]?.let { m.groupValues[it] }.orEmpty()
                if (put.groupValues[1] != "~") return@replace got
                val said = t(got)
                if (said == got && got.any { it in 'A'..'Z' || it in 'a'..'z' }) whole = false
                said
            }
            if (whole) return out
        }
        // a title and its message on lines of their own
        if ('\n' in s) {
            val lines = s.split('\n')
            val each = lines.map { t(it) }
            if (each != lines) return each.joinToString("\n")
        }
        return s
    }

    private fun patternOf(en: String, zh: String): Pattern {
        val out = StringBuilder()
        val group = HashMap<Int, Int>()
        var at = 0
        for ((i, m) in PLACE.findAll(en).withIndex()) {
            out.append(Regex.escape(en.substring(at, m.range.first)))
            out.append(if (m.groupValues[1] == "d") "([-+]?[0-9][0-9.,]*)" else "(.+?)")
            group[m.groupValues[2].toInt()] = i + 1
            at = m.range.last + 1
        }
        out.append(Regex.escape(en.substring(at)))
        // (a place is within one line: a title and its message on two are each matched on their own)
        return Pattern(Regex(out.toString()), zh, group, PLACE.replace(en, "").length)
    }

    private fun unescape(s: String) = s.replace("\\n", "\n").replace("\\t", "\t")
}

/** [s] in Chinese, as [Text] shows it: for what reaches the screen any other way. */
fun zh(s: String): String = Zh.t(s)

/** [s] in Chinese, or null kept null. */
@JvmName("zhOrNull")
fun zh(s: String?): String? = s?.let { Zh.t(it) }

/**
 * A blend mode's name in Chinese: a few of them are words that mean something else elsewhere
 * ("Screen" is 螢幕 in Prefs, 濾色 as a mode; "Add" 加入 in Actions, 增加 as a mode).
 */
fun zhBlend(name: String): String = BLEND_WORDS[name] ?: Zh.t(name)

private val BLEND_WORDS = mapOf("Screen" to "濾色", "Add" to "增加", "Normal" to "正常", "Color" to "顏色", "Hue" to "色相")

/**
 * The text's language for drawing: Inter has no Chinese, so the system's font draws it, and one
 * font holds the forms of several languages. Taiwan's, whatever the device is set to, so a
 * character looks as it is written there and its punctuation sits in the middle.
 */
val ZH_TW = androidx.compose.ui.text.intl.LocaleList("zh-TW")

/** Whether [s] holds Chinese (or full-width punctuation). */
internal fun hasChinese(s: CharSequence) = s.any { it in '\u2E80'..'\u9FFF' || it in '\uF900'..'\uFAFF' || it in '\uFF00'..'\uFFEF' }

/** [style] in Taiwan's forms, unless it names a language of its own. */
private fun inTaiwan(style: TextStyle) = if (style.localeList == null) style.copy(localeList = ZH_TW) else style

/**
 * The letter spacing for [shown]: Chinese at none, as the tighter tracking the interface gives
 * Inter would set its characters touching; anything else as asked.
 */
private fun spacingFor(shown: CharSequence, asked: TextUnit) = if (hasChinese(shown)) 0.em else asked

/** [style] with the theme's tracking taken off for Chinese, as [spacingFor] does a given spacing. */
private fun spacedFor(shown: CharSequence, style: TextStyle) = if (hasChinese(shown)) style.copy(letterSpacing = 0.em) else style

/** Material's Text, with its words in Chinese. */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    style: TextStyle = androidx.compose.material3.LocalTextStyle.current,
) {
    val shown = Zh.t(text)
    androidx.compose.material3.Text(
        text = shown, modifier = modifier, color = color, fontSize = fontSize, fontStyle = fontStyle,
        fontWeight = fontWeight, fontFamily = fontFamily, letterSpacing = spacingFor(shown, letterSpacing),
        textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight, overflow = overflow,
        softWrap = softWrap, maxLines = maxLines, minLines = minLines, style = inTaiwan(spacedFor(shown, style)),
    )
}

/** Material's Text for a styled string (its words put in Chinese where it is built), in Taiwan's forms. */
@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    style: TextStyle = androidx.compose.material3.LocalTextStyle.current,
) = androidx.compose.material3.Text(
    text = text, modifier = modifier, color = color, fontSize = fontSize, fontStyle = fontStyle,
    fontWeight = fontWeight, fontFamily = fontFamily, letterSpacing = spacingFor(text, letterSpacing),
    textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight, overflow = overflow,
    softWrap = softWrap, maxLines = maxLines, minLines = minLines, style = inTaiwan(spacedFor(text, style)),
)
