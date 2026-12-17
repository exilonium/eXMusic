package app.exmusic.exilonium.ui.modifiers

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import app.exmusic.core.ui.ColorPalette
import app.exmusic.exilonium.preferences.AppearancePreferences

private const val DARK_GLOW_ALPHA = 0.25f
private const val LIGHT_GLOW_ALPHA = 0.12f
private const val GLOW_RADIUS_FACTOR = 0.85f
private const val SECONDARY_GLOW_RADIUS_FACTOR = 0.7f
private const val SECONDARY_GLOW_ALPHA_FACTOR = 0.6f

/**
 * Paints [ColorPalette.background0] and, while aurora mode is on, bleeds two soft accent glows in
 * from the top-right and bottom-left corners. This is the static, app-wide counterpart of the
 * player's animated [app.exmusic.exilonium.ui.components.AuroraBackground]: it is meant to sit
 * behind the whole UI, so it never animates and never touches the artwork.
 *
 * Screens have to leave their own background transparent for this to show through, which
 * [app.exmusic.exilonium.ui.components.screenBackground] takes care of.
 */
fun Modifier.auroraGlow(colorPalette: ColorPalette) = drawWithCache {
    val enabled = AppearancePreferences.aurora
    val alpha = if (colorPalette.isDark) DARK_GLOW_ALPHA else LIGHT_GLOW_ALPHA
    val radius = size.maxDimension * GLOW_RADIUS_FACTOR
    val primaryCenter = Offset(x = size.width, y = 0f)
    val primaryBrush = if (enabled) {
        Brush.radialGradient(
            colors = listOf(colorPalette.accent.copy(alpha = alpha), Color.Transparent),
            center = primaryCenter,
            radius = radius
        )
    } else null
    val secondaryRadius = radius * SECONDARY_GLOW_RADIUS_FACTOR
    val secondaryCenter = Offset(x = 0f, y = size.height)
    val secondaryBrush = if (enabled) {
        Brush.radialGradient(
            colors = listOf(
                colorPalette.accent.copy(alpha = alpha * SECONDARY_GLOW_ALPHA_FACTOR),
                Color.Transparent
            ),
            center = secondaryCenter,
            radius = secondaryRadius
        )
    } else null

    onDrawBehind {
        drawRect(color = colorPalette.background0)
        if (primaryBrush != null && secondaryBrush != null) {
            drawCircle(brush = primaryBrush, radius = radius, center = primaryCenter)
            drawCircle(brush = secondaryBrush, radius = secondaryRadius, center = secondaryCenter)
        }
    }
}
