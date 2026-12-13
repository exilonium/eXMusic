package app.exmusic.providers.innertube.models

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SectionListRenderer(
    val contents: List<Content>?,
    val continuations: List<Continuation>?,
    val header: Header? = null
) {
    @Serializable
    data class Header(
        val chipCloudRenderer: ChipCloudRenderer? = null
    ) {
        @Serializable
        data class ChipCloudRenderer(
            val chips: List<Chip>? = null
        ) {

            @Serializable
            data class Chip(
                val chipCloudChipRenderer: ChipRenderer? = null
            ) {
                @Serializable
                data class ChipRenderer(
                    val text: Runs? = null,
                    val navigationEndpoint: NavigationEndpoint? = null,
                    val isSelected: Boolean = false
                )
            }
        }
    }

    @Serializable
    data class Content(
        @JsonNames("musicImmersiveCarouselShelfRenderer")
        val musicCarouselShelfRenderer: MusicCarouselShelfRenderer?,
        @JsonNames("musicPlaylistShelfRenderer")
        val musicShelfRenderer: MusicShelfRenderer?,
        val gridRenderer: GridRenderer?,
        val musicDescriptionShelfRenderer: MusicDescriptionShelfRenderer?,
        val musicResponsiveHeaderRenderer: MusicResponsiveHeaderRenderer?,
        val musicCardShelfRenderer: MusicCardShelfRenderer? = null,
        val itemSectionRenderer: ItemSectionRenderer? = null,
        val continuationItemRenderer: ContinuationItemRenderer? = null
    ) {
        @Serializable
        data class ContinuationItemRenderer(
            val continuationEndpoint: ContinuationEndpoint? = null
        ) {

            @Serializable
            data class ContinuationEndpoint(
                val continuationCommand: ContinuationCommand? = null,
                val commandExecutorCommand: CommandExecutorCommand? = null
            ) {
                @Serializable
                data class ContinuationCommand(
                    val token: String? = null
                )

                @Serializable
                data class CommandExecutorCommand(
                    val commands: List<Command>? = null
                ) {
                    @Serializable
                    data class Command(
                        val continuationCommand: ContinuationCommand? = null
                    )
                }
            }
        }

        @Serializable
        data class MusicDescriptionShelfRenderer(
            val description: Runs?
        )

        /**
         * How an unfiltered search hands back its results: one section per item, without a title.
         */
        @Serializable
        data class ItemSectionRenderer(
            val contents: List<MusicShelfRenderer.Content>?
        )

        @Serializable
        data class MusicResponsiveHeaderRenderer(
            val title: Runs?,
            val description: MusicDescriptionShelfRenderer?,
            val subtitle: Runs?,
            val secondSubtitle: Runs?,
            val thumbnail: ThumbnailRenderer?,
            val straplineTextOne: Runs?
        )
    }
}
