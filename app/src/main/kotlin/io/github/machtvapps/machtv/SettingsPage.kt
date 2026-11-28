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

private val LineBrush = Brush.horizontalGradient(listOf(Color(0x1FFFFFFF), Color(0x05FFFFFF)))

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
    Box(Modifier.padding(start = 8.dp, top = 12.dp, end = 8.dp, bottom = 8.dp).fillMaxWidth().height(1.dp).background(LineBrush))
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
    FocusRow(onClick = onClick, modifier = modifier.panelRow(), polished = true) {
        glyph?.let { Box(Modifier.width(40.dp)) { BasicText(it, style = MachText.navGlyph) } }
        BasicText(label, style = MachText.rowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (checked) BasicText(CHECK_GLYPH, style = MachText.navGlyph)
        if (chevron) BasicText(CHEVRON_GLYPH, style = MachText.navGlyph.copy(color = NavIdle))
    }
}

@Composable
fun SettingRow(label: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlineRow(onClick = onClick, modifier = modifier.panelRow()) {
        BasicText(label, style = MachText.rowTitle, maxLines = 1, modifier = Modifier.padding(end = 12.dp))
        BasicText(
            value,
            style = MachText.rowTitle.copy(fontWeight = FontWeight.Normal, color = NavIdle, textAlign = TextAlign.End),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        BasicText(CHEVRON_GLYPH, style = MachText.navGlyph.copy(color = NavIdle))
    }
}

@Composable
fun SwitchRow(label: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlineRow(onClick = onClick, modifier = modifier.panelRow()) {
        BasicText(label, style = MachText.rowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        MetalSwitch(on)
    }
}

@Composable
private fun MetalSwitch(on: Boolean) {
    val t by animateFloatAsState(if (on) 1f else 0f, tween(FOCUS_MS, easing = OutCubic), label = "switch")
    Canvas(Modifier.size(42.dp, 24.dp).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val radius = CornerRadius(size.height / 2)
        val edge = 1.5.dp.toPx()
        drawRoundRect(Color(0xC7FFFFFF), topLeft = Offset(edge / 2, edge / 2), size = Size(size.width - edge, size.height - edge), cornerRadius = radius, style = Stroke(edge))
        drawRoundRect(Color(0xC7FFFFFF), cornerRadius = radius, alpha = t)
        val knob = 9.dp.toPx()
        val inset = 3.dp.toPx()
        val center = Offset(inset + knob + (size.width - 2 * inset - 2 * knob) * t, size.height / 2)
        drawCircle(Color.Black, knob, center, alpha = t, blendMode = BlendMode.Clear)
        drawCircle(Color(0xC7FFFFFF), knob, center, alpha = 1f - t)
    }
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
