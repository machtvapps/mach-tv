package io.github.machtvapps.machtv

import androidx.compose.ui.graphics.Color
import io.github.machtvapps.machtv.core.Subtitle

data class Language(val code: String, val name: String, val aliases: List<String>)

val LANGUAGES = listOf(
    Language("eng", "English", listOf("en")),
    Language("spa", "Spanish", listOf("es")),
    Language("fre", "French", listOf("fr", "fra")),
    Language("ger", "German", listOf("de", "deu")),
    Language("ita", "Italian", listOf("it")),
    Language("por", "Portuguese", listOf("pt")),
    Language("pt-br", "Portuguese (Brazil)", listOf("pob")),
    Language("cat", "Catalan", listOf("ca")),
    Language("glg", "Galician", listOf("gl")),
    Language("baq", "Basque", listOf("eu", "eus")),
    Language("dut", "Dutch", listOf("nl", "nld")),
    Language("swe", "Swedish", listOf("sv")),
    Language("nor", "Norwegian", listOf("no", "nb", "nob")),
    Language("dan", "Danish", listOf("da")),
    Language("fin", "Finnish", listOf("fi")),
    Language("pol", "Polish", listOf("pl")),
    Language("cze", "Czech", listOf("cs", "ces")),
    Language("slo", "Slovak", listOf("sk", "slk")),
    Language("slv", "Slovenian", listOf("sl")),
    Language("hrv", "Croatian", listOf("hr")),
    Language("bos", "Bosnian", listOf("bs")),
    Language("srp", "Serbian", listOf("sr", "scc")),
    Language("mac", "Macedonian", listOf("mk", "mkd")),
    Language("bul", "Bulgarian", listOf("bg")),
    Language("alb", "Albanian", listOf("sq", "sqi")),
    Language("hun", "Hungarian", listOf("hu")),
    Language("rum", "Romanian", listOf("ro", "ron")),
    Language("gre", "Greek", listOf("el", "ell")),
    Language("tur", "Turkish", listOf("tr")),
    Language("rus", "Russian", listOf("ru")),
    Language("ukr", "Ukrainian", listOf("uk")),
    Language("lit", "Lithuanian", listOf("lt")),
    Language("lav", "Latvian", listOf("lv")),
    Language("est", "Estonian", listOf("et")),
    Language("ara", "Arabic", listOf("ar")),
    Language("heb", "Hebrew", listOf("he", "iw")),
    Language("per", "Persian", listOf("fa", "fas")),
    Language("hin", "Hindi", listOf("hi")),
    Language("ben", "Bengali", listOf("bn")),
    Language("mal", "Malayalam", listOf("ml")),
    Language("jpn", "Japanese", listOf("ja")),
    Language("kor", "Korean", listOf("ko")),
    Language("chi", "Chinese", listOf("zh", "zho")),
    Language("zh-hant", "Chinese (Traditional)", listOf("zht", "zh-tw", "zh-hk")),
    Language("tha", "Thai", listOf("th")),
    Language("vie", "Vietnamese", listOf("vi")),
    Language("ind", "Indonesian", listOf("id", "in")),
)

enum class SubtitleSize(val percent: Int, val label: String) {
    Small(75, "Small"),
    Medium(100, "Medium"),
    Large(125, "Large"),
    ExtraLarge(150, "Extra large"),
}

enum class SubtitleColour(val value: String, val label: String) {
    White("#FFFFFFFF", "White"),
    Yellow("#FFFF00FF", "Yellow"),
}

enum class SubtitleBackground(val value: String, val label: String) {
    None("#00000000", "None"),
    Translucent("#00000099", "Translucent"),
    Black("#000000FF", "Black"),
}

private fun listedLanguage(code: String): Language? = LANGUAGES.firstOrNull { it.code == code || code in it.aliases }

private fun canonicalLanguage(code: String): String {
    val full = code.lowercase()
    val base = full.substringBefore('-')
    return (listedLanguage(full) ?: listedLanguage(base))?.code ?: base
}

fun sameLanguage(a: String?, b: String?): Boolean = a != null && b != null && canonicalLanguage(a) == canonicalLanguage(b)

fun languageName(code: String?, none: String): String =
    if (code == null) none else LANGUAGES.firstOrNull { it.code == canonicalLanguage(code) }?.name ?: code

fun parseRgba(value: String): Color? {
    if (value.length != 9 || value[0] != '#') return null
    val rgba = value.substring(1).toLongOrNull(16) ?: return null
    return Color(
        red = ((rgba shr 24) and 0xFF).toInt(),
        green = ((rgba shr 16) and 0xFF).toInt(),
        blue = ((rgba shr 8) and 0xFF).toInt(),
        alpha = (rgba and 0xFF).toInt(),
    )
}

data class AutoSubtitle(val language: String, val addon: Subtitle?)

fun autoSubtitle(language: String?, fallback: String?, embedded: List<String?>, addon: List<Subtitle>, addonsSettled: Boolean): AutoSubtitle? {
    if (language == null || embedded.any { sameLanguage(it, language) }) return null
    addon.firstOrNull { sameLanguage(it.lang, language) }?.let { return AutoSubtitle(language, it) }
    if (fallback == null || !addonsSettled) return null
    if (embedded.any { sameLanguage(it, fallback) }) return AutoSubtitle(fallback, null)
    return addon.firstOrNull { sameLanguage(it.lang, fallback) }?.let { AutoSubtitle(fallback, it) }
}
