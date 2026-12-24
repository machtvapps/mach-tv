package io.github.machtvapps.machtv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.view.KeyEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

val BILLBOARD_HEIGHT = 312.dp
private val CARD_GAP = 6.dp
private const val CYCLE_MS = 8_000L
private const val CORNER_DP = 16f
private val OUTLINE_WIDTH = 3.dp
private const val WATCH_LABEL = "Watch now"

@Composable
fun Billboard(titles: List<CardItem>, inPlace: Boolean, onOpen: (CardItem) -> Unit, onFocused: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var index by remember(titles) { mutableIntStateOf(0) }
    var turns by remember(titles) { mutableIntStateOf(0) }
    var focused by remember { mutableStateOf(false) }
    val painter = remember { BillboardPainter(context) }
    val item = titles.getOrNull(index)
    val outline = LocalMenuColors.current.focusFill
    val t by animateFloatAsState(if (focused) 1f else 0f, tween(FOCUS_MS, easing = OutCubic), label = "billboard")
    LaunchedEffect(titles, turns) {
        if (titles.size > 1) {
            while (true) {
                delay(CYCLE_MS)
                index = (index + 1) % titles.size
            }
        }
    }
    LaunchedEffect(item, index, titles.size, painter.size) {
        val size = painter.size ?: return@LaunchedEffect
        val content = item?.let { BillboardContent(it, loadBitmap(context, it.backdrop), loadBitmap(context, it.wordmark), index, titles.size) }
        painter.show(content?.let { withContext(Dispatchers.Default) { BillboardArtist(painter.type, it, size).paintScene() } })
    }
    LaunchedEffect(painter) { snapshotFlow { t }.collect(painter::focus) }
    Box(
        modifier
            .fillMaxWidth()
            .height(BILLBOARD_HEIGHT + CARD_GAP * 2)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .onKeyEvent { event ->
                val key = event.nativeKeyEvent
                val step = when (key.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> -1
                    KeyEvent.KEYCODE_DPAD_RIGHT -> 1
                    else -> 0
                }
                if (step == 0 || titles.size < 2) return@onKeyEvent false
                if (key.action == KeyEvent.ACTION_DOWN) {
                    index = (index + step + titles.size) % titles.size
                    turns++
                }
                true
            }
            .clickable(interactionSource = null, indication = null) { item?.let(onOpen) }
            .drawBehind {
                val gap = CARD_GAP.toPx()
                val card = Size(size.width - 2 * gap, size.height - 2 * gap)
                val radius = CORNER_DP.dp.toPx()
                if (inPlace) drawRoundRect(TileSurface, topLeft = Offset(gap, gap), size = card, cornerRadius = CornerRadius(radius))
                if (t > 0f) {
                    val line = OUTLINE_WIDTH.toPx()
                    drawRoundRect(
                        outline,
                        topLeft = Offset(line / 2f, line / 2f),
                        size = Size(size.width - line, size.height - line),
                        cornerRadius = CornerRadius(radius + gap - line / 2f),
                        style = Stroke(line),
                        alpha = t,
                    )
                }
            },
    ) {
        AndroidView(
            factory = {
                SurfaceView(it).apply {
                    setZOrderOnTop(true)
                    holder.setFormat(PixelFormat.TRANSLUCENT)
                    holder.addCallback(painter)
                }
            },
            update = { it.visibility = if (inPlace) View.VISIBLE else View.INVISIBLE },
            modifier = Modifier.padding(CARD_GAP).fillMaxSize(),
        )
    }
}

private suspend fun loadBitmap(context: Context, url: String?): Bitmap? {
    if (url == null) return null
    val result = SingletonImageLoader.get(context).execute(ImageRequest.Builder(context).data(url).allowHardware(false).build())
    return (result as? SuccessResult)?.image?.toBitmap()
}

private class BillboardContent(val item: CardItem, val art: Bitmap?, val wordmark: Bitmap?, val index: Int, val count: Int)

private class BillboardScene(val picture: Bitmap, val watchLeft: Float, val watchTop: Float, val watchBottom: Float)

private class BillboardType(context: Context) {
    val density = context.resources.displayMetrics.density
    val scaled = context.resources.displayMetrics.scaledDensity
    val bold = ResourcesCompat.getFont(context, R.font.inter_bold)
    val extraBold = ResourcesCompat.getFont(context, R.font.inter_extrabold)
    val semibold = ResourcesCompat.getFont(context, R.font.inter_semibold)
    val regular = ResourcesCompat.getFont(context, R.font.inter_regular)
    val icons = ResourcesCompat.getFont(context, R.font.cupertino_icons)
    val watchWidth = 80 * density + labelPaint().measureText(WATCH_LABEL)

    fun labelPaint() = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = bold
        textSize = 16 * scaled
        letterSpacing = 0.3f / 16f
    }
}

private class BillboardArtist(private val type: BillboardType, private val shown: BillboardContent, private val size: IntSize) {
    private val density = type.density
    private val scaled = type.scaled
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)

    fun paintScene(): BillboardScene {
        val picture = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(picture)
        val w = size.width.toFloat()
        val h = size.height.toFloat()
        val corner = CORNER_DP * density
        val layout = Layout(w, h)
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(0f, 0f, w, h, corner, corner, Path.Direction.CW) })
        canvas.drawColor(TileSurface.toArgb())
        shown.art?.let { drawCover(canvas, it, w, h) }
        drawShade(canvas, w, h)
        val top = layout.boxes().minOf { it.top }
        canvas.verticalScrim(w, h, billboardScrim(layout), top - 40 * density, top)
        canvas.restore()
        drawText(canvas, layout)
        picture.prepareToDraw()
        return BillboardScene(picture, layout.capsuleLeft, layout.capsuleTop, layout.capsuleBottom)
    }

    private class TextBox(val left: Float, val top: Float, val right: Float, val bottom: Float, val small: Boolean, val lift: Float = 0f)

    private inner class Layout(val w: Float, val h: Float) {
        val pad = 40 * density
        val capsuleBottom = h - pad
        val capsuleTop = capsuleBottom - 48 * density
        val dotR = 4 * density
        val dotGap = 14 * density
        val dotsWidth = if (shown.count > 1) (shown.count - 1) * dotGap + 2 * dotR + 20 * density else 0f
        val capsuleLeft = w - pad - dotsWidth - type.watchWidth
        val capsuleRight = capsuleLeft + type.watchWidth
        val factsBaseline = h - pad
        val facts = shown.item.facts
        val factsWidth: Float
        val description: StaticLayout?
        val titleBottom: Float

        init {
            paint.typeface = type.semibold
            paint.textSize = 16 * scaled
            factsWidth = if (facts.isEmpty()) 0f else paint.measureText(facts)
            description = shown.item.description?.let { text ->
                bodyPaint.typeface = type.regular
                bodyPaint.textSize = 14 * scaled
                StaticLayout.Builder.obtain(text, 0, text.length, bodyPaint, (w * 0.46f).toInt())
                    .setMaxLines(3)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .setLineSpacing(0f, 14f * 1.35f * scaled / bodyPaint.fontSpacing)
                    .setIncludePad(false)
                    .build()
            }
            titleBottom = factsBaseline - 28 * density - (description?.let { it.height + 14 * density } ?: 0f)
        }

        fun boxes(): List<TextBox> = buildList {
            if (facts.isNotEmpty()) add(TextBox(pad, factsBaseline - 16 * scaled, pad + factsWidth, factsBaseline + 4 * scaled, small = true))
            description?.let { add(TextBox(pad, titleBottom + 14 * density, pad + it.width, factsBaseline - 28 * density, small = true)) }
            if (shown.wordmark == null) {
                paint.typeface = type.extraBold
                paint.textSize = 34 * scaled
                add(TextBox(pad, titleBottom - 26 * scaled, pad + paint.measureText(shown.item.title), titleBottom, small = false))
            }
            add(TextBox(capsuleLeft, capsuleTop, capsuleRight, capsuleBottom, small = true, lift = 0x38 / 255f))
            if (shown.count > 1) add(TextBox(capsuleRight + 20 * density, capsuleTop + 20 * density, w - pad, capsuleBottom - 20 * density, small = false))
        }
    }

    private fun billboardScrim(layout: Layout): Int {
        val scale = 0.25f
        val sample = Bitmap.createBitmap((layout.w * scale).toInt().coerceAtLeast(1), (layout.h * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(sample)
        canvas.scale(scale, scale)
        canvas.drawColor(TileSurface.toArgb())
        shown.art?.let { drawCover(canvas, it, layout.w, layout.h) }
        drawShade(canvas, layout.w, layout.h)
        val alpha = layout.boxes().maxOf { box ->
            val pixels = sample.regionPixels(box.left / layout.w, box.top / layout.h, box.right / layout.w, box.bottom / layout.h)
            if (box.lift > 0f) {
                for (i in pixels.indices) {
                    val c = pixels[i]
                    fun lift(v: Int) = (v + (255 - v) * box.lift).roundToInt()
                    pixels[i] = (0xFF shl 24) or (lift((c shr 16) and 0xFF) shl 16) or (lift((c shr 8) and 0xFF) shl 8) or lift(c and 0xFF)
                }
            }
            scrimFor(pixels, box.small)
        }
        sample.recycle()
        return alpha
    }

    private fun drawShade(canvas: android.graphics.Canvas, w: Float, h: Float) {
        paint.shader = LinearGradient(0f, 0f, w * 0.65f, 0f, 0xCC000000.toInt(), 0x00000000, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = LinearGradient(0f, h * 0.45f, 0f, h, 0x00000000, 0xB3000000.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    private fun drawCover(canvas: android.graphics.Canvas, bitmap: Bitmap, w: Float, h: Float) {
        val scale = maxOf(w / bitmap.width, h / bitmap.height)
        val srcW = (w / scale).toInt()
        val srcH = (h / scale).toInt()
        val left = (bitmap.width - srcW) / 2
        val top = (bitmap.height - srcH) / 4
        canvas.drawBitmap(bitmap, Rect(left, top, left + srcW, top + srcH), RectF(0f, 0f, w, h), paint)
    }

    private fun drawText(canvas: android.graphics.Canvas, layout: Layout) {
        val pad = layout.pad
        val shadow = 0x8A000000.toInt()
        paint.setShadowLayer(4 * density, 0f, 2 * density, shadow)
        paint.color = android.graphics.Color.WHITE
        paint.typeface = type.semibold
        paint.textSize = 16 * scaled
        if (layout.facts.isNotEmpty()) canvas.drawText(layout.facts, pad, layout.factsBaseline, paint)
        shown.item.rating?.let { drawRating(canvas, it, pad + (if (layout.facts.isEmpty()) 0f else layout.factsWidth + 16 * density), layout.factsBaseline) }
        layout.description?.let {
            bodyPaint.color = 0xD9FFFFFF.toInt()
            bodyPaint.setShadowLayer(4 * density, 0f, 2 * density, shadow)
            canvas.save()
            canvas.translate(pad, layout.factsBaseline - 28 * density - it.height)
            it.draw(canvas)
            canvas.restore()
        }
        val titleBottom = layout.titleBottom
        val wordmark = shown.wordmark
        if (wordmark != null) {
            val maxW = layout.w * 0.38f
            val maxH = minOf(layout.h * 0.36f, titleBottom)
            val scale = minOf(maxW / wordmark.width, maxH / wordmark.height)
            val lw = wordmark.width * scale
            val lh = wordmark.height * scale
            paint.clearShadowLayer()
            canvas.drawBitmap(wordmark, null, RectF(pad, titleBottom - lh, pad + lw, titleBottom), paint)
        } else {
            paint.typeface = type.extraBold
            paint.textSize = 34 * scaled
            canvas.drawText(shown.item.title, pad, titleBottom, paint)
        }
        paint.clearShadowLayer()
        if (shown.count > 1) {
            var x = layout.capsuleRight + 20 * density + layout.dotR
            val y = (layout.capsuleTop + layout.capsuleBottom) / 2f
            for (i in 0 until shown.count) {
                paint.color = if (i == shown.index) android.graphics.Color.WHITE else 0x66FFFFFF
                canvas.drawCircle(x, y, layout.dotR, paint)
                x += layout.dotGap
            }
        }
    }

    private fun drawRating(canvas: android.graphics.Canvas, rating: String, left: Float, baseline: Float) {
        paint.clearShadowLayer()
        paint.typeface = type.bold
        paint.textSize = 13 * scaled
        val padX = 6 * density
        val labelW = paint.measureText("IMDb") + padX * 2
        val valueW = paint.measureText(rating) + padX * 2
        val top = baseline - 17 * density
        val bottom = baseline + 6 * density
        val radius = 4 * density
        paint.color = 0xB3000000.toInt()
        canvas.drawRoundRect(left, top, left + labelW + valueW, bottom, radius, radius, paint)
        paint.color = 0xFFF5C518.toInt()
        canvas.drawRoundRect(left, top, left + labelW, bottom, radius, radius, paint)
        paint.color = android.graphics.Color.BLACK
        canvas.drawText("IMDb", left + padX, baseline, paint)
        paint.color = android.graphics.Color.WHITE
        canvas.drawText(rating, left + labelW + padX, baseline, paint)
    }
}

private class BillboardPainter(context: Context) : SurfaceHolder.Callback {
    val type = BillboardType(context)
    var size by mutableStateOf<IntSize?>(null)
        private set
    private val density = type.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val labelPaint = type.labelPaint()
    private val glyphPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = type.icons
        textSize = 24 * type.scaled
        textAlign = Paint.Align.CENTER
    }
    private var holder: SurfaceHolder? = null
    private var scene: BillboardScene? = null
    private var focus = 0f

    fun show(next: BillboardScene?) {
        scene = next
        draw()
    }

    fun focus(t: Float) {
        focus = t
        draw()
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        this.holder = holder
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        this.holder = holder
        size = IntSize(width, height)
        draw()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        this.holder = null
    }

    private fun draw() {
        val surface = holder?.surface?.takeIf { it.isValid } ?: return
        val canvas = surface.lockHardwareCanvas()
        try {
            canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            scene?.let {
                canvas.drawBitmap(it.picture, 0f, 0f, null)
                drawWatch(canvas, it.watchLeft, it.watchTop, it.watchBottom)
            }
        } finally {
            surface.unlockCanvasAndPost(canvas)
        }
    }

    private fun drawWatch(canvas: android.graphics.Canvas, left: Float, top: Float, bottom: Float) {
        val t = focus
        val label = WATCH_LABEL
        val h = bottom - top
        val right = left + type.watchWidth
        val w = right - left
        val r = h / 2f
        val rest = focusShadow(w.toInt(), h.toInt(), r, blurPx(4f, density))
        paint.alpha = (0x42 * (1f - t)).toInt()
        canvas.drawBitmap(rest.image.asAndroidBitmap(), left - rest.pad, top - rest.pad + 2 * density, paint)
        val lifted = focusShadow(w.toInt(), h.toInt(), r, blurPx(8f, density))
        paint.alpha = (0x61 * t).toInt()
        canvas.drawBitmap(lifted.image.asAndroidBitmap(), left - lifted.pad, top - lifted.pad + 3 * density, paint)
        paint.alpha = 255
        paint.color = blend(0x38FFFFFF, 0xFFFFFFFF.toInt(), t)
        canvas.drawRoundRect(left, top, right, bottom, r, r, paint)
        if (t < 1f) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = density
            paint.color = android.graphics.Color.argb((0x59 * (1f - t)).toInt(), 255, 255, 255)
            val inset = 0.5f * density
            canvas.drawRoundRect(left + inset, top + inset, right - inset, bottom - inset, r - inset, r - inset, paint)
            paint.style = Paint.Style.FILL
        }
        val ink = blend(0xFFFFFFFF.toInt(), 0xDD000000.toInt(), t)
        val middle = (top + bottom) / 2f
        glyphPaint.color = ink
        val gm = glyphPaint.fontMetrics
        canvas.drawText(PLAY_GLYPH, left + 24 * density + 12 * density, middle - (gm.ascent + gm.descent) / 2f, glyphPaint)
        labelPaint.color = ink
        val lm = labelPaint.fontMetrics
        canvas.drawText(label, left + 24 * density + 32 * density, middle - (lm.ascent + lm.descent) / 2f, labelPaint)
    }

    private fun blend(from: Int, to: Int, t: Float): Int = android.graphics.Color.argb(
        (android.graphics.Color.alpha(from) + (android.graphics.Color.alpha(to) - android.graphics.Color.alpha(from)) * t).toInt(),
        (android.graphics.Color.red(from) + (android.graphics.Color.red(to) - android.graphics.Color.red(from)) * t).toInt(),
        (android.graphics.Color.green(from) + (android.graphics.Color.green(to) - android.graphics.Color.green(from)) * t).toInt(),
        (android.graphics.Color.blue(from) + (android.graphics.Color.blue(to) - android.graphics.Color.blue(from)) * t).toInt(),
    )
}
