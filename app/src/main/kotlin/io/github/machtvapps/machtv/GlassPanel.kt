package io.github.machtvapps.machtv

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val GLASS_WIDTH = 480
private const val GLASS_BLUR = 4.0
private const val GLASS_FLOOR = 64
private const val SHADOW_ALPHA = 0x4D / 255f
private val GLASS_RADIUS = 24.dp
private val GLASS_SPREAD = 2.dp

private val GLASS_SATURATION = floatArrayOf(
    1.62992f, -0.57216f, -0.05776f, 0f, 0f,
    -0.17008f, 1.22784f, -0.05776f, 0f, 0f,
    -0.17008f, -0.57216f, 1.74224f, 0f, 0f,
    0f, 0f, 0f, 1f, 0f,
)

private val LINEAR = FloatArray(256) {
    val v = it / 255f
    if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
}

fun luminanceOf(r: Int, g: Int, b: Int) = 0.2126f * LINEAR[r] + 0.7152f * LINEAR[g] + 0.0722f * LINEAR[b]

fun glassTintAlpha(pixels: IntArray): Int = scrimAlpha(pixels, 3f, GLASS_FLOOR, NIGHT_MENU.rowTop.alpha)

private fun boxesForGauss(sigma: Double, n: Int): IntArray {
    val wIdeal = sqrt(12 * sigma * sigma / n + 1)
    var wl = floor(wIdeal).toInt()
    if (wl % 2 == 0) wl--
    val wu = wl + 2
    val mIdeal = (12 * sigma * sigma - n * wl * wl - 4 * n * wl - 3 * n) / (-4 * wl - 4)
    val m = mIdeal.roundToInt()
    return IntArray(n) { if (it < m) wl else wu }
}

private fun boxHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
    val div = 2 * r + 1
    for (y in 0 until h) {
        val row = y * w
        var sum = 0
        for (k in -r..r) sum += src[row + k.coerceIn(0, w - 1)]
        for (x in 0 until w) {
            dst[row + x] = (sum + div / 2) / div
            sum += src[row + min(x + r + 1, w - 1)] - src[row + max(x - r, 0)]
        }
    }
}

private fun boxVertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
    val div = 2 * r + 1
    for (x in 0 until w) {
        var sum = 0
        for (k in -r..r) sum += src[k.coerceIn(0, h - 1) * w + x]
        for (y in 0 until h) {
            dst[y * w + x] = (sum + div / 2) / div
            sum += src[min(y + r + 1, h - 1) * w + x] - src[max(y - r, 0) * w + x]
        }
    }
}

private fun glassPixels(pixels: IntArray, w: Int, h: Int, sigma: Double): IntArray {
    val channels = Array(3) { IntArray(w * h) }
    for (i in pixels.indices) {
        val p = pixels[i]
        channels[0][i] = (p ushr 16) and 0xFF
        channels[1][i] = (p ushr 8) and 0xFF
        channels[2][i] = p and 0xFF
    }
    val scratch = IntArray(w * h)
    for (box in boxesForGauss(sigma, 3)) {
        val r = (box - 1) / 2
        for (c in channels) {
            boxHorizontal(c, scratch, w, h, r)
            boxVertical(scratch, c, w, h, r)
        }
    }
    val m = GLASS_SATURATION
    return IntArray(w * h) { i ->
        val red = channels[0][i].toFloat()
        val green = channels[1][i].toFloat()
        val blue = channels[2][i].toFloat()
        (0xFF shl 24) or
            ((m[0] * red + m[1] * green + m[2] * blue).roundToInt().coerceIn(0, 255) shl 16) or
            ((m[5] * red + m[6] * green + m[7] * blue).roundToInt().coerceIn(0, 255) shl 8) or
            (m[10] * red + m[11] * green + m[12] * blue).roundToInt().coerceIn(0, 255)
    }
}

fun bakeGlass(source: Bitmap, screenWidth: Int, screenHeight: Int, density: Float): ImageBitmap {
    val w = GLASS_WIDTH
    val h = GLASS_WIDTH * screenHeight / screenWidth
    val small = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val scale = max(w / source.width.toFloat(), h / source.height.toFloat())
    val srcW = w / scale
    val srcH = h / scale
    val left = (source.width - srcW) / 2f
    val top = (source.height - srcH) / 2f
    val soft = if (source.config == Bitmap.Config.HARDWARE) source.copy(Bitmap.Config.ARGB_8888, false) else source
    Canvas(small).drawBitmap(soft, Rect(left.roundToInt(), top.roundToInt(), (left + srcW).roundToInt(), (top + srcH).roundToInt()), RectF(0f, 0f, w.toFloat(), h.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
    val pixels = IntArray(w * h)
    small.getPixels(pixels, 0, w, 0, 0, w, h)
    val sigma = GLASS_BLUR * w / (screenWidth / density)
    return Bitmap.createBitmap(glassPixels(pixels, w, h, sigma), w, h, Bitmap.Config.ARGB_8888).also { it.prepareToDraw() }.asImageBitmap()
}

val LocalGlassBackdrop = staticCompositionLocalOf<ImageBitmap?> { null }

private class GlassFrame(val rim: RimLight, val shadow: FocusShadow)

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val texture = LocalGlassBackdrop.current
    val density = LocalDensity.current
    var place by remember { mutableStateOf(IntOffset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val radius = with(density) { GLASS_RADIUS.toPx() }
    val spread = with(density) { GLASS_SPREAD.roundToPx() }
    val frame by produceState<GlassFrame?>(null, size) {
        value = if (size.width > 0 && size.height > 0) {
            withContext(Dispatchers.Default) {
                GlassFrame(RimLight(size.width, size.height, radius, density.density), focusShadow(size.width + 2 * spread, size.height + 2 * spread, radius + spread, blurPx(20f, density.density)))
            }
        } else {
            null
        }
    }
    val screen = LocalWindowInfo.current.containerSize
    val tint by produceState(Color.Black.copy(alpha = 0.85f), texture, place, size) {
        if (texture != null && size.width > 0) {
            value = Color.Black.copy(alpha = withContext(Dispatchers.Default) { glassTintAlpha(region(texture, place, size, screen)) } / 255f)
        }
    }
    Column(
        modifier
            .onGloballyPositioned {
                val p = it.positionInWindow()
                place = IntOffset(p.x.roundToInt(), p.y.roundToInt())
                size = it.size
            }
            .drawBehind {
                val shown = frame
                shown?.let { drawImage(it.shadow.image, topLeft = Offset(-(it.shadow.pad + spread).toFloat(), -(it.shadow.pad + spread).toFloat()), alpha = SHADOW_ALPHA) }
                val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, this@drawBehind.size.width, this@drawBehind.size.height, CornerRadius(radius))) }
                clipPath(shape) {
                    if (texture != null && screen.width > 0) {
                        val sx = texture.width / screen.width.toFloat()
                        val sy = texture.height / screen.height.toFloat()
                        drawImage(
                            texture,
                            srcOffset = IntOffset((place.x * sx).roundToInt(), (place.y * sy).roundToInt()),
                            srcSize = IntSize(ceil(this@drawBehind.size.width * sx).toInt().coerceAtLeast(1), ceil(this@drawBehind.size.height * sy).toInt().coerceAtLeast(1)),
                            dstSize = IntSize(this@drawBehind.size.width.roundToInt(), this@drawBehind.size.height.roundToInt()),
                        )
                    }
                    drawRect(tint)
                }
                shown?.let { drawRim(it.rim) }
            }
            .padding(24.dp),
    ) {
        CompositionLocalProvider(LocalMenuColors provides NIGHT_MENU, LocalSlatePalette provides menuPalette(NIGHT_MENU)) { content() }
    }
}

private fun region(texture: ImageBitmap, place: IntOffset, size: IntSize, screen: IntSize): IntArray {
    val bitmap = texture.asAndroidBitmap()
    val sx = bitmap.width / screen.width.toFloat()
    val sy = bitmap.height / screen.height.toFloat()
    val x0 = (place.x * sx).toInt().coerceIn(0, bitmap.width - 1)
    val y0 = (place.y * sy).toInt().coerceIn(0, bitmap.height - 1)
    val x1 = ceil((place.x + size.width) * sx).toInt().coerceIn(x0 + 1, bitmap.width)
    val y1 = ceil((place.y + size.height) * sy).toInt().coerceIn(y0 + 1, bitmap.height)
    val pixels = IntArray((x1 - x0) * (y1 - y0))
    bitmap.getPixels(pixels, 0, x1 - x0, x0, y0, x1 - x0, y1 - y0)
    return pixels
}
