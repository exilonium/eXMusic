package app.exmusic.exilonium.ui.screens.home

import android.content.Context
import app.exmusic.providers.innertube.Innertube
import java.io.File

private const val REPEAT_SHELF_SHARE = 0.6f

/**
 * Atomic JSON disk cache for remote Home feed & charts so cold launches paint immediately.
 */
internal object HomeFeedCache {
    private const val DIR_NAME = "home_feed"
    const val FEED = "feed.json"
    const val CHARTS = "charts.json"
    const val PERSONALIZED = "personalized.json"

    fun load(context: Context, name: String): Innertube.FeedPage? = try {
        val file = File(File(context.cacheDir, DIR_NAME), name)
        if (!file.exists()) null else Innertube.decodeFeedPage(file.readText())
    } catch (_: Throwable) {
        null
    }

    fun save(context: Context, name: String, page: Innertube.FeedPage) {
        try {
            val dir = File(context.cacheDir, DIR_NAME).apply { mkdirs() }
            val target = File(dir, name)
            val tmp = File(dir, "$name.tmp")
            tmp.writeText(Innertube.encodeFeedPage(page))
            if (!tmp.renameTo(target)) tmp.delete()
        } catch (_: Throwable) {
            // Best-effort cache write; ignore disk full / IO failures.
        }
    }
}

internal fun Innertube.FeedPage.Shelf.isQuickPicksShelf(): Boolean {
    val normalized = title?.lowercase() ?: return false
    return normalized == "quick picks" || normalized == "start radio"
}

internal fun Innertube.FeedPage.Shelf.isGenericRegionalShelf(): Boolean {
    val normalized = title?.lowercase() ?: return false
    return "trending" in normalized ||
        "charts" in normalized ||
        normalized.startsWith("top songs") ||
        normalized.startsWith("top music videos")
}

internal fun List<Innertube.FeedPage.Shelf>.withoutRepeatsOf(
    existing: List<Innertube.FeedPage.Shelf>
): List<Innertube.FeedPage.Shelf> {
    val seenTitles = existing.map { it.title?.lowercase() to it.strapline?.lowercase() }.toMutableSet()
    val seenKeys = existing.flatMapTo(mutableSetOf()) { shelf -> shelf.items.map { it.key } }

    return filter { shelf ->
        val titleKey = shelf.title?.lowercase() to shelf.strapline?.lowercase()
        if (titleKey in seenTitles) return@filter false

        val keys = shelf.items.map { it.key }.distinct()
        val overlap = if (keys.isEmpty()) 0f else keys.count { it in seenKeys }.toFloat() / keys.size
        if (overlap >= REPEAT_SHELF_SHARE) return@filter false

        seenTitles += titleKey
        seenKeys += keys
        true
    }
}
