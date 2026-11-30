package io.github.machtvapps.machtv

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val LocalMenuColors = staticCompositionLocalOf { NIGHT_MENU }

private val MirrorBase = Color(0xFF050608)
private val FrostBase = Color(0xFFECEEF1)
private val DIALOG_RADIUS = 20.dp

fun menuPalette(colors: MenuColors) = SlatePalette(colors.ink, colors.focusInk, shadow = false)

private class MenuSheet(val image: ImageBitmap, val rim: RimLight)

@Composable
fun Modifier.menuMaterial(radius: Dp): Modifier {
    val day = LocalMenuColors.current.day
    val density = LocalDensity.current
    val radiusPx = with(density) { radius.toPx() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val sheet by produceState<MenuSheet?>(null, size, day, radiusPx) {
        value = if (size.width > 0 && size.height > 0) {
            withContext(Dispatchers.Default) { MenuSheet(bakeMaterial(size.width, size.height, day).asImageBitmap(), RimLight(size.width, size.height, radiusPx, density.density)) }
        } else {
            null
        }
    }
    return onSizeChanged { size = it }.drawBehind {
        val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, this@drawBehind.size.width, this@drawBehind.size.height, CornerRadius(radiusPx))) }
        val shown = sheet
        if (shown == null || shown.image.width != this.size.width.toInt() || shown.image.height != this.size.height.toInt()) {
            drawPath(shape, if (day) FrostBase else MirrorBase)
        } else {
            clipPath(shape) { drawImage(shown.image) }
            drawRim(shown.rim)
        }
    }
}

@Composable
fun MenuContent(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSlatePalette provides menuPalette(LocalMenuColors.current), content = content)
}

@Composable
fun DialogCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.widthIn(min = 280.dp).menuMaterial(DIALOG_RADIUS).padding(24.dp)) {
        MenuContent { content() }
    }
}
