package app.exmusic.exilonium.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import app.exmusic.exilonium.R
import app.exmusic.exilonium.preferences.PlayerPreferences
import app.exmusic.exilonium.ui.screens.Route
import app.exmusic.exilonium.ui.screens.player.LyricsSourcesDialog
import app.exmusic.exilonium.utils.LyricsSource

@Route
@Composable
fun LyricsSettings() = with(PlayerPreferences) {
    var showLyricsSources by remember { mutableStateOf(false) }

    if (showLyricsSources) {
        LyricsSourcesDialog(onDismiss = { showLyricsSources = false })
    }

    SettingsCategoryScreen(title = stringResource(R.string.lyrics)) {
        SettingsGroup(title = stringResource(R.string.appearance)) {
            SwitchSettingsEntry(
                title = stringResource(R.string.word_synced_lyrics),
                text = stringResource(R.string.word_synced_lyrics_description),
                isChecked = wordSyncedLyrics,
                onCheckedChange = { wordSyncedLyrics = it }
            )

            SwitchSettingsEntry(
                title = stringResource(R.string.lyrics_keep_screen_awake),
                text = stringResource(R.string.lyrics_keep_screen_awake_description),
                isChecked = lyricsKeepScreenAwake,
                onCheckedChange = { lyricsKeepScreenAwake = it }
            )

            SwitchSettingsEntry(
                title = stringResource(R.string.lyrics_show_system_bars),
                text = stringResource(R.string.lyrics_show_system_bars_description),
                isChecked = lyricsShowSystemBars,
                onCheckedChange = { lyricsShowSystemBars = it }
            )

            SwitchSettingsEntry(
                title = stringResource(R.string.lyrics_blur),
                text = stringResource(R.string.lyrics_blur_description),
                isChecked = lyricsBlur,
                onCheckedChange = { lyricsBlur = it }
            )
        }

        SettingsGroup(title = stringResource(R.string.lyrics_sources)) {
            SettingsEntry(
                title = stringResource(R.string.lyrics_sources),
                text = LyricsSource.summary(),
                onClick = { showLyricsSources = true }
            )

            SwitchSettingsEntry(
                title = stringResource(R.string.prioritize_word_synced_lyrics),
                text = stringResource(R.string.prioritize_word_synced_lyrics_description),
                isChecked = prioritizeWordSyncedLyrics,
                onCheckedChange = { prioritizeWordSyncedLyrics = it }
            )
        }
    }
}
