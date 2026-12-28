package app.exmusic.providers.innertube.utils

import app.exmusic.providers.innertube.Innertube
import app.exmusic.providers.innertube.models.SectionListRenderer

private val SectionListRenderer.Content.title: String?
    get() {
        val title = musicCarouselShelfRenderer
            ?.header
            ?.musicCarouselShelfBasicHeaderRenderer
            ?.title
            ?: musicShelfRenderer
                ?.title

        return title?.runs?.firstOrNull()?.text
    }

internal fun SectionListRenderer.findSectionByTitle(text: String) = contents
    ?.find { it.title == text }
    ?: contents?.find { it.title?.contains(text, ignoreCase = true) == true }

infix operator fun <T : Innertube.Item> Innertube.ItemsPage<T>?.plus(
    other: Innertube.ItemsPage<T>
): Innertube.ItemsPage<T> {
    val merged = (this?.items?.plus(other.items ?: emptyList()) ?: other.items)
        ?.distinctBy(Innertube.Item::key)
    val noNewItems = this != null && (merged?.size ?: 0) == (this.items?.size ?: 0)
    return other.copy(
        items = merged,
        continuation = other.continuation?.takeUnless { it == this?.continuation || noNewItems }
    )
}
