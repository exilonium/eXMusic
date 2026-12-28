package app.exmusic.exilonium.utils

import app.exmusic.providers.utils.sharedHttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Aligns synced lyrics onto a YouTube video's actual timeline (intros, skits, cuts, and slow
 * tempo drift) by matching character n-grams against the video's timestamped captions.
 */
object LyricsVideoSync {
    private const val PLAYER_URL = "https://www.youtube.com/youtubei/v1/player"
    private const val ANDROID_CLIENT_VERSION = "20.10.38"
    private const val MAX_CAPTION_CACHE_SIZE = 16
    private const val MAX_MAP_CACHE_SIZE = 64
    private const val MAX_GRAM_REPEATS = 60
    private const val MIN_LINE_SCORE = 0.34f
    private const val MAX_CANDIDATES = 4
    private const val JUMP_COST_PER_SEC = 0.25f
    private const val MAX_JUMP_COST = 0.8f
    private const val HIGH_SCORE = 0.75f
    private const val OUTLIER_MS = 2_000L
    private const val RUN_TOLERANCE_MS = 700L
    private const val RECENT_ANCHORS = 3
    private const val SMOOTH_REACH = 3
    private const val FIT_OUTLIER_MS = 300L
    private const val MAX_DRIFT_RATE = 0.1
    private const val MIN_RUN_ANCHORS = 2
    private const val MIN_ANCHORS = 3
    private const val MIN_MATCHED_SHARE = 0.3f
    private const val MIN_SHIFT_MS = 1_000L
    private const val DRIFT_JOIN_MS = 450L
    private const val MAX_DRIFT_SLOPE = 4L
    private const val MAX_REACH_MS = 30_000L

    private val pTagRegex = """<p\b[^>]*\bt="(\d+)"[^>]*>(.*?)</p>"""
        .toRegex(RegexOption.DOT_MATCHES_ALL)
    private val innerTagRegex = """<[^>]+>""".toRegex()
    private val bracketNoiseRegex = """^\[[^\]]*]$""".toRegex()
    private val nonWordRegex = """[^\p{L}\p{N}]+""".toRegex()
    private val htmlEntityRegex = """&(#x[0-9a-fA-F]+|#\d+|amp|lt|gt|quot|apos);""".toRegex()

    private val captionCache = object : LinkedHashMap<String, List<CaptionCue>?>(MAX_CAPTION_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<CaptionCue>?>?): Boolean =
            size > MAX_CAPTION_CACHE_SIZE
    }

    private val mapCache = object : LinkedHashMap<String, VideoMap?>(MAX_MAP_CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, VideoMap?>?): Boolean =
            size > MAX_MAP_CACHE_SIZE
    }

    internal data class CaptionCue(val startMs: Long, val text: String)

    private class Anchor(val lyricMs: Long, val videoMs: Long, val score: Float) {
        val deltaMs: Long get() = videoMs - lyricMs
    }

    private class Node(
        val line: Int,
        val lyricMs: Long,
        val videoMs: Long,
        val position: Int,
        val score: Float
    )

    private class Fit(val intercept: Double, val slope: Double) {
        fun at(ms: Long): Long = (intercept + slope * ms).toLong()
    }

    class Run(
        val fromSongMs: Long,
        val toSongMs: Long,
        val deltaMs: Long,
        val songTimes: LongArray,
        val pointDeltas: LongArray
    ) {
        val firstDeltaMs: Long get() = if (pointDeltas.isNotEmpty()) pointDeltas[0] else deltaMs
        val lastDeltaMs: Long get() = if (pointDeltas.isNotEmpty()) pointDeltas[pointDeltas.lastIndex] else deltaMs

        val driftRate: Double
            get() {
                if (songTimes.size < 2) return 0.0
                val span = (songTimes[songTimes.lastIndex] - songTimes[0]).coerceAtLeast(1L)
                return (pointDeltas[pointDeltas.lastIndex] - pointDeltas[0]).toDouble() / span
            }

        fun deltaAt(songMs: Long): Long {
            if (songTimes.size < 2) return firstDeltaMs
            val firstMs = songTimes[0]
            val lastMs = songTimes[songTimes.lastIndex]
            if (songMs <= firstMs) {
                return firstDeltaMs - (driftRate * minOf(firstMs - songMs, MAX_REACH_MS)).roundToLong()
            }
            if (songMs >= lastMs) {
                return lastDeltaMs + (driftRate * minOf(songMs - lastMs, MAX_REACH_MS)).roundToLong()
            }
            var lo = 0
            var hi = songTimes.lastIndex
            while (lo + 1 < hi) {
                val mid = (lo + hi) ushr 1
                if (songTimes[mid] < songMs) lo = mid else hi = mid
            }
            return interpolate(songTimes[lo], pointDeltas[lo], songTimes[hi], pointDeltas[hi], songMs)
        }
    }

    class VideoMap(val runs: List<Run>) {
        val isShifted: Boolean
            get() = runs.any { run ->
                abs(run.deltaMs) >= MIN_SHIFT_MS || run.pointDeltas.any { abs(it) >= MIN_SHIFT_MS }
            }

        fun deltaAt(songMs: Long): Long {
            val after = runs.indexOfFirst { it.toSongMs >= songMs }
            if (after == -1) return runs.last().deltaAt(songMs)
            val run = runs[after]
            if (songMs >= run.fromSongMs || after == 0) return run.deltaAt(songMs)
            val before = runs[after - 1]
            val gap = run.fromSongMs - before.toSongMs
            val jump = run.firstDeltaMs - before.lastDeltaMs
            val drifting = before.songTimes.size > 1 && run.songTimes.size > 1
            val expected = before.lastDeltaMs + before.driftRate * gap
            if (drifting && abs(run.firstDeltaMs - expected) <= DRIFT_JOIN_MS && abs(jump) * MAX_DRIFT_SLOPE <= gap) {
                return interpolate(before.toSongMs, before.lastDeltaMs, run.fromSongMs, run.firstDeltaMs, songMs)
            }
            return if (songMs - before.toSongMs < run.fromSongMs - songMs) {
                before.deltaAt(songMs)
            } else {
                run.deltaAt(songMs)
            }
        }

        fun videoMsAt(songMs: Long): Long = (songMs + deltaAt(songMs)).coerceAtLeast(0L)

        fun remap(sentences: List<LyricSentence>): List<LyricSentence> = sentences.map { sentence ->
            val shift = deltaAt(sentence.startMs)
            val newStart = (sentence.startMs + shift).coerceAtLeast(0L)
            val newEnd = (sentence.endMs + shift).coerceAtLeast(newStart)
            if (sentence.words.isEmpty()) {
                sentence.copy(startMs = newStart, endMs = newEnd)
            } else {
                sentence.copy(
                    startMs = newStart,
                    endMs = newEnd,
                    words = sentence.words.map { w ->
                        w.copy(
                            startMs = (w.startMs + shift).coerceAtLeast(0L),
                            endMs = (w.endMs + shift).coerceAtLeast(0L)
                        )
                    }
                )
            }
        }
    }

    suspend fun alignVideoMap(
        videoId: String,
        sentences: List<LyricSentence>,
        cacheTag: Int
    ): VideoMap? {
        val cacheKey = "$videoId|$cacheTag"
        synchronized(mapCache) {
            if (mapCache.containsKey(cacheKey)) return mapCache[cacheKey]
        }

        val cues = withContext(Dispatchers.IO) {
            synchronized(captionCache) {
                if (captionCache.containsKey(videoId)) return@withContext captionCache[videoId]
            }
            val fetched = try {
                fetchCaptionCues(videoId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            synchronized(captionCache) { captionCache[videoId] = fetched }
            fetched
        } ?: return null.also { synchronized(mapCache) { mapCache[cacheKey] = null } }

        val map = withContext(Dispatchers.Default) {
            align(sentences.filter { it.text.isNotBlank() }, cues)?.takeIf { it.isShifted }
        }

        synchronized(mapCache) { mapCache[cacheKey] = map }
        return map
    }

    private suspend fun fetchCaptionCues(videoId: String): List<CaptionCue>? {
        val body = JSONObject()
            .put("videoId", videoId)
            .put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "ANDROID")
                        .put("clientVersion", ANDROID_CLIENT_VERSION)
                )
            )
            .toString()

        val playerJson = sharedHttpClient.post(PLAYER_URL) {
            contentType(ContentType.Application.Json)
            setBody(body)
        }.bodyAsText()

        val tracks = JSONObject(playerJson)
            .optJSONObject("captions")
            ?.optJSONObject("playerCaptionsTracklistRenderer")
            ?.optJSONArray("captionTracks")
            ?: return null
        val captionUrl = pickCaptionUrl(tracks) ?: return null
        return parseTimedText(sharedHttpClient.get(captionUrl).bodyAsText())
    }

    private fun pickCaptionUrl(tracks: JSONArray): String? {
        val parsed = (0 until tracks.length()).mapNotNull { i ->
            val track = tracks.optJSONObject(i) ?: return@mapNotNull null
            val url = track.optString("baseUrl").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            Triple(url, track.optString("languageCode").startsWith("en"), track.optString("kind") == "asr")
        }
        return parsed.firstOrNull { it.third && it.second }?.first
            ?: parsed.firstOrNull { it.third }?.first
            ?: parsed.firstOrNull { it.second }?.first
            ?: parsed.firstOrNull()?.first
    }

    internal fun parseTimedText(xml: String): List<CaptionCue> =
        pTagRegex.findAll(xml).mapNotNull { match ->
            val startMs = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
            val rawText = match.groupValues[2].replace(innerTagRegex, "")
            val text = unescapeHtml(rawText).replace('\n', ' ').trim()
            if (text.isEmpty() || bracketNoiseRegex.matches(text)) null
            else CaptionCue(startMs, text)
        }.toList()

    internal fun align(sentences: List<LyricSentence>, cues: List<CaptionCue>): VideoMap? {
        val (stream, cueStarts) = buildCaptionStream(cues) ?: return null
        val gram = if (isMostlyCjk(stream)) 2 else 3
        val index = buildGramIndex(stream, gram)
        val usable = sentences.mapNotNull { s ->
            normalize(s.text).takeIf { it.length >= gram + 2 }?.let { it to s.startMs }
        }
        if (usable.size < MIN_ANCHORS) return null

        val nodes = ArrayList<Node>()
        usable.forEachIndexed { lineIndex, (norm, startMs) ->
            for ((pos, score) in candidatePositions(norm, gram, index)) {
                nodes += Node(lineIndex, startMs, timeAt(cueStarts, pos), pos, score)
            }
        }
        val anchors = dropOutliers(bestPath(nodes).map { Anchor(it.lyricMs, it.videoMs, it.score) })
        if (anchors.size < MIN_ANCHORS || anchors.size < usable.size * MIN_MATCHED_SHARE) return null
        val runs = runsOf(anchors) ?: return null
        return VideoMap(runs)
    }

    private fun buildCaptionStream(cues: List<CaptionCue>): Pair<String, List<Pair<Int, Long>>>? {
        val stream = StringBuilder()
        val cueStarts = ArrayList<Pair<Int, Long>>(cues.size)
        for (cue in cues) {
            val norm = normalize(cue.text)
            if (norm.isNotEmpty()) {
                cueStarts += stream.length to cue.startMs
                stream.append(norm)
            }
        }
        return if (stream.length >= 6) stream.toString() to cueStarts else null
    }

    private fun buildGramIndex(stream: CharSequence, gram: Int): Map<String, IntArray> {
        val map = HashMap<String, MutableList<Int>>()
        for (i in 0..stream.length - gram) {
            val key = stream.substring(i, i + gram)
            val list = map.getOrPut(key) { ArrayList() }
            if (list.size <= MAX_GRAM_REPEATS) list += i
        }
        return map.filterValues { it.size <= MAX_GRAM_REPEATS }
            .mapValues { (_, v) -> v.toIntArray() }
    }

    private fun candidatePositions(
        line: String,
        gram: Int,
        index: Map<String, IntArray>
    ): List<Pair<Int, Float>> {
        val gramCount = line.length - gram + 1
        if (gramCount <= 0) return emptyList()
        val bucketWidth = maxOf(4, line.length / 4)
        val votes = HashMap<Int, Int>()
        val starts = HashMap<Int, MutableList<Int>>()

        for (offset in 0 until gramCount) {
            val hits = index[line.substring(offset, offset + gram)] ?: continue
            val seen = HashSet<Int>()
            for (hit in hits) {
                val start = hit - offset
                if (start < 0) continue
                val bucket = start / bucketWidth
                for (b in bucket - 1..bucket + 1) {
                    if (seen.add(b)) votes[b] = (votes[b] ?: 0) + 1
                }
                starts.getOrPut(bucket) { ArrayList() } += start
            }
        }

        return pickTopCandidates(votes, starts, gramCount)
    }

    private fun pickTopCandidates(
        votes: Map<Int, Int>,
        starts: Map<Int, List<Int>>,
        gramCount: Int
    ): List<Pair<Int, Float>> {
        val picked = ArrayList<Pair<Int, Float>>(MAX_CANDIDATES)
        val taken = ArrayList<Int>(MAX_CANDIDATES)
        val ranked = votes.entries
            .sortedByDescending { it.value }
            .takeWhile { it.value.toFloat() / gramCount >= MIN_LINE_SCORE }
        for ((bucket, count) in ranked) {
            if (picked.size >= MAX_CANDIDATES) break
            if (taken.none { abs(it - bucket) <= 2 }) {
                val near = (bucket - 1..bucket + 1).flatMap { starts[it].orEmpty() }.sorted()
                if (near.isNotEmpty()) {
                    taken += bucket
                    picked += near[near.size / 2] to (count.toFloat() / gramCount).coerceAtMost(1f)
                }
            }
        }
        return picked
    }

    private fun bestPath(nodes: List<Node>): List<Node> {
        if (nodes.isEmpty()) return emptyList()
        val sorted = nodes.sortedWith(compareBy({ it.line }, { it.position }))
        val total = FloatArray(sorted.size)
        val previous = IntArray(sorted.size) { -1 }

        for (i in sorted.indices) {
            val node = sorted[i]
            total[i] = node.score
            for (j in 0 until i) {
                val before = sorted[j]
                if (before.line < node.line && before.position < node.position && before.videoMs <= node.videoMs) {
                    val jump = abs((node.videoMs - node.lyricMs) - (before.videoMs - before.lyricMs))
                    val penalty = min(jump / 1000f * JUMP_COST_PER_SEC, MAX_JUMP_COST)
                    val candidate = total[j] - penalty + node.score
                    if (candidate > total[i]) {
                        total[i] = candidate
                        previous[i] = j
                    }
                }
            }
        }

        var at = total.indices.maxBy { total[it] }
        val path = ArrayList<Node>()
        while (at != -1) {
            path += sorted[at]
            at = previous[at]
        }
        return path.asReversed()
    }

    private fun dropOutliers(anchors: List<Anchor>): List<Anchor> = anchors.filterIndexed { i, anchor ->
        if (anchor.score >= HIGH_SCORE) return@filterIndexed true
        val from = maxOf(0, i - 2)
        val to = minOf(anchors.lastIndex, i + 2)
        val neighbours = (from..to).filter { it != i }.map { anchors[it].deltaMs }
        neighbours.size < 2 || abs(anchor.deltaMs - median(neighbours)) <= OUTLIER_MS
    }

    private fun runsOf(anchors: List<Anchor>): List<Run>? {
        val groups = ArrayList<MutableList<Anchor>>()
        for (anchor in anchors) {
            val current = groups.lastOrNull()
            val recent = current?.takeLast(RECENT_ANCHORS)?.map { it.deltaMs }
            if (current != null && recent != null && abs(anchor.deltaMs - median(recent)) <= RUN_TOLERANCE_MS) {
                current += anchor
            } else {
                groups += mutableListOf(anchor)
            }
        }
        val steady = groups.filter { it.size >= MIN_RUN_ANCHORS }
        if (steady.isEmpty()) return null
        return steady.map { group ->
            val times = LongArray(group.size) { group[it].lyricMs }
            val deltas = LongArray(group.size) { smoothedDelta(group, it) }
            Run(times[0], times[times.lastIndex], median(group.map { it.deltaMs }), times, deltas)
        }
    }

    private fun smoothedDelta(group: List<Anchor>, i: Int): Long {
        val from = maxOf(0, i - SMOOTH_REACH)
        val to = minOf(group.size, i + SMOOTH_REACH + 1)
        var window = group.subList(from, to)
        if (window.size < 3) return median(window.map { it.deltaMs })
        val first = fitLine(window)
        val kept = window.filter { abs(it.deltaMs - first.at(it.lyricMs)) <= FIT_OUTLIER_MS }
        if (kept.size >= 3) window = kept
        return fitLine(window).at(group[i].lyricMs)
    }

    private fun fitLine(anchors: List<Anchor>): Fit {
        val meanX = anchors.sumOf { it.lyricMs.toDouble() } / anchors.size
        val meanY = anchors.sumOf { it.deltaMs.toDouble() } / anchors.size
        var top = 0.0
        var bottom = 0.0
        for (anchor in anchors) {
            val dx = anchor.lyricMs - meanX
            top += dx * (anchor.deltaMs - meanY)
            bottom += dx * dx
        }
        val slope = if (bottom > 0.0) (top / bottom).coerceIn(-MAX_DRIFT_RATE, MAX_DRIFT_RATE) else 0.0
        return Fit(meanY - slope * meanX, slope)
    }

    private fun timeAt(cueStarts: List<Pair<Int, Long>>, pos: Int): Long {
        var lo = 0
        var hi = cueStarts.lastIndex
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            if (cueStarts[mid].first <= pos) lo = mid else hi = mid - 1
        }
        return cueStarts[lo].second
    }

    private fun interpolate(fromMs: Long, fromDelta: Long, toMs: Long, toDelta: Long, atMs: Long): Long {
        if (toMs <= fromMs) return toDelta
        val t = (atMs - fromMs).toDouble() / (toMs - fromMs)
        return fromDelta + ((toDelta - fromDelta) * t.coerceIn(0.0, 1.0)).roundToLong()
    }

    private fun normalize(text: String): String =
        text.lowercase().replace(nonWordRegex, "")

    private fun isMostlyCjk(text: CharSequence): Boolean {
        var cjk = 0
        for (i in 0 until text.length) {
            val code = text[i].code
            if (code in 0x3040..0x9FFF || code in 0xAC00..0xD7AF) cjk++
        }
        return cjk * 2 > text.length
    }

    private fun median(values: List<Long>): Long {
        val sorted = values.sorted()
        return sorted[sorted.size / 2]
    }

    private fun unescapeHtml(raw: String): String = htmlEntityRegex.replace(raw) { match ->
        when (val entity = match.groupValues[1]) {
            "amp" -> "&"
            "lt" -> "<"
            "gt" -> ">"
            "quot" -> "\""
            "apos" -> "'"
            else -> decodeNumericEntity(entity) ?: match.value
        }
    }

    private fun decodeNumericEntity(entity: String): String? {
        val code = if (entity.startsWith("#x")) entity.substring(2).toIntOrNull(16)
        else entity.substring(1).toIntOrNull()
        return code?.toChar()?.toString()
    }
}
