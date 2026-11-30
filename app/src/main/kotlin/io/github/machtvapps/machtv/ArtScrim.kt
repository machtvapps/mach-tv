package io.github.machtvapps.machtv

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import kotlin.math.max
import kotlin.math.roundToInt

private const val SMALL_TEXT_RATIO = 4.5f
private const val LARGE_TEXT_RATIO = 3f

fun scrimAlpha(pixels: IntArray, ratio: Float, floor: Int = 0, lift: Float = 0f): Int {
    val limit = 1.05f / ratio - 0.05f
    fun passes(alpha: Int): Boolean {
        val k = 1f - alpha / 255f
        fun level(v: Int): Int {
            val dim = v * k
            return (dim + (255 - dim) * lift).roundToInt()
        }
        for (c in pixels) {
            val lit = luminanceOf(level((c shr 16) and 0xFF), level((c shr 8) and 0xFF), level(c and 0xFF))
            if (lit > limit) return false
        }
        return true
    }
    var lo = floor
    var hi = 255
    while (lo < hi) {
        val mid = (lo + hi) / 2
        if (passes(mid)) hi = mid else lo = mid + 1
    }
    return lo
}

class CropWindow(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun x(f: Float) = left + (right - left) * f
    fun y(f: Float) = top + (bottom - top) * f

    companion object {
        fun of(width: Int, height: Int, shownWidth: Float, shownHeight: Float): CropWindow {
            val scale = max(shownWidth / width, shownHeight / height)
            val w = shownWidth / scale / width
            val h = shownHeight / scale / height
            return CropWindow((1 - w) / 2, (1 - h) / 2, (1 + w) / 2, (1 + h) / 2)
        }
    }
}

fun scrimFor(pixels: IntArray, small: Boolean): Int = scrimAlpha(pixels, if (small) SMALL_TEXT_RATIO else LARGE_TEXT_RATIO)

fun Bitmap.regionPixels(left: Float, top: Float, right: Float, bottom: Float): IntArray {
    val x0 = (left * width).toInt().coerceIn(0, width - 1)
    val y0 = (top * height).toInt().coerceIn(0, height - 1)
    val x1 = (right * width).toInt().coerceIn(x0 + 1, width)
    val y1 = (bottom * height).toInt().coerceIn(y0 + 1, height)
    val pixels = IntArray((x1 - x0) * (y1 - y0))
    getPixels(pixels, 0, x1 - x0, x0, y0, x1 - x0, y1 - y0)
    return pixels
}

fun Canvas.horizontalScrim(width: Float, height: Float, alpha: Int, solidTo: Float, fadeTo: Float) {
    if (alpha <= 0) return
    drawRect(0f, 0f, width, height, Paint().apply {
        shader = LinearGradient(solidTo, 0f, max(fadeTo, solidTo + 1f), 0f, alpha shl 24, 0, Shader.TileMode.CLAMP)
    })
}

fun Canvas.verticalScrim(width: Float, height: Float, alpha: Int, fadeFrom: Float, solidFrom: Float) {
    if (alpha <= 0) return
    drawRect(0f, 0f, width, height, Paint().apply {
        shader = LinearGradient(0f, fadeFrom, 0f, max(solidFrom, fadeFrom + 1f), 0, alpha shl 24, Shader.TileMode.CLAMP)
    })
}
