package io.github.machtvapps.machtv

import android.content.ClipboardManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.machtvapps.machtv.core.Action
import io.github.machtvapps.machtv.core.AddonDescriptor
import io.github.machtvapps.machtv.core.Core
import io.github.machtvapps.machtv.core.Field
import io.github.machtvapps.machtv.core.Loadable
import io.github.machtvapps.machtv.core.coreJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

@Composable
fun AddonsScreen(core: Core) {
    val panel = LocalPanel.current
    val ctx by core.ctx.collectAsState()
    SettingsPage(blocked = false) {
        PanelRow("Install by URL", { panel.push(installPage(core, "Install by URL")) }, glyph = LINK_GLYPH, chevron = true)
        ctx?.profile?.addons.orEmpty().forEach { addon ->
            key(addon.transportUrl) {
                val actionable = addon.manifest.behaviorHints.configurable || !addon.flags.protected
                PanelRow(addon.manifest.name, { if (actionable) panel.push(addonPage(core, addon)) }, chevron = actionable)
            }
        }
    }
}

private fun addonPage(core: Core, addon: AddonDescriptor) = PanelPage(addon.manifest.name) {
    val panel = LocalPanel.current
    var uninstalling by remember { mutableStateOf(false) }
    var configuring by remember { mutableStateOf(false) }
    SettingsPage(blocked = false) {
        addon.manifest.description?.let { BasicText(it, style = MachText.body.onSlate(), modifier = Modifier.padding(horizontal = 8.dp)) }
        if (addon.manifest.behaviorHints.configurable) PanelRow("Configure", { configuring = true }, glyph = CONFIGURE_GLYPH)
        if (!addon.flags.protected) PanelRow("Uninstall", { uninstalling = true }, glyph = UNINSTALL_GLYPH)
    }
    if (uninstalling) {
        ConfirmDialog(
            title = "Uninstall ${addon.manifest.name}?",
            action = "Uninstall",
            onConfirm = {
                uninstalling = false
                core.installedAddon(addon.transportUrl)?.let { core.dispatch(Action.UninstallAddon(it)) }
                panel.pop()
            },
            onCancel = { uninstalling = false },
        )
    }
    if (configuring) {
        AddonConfigure(
            url = addon.transportUrl.removeSuffix("manifest.json") + "configure",
            onInstall = { manifest ->
                configuring = false
                panel.push(installPage(core, addon.manifest.name, manifest, addon))
            },
            onClose = { configuring = false },
        )
    }
}

private fun installPage(core: Core, title: String, start: String = "", replacing: AddonDescriptor? = null) = PanelPage(title) {
    val panel = LocalPanel.current
    val addonDetails by core.addonDetails.collectAsState()
    var url by remember { mutableStateOf(start) }
    var lookedUp by remember { mutableStateOf<String?>(null) }
    var rejected by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val clipboard = remember { context.getSystemService(ClipboardManager::class.java) }

    fun lookUp() {
        val target = url.trim()
        if (target.isEmpty()) return
        rejected = try {
            core.dispatch(Action.LoadAddonDetails(target), Field.ADDON_DETAILS)
            false
        } catch (_: IllegalStateException) {
            true
        }
        lookedUp = target
    }

    LaunchedEffect(Unit) { if (start.isNotEmpty()) lookUp() }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextInput(url, { url = it }, onDone = { lookUp() }, placeholder = "Addon URL", keyboardType = KeyboardType.Uri, modifier = Modifier.weight(1f))
            PillButton(
                "Paste",
                { clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.let { url = it.toString().trim() } },
                Modifier.padding(start = 12.dp),
            )
            PillButton("Add", { lookUp() }, Modifier.padding(start = 12.dp))
        }
        if (lookedUp != null) {
            RemoteAddonCard(addonDetails?.remoteAddon?.content.takeUnless { rejected }, rejected) { descriptor ->
                replacing?.let { old -> core.installedAddon(old.transportUrl)?.let { core.dispatch(Action.UninstallAddon(it)) } }
                core.dispatch(Action.InstallAddon(descriptor))
                panel.pop(if (replacing != null) 2 else 1)
            }
        }
    }
}

@Composable
private fun RemoteAddonCard(content: Loadable?, rejected: Boolean, onInstall: (JsonObject) -> Unit) {
    val install = remember { FocusRequester() }
    val descriptor = content?.takeIf { it.type == "Ready" }?.content as? JsonObject
    val addon = descriptor?.let { runCatching { coreJson.decodeFromJsonElement<AddonDescriptor>(it) }.getOrNull() }
    LaunchedEffect(addon != null) {
        if (addon != null) {
            withFrameNanos { }
            install.requestFocus()
        }
    }
    val colors = LocalMenuColors.current
    Column(Modifier.padding(top = 16.dp).fillMaxWidth().drawBehind { drawRowCard(colors, ROW_RADIUS.toPx(), 1f) }.padding(16.dp)) {
        when {
            rejected -> BasicText("That isn't a full URL. Addon URLs start with https:// and end in /manifest.json", style = MachText.body.onSlate())
            content?.type == "Ready" -> {
                if (descriptor != null && addon != null) {
                    BasicText(addon.manifest.name, style = MachText.rowTitle.onSlate())
                    addon.manifest.description?.let { BasicText(it, style = MachText.body.onSlate(), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp)) }
                    PillButton("Install", { onInstall(descriptor) }, Modifier.padding(top = 12.dp).focusRequester(install))
                } else {
                    BasicText("That URL is not an addon manifest", style = MachText.body.onSlate())
                }
            }
            content?.type == "Err" -> BasicText("Couldn't load that addon", style = MachText.body.onSlate())
            else -> BasicText("Loading…", style = MachText.body.onSlate())
        }
    }
}
