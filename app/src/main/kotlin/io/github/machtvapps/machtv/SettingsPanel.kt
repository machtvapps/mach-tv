package io.github.machtvapps.machtv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import io.github.machtvapps.machtv.core.Core
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private val PANEL_WIDTH = 380.dp
private val PANEL_CORNER = 32.dp
private val InCubic = CubicBezierEasing(0.55f, 0.055f, 0.675f, 0.19f)
private const val PUSH_MS = 140
private const val POP_MS = 110

class PanelPage(val title: String, val content: @Composable () -> Unit)

internal class PanelEntry(val page: PanelPage, val returnTo: FocusRequester?) {
    val group = FocusRequester()
    var focused by mutableStateOf(false)
}

class PanelNavigator internal constructor(
    private val scope: CoroutineScope,
    private val focusManager: FocusManager,
    private val onClose: () -> Unit,
) {
    internal val stack = mutableStateListOf<PanelEntry>()
    internal var departing by mutableStateOf<PanelEntry?>(null)
    internal val slide = Animatable(1f)
    var focusedRow: FocusRequester? = null

    fun push(page: PanelPage) {
        stack.add(PanelEntry(page, focusedRow))
        scope.launch {
            slide.snapTo(0f)
            slide.animateTo(1f, tween(PUSH_MS, easing = LinearEasing))
            val top = stack.last()
            if (!top.focused && !top.group.requestFocus()) focusManager.clearFocus()
        }
    }

    fun pop(count: Int = 1) {
        if (stack.size <= 1) {
            onClose()
            return
        }
        val removed = List(count.coerceAtMost(stack.size - 1)) { stack.removeAt(stack.lastIndex) }
        departing = removed.first()
        if (removed.last().returnTo?.requestFocus() != true) stack.last().group.requestFocus()
        scope.launch {
            slide.snapTo(1f)
            slide.animateTo(0f, tween(POP_MS, easing = LinearEasing))
            departing = null
            slide.snapTo(1f)
        }
    }
}

val LocalPanel = staticCompositionLocalOf<PanelNavigator> { error("No settings panel") }

private enum class SettingsMenu(val label: String, val glyph: String, val divided: Boolean = false) {
    Addons("Addons", ADDONS_GLYPH),
    Subtitles("Subtitles & audio", SUBTITLES_GLYPH),
    Engine("Streaming engine", ENGINE_GLYPH),
    Appearance("Appearance", THEME_GLYPH),
    Backup("Backup", BACKUP_GLYPH, divided = true),
    About("About Mach TV", INFO_GLYPH),
}

private fun Easing.over(t: Float, from: Float, to: Float) = transform(((t - from) / (to - from)).coerceIn(0f, 1f))

@Composable
fun SettingsPanel(onClose: () -> Unit) {
    val core = (LocalContext.current.applicationContext as MachTvApp).core
    BoxDialog(onBack = onClose, contentAlignment = Alignment.CenterEnd) { fade ->
        val scope = rememberCoroutineScope()
        val focusManager = LocalFocusManager.current
        val panel = remember {
            PanelNavigator(scope, focusManager) { fade.close(onClose) }.apply { stack.add(PanelEntry(menuPage(core), null)) }
        }
        BackHandler { panel.pop() }
        LaunchedEffect(Unit) {
            withFrameNanos { }
            panel.stack.first().group.requestFocus()
        }
        Box(
            Modifier
                .offset(x = PANEL_CORNER)
                .width(PANEL_WIDTH + PANEL_CORNER)
                .fillMaxHeight()
                .menuMaterial(PANEL_CORNER)
                .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 16.dp + PANEL_CORNER),
        ) {
            CompositionLocalProvider(LocalSlatePalette provides menuPalette(LocalMenuColors.current), LocalPanel provides panel) {
                val shown = panel.stack + listOfNotNull(panel.departing)
                shown.forEachIndexed { index, entry ->
                    key(entry) {
                        val arriving = index == shown.lastIndex
                        val leaving = index == shown.lastIndex - 1
                        Column(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val t = panel.slide.value
                                    when {
                                        arriving -> {
                                            alpha = if (shown.size == 1) 1f else OutCubic.over(t, 0.45f, 1f)
                                            translationX = if (shown.size == 1) 0f else 0.04f * size.width * (1f - OutCubic.over(t, 0.25f, 1f))
                                        }
                                        leaving -> {
                                            alpha = 1f - InCubic.over(t, 0f, 0.4f)
                                            translationX = -0.02f * size.width * InCubic.over(t, 0f, 0.5f)
                                        }
                                        else -> alpha = 0f
                                    }
                                }
                                .onFocusChanged { entry.focused = it.hasFocus }
                                .focusRequester(entry.group)
                                .focusProperties { onEnter = { if (entry !== panel.stack.lastOrNull()) cancelFocusChange() } }
                                .focusGroup(),
                        ) {
                            BasicText(entry.page.title, style = MachText.panelTitle.onSlate(), modifier = Modifier.padding(horizontal = 8.dp))
                            PanelLine()
                            Box(Modifier.weight(1f)) { entry.page.content() }
                        }
                    }
                }
            }
        }
    }
}

private fun menuPage(core: Core) = PanelPage("Settings") {
    val panel = LocalPanel.current
    SettingsPage(blocked = false) {
        SettingsMenu.entries.forEach { menu ->
            if (menu.divided) PanelLine()
            PanelRow(
                menu.label,
                {
                    panel.push(
                        PanelPage(menu.label) {
                            when (menu) {
                                SettingsMenu.Addons -> AddonsScreen(core)
                                SettingsMenu.Subtitles -> SubtitlesScreen(core)
                                SettingsMenu.Engine -> EngineScreen()
                                SettingsMenu.Appearance -> AppearancePage()
                                SettingsMenu.Backup -> BackupScreen(core)
                                SettingsMenu.About -> AboutPage()
                            }
                        },
                    )
                },
                glyph = menu.glyph,
                chevron = true,
            )
        }
    }
}

@Composable
private fun AppearancePage() {
    val app = LocalContext.current.applicationContext as MachTvApp
    val current = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        current.requestFocus()
    }
    SettingsPage(blocked = false) {
        AppTheme.entries.forEach { theme ->
            PanelRow(
                theme.label,
                { app.chooseTheme(theme) },
                modifier = if (theme == app.theme) Modifier.focusRequester(current) else Modifier,
                checked = theme == app.theme,
            )
        }
        PanelLine()
        SwitchRow("Kids tab", app.kidsTab, { app.showKidsTab(!app.kidsTab) })
    }
}
