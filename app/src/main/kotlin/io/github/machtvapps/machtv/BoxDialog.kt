package io.github.machtvapps.machtv

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val BoxScrim = Color(0x8A000000)
private const val BOX_FADE_MS = 150

class BoxFade internal constructor(private val scope: CoroutineScope) {
    internal val alpha = Animatable(0f)
    private var closing = false

    fun close(then: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch {
            alpha.animateTo(0f, tween(BOX_FADE_MS, easing = OutCubic))
            then()
        }
    }
}

@Composable
fun BoxDialog(onBack: () -> Unit, contentAlignment: Alignment = Alignment.Center, content: @Composable BoxScope.(BoxFade) -> Unit) {
    val scope = rememberCoroutineScope()
    val fade = remember { BoxFade(scope) }
    Dialog(onDismissRequest = { fade.close(onBack) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val window = (LocalView.current.parent as DialogWindowProvider).window
        SideEffect {
            window.setDimAmount(0f)
            window.setWindowAnimations(0)
        }
        LaunchedEffect(Unit) { fade.alpha.animateTo(1f, tween(BOX_FADE_MS, easing = OutCubic)) }
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = fade.alpha.value }.background(BoxScrim),
            contentAlignment = contentAlignment,
        ) { content(fade) }
    }
}
