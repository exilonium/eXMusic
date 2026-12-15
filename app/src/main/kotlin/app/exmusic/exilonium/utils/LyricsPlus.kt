package app.exmusic.exilonium.utils

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

object LyricsPlus {
    private val pRegex = """<p\b([^>]*)>(.*?)</p>"""
        .toRegex(RegexOption.DOT_MATCHES_ALL)
    private val beginRegex = """begin="([^"]+)"""".toRegex()
    private val endRegex = """end="([^"]+)"""".toRegex()
    private val agentRegex = """(?:ttm:)?agent=["']([^"']+)["']""".toRegex()
    private val spanRegex = """<span\s+begin="([^"]+)"\s+end="([^"]+)"[^>]*>([^<]*)</span>([^<]*)"""
        .toRegex()

    internal fun httpGet(
        urlStr: String,
        timeoutMs: Int = 5000,
        headers: Map<String, String> = emptyMap()
    ): String? = runCatching {
        var currentUrl = urlStr
        var redirects = 0
        while (redirects < 3) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                setRequestProperty("Accept", "application/json, text/plain, */*")
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
            }
            try {
                val code = conn.responseCode
                if (code in 301..308) {
                    val loc = conn.getHeaderField("Location") ?: return null
                    currentUrl = if (loc.startsWith("http")) loc else URL(URL(currentUrl), loc).toString()
                    redirects++
                    continue
                }
                if (code == 200) {
                    return conn.inputStream.bufferedReader().use { it.readText() }
                }
                return null
            } finally {
                conn.disconnect()
            }
        }
        null
    }.getOrNull()

    private fun parseTimeMs(timeStr: String): Long {
        val parts = timeStr.trim().split(":")
        return when (parts.size) {
            3 -> ((parts[0].toDoubleOrNull() ?: 0.0) * 3600000 +
                (parts[1].toDoubleOrNull() ?: 0.0) * 60000 +
                (parts[2].toDoubleOrNull() ?: 0.0) * 1000).toLong()

            2 -> ((parts[0].toDoubleOrNull() ?: 0.0) * 60000 +
                (parts[1].toDoubleOrNull() ?: 0.0) * 1000).toLong()

            else -> ((parts[0].toDoubleOrNull() ?: 0.0) * 1000).toLong()
        }
    }

    internal fun parseKpoeLines(lyrics: JSONArray): JSONArray {
        val outLines = JSONArray()
        for (i in 0 until lyrics.length()) {
            val item = lyrics.optJSONObject(i) ?: continue
            val time = item.optLong("time", 0L)
            val dur = item.optLong("duration", 0L)
            val text = item.optString("text", "")
            val sylArr = item.optJSONArray("syllabus")
            val outSyl = JSONArray()
            if (sylArr != null) {
                for (j in 0 until sylArr.length()) {
                    val s = sylArr.optJSONObject(j) ?: continue
                    val sTime = s.optLong("time", 0L)
                    val sDur = s.optLong("duration", 0L)
                    outSyl.put(
                        JSONObject().apply {
                            put("text", s.optString("text", ""))
                            put("start_time", sTime / 1000.0)
                            put("end_time", (sTime + sDur) / 1000.0)
                        }
                    )
                }
            }
            val agent = item.optJSONObject("element")?.optString("singer")?.takeIf { it.isNotBlank() }
                ?: item.optString("agent").takeIf { it.isNotBlank() }
                ?: item.optString("singer").takeIf { it.isNotBlank() }
            outLines.put(
                JSONObject().apply {
                    put("text", text)
                    put("start_time", time / 1000.0)
                    put("end_time", (time + dur) / 1000.0)
                    put("syllabus", outSyl)
                    if (agent != null) put("agent", agent)
                }
            )
        }
        return outLines
    }

    fun cleanTitle(title: String): String = title
        .replace(
            Regex(
                """\s*[\(\[](?:official|music|video|audio|lyric|lyrics|hd|4k|visualizer|remastered)[^\)\]]*[\)\]]""",
                RegexOption.IGNORE_CASE
            ),
            ""
        )
        .replace(
            Regex("""\s*[\(\[](?:feat\.|ft\.)[^\)\]]*[\)\]]""", RegexOption.IGNORE_CASE),
            ""
        )
        .replace(
            Regex("""\s*-\s*(?:official|music|video|audio|lyric|lyrics|hd|4k).*$""", RegexOption.IGNORE_CASE),
            ""
        )
        .trim()
        .ifEmpty { title.trim() }

    fun cleanArtist(artist: String): String = artist
        .replace(Regex("""\s*-\s*Topic""", RegexOption.IGNORE_CASE), "")
        .trim()
        .ifEmpty { artist.trim() }

    private fun scoreMatch(title: String, target: String, duration: Long, targetDuration: Long): Int {
        val exact = title == target
        val contains = title.contains(target) || target.contains(title)
        val durMatch = targetDuration > 0 && kotlin.math.abs(duration - targetDuration) <= 4
        return when {
            exact && durMatch -> 100
            exact -> 80
            contains && durMatch -> 60
            contains -> 40
            else -> 0
        }
    }

    private fun findBestHit(
        hits: JSONArray,
        targetTitle: String,
        targetDurationSec: Long
    ): JSONObject? {
        val cleanTarget = cleanTitle(targetTitle).lowercase()
        var bestHit: JSONObject? = null
        var bestScore = 0

        for (i in 0 until hits.length()) {
            val hit = hits.optJSONObject(i)
            if (hit != null) {
                val hitTitle = cleanTitle(hit.optString("title", "")).lowercase()
                val hitDur = hit.optDouble("duration", 0.0).toLong()
                val score = scoreMatch(hitTitle, cleanTarget, hitDur, targetDurationSec)
                if (score > bestScore) {
                    bestScore = score
                    bestHit = hit
                }
            }
        }

        return if (bestScore >= 40) bestHit else null
    }

    private fun findBestResult(
        results: JSONArray,
        targetTitle: String,
        targetDurationSec: Long
    ): JSONObject? {
        val cleanTarget = cleanTitle(targetTitle).lowercase()
        var bestResult: JSONObject? = null
        var bestScore = 0

        for (i in 0 until results.length()) {
            val res = results.optJSONObject(i)
            if (res != null && res.optString("timing_type") == "word") {
                val trackName = cleanTitle(res.optString("track_name", "")).lowercase()
                val dur = res.optLong("duration", 0L)
                val score = scoreMatch(trackName, cleanTarget, dur, targetDurationSec)
                if (score > bestScore) {
                    bestScore = score
                    bestResult = res
                }
            }
        }

        return if (bestScore >= 40) bestResult else null
    }

    internal fun fetchLrcRedMatch(title: String, artist: String, durationSec: Long): String? {
        val cTitle = cleanTitle(title)
        val cArtist = cleanArtist(artist)
        val qTitle = URLEncoder.encode(cTitle, "UTF-8")
        val qArtist = URLEncoder.encode(cArtist, "UTF-8")
        val url = "https://lrc.red/match.json?title=$qTitle&artist=$qArtist"
        val raw = httpGet(url) ?: return null
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val hits = root.optJSONArray("hits") ?: return null
        if (hits.length() == 0) return null

        val hit = findBestHit(hits, cTitle, durationSec) ?: return null
        val isrc = hit.optString("isrc", "")
        if (isrc.isBlank()) return null

        val songRaw = httpGet("https://lrc.red/s/$isrc.song.json") ?: return null
        val songObj = runCatching { JSONObject(songRaw) }.getOrNull() ?: return null
        val ttml = songObj.optString("source", "")
        if (ttml.isNotBlank()) {
            return parseTtml(ttml)
        }
        return null
    }

    internal fun fetchKpoe(title: String, artist: String, durationSec: Long): String? {
        val cTitle = cleanTitle(title)
        val cArtist = cleanArtist(artist)
        val qTitle = URLEncoder.encode(cTitle, "UTF-8")
        val qArtist = URLEncoder.encode(cArtist, "UTF-8")
        val durParam = if (durationSec > 0) "&duration=$durationSec" else ""
        val endpoints = listOf(
            "https://lyricsplus.prjktla.my.id/v2/lyrics/get?title=$qTitle&artist=$qArtist$durParam",
            "https://lyricsplus.binimum.org/v2/lyrics/get?title=$qTitle&artist=$qArtist$durParam"
        )
        return endpoints.firstNotNullOfOrNull { url ->
            val raw = httpGet(url) ?: return@firstNotNullOfOrNull null
            val root = runCatching { JSONObject(raw) }.getOrNull() ?: return@firstNotNullOfOrNull null
            val lyrics = root.optJSONArray("lyrics") ?: return@firstNotNullOfOrNull null
            if (lyrics.length() == 0) return@firstNotNullOfOrNull null

            val outLines = parseKpoeLines(lyrics)
            JSONObject().apply {
                put("type", root.optString("type", "Word"))
                put("lyrics", outLines)
            }.toString()
        }
    }

    private fun parseTtmlLine(attrs: String, inner: String): JSONObject? {
        val beginStr = beginRegex.find(attrs)?.groupValues?.get(1) ?: return null
        val endStr = endRegex.find(attrs)?.groupValues?.get(1) ?: return null
        val agent = agentRegex.find(attrs)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
        val pBegin = parseTimeMs(beginStr) / 1000.0
        val pEnd = parseTimeMs(endStr) / 1000.0
        val outSyl = JSONArray()
        val textBuilder = StringBuilder()

        for (sm in spanRegex.findAll(inner)) {
            val (sBeginStr, sEndStr, sText, sTail) = sm.destructured
            val word = sText + sTail
            textBuilder.append(word)
            outSyl.put(
                JSONObject().apply {
                    put("text", word)
                    put("start_time", parseTimeMs(sBeginStr) / 1000.0)
                    put("end_time", parseTimeMs(sEndStr) / 1000.0)
                }
            )
        }

        val lineText = if (outSyl.length() > 0) textBuilder.toString()
        else inner.replace("<[^>]*>".toRegex(), "").trim()
        if (lineText.isBlank()) return null

        return JSONObject().apply {
            put("text", lineText)
            put("start_time", pBegin)
            put("end_time", if (pEnd > pBegin) pEnd else pBegin + 3.0)
            put("syllabus", outSyl)
            if (agent != null) put("agent", agent)
        }
    }

    internal fun parseTtml(ttml: String): String? {
        var normalized = ttml.replace("\uFEFF", "").trim()
        if (normalized.contains("&lt;tt", ignoreCase = true)) {
            normalized = normalized
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&amp;", "&")
        }
        if (!normalized.contains("<p", ignoreCase = true) &&
            Regex("""\[\d{1,2}:\d{2}\.\d{2,3}]""").containsMatchIn(normalized)
        ) {
            return normalized
        }

        val outLines = JSONArray()
        for (pm in pRegex.findAll(normalized)) {
            val (attrs, inner) = pm.destructured
            parseTtmlLine(attrs, inner)?.let(outLines::put)
        }

        if (outLines.length() == 0) return null
        return JSONObject().apply {
            put("type", "Word")
            put("lyrics", outLines)
        }.toString()
    }

    internal fun fetchLrcred(title: String, artist: String, durationSec: Long): String? {
        val cTitle = cleanTitle(title)
        val cArtist = cleanArtist(artist)
        val q = URLEncoder.encode("$cTitle $cArtist".trim(), "UTF-8")
        val url = "https://lrc.red/api/v1?q=$q"
        val raw = httpGet(url) ?: return null
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val results = root.optJSONArray("results") ?: return null
        if (results.length() == 0) return null

        val best = findBestResult(results, cTitle, durationSec) ?: return null
        val lyricsUrl = best.optString("lyricsUrl", "")
        if (lyricsUrl.isBlank()) return null

        val ttml = httpGet(lyricsUrl) ?: return null
        return parseTtml(ttml)
    }

    internal fun fetchUnison(videoId: String?): String? {
        if (videoId.isNullOrBlank()) return null
        val raw = httpGet("https://unison.betterlyrics.org/lyrics?v=$videoId") ?: return null
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        if (!root.optBoolean("success", false)) return null
        val data = root.optJSONObject("data") ?: return null
        val ttml = data.optString("lyrics", "")
        if (ttml.isBlank()) return null
        return parseTtml(ttml)
    }

    private const val BINI_LYRICS_URL = "https://lyrics-api.binimum.org/getLyrics"
    private const val PAXSENIX_LYRICS_URL = "https://lyrics.paxsenix.org/apple-music/lyrics"
    private const val APPLE_MUSIC_SEARCH_URL = "https://amp-api.music.apple.com/v1/catalog/us/search"
    private const val KPOE_SOURCE_ORDER = "apple,qq,musixmatch,musixmatch-word"
    private val youLyServers = listOf(
        "https://lyricsplus.prjktla.my.id",
        "https://lyricsplus.binimum.org",
        "https://lyricsplus.prjktla.workers.dev"
    )
    private val lastWorkingYouLyServer = AtomicReference<String?>(null)
    private val appleTokenMutex = Mutex()

    @Volatile
    private var cachedAppleToken: String? = null

    data class WordSyncMatch(
        val source: String,
        val lyrics: String,
        val isWordSynced: Boolean
    )

    internal fun fetchYouLyPlus(
        title: String,
        artist: String,
        album: String?,
        durationSec: Long,
        videoId: String?,
        allowPlain: Boolean
    ): String? {
        val last = lastWorkingYouLyServer.get()
        val orderedServers = if (last != null) listOf(last) + youLyServers.filter { it != last } else youLyServers
        val attempts = buildList {
            add(Triple(title, artist, durationSec))
            val cleaned = cleanTitle(title)
            if (cleaned != title || durationSec > 0) add(Triple(cleaned, cleanArtist(artist), 0L))
        }
        return attempts.firstNotNullOfOrNull { (qTitle, qArtist, qDur) ->
            orderedServers.firstNotNullOfOrNull { server ->
                val url = buildString {
                    append(server).append("/v2/lyrics/get")
                    append("?title=").append(URLEncoder.encode(qTitle, "UTF-8"))
                    append("&artist=").append(URLEncoder.encode(qArtist, "UTF-8"))
                    append("&source=").append(URLEncoder.encode(KPOE_SOURCE_ORDER, "UTF-8"))
                    if (qDur > 0) append("&duration=").append(qDur)
                    if (!album.isNullOrBlank()) append("&album=").append(URLEncoder.encode(album, "UTF-8"))
                    if (!videoId.isNullOrBlank()) append("&id=").append(URLEncoder.encode(videoId, "UTF-8"))
                }
                val root = httpGet(url)?.let { runCatching { JSONObject(it) }.getOrNull() }
                root?.let { parseYouLyResponse(it, allowPlain) }?.also { lastWorkingYouLyServer.set(server) }
            }
        }
    }

    private fun parseYouLyResponse(root: JSONObject, allowPlain: Boolean): String? {
        val synced = root.optString("syncedLyrics", "").takeIf { it.isNotBlank() }
        if (synced != null) return synced
        val lyrics = root.optJSONArray("lyrics")?.takeIf { it.length() > 0 }
        if (lyrics != null) {
            return JSONObject().apply {
                put("type", root.optString("type", "Word"))
                put("lyrics", parseKpoeLines(lyrics))
            }.toString()
        }
        return if (allowPlain) root.optString("plainLyrics", "").takeIf { it.isNotBlank() } else null
    }

    internal fun fetchBiniLyrics(
        title: String,
        artist: String,
        album: String?,
        durationSec: Long
    ): String? {
        val url = buildString {
            append(BINI_LYRICS_URL)
            append("?track=").append(URLEncoder.encode(cleanTitle(title), "UTF-8"))
            append("&artist=").append(URLEncoder.encode(cleanArtist(artist), "UTF-8"))
            if (durationSec > 0) append("&duration=").append(durationSec)
            if (!album.isNullOrBlank()) append("&album=").append(URLEncoder.encode(album, "UTF-8"))
        }
        val raw = httpGet(url) ?: return null
        val results = runCatching { JSONObject(raw) }.getOrNull()?.optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        val lyricsUrl = results.optJSONObject(0)?.optString("lyricsUrl", "")?.takeIf { it.isNotBlank() } ?: return null
        val ttml = httpGet(lyricsUrl) ?: return null
        return parseTtml(ttml)
    }

    internal suspend fun fetchPaxsenix(
        title: String,
        artist: String,
        durationSec: Long,
        allowPlain: Boolean
    ): String? {
        val cTitle = cleanTitle(title)
        val cArtist = cleanArtist(artist)
        val bestIds = listOf("$cTitle $cArtist".trim(), cTitle)
            .distinct()
            .filter { it.isNotBlank() }
            .firstNotNullOfOrNull { q ->
                searchAppleMusic(q, title, artist, durationSec).takeIf { it.isNotEmpty() }
            }
            ?: return null
        return bestIds.take(5).firstNotNullOfOrNull { id ->
            val raw = httpGet("$PAXSENIX_LYRICS_URL?id=$id", timeoutMs = 8000)
            val root = raw?.let { runCatching { JSONObject(it) }.getOrNull() }
            root?.let { parsePaxsenixResponse(it, allowPlain) }?.takeIf { it.isNotBlank() }
        }
    }

    private suspend fun searchAppleMusic(
        query: String,
        title: String,
        artist: String,
        durationSec: Long
    ): List<String> {
        val token = getAppleMusicToken() ?: return emptyList()
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "$APPLE_MUSIC_SEARCH_URL?term=$encoded&types=songs&limit=10" +
            "&l=en-US&platform=web&format[resources]=map&include[songs]=artists&extend=artistUrl"
        val headers = mapOf(
            "Authorization" to "Bearer $token",
            "Origin" to "https://music.apple.com",
            "Referer" to "https://music.apple.com/",
            "x-apple-renewal" to "true"
        )
        val raw = httpGet(url, headers = headers) ?: run {
            cachedAppleToken = null
            val freshToken = getAppleMusicToken() ?: return emptyList()
            httpGet(url, headers = headers + ("Authorization" to "Bearer $freshToken")) ?: return emptyList()
        }
        val songs = runCatching { JSONObject(raw) }.getOrNull()
            ?.optJSONObject("resources")
            ?.optJSONObject("songs")
            ?: return emptyList()
        val scored = mutableListOf<Pair<String, Int>>()
        val keys = songs.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val attrs = songs.optJSONObject(id)?.optJSONObject("attributes") ?: continue
            val score = paxsenixTrackScore(
                resultTitle = attrs.optString("name", ""),
                resultArtist = attrs.optString("artistName", ""),
                resultDurationMs = attrs.optLong("durationInMillis", 0L),
                targetTitle = title,
                targetArtist = artist,
                targetDurationSec = durationSec
            )
            if (score > 0) scored.add(id to score)
        }
        return scored.sortedByDescending { it.second }.map { it.first }
    }

    private fun paxsenixTrackScore(
        resultTitle: String,
        resultArtist: String,
        resultDurationMs: Long,
        targetTitle: String,
        targetArtist: String,
        targetDurationSec: Long
    ): Int {
        var score = 0
        if (targetDurationSec > 0 && resultDurationMs > 0) {
            val diff = abs(resultDurationMs - targetDurationSec * 1000L)
            score += when {
                diff <= 2000 -> 100
                diff <= 5000 -> 50
                diff <= 10000 -> 10
                else -> -50
            }
        }
        val cleanTarget = cleanTitle(targetTitle).lowercase()
        val cleanResult = cleanTitle(resultTitle).lowercase()
        if (cleanResult == cleanTarget) score += 80
        else if (cleanResult.contains(cleanTarget) || cleanTarget.contains(cleanResult)) score += 40
        val cleanTargetArtist = cleanArtist(targetArtist).lowercase()
        if (cleanTargetArtist.isNotBlank() && resultArtist.lowercase().contains(cleanTargetArtist)) score += 50
        return score
    }

    private fun parsePaxsenixResponse(root: JSONObject, allowPlain: Boolean): String? {
        val ttml = root.optString("ttmlContent", "").takeIf { it.isNotBlank() }
        if (ttml != null) {
            parseTtml(ttml)?.let { return it }
        }
        val elrc = root.optString("elrcMultiPerson", "").takeIf { it.isNotBlank() }
            ?: root.optString("elrc", "").takeIf { it.isNotBlank() }
        if (elrc != null && SynchronizedLyricsParser.parse(elrc).sentences?.isNotEmpty() == true) {
            return elrc
        }
        val content = root.optJSONArray("content")?.takeIf { it.length() > 0 }
        if (content != null) {
            val parsed = if (root.optString("type", "") == "Syllable") {
                parsePaxsenixContent(content)
            } else if (allowPlain) {
                parsePaxsenixPlainContent(content)
            } else null
            if (parsed != null) return parsed
        }
        return if (allowPlain) root.optString("plain", "").takeIf { it.isNotBlank() } else null
    }

    private fun parsePaxsenixPlainContent(content: JSONArray): String? =
        (0 until content.length()).mapNotNull { idx ->
            val words = content.optJSONObject(idx)?.optJSONArray("text") ?: return@mapNotNull null
            (0 until words.length()).mapNotNull { w ->
                words.optJSONObject(w)?.optString("text", "")?.takeIf { it.isNotBlank() }
            }.joinToString(" ").takeIf { it.isNotBlank() }
        }.joinToString("\n").takeIf { it.isNotBlank() }

    private fun parsePaxsenixContent(content: JSONArray): String? {
        val outLines = JSONArray()
        for (i in 0 until content.length()) {
            content.optJSONObject(i)?.let(::parsePaxsenixLine)?.let(outLines::put)
        }
        if (outLines.length() == 0) return null
        return JSONObject().apply {
            put("type", "Word")
            put("lyrics", outLines)
        }.toString()
    }

    private fun parsePaxsenixLine(lineObj: JSONObject): JSONObject? {
        val words = lineObj.optJSONArray("text") ?: return null
        val outSyl = JSONArray()
        val textSb = StringBuilder()
        val lastIdx = words.length() - 1
        for (j in 0 until words.length()) {
            val wObj = words.optJSONObject(j)
            val wText = wObj?.optString("text", "").orEmpty()
            if (wText.isNotEmpty() && wObj != null) {
                val spaced = if (j < lastIdx) "$wText " else wText
                textSb.append(spaced)
                outSyl.put(
                    JSONObject().apply {
                        put("text", spaced)
                        put("start_time", wObj.optLong("timestamp", 0L) / 1000.0)
                        put("end_time", wObj.optLong("endtime", 0L) / 1000.0)
                    }
                )
            }
        }
        val lineText = textSb.toString().trim()
        if (lineText.isBlank()) return null
        return JSONObject().apply {
            put("text", lineText)
            put("start_time", lineObj.optLong("timestamp", 0L) / 1000.0)
            put("end_time", lineObj.optLong("endtime", 0L) / 1000.0)
            put("syllabus", outSyl)
            if (lineObj.optBoolean("oppositeTurn", false)) put("agent", "v2")
        }
    }

    private suspend fun getAppleMusicToken(): String? = appleTokenMutex.withLock {
        cachedAppleToken?.let { return@withLock it }
        val mainHtml = httpGet("https://beta.music.apple.com", timeoutMs = 8000) ?: return@withLock null
        val indexJsPath = Regex("""/assets/index~[^/"']+\.js""").find(mainHtml)?.value ?: return@withLock null
        val jsBody = httpGet("https://beta.music.apple.com$indexJsPath", timeoutMs = 8000)
            ?: return@withLock null
        val token = Regex("""eyJ[A-Za-z0-9\-_=]+\.[A-Za-z0-9\-_=]+\.[A-Za-z0-9\-_=]+""").find(jsBody)?.value
            ?: return@withLock null
        cachedAppleToken = token
        token
    }
}
