package app.exmusic.exilonium.ui.components.themed

import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.exmusic.core.ui.LocalAppearance

@Composable
fun Switch(
    isChecked: Boolean,
    modifier: Modifier = Modifier
) {
    val (colorPalette) = LocalAppearance.current

    androidx.compose.material3.Switch(
        checked = isChecked,
        onCheckedChange = null,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colorPalette.onAccent,
            checkedTrackColor = colorPalette.accent,
            uncheckedThumbColor = colorPalette.textDisabled,
            uncheckedTrackColor = colorPalette.background1,
            uncheckedBorderColor = colorPalette.textDisabled
        )
    )
}
