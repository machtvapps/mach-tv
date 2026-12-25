package io.github.machtvapps.machtv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import io.github.machtvapps.machtv.core.Action
import io.github.machtvapps.machtv.core.Core
import io.github.machtvapps.machtv.core.ProfileSettings
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Composable
fun SubtitlesScreen(core: Core) {
    val panel = LocalPanel.current
    val ctx by core.ctx.collectAsState()
    val settings = ctx?.profile?.settings ?: ProfileSettings()
    fun update(key: String, value: JsonElement) {
        core.profileSettings()?.let { current -> core.dispatch(Action.UpdateSettings(JsonObject(current + (key to value)))) }
    }
    val names = LANGUAGES.map { it.name }
    SettingsPage(blocked = false) {
        SettingRow("Audio language", languageName(settings.audioLanguage, "Default"), {
            panel.push(
                choicePage("Audio language", names, LANGUAGES.indexOfFirst { sameLanguage(it.code, settings.audioLanguage) }) {
                    update("audioLanguage", JsonPrimitive(LANGUAGES[it].code))
                },
            )
        })
        SettingRow("Subtitle language", languageName(settings.subtitlesLanguage, "Off"), {
            panel.push(
                choicePage(
                    "Subtitle language",
                    listOf("Off") + names,
                    settings.subtitlesLanguage?.let { code -> LANGUAGES.indexOfFirst { sameLanguage(it.code, code) } + 1 } ?: 0,
                ) { update("subtitlesLanguage", if (it == 0) JsonNull else JsonPrimitive(LANGUAGES[it - 1].code)) },
            )
        })
        if (settings.subtitlesLanguage != null) {
            SettingRow("Fallback subtitle language", languageName(settings.secondarySubtitlesLanguage, "Off"), {
                panel.push(
                    choicePage(
                        "Fallback subtitle language",
                        listOf("Off") + names,
                        settings.secondarySubtitlesLanguage?.let { code -> LANGUAGES.indexOfFirst { sameLanguage(it.code, code) } + 1 } ?: 0,
                    ) { update("secondarySubtitlesLanguage", if (it == 0) JsonNull else JsonPrimitive(LANGUAGES[it - 1].code)) },
                )
            })
        }
        SettingRow(
            "Subtitle size",
            SubtitleSize.entries.firstOrNull { it.percent == settings.subtitlesSize }?.label ?: "${settings.subtitlesSize}%",
            {
                panel.push(
                    choicePage("Subtitle size", SubtitleSize.entries.map { it.label }, SubtitleSize.entries.indexOfFirst { it.percent == settings.subtitlesSize }) {
                        update("subtitlesSize", JsonPrimitive(SubtitleSize.entries[it].percent))
                    },
                )
            },
        )
        SettingRow(
            "Subtitle colour",
            SubtitleColour.entries.firstOrNull { it.value.equals(settings.subtitlesTextColor, ignoreCase = true) }?.label ?: settings.subtitlesTextColor,
            {
                panel.push(
                    choicePage(
                        "Subtitle colour",
                        SubtitleColour.entries.map { it.label },
                        SubtitleColour.entries.indexOfFirst { it.value.equals(settings.subtitlesTextColor, ignoreCase = true) },
                    ) { update("subtitlesTextColor", JsonPrimitive(SubtitleColour.entries[it].value)) },
                )
            },
        )
        SettingRow(
            "Subtitle background",
            SubtitleBackground.entries.firstOrNull { it.value.equals(settings.subtitlesBackgroundColor, ignoreCase = true) }?.label ?: settings.subtitlesBackgroundColor,
            {
                panel.push(
                    choicePage(
                        "Subtitle background",
                        SubtitleBackground.entries.map { it.label },
                        SubtitleBackground.entries.indexOfFirst { it.value.equals(settings.subtitlesBackgroundColor, ignoreCase = true) },
                    ) { update("subtitlesBackgroundColor", JsonPrimitive(SubtitleBackground.entries[it].value)) },
                )
            },
        )
    }
}
