package io.github.machtvapps.machtv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

private val DayInk = Color(0xFF15171B)

class SlatePalette(val ink: Color, val focusInk: Color, val shadow: Boolean)

val WhiteInk = SlatePalette(Color.White, PillInk, shadow = true)
val DarkInk = SlatePalette(DayInk, Color.White, shadow = false)

enum class AppTheme(val key: String, val label: String, val day: Boolean, val windowColor: Int, val palette: SlatePalette) {
    Light("light", "Light", true, 0xFFECEEF1.toInt(), DarkInk),
    Dark("dark", "Dark", false, 0xFF050608.toInt(), WhiteInk),
}

fun parseTheme(key: String?): AppTheme = AppTheme.entries.firstOrNull { it.key == key } ?: AppTheme.Dark

val LocalAppTheme = staticCompositionLocalOf { AppTheme.Dark }
val LocalWatched = staticCompositionLocalOf { emptySet<String>() }
val LocalLibrary = staticCompositionLocalOf { emptySet<String>() }

val LocalSlatePalette = staticCompositionLocalOf { WhiteInk }

@Composable
fun Modifier.screenMaterial(): Modifier {
    val theme = LocalAppTheme.current
    val material = (LocalContext.current.applicationContext as MachTvApp).material(theme.day)
    val flat = Color(theme.windowColor)
    return drawBehind {
        if (material == null) {
            drawRect(flat)
        } else {
            val origin = IntOffset.Zero
            drawImage(material, srcOffset = origin, srcSize = IntSize(material.width, material.height), dstOffset = origin, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
        }
    }
}

@Composable
fun TextStyle.onSlate(focus: Float = 0f, focused: Color = LocalSlatePalette.current.focusInk): TextStyle {
    val palette = LocalSlatePalette.current
    val shadow = homeTextShadow()
    return copy(
        color = lerp(palette.ink.copy(alpha = color.alpha), focused, focus),
        shadow = if (palette.shadow) shadow.copy(color = shadow.color.copy(alpha = shadow.color.alpha * (1f - focus))) else null,
    )
}
