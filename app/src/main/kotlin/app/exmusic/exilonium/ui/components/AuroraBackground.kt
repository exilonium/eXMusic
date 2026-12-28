package app.exmusic.exilonium.ui.components

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.Constraints
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.exmusic.exilonium.utils.thumbnail
import coil3.SingletonImageLoader
import coil3.asDrawable
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private const val GRID_SIDE = 4
private const val GRID_CELL_COUNT = GRID_SIDE * GRID_SIDE
private const val TONE_SEAM_LEFT = GRID_CELL_COUNT
private const val TONE_SEAM_RIGHT = GRID_CELL_COUNT + 1
private const val TONE_DEEP = GRID_CELL_COUNT + 2
private const val TONE_ACCENT = GRID_CELL_COUNT + 3
private const val TONE_COUNT = GRID_CELL_COUNT + 4

private const val SAMPLE_SIZE_PX = 32
private const val CACHE_SIZE = 64
private const val FADE_MS = 1_400
private const val MIN_COLOR_CHANGE = 0.03f
private const val PUBLISH_MS = 33L

private const val LOOP_SECONDS = 45f
private const val DOWNSCALE = 8
private const val STEPS_PER_SECOND = 24f
private const val AMBIENT_WAKE_MS = 40L

private const val GLARE_LUMA = 194
private const val GLARE_FROM = 0.35f
private const val GLARE_TO = 0.75f

private const val AMBIENT_SHADER_SOURCE = """
uniform float2 resolution;
uniform float phase;
uniform float glare;
uniform float4 grid[16];

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / resolution;
    float t = phase;

    float2 c = uv - 0.5;
    c.x *= resolution.x / max(resolution.y, 1.0);
    // Full seamless rotation + 2D drift so top/bottom and left/right cells trade places
    float a = t + 0.25 * sin(t * 2.0);
    float s = 1.0 + 0.10 * sin(t * 2.0 + 0.6);
    c = float2(c.x * cos(a) - c.y * sin(a), c.x * sin(a) + c.y * cos(a)) / s;
    c += float2(0.14 * sin(t + 0.7), 0.18 * cos(t * 2.0));

    c += 0.11 * float2(sin(c.y * 4.2 + t * 2.0), cos(c.x * 4.2 - t * 2.0));
    c += 0.07 * float2(sin((c.x + c.y) * 6.5 - t * 3.0), cos((c.x - c.y) * 6.5 + t * 4.0));

    // Mirror-fold into [0, 3] so rotating past an edge bounces smoothly through the palette
    float2 raw = (c + 0.5) * 3.0;
    float2 g = 3.0 - abs((raw - 6.0 * floor(raw / 6.0)) - 3.0);
    float3 col = float3(0.0);
    float sum = 0.0001;
    for (int i = 0; i < 16; i++) {
        float fi = float(i);
        float row = floor(fi / 4.0);
        float2 d = g - float2(fi - row * 4.0, row);
        float w = exp(-dot(d, d) * 1.45);
        col += grid[i].rgb * w;
        sum += w;
    }
    col /= sum;

    col *= 1.0 - 0.14 * smoothstep(0.6, 1.0, uv.y) - 0.28 * glare;
    float grain = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453);
    col += (grain - 0.5) / 255.0;
    return half4(half3(col), 1.0);
}
"""

private class AmbientSample(val tones: List<Color>, val glare: Float)

private val ambientCache = LruCache<String, AmbientSample>(CACHE_SIZE)

private val sharedAmbientShader: Any? by lazy {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        RuntimeShader(AMBIENT_SHADER_SOURCE)
    } else {
        null
    }
}

@Stable
private class AmbientPaletteState(
    private val scope: CoroutineScope,
    initial: Color
) {
    var tones by mutableStateOf(List(TONE_COUNT) { initial })
        private set
    var glare by mutableFloatStateOf(0f)
        private set

    private var target: AmbientSample? = null
    private var fadeJob: Job? = null

    fun gridInto(out: FloatArray) {
        for (cell in 0 until GRID_CELL_COUNT) {
            val c = tones[cell]
            val base = cell * 4
            out[base] = c.red
            out[base + 1] = c.green
            out[base + 2] = c.blue
            out[base + 3] = 1f
        }
    }

    fun update(next: AmbientSample, animate: Boolean) {
        if (next.tones.size < TONE_COUNT) return
        val last = target
        val unchanged = last != null &&
            abs(last.glare - next.glare) < MIN_COLOR_CHANGE &&
            last.tones.indices.all { colorDistance(last.tones[it], next.tones[it]) < MIN_COLOR_CHANGE }
        if (unchanged) return
        target = next
        fadeJob?.cancel()
        if (!animate) {
            tones = next.tones
            glare = next.glare
            return
        }
        val fromTones = tones
        val fromGlare = glare
        fadeJob = scope.launch {
            val start = withFrameMillis { it }
            var handedOut = start
            while (true) {
                val now = withFrameMillis { it }
                val progress = ((now - start).toFloat() / FADE_MS).coerceIn(0f, 1f)
                if (progress >= 1f) break
                if (now - handedOut >= PUBLISH_MS) {
                    handedOut = now
                    val eased = FastOutSlowInEasing.transform(progress)
                    tones = List(TONE_COUNT) { lerp(fromTones[it], next.tones[it], eased) }
                    glare = fromGlare + (next.glare - fromGlare) * eased
                }
            }
            tones = next.tones
            glare = next.glare
        }
    }
}

/**
 * Spatial 4x4 vivid ambient backdrop sampled directly from [artworkUri].
 * Uses an AGSL liquid shader on Android 13+ (downscaled 4x, stepped at 30 Hz) and a soft
 * radial-gradient fallback below API 33.
 */
@Composable
fun AuroraBackground(
    artworkUri: Uri?,
    fallbackColor: Color,
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val state = remember(scope) {
        val initial = artworkUri?.toString()?.let(ambientCache::get)
        AmbientPaletteState(scope, fallbackColor).also {
            if (initial != null) it.update(initial, animate = false)
        }
    }

    LaunchedEffect(artworkUri, fallbackColor) {
        if (artworkUri == null) {
            state.update(AmbientSample(List(TONE_COUNT) { fallbackColor }, glare = 0f), animate = animate)
            return@LaunchedEffect
        }
        val key = artworkUri.toString()
        ambientCache.get(key)?.let {
            state.update(it, animate = animate)
            return@LaunchedEffect
        }
        val request = ImageRequest.Builder(context)
            .data(artworkUri.thumbnail(SAMPLE_SIZE_PX * 4))
            .size(SAMPLE_SIZE_PX)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .scale(Scale.FILL)
            .build()
        val image = (SingletonImageLoader.get(context).execute(request) as? SuccessResult)?.image
        val bitmap = image?.asDrawable(resources)?.toBitmap(SAMPLE_SIZE_PX, SAMPLE_SIZE_PX) ?: return@LaunchedEffect
        val extracted = withContext(Dispatchers.Default) {
            extractAmbientSample(bitmap).also { ambientCache.put(key, it) }
        }
        state.update(extracted, animate = animate)
    }

    val time = remember { mutableFloatStateOf(0f) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(animate, lifecycleOwner) {
        if (!animate) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastNanos = 0L
            while (isActive) {
                withInfiniteAnimationFrameNanos { nanos ->
                    if (lastNanos != 0L) {
                        val dtSec = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.25f)
                        time.floatValue = (time.floatValue + dtSec) % LOOP_SECONDS
                    }
                    lastNanos = nanos
                }
                delay(AMBIENT_WAKE_MS)
            }
        }
    }
    val step by remember { derivedStateOf { floor(time.floatValue * STEPS_PER_SECOND) } }
    val shader = sharedAmbientShader

    Spacer(
        modifier = modifier
            .clipToBounds()
            .downscaledAmbientLayer()
            .then(
                if (shader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Modifier.drawWithCache {
                        val runtimeShader = shader as RuntimeShader
                        val brush = ShaderBrush(runtimeShader)
                        val grid = FloatArray(GRID_CELL_COUNT * 4)
                        var lastTones: List<Color>? = null
                        onDrawBehind {
                            val phase = step / STEPS_PER_SECOND * (2f * PI.toFloat() / LOOP_SECONDS)
                            val tones = state.tones
                            // shortcut: assumes one active AuroraBackground sharing runtimeShader
                            if (tones !== lastTones) {
                                lastTones = tones
                                state.gridInto(grid)
                                runtimeShader.setFloatUniform("grid", grid)
                            }
                            runtimeShader.setFloatUniform("resolution", size.width, size.height)
                            runtimeShader.setFloatUniform("phase", phase)
                            runtimeShader.setFloatUniform("glare", state.glare)
                            drawRect(brush)
                        }
                    }
                } else {
                    Modifier.drawWithCache {
                        val deep = state.tones[TONE_DEEP]
                        val radius = size.maxDimension * 0.6f
                        val blobs = listOf(
                            state.tones[TONE_SEAM_LEFT],
                            state.tones[TONE_SEAM_RIGHT],
                            state.tones[TONE_ACCENT]
                        ).map { tone ->
                            Brush.radialGradient(
                                colors = listOf(tone, tone.copy(alpha = 0f)),
                                center = Offset.Zero,
                                radius = radius
                            )
                        }
                        onDrawBehind {
                            drawRect(deep)
                            val t = step / STEPS_PER_SECOND * (2f * PI.toFloat() / LOOP_SECONDS)
                            blobs.forEachIndexed { index, brush ->
                                val cx = size.width * (
                                    0.5f + 0.32f * sin(t * (index + 2) + index * 1.7f)
                                    )
                                val cy = size.height * (
                                    0.5f + 0.34f * cos(t * (index + 1) + index * 2.1f)
                                    )
                                translate(cx, cy) {
                                    drawCircle(brush = brush, radius = radius, center = Offset.Zero)
                                }
                            }
                            if (state.glare > 0f) {
                                drawRect(Color.Black.copy(alpha = 0.28f * state.glare))
                            }
                        }
                    }
                }
            )
    )
}

private fun Modifier.downscaledAmbientLayer(): Modifier = layout { measurable, constraints ->
    val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
    val small = measurable.measure(
        Constraints.fixed(
            ((width + DOWNSCALE - 1) / DOWNSCALE).coerceAtLeast(1),
            ((height + DOWNSCALE - 1) / DOWNSCALE).coerceAtLeast(1)
        )
    )
    layout(width, height) {
        small.placeWithLayer(0, 0) {
            scaleX = DOWNSCALE.toFloat()
            scaleY = DOWNSCALE.toFloat()
            transformOrigin = TransformOrigin(0f, 0f)
            compositingStrategy = CompositingStrategy.Offscreen
        }
    }
}

private fun extractAmbientSample(bitmap: Bitmap): AmbientSample {
    val width = bitmap.width
    val height = bitmap.height
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val hsl = FloatArray(3)

    var bright = 0
    for (c in pixels) {
        val luma = (54 * ((c shr 16) and 0xFF) + 183 * ((c shr 8) and 0xFF) + 19 * (c and 0xFF)) shr 8
        if (luma >= GLARE_LUMA) bright++
    }
    val glare = if (pixels.isEmpty()) 0f
    else ((bright.toFloat() / pixels.size - GLARE_FROM) / (GLARE_TO - GLARE_FROM)).coerceIn(0f, 1f)

    val grid = List(GRID_CELL_COUNT) { cell ->
        val col = cell % GRID_SIDE
        val row = cell / GRID_SIDE
        val x0 = width * col / GRID_SIDE
        val x1 = maxOf(width * (col + 1) / GRID_SIDE, x0 + 1)
        val y0 = height * row / GRID_SIDE
        val y1 = maxOf(height * (row + 1) / GRID_SIDE, y0 + 1)
        vividTone(averageRegion(pixels, width, x0, x1, y0, y1), hsl)
    }

    val midX = width / 2
    val seamTop = (height * 0.6f).toInt()
    val accentBottom = (height * 0.4f).toInt()
    val fallbackTones = listOf(
        mutedTone(averageRegion(pixels, width, 0, midX, seamTop, height), 0.14f, 0.44f, 1.05f, hsl),
        mutedTone(averageRegion(pixels, width, midX, width, seamTop, height), 0.14f, 0.44f, 1.05f, hsl),
        mutedTone(averageRegion(pixels, width, 0, width, 0, height), 0.08f, 0.26f, 0.9f, hsl),
        mutedTone(averageRegion(pixels, width, 0, width, 0, accentBottom), 0.16f, 0.42f, 1.25f, hsl)
    )
    return AmbientSample(grid + fallbackTones, glare)
}

private fun averageRegion(
    pixels: IntArray,
    width: Int,
    x0: Int,
    x1: Int,
    y0: Int,
    y1: Int
): Color {
    var r = 0L
    var g = 0L
    var b = 0L
    var count = 0
    for (y in y0 until y1) {
        val row = y * width
        for (x in x0 until x1) {
            val c = pixels[row + x]
            r += (c shr 16) and 0xFF
            g += (c shr 8) and 0xFF
            b += c and 0xFF
            count++
        }
    }
    if (count == 0) return Color.Black
    return Color(red = (r / count).toInt(), green = (g / count).toInt(), blue = (b / count).toInt())
}

// Lifts chromatic cells while leaving true greys neutral, keeping lightness readable behind white text
private fun vividTone(color: Color, hsl: FloatArray): Color {
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    val colourful = ((hsl[1] - 0.04f) / 0.18f).coerceIn(0f, 1f)
    hsl[1] = (hsl[1] * (1f + 0.60f * colourful) + 0.12f * colourful).coerceAtMost(0.95f)
    hsl[2] = 0.12f + 0.46f * hsl[2]
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun mutedTone(
    color: Color,
    minLight: Float,
    maxLight: Float,
    saturationScale: Float,
    hsl: FloatArray
): Color {
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[1] = (hsl[1] * saturationScale).coerceAtMost(0.62f)
    hsl[2] = hsl[2].coerceIn(minLight, maxLight)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun colorDistance(a: Color, b: Color): Float =
    maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))
