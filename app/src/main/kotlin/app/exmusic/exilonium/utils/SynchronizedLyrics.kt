package app.exmusic.exilonium.utils

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.collections.immutable.ImmutableList
import kotlinx.parcelize.Parcelize
import org.json.JSONObject
import java.util.Locale

@Immutable
@Parcelize
data class LyricWord(
    val text: String,
    val startMs: Long,
    val endMs: Long
) : Parcelable

@Immutable
@Parcelize
data class LyricSentence(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val words: List<LyricWord> = emptyList(),
    val agent: String? = null
) : Parcelable {
    val isWordSynced: Boolean get() = words.isNotEmpty()
}

@Parcelize
@Immutable
data class SynchronizedLyricsState(
    val sentences: List<LyricSentence>?,
    val offset: Long
) : Parcelable

@Stable
class SynchronizedLyrics(
    val sentences: ImmutableList<LyricSentence>,
    val positionProvider: () -> Long
) {
    var index by mutableIntStateOf(currentIndex)
        private set

    private fun nextSentenceIndex(position: Long): Int {
        var lo = 0
        var hi = sentences.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (sentences[mid].startMs <= position) lo = mid + 1 else hi = mid
        }
        return lo
    }

    private val currentIndex: Int
        get() = (nextSentenceIndex(positionProvider()) - 1).coerceAtLeast(0)

    fun update(): Boolean {
        val newIndex = currentIndex
        return if (newIndex != index) {
            index = newIndex
            true
        } else false
    }

    fun seekToIndex(targetIndex: Int) {
        if (sentences.isEmpty()) return
        index = targetIndex.coerceIn(0, sentences.lastIndex)
    }

    fun millisUntilNextSentence(): Long? {
        val position = positionProvider()
        val next = nextSentenceIndex(position)
        return if (next < sentences.size) sentences[next].startMs - position else null
    }
}

object SynchronizedLyricsParser {
    private val lyricRegex = """^\[(\d{1,2}):(\d{2})(?:[.:](\d{2,3}))?](.*)$""".toRegex()
    private val enhancedWordRegex = """<(\d{1,2}):(\d{2})(?:[.:](\d{2,3}))?>""".toRegex()

    fun parse(raw: String): SynchronizedLyricsState {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) {
            return parseJson(trimmed)
        }
        return parseLrc(trimmed)
    }

    fun hasWordSync(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) {
            return parseJson(trimmed).sentences?.any { it.isWordSynced } == true
        }
        return enhancedWordRegex.containsMatchIn(trimmed)
    }

    fun extractPlainText(raw: String): String? {
        val trimmed = raw.trim()
        val lines = parse(trimmed).sentences
            ?.filter { it.text.isNotBlank() }
            ?.map { it.text }
            ?: return null
        return lines.joinToString("\n").takeIf { it.isNotBlank() }
    }

    fun toLrcString(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return raw
        val state = parseJson(trimmed)
        val sentences = state.sentences ?: return raw
        val sb = StringBuilder()
        for (s in sentences) {
            if (s.text.isBlank()) continue
            val m = s.startMs / 60000
            val sec = (s.startMs % 60000) / 1000
            val ms = (s.startMs % 1000) / 10
            val tag = String.format(Locale.ROOT, "[%02d:%02d.%02d]", m, sec, ms)
            sb.append(tag).append(s.text).append("\n")
        }
        return sb.toString().trimEnd()
    }

    private fun parseJson(jsonStr: String): SynchronizedLyricsState = runCatching {
        val root = JSONObject(jsonStr)
        val lyricsArray = root.optJSONArray("lyrics") ?: return SynchronizedLyricsState(null, 0L)
        val parsed = mutableListOf<LyricSentence>()

        for (i in 0 until lyricsArray.length()) {
            val lineObj = lyricsArray.getJSONObject(i)
            val text = lineObj.optString("text", "")
            val startMs = (lineObj.optDouble("start_time", 0.0) * 1000).toLong()
            val endMs = (lineObj.optDouble("end_time", (startMs / 1000.0) + 3.0) * 1000).toLong()

            val syllabusArray = lineObj.optJSONArray("syllabus")
            val words = mutableListOf<LyricWord>()
            if (syllabusArray != null && syllabusArray.length() > 0) {
                for (j in 0 until syllabusArray.length()) {
                    val sylObj = syllabusArray.getJSONObject(j)
                    val wText = sylObj.optString("text", "")
                    val wStart = (sylObj.optDouble("start_time", 0.0) * 1000).toLong()
                    val wEnd = (sylObj.optDouble("end_time", wStart / 1000.0) * 1000).toLong()
                    words.add(LyricWord(text = wText, startMs = wStart, endMs = wEnd))
                }
            }
            parsed.add(
                LyricSentence(
                    text = text,
                    startMs = startMs,
                    endMs = endMs,
                    words = words,
                    agent = lineObj.optString("agent").takeIf { it.isNotBlank() }
                )
            )
        }

        if (parsed.isEmpty()) return SynchronizedLyricsState(null, 0L)
        parsed.sortBy { it.startMs }

        val sentences = mutableListOf<LyricSentence>()
        var lastEndMs = 0L
        for (sentence in parsed) {
            if (sentence.startMs - lastEndMs >= 4000L) {
                sentences.add(
                    LyricSentence(
                        text = "",
                        startMs = lastEndMs,
                        endMs = sentence.startMs,
                        words = emptyList()
                    )
                )
            }
            sentences.add(sentence)
            lastEndMs = maxOf(lastEndMs, sentence.endMs)
        }

        SynchronizedLyricsState(sentences, 0L)
    }.getOrDefault(SynchronizedLyricsState(null, 0L))

    private fun parseTimestamp(min: String, sec: String, msPart: String): Long {
        val minutes = min.toLongOrNull() ?: 0L
        val seconds = sec.toLongOrNull() ?: 0L
        val millis = when (msPart.length) {
            1 -> (msPart.toLongOrNull() ?: 0L) * 100
            2 -> (msPart.toLongOrNull() ?: 0L) * 10
            else -> msPart.take(3).toLongOrNull() ?: 0L
        }
        return minutes * 60000L + seconds * 1000L + millis
    }

    private fun parseOffset(line: String): Long? {
        if (!line.startsWith("[offset:", ignoreCase = true)) return null
        return line.substringAfter(":").substringBefore("]").trim().toLongOrNull()
    }

    private fun decodeHtmlEntities(text: String): String = text
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&amp;", "&")

    private fun parseEnhancedWords(content: String, lineTimestamp: Long, lineEndMs: Long): List<LyricWord> {
        val wordMatches = enhancedWordRegex.findAll(content).toList()
        if (wordMatches.isEmpty()) return emptyList()

        val parsedWords = mutableListOf<LyricWord>()
        var lastIdx = 0
        var currentTagTime = lineTimestamp

        for (wm in wordMatches) {
            val preText = decodeHtmlEntities(content.substring(lastIdx, wm.range.first))
            if (preText.isNotEmpty()) {
                parsedWords.add(LyricWord(text = preText, startMs = currentTagTime, endMs = currentTagTime))
            }
            val (wMin, wSec, wMsPart) = wm.destructured
            currentTagTime = parseTimestamp(wMin, wSec, wMsPart)
            lastIdx = wm.range.last + 1
        }
        val tailText = decodeHtmlEntities(content.substring(lastIdx))
        if (tailText.isNotEmpty()) {
            parsedWords.add(LyricWord(text = tailText, startMs = currentTagTime, endMs = currentTagTime))
        }

        for (wIdx in 0 until parsedWords.size - 1) {
            val nextStart = parsedWords[wIdx + 1].startMs
            if (nextStart > parsedWords[wIdx].startMs) {
                parsedWords[wIdx] = parsedWords[wIdx].copy(endMs = nextStart)
            }
        }
        if (parsedWords.isNotEmpty() && parsedWords.last().endMs <= parsedWords.last().startMs) {
            parsedWords[parsedWords.lastIndex] = parsedWords.last().copy(endMs = lineEndMs)
        }
        return parsedWords
    }

    private fun parseLrc(lrcText: String): SynchronizedLyricsState {
        var offset = 0L
        val rawSentences = mutableListOf<Pair<Long, String>>()

        for (line in lrcText.lines()) {
            val trimmed = line.trim()
            val parsedOffset = parseOffset(trimmed)
            if (parsedOffset != null) {
                offset = parsedOffset
            } else {
                val match = lyricRegex.find(trimmed)
                if (match != null) {
                    val (min, sec, msPart, content) = match.destructured
                    val timestamp = parseTimestamp(min, sec, msPart)
                    rawSentences.add(timestamp to content.trim())
                }
            }
        }

        if (rawSentences.isEmpty()) return SynchronizedLyricsState(null, 0L)
        rawSentences.sortBy { it.first }

        val sentences = mutableListOf<LyricSentence>()
        var lastEndMs = 0L
        for (index in rawSentences.indices) {
            val (timestamp, content) = rawSentences[index]
            if (timestamp - lastEndMs >= 4000L) {
                sentences.add(
                    LyricSentence(
                        text = "",
                        startMs = lastEndMs,
                        endMs = timestamp,
                        words = emptyList()
                    )
                )
            }
            val nextTime = rawSentences.getOrNull(index + 1)?.first ?: (timestamp + 4000L)
            val endMs = if (nextTime > timestamp) nextTime else timestamp + 4000L
            val words = parseEnhancedWords(content, timestamp, endMs)
            val cleanText = decodeHtmlEntities(
                if (words.isNotEmpty()) content.replace(enhancedWordRegex, "") else content
            ).trim()

            sentences.add(
                LyricSentence(
                    text = cleanText,
                    startMs = timestamp,
                    endMs = endMs,
                    words = words
                )
            )
            lastEndMs = endMs
        }

        return SynchronizedLyricsState(sentences = sentences, offset = offset)
    }
}
