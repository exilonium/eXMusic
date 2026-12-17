package app.exmusic.providers.lrclib

import app.exmusic.providers.lrclib.models.Track
import app.exmusic.providers.lrclib.models.bestMatchingFor
import app.exmusic.providers.utils.LenientJson
import app.exmusic.providers.utils.runCatchingCancellable
import app.exmusic.providers.utils.sharedHttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val AGENT = "eXMusic (https://github.com/exilonium/exmusic)"

object LrcLib {
    private val client by lazy {
        sharedHttpClient.config {
            install(ContentNegotiation) {
                json(LenientJson)
            }

            defaultRequest {
                url("https://lrclib.net")
                header("Lrclib-Client", AGENT)
            }

            install(UserAgent) {
                agent = AGENT
            }

            expectSuccess = true
        }
    }

    private suspend fun queryLyrics(
        artist: String,
        title: String,
        album: String? = null
    ) = client.get("/api/search") {
        parameter("track_name", title)
        parameter("artist_name", artist)
        if (album != null) parameter("album_name", album)
    }.body<List<Track>>()

    private suspend fun queryLyrics(query: String) = client.get("/api/search") {
        parameter("q", query)
    }.body<List<Track>>()

    suspend fun lyrics(
        artist: String,
        title: String,
        album: String? = null,
        synced: Boolean = true
    ) = runCatchingCancellable {
        queryLyrics(
            artist = artist,
            title = title,
            album = album
        ).let { list ->
            list.filter { if (synced) it.syncedLyrics != null else it.plainLyrics != null }
        }
    }

    suspend fun lyrics(
        query: String,
        synced: Boolean = true
    ) = runCatchingCancellable {
        queryLyrics(query = query).let { list ->
            list.filter { if (synced) it.syncedLyrics != null else it.plainLyrics != null }
        }
    }

    suspend fun bestLyrics(
        artist: String,
        title: String,
        duration: Duration,
        album: String? = null,
        synced: Boolean = true
    ) = lyrics(
        artist = artist,
        title = title,
        album = album,
        synced = synced
    )?.mapCatching { tracks ->
        tracks.bestMatchingFor(title, duration)
            ?.let { if (synced) it.syncedLyrics else it.plainLyrics }
            ?.let {
                Lyrics(
                    text = it,
                    synced = synced
                )
            }
    }

    data class Lyrics(
        val text: String,
        val synced: Boolean
    )
}

object LrcParser {
    private val lyricRegex = """^\[(\d{2,}):(\d{2}).(\d{2,3})](.*)$""".toRegex()
    private val metadataRegex = "^\\[(.+?):(.*?)]$".toRegex()

    sealed interface Line {
        val raw: String?

        data object Invalid : Line {
            override val raw: String? = null
        }

        data class Metadata(
            val key: String,
            val value: String,
            override val raw: String
        ) : Line

        data class Lyric(
            val timestamp: Long,
            val line: String,
            override val raw: String
        ) : Line
    }

    fun parse(
        raw: String,
        @Suppress("UNUSED_PARAMETER") logging: Boolean = false
    ) = raw.lineSequence()
        .mapNotNull { line -> line.substringBefore('#').trim().takeIf { it.isNotBlank() } }
        .map { line ->
            lyricRegex.matchEntire(line)?.let { match ->
                val (minutes, seconds, millis, lyric) = match.destructured
                val duration = minutes.toInt().minutes +
                    seconds.toInt().seconds +
                    millis.padEnd(length = 3, padChar = '0').toInt().milliseconds

                Line.Lyric(
                    timestamp = duration.inWholeMilliseconds,
                    line = lyric.trim(),
                    raw = line
                )
            } ?: metadataRegex.matchEntire(line)?.let { match ->
                val (key, value) = match.destructured
                Line.Metadata(
                    key = key.trim(),
                    value = value.trim(),
                    raw = line
                )
            } ?: Line.Invalid
        }
        .toList()
        .takeIf { lrc -> lrc.isNotEmpty() && !lrc.all { it == Line.Invalid } }

    @Suppress("unused")
    data class LrcFile(
        val metadata: Map<String, String>,
        val lines: Map<Long, String>,
        val errors: Int
    ) {
        val title get() = metadata["ti"]
        val artist get() = metadata["ar"]
        val album get() = metadata["al"]
        val author get() = metadata["au"]
        val duration
            get() = metadata["length"]?.runCatching {
                val (minutes, seconds) = split(":", limit = 2)
                minutes.toInt().minutes + seconds.toInt().seconds
            }?.getOrNull()
        val fileAuthor get() = metadata["by"]
        val offset get() = metadata["offset"]?.removePrefix("+")?.toIntOrNull()?.milliseconds
        val tool get() = metadata["re"] ?: metadata["tool"]
        val version get() = metadata["ve"]
    }
}

fun List<LrcParser.Line>.toLrcFile(): LrcParser.LrcFile {
    val metadata = mutableMapOf<String, String>()
    val lines = mutableMapOf(0L to "")
    var errors = 0

    forEach {
        when (it) {
            LrcParser.Line.Invalid -> errors++
            is LrcParser.Line.Lyric -> lines += it.timestamp to it.line
            is LrcParser.Line.Metadata -> metadata += it.key to it.value
        }
    }

    return LrcParser.LrcFile(
        metadata = metadata,
        lines = lines,
        errors = errors
    )
}
