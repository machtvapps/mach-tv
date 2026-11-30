package io.github.machtvapps.machtv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

sealed interface RowTrailing {
    data object None : RowTrailing
    data object Chevron : RowTrailing
    data object Check : RowTrailing
    data class Toggle(val on: Boolean) : RowTrailing
    data class Value(val text: String) : RowTrailing
}

fun menuRowHeight(glyph: Boolean, trailing: RowTrailing, line18: Float, line14: Float): Float = when {
    glyph -> 56f
    trailing is RowTrailing.Check || trailing is RowTrailing.Toggle -> 46f
    else -> 39f + (line18 - line14)
}

private const val ROW_FOCUS_MS = 90
private const val ROW_ZOOM = 1.018f
val ROW_RADIUS = 16.dp

fun DrawScope.drawRowCard(colors: MenuColors, radius: Float, opacity: Float) {
    if (opacity <= 0f) return
    drawRoundRect(Brush.verticalGradient(listOf(colors.rowTop, colors.rowBottom)), cornerRadius = CornerRadius(radius), alpha = opacity)
    val line = 1.dp.toPx()
    val half = line / 2f
    drawRoundRect(
        colors.rowBorder,
        topLeft = Offset(half, half),
        size = Size(size.width - line, size.height - line),
        cornerRadius = CornerRadius(radius - half),
        style = Stroke(line),
        alpha = opacity,
    )
    drawLine(colors.rowHighlight, Offset(radius, 1.5f * line), Offset(size.width - radius, 1.5f * line), line, alpha = opacity)
}

@Composable
fun rowInk(t: Float): SlatePalette {
    val colors = LocalMenuColors.current
    return SlatePalette(lerp(colors.ink, colors.focusInk, t), colors.focusInk, shadow = false)
}

@Composable
fun MenuCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onHold: (() -> Unit)? = null,
    corner: Dp = ROW_RADIUS,
    padding: PaddingValues = PaddingValues(horizontal = 14.dp),
    content: @Composable RowScope.(t: () -> Float) -> Unit,
) {
    val colors = LocalMenuColors.current
    var focused by remember { mutableStateOf(false) }
    val hold = remember { HoldState() }
    val shown = focused && LocalWindowInfo.current.isWindowFocused
    val t by animateFloatAsState(if (shown) 1f else 0f, tween(ROW_FOCUS_MS, easing = OutCubic), label = "row")
    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = 1f + (ROW_ZOOM - 1f) * t
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                val radius = corner.toPx()
                drawRowCard(colors, radius, 1f - t)
                if (t > 0f) drawRoundRect(colors.focusFill, cornerRadius = CornerRadius(radius), alpha = t)
            }
            .onFocusChanged { focused = it.isFocused }
            .then(if (onHold != null) Modifier.holdPress(hold, onHold) else Modifier)
            .clickable(interactionSource = null, indication = null, onClick = if (onHold != null) hold.unlessHeld(onClick) else onClick)
            .padding(padding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalSlatePalette provides rowInk(t)) { content { t } }
    }
}

@Composable
fun MenuRow(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, glyph: String? = null, trailing: RowTrailing = RowTrailing.None) {
    val colors = LocalMenuColors.current
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val height = remember(glyph != null, trailing, density) {
        fun line(size: Int) = with(density) { measurer.measure("Ag", TextStyle(fontFamily = Inter, fontSize = size.sp)).size.height.toDp().value }
        menuRowHeight(glyph != null, trailing, line(18), line(14))
    }
    MenuCard(onClick, modifier.height(height.dp)) { t ->
        val focus = t()
        val ink = lerp(colors.ink, colors.focusInk, focus)
        if (glyph != null) {
            Box(
                Modifier
                    .size(34.dp)
                    .drawBehind { drawRoundRect(lerp(colors.box, colors.focusBox, focus), cornerRadius = CornerRadius(10.dp.toPx())) },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(glyph, style = MachText.navGlyph.copy(color = ink))
            }
            Spacer(Modifier.width(12.dp))
        }
        BasicText(label, style = MachText.rowLabel.copy(color = ink), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        when (trailing) {
            RowTrailing.Chevron -> BasicText(
                CHEVRON_GLYPH,
                style = MachText.navGlyph.copy(color = lerp(colors.chevron, colors.focusChevron, focus)),
                modifier = Modifier.padding(start = 12.dp, end = 4.dp),
            )
            RowTrailing.Check -> BasicText(CHECK_GLYPH, style = MachText.navGlyph.copy(color = ink, fontSize = 24.sp), modifier = Modifier.padding(start = 12.dp, end = 4.dp))
            is RowTrailing.Value -> BasicText(trailing.text, style = MachText.rowLabel.copy(color = ink), maxLines = 1, modifier = Modifier.padding(start = 12.dp))
            is RowTrailing.Toggle -> MenuToggle(trailing.on, focus, Modifier.padding(start = 12.dp))
            RowTrailing.None -> Unit
        }
    }
}

@Composable
private fun MenuToggle(on: Boolean, focus: Float, modifier: Modifier) {
    val colors = LocalMenuColors.current
    val toggle by animateFloatAsState(if (on) 1f else 0f, tween(ROW_FOCUS_MS, easing = OutCubic), label = "toggle")
    Canvas(modifier.size(42.dp, 24.dp)) {
        val ink = lerp(colors.ink, colors.focusInk, focus)
        val surface = lerp(colors.knob, colors.focusFill, focus)
        val radius = CornerRadius(12.dp.toPx())
        drawRoundRect(lerp(ink.copy(alpha = 0x29 / 255f), ink, toggle), cornerRadius = radius)
        val line = 1.dp.toPx()
        drawRoundRect(
            lerp(ink.copy(alpha = 0x14 / 255f), Color(0x2E000000), toggle),
            topLeft = Offset(line / 2f, line / 2f),
            size = Size(size.width - line, size.height - line),
            cornerRadius = radius,
            style = Stroke(line),
        )
        val knob = 9.dp.toPx()
        val inset = 3.dp.toPx()
        val cx = inset + knob + (size.width - 2 * inset - 2 * knob) * toggle
        drawCircle(lerp(ink.copy(alpha = 0xC7 / 255f), surface, toggle), knob, Offset(cx, size.height / 2f))
    }
}
