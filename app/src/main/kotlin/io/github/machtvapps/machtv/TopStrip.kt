package io.github.machtvapps.machtv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

val TOP_STRIP_HEIGHT = 56.dp
private const val STRIP_HIDE_MS = 200

val LocalFreshTab = staticCompositionLocalOf<(Section) -> Unit> { {} }

class StripFocus {
    var pending: Section? = null
}

val LocalStripFocus = staticCompositionLocalOf { StripFocus() }

@Composable
fun openedFromStrip(section: Section): Boolean {
    val strip = LocalStripFocus.current
    return remember { strip.pending == section }
}

@Composable
fun TopStrip(
    visible: Boolean,
    current: Section,
    onSection: (Section) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    atTop: Boolean = true,
    onReturn: () -> Unit = {},
) {
    val shown by animateFloatAsState(if (visible) 1f else 0f, tween(STRIP_HIDE_MS, easing = OutCubic), label = "strip")
    val tabs = remember { Section.entries.associateWith { FocusRequester() } }
    val strip = LocalStripFocus.current
    LaunchedEffect(Unit) {
        if (strip.pending == current) {
            withFrameNanos { }
            tabs.getValue(current).requestFocus()
            strip.pending = null
        }
    }
    var focused by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    val freshTab = LocalFreshTab.current
    val app = LocalContext.current.applicationContext as MachTvApp
    BackHandler {
        when {
            !focused && !atTop -> onReturn()
            current != Section.Home -> onSection(Section.Home)
            else -> onExit()
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(TOP_STRIP_HEIGHT)
            .graphicsLayer {
                alpha = shown
                translationY = -(1f - shown) * TOP_STRIP_HEIGHT.toPx()
            }
            .padding(horizontal = 48.dp)
            .onFocusChanged { focused = it.hasFocus }
            .focusProperties { onEnter = { if (requestedFocusDirection != FocusDirection.Enter) tabs.getValue(current).requestFocus() } }
            .focusGroup(),
    ) {
        NavPill(
            text = SEARCH_GLYPH,
            selected = current == Section.Search,
            onClick = {
                strip.pending = Section.Search
                onSection(Section.Search)
            },
            modifier = Modifier.align(Alignment.CenterStart).focusRequester(tabs.getValue(Section.Search)),
            glyph = true,
        )
        Row(
            Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Section.entries.filter { it != Section.Search && (it != Section.Kids || app.kidsTab) }.forEach { section ->
                NavPill(
                    text = section.label,
                    selected = section == current,
                    onClick = {
                        freshTab(section)
                        strip.pending = section
                        onSection(section)
                    },
                    modifier = Modifier.focusRequester(tabs.getValue(section)),
                )
            }
        }
        NavPill(
            text = GEAR_GLYPH,
            selected = false,
            onClick = { settingsOpen = true },
            modifier = Modifier.align(Alignment.CenterEnd),
            glyph = true,
        )
    }
    if (settingsOpen) {
        SettingsPanel(onClose = {
            settingsOpen = false
            if (current == Section.Kids && !app.kidsTab) onSection(Section.Home)
        })
    }
}

@Composable
fun NavPill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, glyph: Boolean = false) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = capsuleColors()
    val rest = if (selected) 1f else 0f
    val t by animateFloatAsState(if (focused) 1f else 0f, tween(FOCUS_MS, easing = OutCubic), label = "nav")
    Box(
        modifier
            .height(36.dp)
            .pillShadow(rest = rest) { t }
            .capsule(colors, rest) { t }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = if (glyph) 12.dp else 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = capsuleText(if (glyph) MachText.navGlyph else MachText.navPill, colors, rest, t))
    }
}
