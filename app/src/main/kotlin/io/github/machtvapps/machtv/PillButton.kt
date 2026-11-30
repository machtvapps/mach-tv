package io.github.machtvapps.machtv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val REST_SHADOW_ALPHA = 0x42 / 255f
private const val FOCUS_SHADOW_ALPHA = 0x61 / 255f
private val CapsuleInk = Color(0xFF15171B)

class CapsuleColors(val restFill: Color, val restBorder: Color, val restInk: Color, val focusFill: Color, val focusInk: Color, val day: Boolean)

val NIGHT_CAPSULE = CapsuleColors(Color(0x38FFFFFF), Color(0x59FFFFFF), Color.White, Color.White, CapsuleInk, day = false)
val DAY_CAPSULE = CapsuleColors(CapsuleInk.copy(alpha = 0x38 / 255f), CapsuleInk.copy(alpha = 0x59 / 255f), CapsuleInk, CapsuleInk, Color.White, day = true)

@Composable
fun capsuleColors(): CapsuleColors = if (LocalMenuColors.current.day) DAY_CAPSULE else NIGHT_CAPSULE

fun Modifier.pillShadow(rest: Float, corner: Dp? = null, focus: () -> Float): Modifier = drawBehind {
    val t = focus()
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    val radius = corner?.toPx() ?: (size.height / 2f)
    if (rest > 0f && t < 1f) {
        val shadow = focusShadow(w, h, radius, blurPx(4f, density))
        drawImage(shadow.image, topLeft = Offset(-shadow.pad.toFloat(), -shadow.pad + 2.dp.toPx()), alpha = REST_SHADOW_ALPHA * rest * (1f - t))
    }
    if (t > 0f) {
        val shadow = focusShadow(w, h, radius, blurPx(8f, density))
        drawImage(shadow.image, topLeft = Offset(-shadow.pad.toFloat(), -shadow.pad + 3.dp.toPx()), alpha = FOCUS_SHADOW_ALPHA * t)
    }
}

fun Modifier.capsule(colors: CapsuleColors, rest: Float, corner: Dp? = null, focus: () -> Float): Modifier = drawBehind {
    val t = focus()
    val radius = corner?.toPx() ?: (size.height / 2f)
    val restAlpha = rest * (1f - t)
    if (restAlpha > 0f) {
        drawRoundRect(colors.restFill, cornerRadius = CornerRadius(radius), alpha = restAlpha)
        val line = 1.dp.toPx()
        drawRoundRect(
            colors.restBorder,
            topLeft = Offset(line / 2f, line / 2f),
            size = Size(size.width - line, size.height - line),
            cornerRadius = CornerRadius(radius - line / 2f),
            style = Stroke(line),
            alpha = restAlpha,
        )
    }
    if (t > 0f) drawRoundRect(colors.focusFill, cornerRadius = CornerRadius(radius), alpha = t)
}

@Composable
fun capsuleText(style: TextStyle, colors: CapsuleColors, rest: Float, t: Float): TextStyle {
    val restInk = if (rest > 0f) colors.restInk else colors.restInk.copy(alpha = NavIdle.alpha)
    val bare = (1f - rest) * (1f - t)
    val shadow = if (!colors.day && bare > 0f) homeTextShadow().let { it.copy(color = it.color.copy(alpha = it.color.alpha * bare)) } else null
    return style.copy(color = lerp(restInk, colors.focusInk, t), shadow = shadow)
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    lit: Boolean? = null,
    glyph: Boolean = false,
    onHold: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val hold = remember { HoldState() }
    val colors = capsuleColors()
    val rest = if (lit == false) 0f else 1f
    val t by animateFloatAsState(if (focused && LocalWindowInfo.current.isWindowFocused) 1f else 0f, tween(FOCUS_MS, easing = OutCubic), label = "pill")
    val style = if (glyph) MachText.navGlyph else if (compact) MachText.navPill else MachText.pill
    Box(
        modifier
            .height(if (compact) 36.dp else 48.dp)
            .pillShadow(rest = rest) { t }
            .capsule(colors, rest) { t }
            .focusProperties { canFocus = true }
            .onFocusChanged { focused = it.isFocused }
            .holdPress(hold, onHold)
            .clickable(interactionSource = null, indication = null, onClick = hold.unlessHeld(onClick))
            .padding(horizontal = if (glyph) 14.dp else if (compact) 18.dp else 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = capsuleText(style, colors, rest, t))
    }
}
