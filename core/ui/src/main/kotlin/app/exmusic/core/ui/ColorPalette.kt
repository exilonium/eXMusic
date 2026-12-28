package app.exmusic.core.ui

import android.graphics.Bitmap
import android.os.Parcel
import android.os.Parcelable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import kotlinx.parcelize.Parceler
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.WriteWith
import kotlin.math.sqrt

typealias ParcelableColor = @WriteWith<ColorParceler> Color
typealias ParcelableDp = @WriteWith<DpParceler> Dp

private const val PALETTE_SWATCH_COUNT = 24
private const val PALETTE_RESIZE_AREA = 64 * 64
private const val CHROMATIC_SATURATION_THRESHOLD = 0.12f

@Parcelize
@Immutable
data class ColorPalette(
    val background0: ParcelableColor,
    val background1: ParcelableColor,
    val background2: ParcelableColor,
    val accent: ParcelableColor,
    val onAccent: ParcelableColor,
    val red: ParcelableColor = Color(0xffbf4040),
    val blue: ParcelableColor = Color(0xff4472cf),
    val yellow: ParcelableColor = Color(0xfffff176),
    val text: ParcelableColor,
    val textSecondary: ParcelableColor,
    val textDisabled: ParcelableColor,
    val isDefault: Boolean,
    val isDark: Boolean
) : Parcelable

internal val defaultAccentColor = Color(0xff3e44ce).hsl

val defaultLightPalette = ColorPalette(
    background0 = Color(0xfffdfdfe),
    background1 = Color(0xfff8f8fc),
    background2 = Color(0xffeaeaf5),
    text = Color(0xff212121),
    textSecondary = Color(0xff656566),
    textDisabled = Color(0xff9d9d9d),
    accent = defaultAccentColor.color,
    onAccent = Color.White,
    isDefault = true,
    isDark = false
)

val defaultDarkPalette = ColorPalette(
    background0 = Color(0xff16171d),
    background1 = Color(0xff1f2029),
    background2 = Color(0xff2b2d3b),
    text = Color(0xffe1e1e2),
    textSecondary = Color(0xffa3a4a6),
    textDisabled = Color(0xff6f6f73),
    accent = defaultAccentColor.color,
    onAccent = Color.White,
    isDefault = true,
    isDark = true
)

// Keeps grey/monochrome covers neutral instead of forcing hue 0 into muddy red/maroon
private fun adaptedArtworkSaturation(source: Float, minimum: Float, maximum: Float): Float {
    val sat = source.coerceIn(0f, 1f)
    return if (sat < CHROMATIC_SATURATION_THRESHOLD) sat else sat.coerceIn(minimum, maximum)
}

private fun contrastingOn(background: Color): Color {
    val bg = background.toArgb()
    val onWhite = ColorUtils.calculateContrast(android.graphics.Color.WHITE, bg)
    val onBlack = ColorUtils.calculateContrast(android.graphics.Color.BLACK, bg)
    return if (onWhite >= onBlack) Color.White else Color.Black
}

private fun lightColorPalette(accent: Hsl) = lightColorPalette(
    hue = accent.hue,
    saturation = accent.saturation,
    lightness = accent.lightness
)

private fun lightColorPalette(hue: Float, saturation: Float, lightness: Float = 0.40f): ColorPalette {
    val resolvedAccent = Color.hsl(
        hue = hue,
        saturation = adaptedArtworkSaturation(saturation, minimum = 0.55f, maximum = 1f),
        lightness = lightness.coerceIn(0.32f, 0.46f)
    )
    return ColorPalette(
        background0 = Color.hsl(
            hue = hue,
            saturation = adaptedArtworkSaturation(saturation, minimum = 0.14f, maximum = 0.45f),
            lightness = 0.94f
        ),
        background1 = Color.hsl(
            hue = hue,
            saturation = adaptedArtworkSaturation(saturation, minimum = 0.14f, maximum = 0.48f),
            lightness = 0.90f
        ),
        background2 = Color.hsl(
            hue = hue,
            saturation = adaptedArtworkSaturation(saturation, minimum = 0.16f, maximum = 0.52f),
            lightness = 0.84f
        ),
        text = Color.hsl(hue = hue, saturation = saturation.coerceAtMost(0.02f), lightness = 0.12f),
        textSecondary = Color.hsl(hue = hue, saturation = saturation.coerceAtMost(0.1f), lightness = 0.40f),
        textDisabled = Color.hsl(hue = hue, saturation = saturation.coerceAtMost(0.2f), lightness = 0.65f),
        accent = resolvedAccent,
        onAccent = contrastingOn(resolvedAccent),
        isDefault = false,
        isDark = false
    )
}

private fun darkColorPalette(accent: Hsl, darkness: Darkness) = darkColorPalette(
    hue = accent.hue,
    saturation = accent.saturation,
    lightness = accent.lightness,
    darkness = darkness
)

private fun darkColorPalette(
    hue: Float,
    saturation: Float,
    lightness: Float = 0.70f,
    darkness: Darkness
): ColorPalette {
    val accentMaxSat = if (darkness == Darkness.AMOLED) 0.85f else 1f
    val resolvedAccent = Color.hsl(
        hue = hue,
        saturation = adaptedArtworkSaturation(saturation, minimum = 0.65f, maximum = accentMaxSat),
        lightness = lightness.coerceIn(0.54f, 0.64f)
    )
    return ColorPalette(
        background0 = if (darkness == Darkness.Normal) Color.hsl(
            hue = hue,
            saturation = adaptedArtworkSaturation(saturation, minimum = 0.18f, maximum = 0.50f),
            lightness = 0.10f
        ) else Color.Black,
        background1 = if (darkness == Darkness.Normal) Color.hsl(
            hue = hue,
            saturation = adaptedArtworkSaturation(saturation, minimum = 0.20f, maximum = 0.55f),
            lightness = 0.14f
        ) else Color.Black,
        background2 = if (darkness == Darkness.Normal) Color.hsl(
            hue = hue,
            saturation = adaptedArtworkSaturation(saturation, minimum = 0.20f, maximum = 0.58f),
            lightness = 0.20f
        ) else Color.Black,
        text = Color.hsl(hue = hue, saturation = saturation.coerceAtMost(0.02f), lightness = 0.88f),
        textSecondary = Color.hsl(hue = hue, saturation = saturation.coerceAtMost(0.1f), lightness = 0.65f),
        textDisabled = Color.hsl(hue = hue, saturation = saturation.coerceAtMost(0.2f), lightness = 0.40f),
        accent = resolvedAccent,
        onAccent = contrastingOn(resolvedAccent),
        isDefault = false,
        isDark = true
    )
}

fun accentColorOf(
    source: ColorSource,
    isDark: Boolean,
    materialAccentColor: Color?,
    sampleBitmap: Bitmap?
) = when (source) {
    ColorSource.Default -> defaultAccentColor

    ColorSource.Dynamic -> sampleBitmap?.let(::dynamicAccentColorOf)
        ?: defaultAccentColor

    ColorSource.MaterialYou -> materialAccentColor?.hsl ?: defaultAccentColor
}

/**
 * Single-pass palette extraction keeping yellow/gold/olive hues. Scores mid-lightness swatches
 * by `saturation * sqrt(population)` so stray fringe pixels can't hijack the theme.
 */
fun dynamicAccentColorOf(bitmap: Bitmap): Hsl? {
    val all = Palette.from(bitmap)
        .maximumColorCount(PALETTE_SWATCH_COUNT)
        .resizeBitmapArea(PALETTE_RESIZE_AREA)
        .clearFilters()
        .generate()
        .swatches
    if (all.isEmpty()) return null

    val candidates = all.filter { it.hsl[2] in 0.10f..0.90f }.ifEmpty { all }
    val picked = candidates.maxByOrNull { it.hsl[1] * sqrt(it.population.toFloat()) } ?: return null
    val chosen = if (picked.hsl[1] < CHROMATIC_SATURATION_THRESHOLD) {
        all.maxByOrNull { it.population } ?: picked
    } else {
        picked
    }
    return chosen.hsl.hsl
}

fun ColorPalette.amoled() = if (isDark) {
    val (hue, saturation) = accent.hsl

    copy(
        background0 = Color.hsl(
            hue = hue,
            saturation = adaptedArtworkSaturation(saturation, minimum = 0.18f, maximum = 0.50f),
            lightness = 0.10f
        ),
        background1 = Color.hsl(
            hue = hue,
            saturation = adaptedArtworkSaturation(saturation, minimum = 0.20f, maximum = 0.55f),
            lightness = 0.14f
        ),
        background2 = Color.hsl(
            hue = hue,
            saturation = adaptedArtworkSaturation(saturation, minimum = 0.20f, maximum = 0.58f),
            lightness = 0.20f
        )
    )
} else this

fun colorPaletteOf(
    source: ColorSource,
    darkness: Darkness,
    isDark: Boolean,
    materialAccentColor: Color?,
    sampleBitmap: Bitmap?
): ColorPalette = colorPaletteOf(
    accentColor = accentColorOf(
        source = source,
        isDark = isDark,
        materialAccentColor = materialAccentColor,
        sampleBitmap = sampleBitmap
    ),
    darkness = darkness,
    isDark = isDark
)

fun colorPaletteOf(
    accentColor: Hsl,
    darkness: Darkness,
    isDark: Boolean
): ColorPalette =
    (if (isDark) darkColorPalette(accentColor, darkness) else lightColorPalette(accentColor))
        .copy(isDefault = accentColor == defaultAccentColor)

inline val ColorPalette.isPureBlack get() = background0 == Color.Black
inline val ColorPalette.collapsedPlayerProgressBar
    get() = if (isPureBlack) defaultDarkPalette.background0 else background2
inline val ColorPalette.favoritesIcon get() = if (isDefault) red else accent
inline val ColorPalette.shimmer get() = if (isDefault) Color(0xff838383) else accent
inline val ColorPalette.surface get() = if (isPureBlack) Color(0xff272727) else background2

@Suppress("UnusedReceiverParameter")
inline val ColorPalette.overlay get() = Color.Black.copy(alpha = 0.75f)

@Suppress("UnusedReceiverParameter")
inline val ColorPalette.onOverlay get() = defaultDarkPalette.text

@Suppress("UnusedReceiverParameter")
inline val ColorPalette.onOverlayShimmer get() = defaultDarkPalette.shimmer

object ColorParceler : Parceler<Color> {
    override fun Color.write(parcel: Parcel, flags: Int) = parcel.writeLong(value.toLong())
    override fun create(parcel: Parcel) = Color(parcel.readLong())
}

object DpParceler : Parceler<Dp> {
    override fun Dp.write(parcel: Parcel, flags: Int) = parcel.writeFloat(value)
    override fun create(parcel: Parcel) = parcel.readFloat().dp
}
