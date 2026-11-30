package io.github.machtvapps.machtv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
fun SettingsPage(blocked: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .focusProperties { onEnter = { if (blocked) cancelFocusChange() } }
            .focusGroup()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun PanelLine() {
    val color = LocalMenuColors.current.separator
    Box(Modifier.padding(start = 8.dp, top = 12.dp, end = 8.dp, bottom = 8.dp).fillMaxWidth().height(1.dp).background(color))
}

@Composable
private fun Modifier.panelRow(): Modifier {
    val panel = LocalPanel.current
    val requester = remember { FocusRequester() }
    return focusRequester(requester).onFocusChanged { if (it.isFocused) panel.focusedRow = requester }
}

@Composable
fun PanelRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: String? = null,
    chevron: Boolean = false,
    checked: Boolean = false,
) {
    val trailing = when {
        checked -> RowTrailing.Check
        chevron -> RowTrailing.Chevron
        else -> RowTrailing.None
    }
    MenuRow(label, onClick, modifier.panelRow(), glyph = glyph, trailing = trailing)
}

@Composable
fun SettingRow(label: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    MenuRow(label, onClick, modifier.panelRow(), trailing = RowTrailing.Value(value))
}

@Composable
fun SwitchRow(label: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    MenuRow(label, onClick, modifier.panelRow(), trailing = RowTrailing.Toggle(on))
}

fun choicePage(title: String, options: List<String>, selected: Int, onPick: (Int) -> Unit) = PanelPage(title) {
    val panel = LocalPanel.current
    val current = remember { FocusRequester() }
    val list = rememberLazyListState(initialFirstVisibleItemIndex = selected.coerceAtLeast(0))
    LaunchedEffect(Unit) {
        withFrameNanos { }
        current.requestFocus()
    }
    LazyColumn(state = list, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(options) { index, option ->
            PanelRow(
                option,
                {
                    onPick(index)
                    panel.pop()
                },
                modifier = if (index == selected) Modifier.focusRequester(current) else Modifier,
                checked = index == selected,
            )
        }
    }
}
