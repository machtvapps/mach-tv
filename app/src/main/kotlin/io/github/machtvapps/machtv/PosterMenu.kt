package io.github.machtvapps.machtv

import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.machtvapps.machtv.core.Action
import io.github.machtvapps.machtv.core.Field
import io.github.machtvapps.machtv.core.meta
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val SERIES_LOAD_MS = 15_000L

private class PosterCentre(private val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = anchorBounds.center.x
        val fits = x + popupContentSize.width <= windowSize.width - margin
        return IntOffset(if (fits) x else x - popupContentSize.width, anchorBounds.center.y)
    }
}

@Composable
fun PosterMenu(id: String, type: String, name: String, poster: String?, onDismiss: (() -> Unit)?, onClose: () -> Unit) {
    val core = (LocalContext.current.applicationContext as MachTvApp).core
    val scope = rememberCoroutineScope()
    val watched = id in LocalWatched.current
    val inLibrary = id in LocalLibrary.current
    val margin = with(LocalDensity.current) { 48.dp.roundToPx() }
    val first = remember { FocusRequester() }
    val meta = posterMeta(id, type, name, poster)

    fun markWatched() {
        scope.launch {
            core.dispatch(Action.MarkWatched(meta, !watched))
            if (type == "series") {
                core.dispatch(Action.LoadMetaDetails(type, id, null), Field.META_DETAILS)
                val loaded = withTimeoutOrNull(SERIES_LOAD_MS) { core.metaDetails.first { it?.selected?.metaPath?.id == id && it.meta() != null } }
                loaded?.meta()?.let { series -> seasonsOf(series.videos).forEach { core.dispatch(Action.MarkSeasonWatched(it, !watched)) } }
            }
            onClose()
        }
    }

    Popup(popupPositionProvider = remember(margin) { PosterCentre(margin) }, onDismissRequest = onClose, properties = PopupProperties(focusable = true)) {
        LaunchedEffect(Unit) {
            withFrameNanos { }
            first.requestFocus()
        }
        Column(
            Modifier
                .width(IntrinsicSize.Max)
                .onPreviewKeyEvent { event ->
                    val key = event.nativeKeyEvent
                    when {
                        key.repeatCount > 0 -> true
                        key.keyCode == KeyEvent.KEYCODE_DPAD_LEFT && key.action == KeyEvent.ACTION_DOWN -> {
                            onClose()
                            true
                        }
                        else -> false
                    }
                }
                .metalPanel(16.dp)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val rows = listOfNotNull(
                onDismiss?.let {
                    "Dismiss" to {
                        onClose()
                        it()
                    }
                },
                (if (inLibrary) "Remove from library" else "Add to library") to {
                    core.dispatch(if (inLibrary) Action.RemoveFromLibrary(id) else Action.AddToLibrary(meta))
                    onClose()
                },
                (if (watched) "Mark as unwatched" else "Mark as watched") to ::markWatched,
            )
            rows.forEachIndexed { index, (label, action) ->
                FocusRow(onClick = action, modifier = if (index == 0) Modifier.focusRequester(first) else Modifier, polished = true, compact = true) {
                    BasicText(label, style = MachText.navPill.copy(color = Color.White), maxLines = 1)
                }
            }
        }
    }
}
