package io.github.machtvapps.machtv

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val RIM_WIDTH = 1f
private const val RIM_ALPHA = 0.5f
private val RIM_LIGHT_X = cos(Math.toRadians(45.0)).toFloat()
private val RIM_LIGHT_Y = sin(Math.toRadians(45.0)).toFloat()

class RimLight(width: Int, height: Int, radius: Float, density: Float) {
    val image: ImageBitmap

    init {
        val w = width.toFloat()
        val h = height.toFloat()
        val stroke = RIM_WIDTH * density
        val outline = Path().apply { addRoundRect(0f, 0f, w, h, radius, radius, Path.Direction.CW) }
        val mask = Bitmap.createBitmap(width, height, Bitmap.Config.ALPHA_8)
        Canvas(mask).apply {
            clipPath(outline)
            drawPath(outline, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2 * stroke
                maskFilter = BlurMaskFilter(stroke / 2f, BlurMaskFilter.Blur.NORMAL)
            })
        }
        val pixels = IntArray(width * height)
        mask.getPixels(pixels, 0, width, 0, 0, width, height)
        mask.recycle()
        val halfW = w / 2f
        val halfH = h / 2f
        val gradRadius = min(radius * 1.5f, min(halfW, halfH))
        val normal = FloatArray(2)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val i = y * width + x
                val coverage = pixels[i] ushr 24
                if (coverage == 0) continue
                edgeNormal(x + 0.5f - halfW, y + 0.5f - halfH, halfW, halfH, gradRadius, normal)
                val intensity = abs(normal[0] * RIM_LIGHT_X + normal[1] * RIM_LIGHT_Y)
                pixels[i] = ((coverage * intensity * RIM_ALPHA).roundToInt() shl 24) or 0xFFFFFF
            }
        }
        image = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).also { it.prepareToDraw() }.asImageBitmap()
    }
}

fun DrawScope.drawRim(rim: RimLight, topLeft: Offset = Offset.Zero) {
    drawImage(rim.image, topLeft = topLeft, blendMode = BlendMode.Plus)
}

private fun edgeNormal(px: Float, py: Float, halfW: Float, halfH: Float, gradRadius: Float, out: FloatArray) {
    val cx = abs(px) - (halfW - gradRadius)
    val cy = abs(py) - (halfH - gradRadius)
    val len = sqrt(max(cx, 0f) * max(cx, 0f) + max(cy, 0f) * max(cy, 0f))
    val gx: Float
    val gy: Float
    if (len > 0f) {
        gx = max(cx, 0f) / len
        gy = max(cy, 0f) / len
    } else {
        gx = if (cx >= cy) 1f else 0f
        gy = 1f - gx
    }
    out[0] = if (px < 0f) -gx else gx
    out[1] = if (py < 0f) -gy else gy
}
