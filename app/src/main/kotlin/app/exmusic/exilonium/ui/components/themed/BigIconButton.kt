package app.exmusic.exilonium.ui.components.themed

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.exmusic.core.ui.LocalAppearance
import app.exmusic.core.ui.utils.roundedShape
import app.exmusic.exilonium.utils.performTickHaptic
import app.exmusic.exilonium.utils.rememberHapticFeedback

@Composable
fun BigIconButton(
    @DrawableRes iconId: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    backgroundColor: Color = LocalAppearance.current.colorPalette.background2,
    borderColor: Color = Color.Transparent,
    contentColor: Color = LocalAppearance.current.colorPalette.text,
    shape: Shape = 32.dp.roundedShape
) {
    val haptic = rememberHapticFeedback()
    Box(
        modifier
            .clip(shape)
            .let {
                if (onClick == null) it else it.clickable {
                    haptic.performTickHaptic()
                    onClick()
                }
            }
            .background(backgroundColor)
            .border(width = Dp.Hairline, color = borderColor, shape = shape)
            .height(64.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(iconId),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            colorFilter = ColorFilter.tint(contentColor)
        )
    }
}
