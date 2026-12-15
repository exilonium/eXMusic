package app.exmusic.exilonium.ui.screens.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import app.exmusic.compose.persist.PersistMapCleanup
import app.exmusic.compose.routing.Route0
import app.exmusic.compose.routing.RouteHandler
import app.exmusic.exilonium.R
import app.exmusic.exilonium.models.toUiMood
import app.exmusic.exilonium.preferences.UIStatePreferences
import app.exmusic.exilonium.ui.components.themed.Scaffold
import app.exmusic.exilonium.ui.screens.GlobalRoutes
import app.exmusic.exilonium.ui.screens.Route
import app.exmusic.exilonium.ui.screens.albumRoute
import app.exmusic.exilonium.ui.screens.artistRoute
import app.exmusic.exilonium.ui.screens.builtInPlaylistRoute
import app.exmusic.exilonium.ui.screens.builtinplaylist.BuiltInPlaylistScreen
import app.exmusic.exilonium.ui.screens.localPlaylistRoute
import app.exmusic.exilonium.ui.screens.localplaylist.LocalPlaylistScreen
import app.exmusic.exilonium.ui.screens.mood.MoodScreen
import app.exmusic.exilonium.ui.screens.mood.MoreAlbumsScreen
import app.exmusic.exilonium.ui.screens.mood.MoreMoodsScreen
import app.exmusic.exilonium.ui.screens.moodRoute
import app.exmusic.exilonium.ui.screens.pipedPlaylistRoute
import app.exmusic.exilonium.ui.screens.playlistRoute
import app.exmusic.exilonium.ui.screens.searchRoute
import app.exmusic.exilonium.ui.screens.settingsRoute

private val moreMoodsRoute = Route0("moreMoodsRoute")
private val moreAlbumsRoute = Route0("moreAlbumsRoute")

@Route
@Composable
fun HomeScreen() {
    val saveableStateHolder = rememberSaveableStateHolder()

    PersistMapCleanup("home/")

    RouteHandler {
        GlobalRoutes()

        localPlaylistRoute { playlistId ->
            LocalPlaylistScreen(playlistId = playlistId)
        }

        builtInPlaylistRoute { builtInPlaylist ->
            BuiltInPlaylistScreen(builtInPlaylist = builtInPlaylist)
        }

        moodRoute { mood ->
            MoodScreen(mood = mood)
        }

        moreMoodsRoute {
            MoreMoodsScreen()
        }

        moreAlbumsRoute {
            MoreAlbumsScreen()
        }

        Content {
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current

            Scaffold(
                key = "home",
                topIconButtonId = R.drawable.settings,
                onTopIconButtonClick = { settingsRoute() },
                tabIndex = UIStatePreferences.homeScreenTabIndex.coerceIn(0, 5),
                onTabChange = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    UIStatePreferences.homeScreenTabIndex = it
                },
                tabColumnContent = {
                    tab(0, R.string.quick_picks, R.drawable.sparkles)
                    tab(1, R.string.songs, R.drawable.musical_notes)
                    tab(2, R.string.playlists, R.drawable.playlist)
                    tab(3, R.string.artists, R.drawable.person)
                    tab(4, R.string.albums, R.drawable.disc)
                    tab(5, R.string.local, R.drawable.download)
                }
            ) { currentTabIndex ->
                saveableStateHolder.SaveableStateProvider(key = currentTabIndex) {
                    val onSearchClick = { searchRoute("") }
                    when (currentTabIndex) {
                        0 -> QuickPicks(
                            onAlbumClick = { albumRoute(it.key) },
                            onArtistClick = { artistRoute(it.key) },
                            onPlaylistClick = {
                                playlistRoute(
                                    p0 = it.key,
                                    p1 = null,
                                    p2 = null,
                                    p3 = it.channel?.name == "YouTube Music"
                                )
                            },
                            onMoodClick = { mood -> moodRoute(mood.toUiMood()) },
                            onNewReleaseAlbumClick = { albumRoute(it) },
                            onMoreMoodsClick = { moreMoodsRoute() },
                            onMoreAlbumsClick = { moreAlbumsRoute() },
                            onBrowsePlaylistClick = { playlistRoute(it, null, null, true) },
                            onSearchClick = onSearchClick
                        )

                        1 -> HomeSongs(
                            onSearchClick = onSearchClick
                        )

                        2 -> HomePlaylists(
                            onBuiltInPlaylist = { builtInPlaylistRoute(it) },
                            onPlaylistClick = { localPlaylistRoute(it.id) },
                            onPipedPlaylistClick = { session, playlist ->
                                pipedPlaylistRoute(
                                    p0 = session.apiBaseUrl.toString(),
                                    p1 = session.token,
                                    p2 = playlist.id.toString()
                                )
                            },
                            onSearchClick = onSearchClick
                        )

                        3 -> HomeArtistList(
                            onArtistClick = { artistRoute(it.id) },
                            onSearchClick = onSearchClick
                        )

                        4 -> HomeAlbums(
                            onAlbumClick = { albumRoute(it.id) },
                            onSearchClick = onSearchClick
                        )

                        5 -> HomeLocalSongs(
                            onSearchClick = onSearchClick
                        )
                    }
                }
            }
        }
    }
}
