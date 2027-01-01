// SPDX-License-Identifier: AGPL-3.0-only
// Adapted from FuyaoLocale's display-only language aliases and markers.
package ing.fuyaoskyrocket.ui.component

import java.util.Locale

internal fun nativeLanguageName(locale: Locale): String = when {
    locale.language != "zh" -> locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }
    locale.script == "Hans" || locale.country == "CN" -> "简体中文"
    locale.script == "Hant" || locale.country == "TW" -> "繁體中文"
    else -> locale.getDisplayName(locale)
}

/** Exact match first. Regional fallback affects the selection glyph only, never storage. */
internal fun matchLanguage(tag: String?, languages: List<String>): String? {
    if (tag.isNullOrBlank()) return null
    val locale = Locale.forLanguageTag(tag)
    val tags = languages.associateWith(Locale::forLanguageTag)
    tags.entries.firstOrNull { it.value == locale }?.let { return it.key }
    if (locale.language == "zh") {
        val aliases = when (locale.toLanguageTag()) {
            "zh-CN", "zh-Hans", "zh-Hans-CN" -> setOf("zh-CN", "zh-Hans", "zh-Hans-CN")
            "zh-TW", "zh-Hant", "zh-Hant-TW" -> setOf("zh-TW", "zh-Hant", "zh-Hant-TW")
            else -> emptySet()
        }
        tags.entries.firstOrNull { it.value.toLanguageTag() in aliases }?.let { return it.key }
    }
    tags.entries.firstOrNull { it.value.toLanguageTag() == locale.language }?.let { return it.key }
    // A language-only setting such as "zh" may predate the app's localeConfig.
    // Never guess between several scripts or map one specific region to another.
    if (locale.toLanguageTag() == locale.language) {
        return tags.entries.singleOrNull { it.value.language == locale.language }?.key
    }
    return null
}

internal fun localeMarker(
    tag: String, region: Boolean, flags: Boolean,
    likelyRegion: (Locale) -> String = { locale ->
        android.icu.util.ULocale.addLikelySubtags(android.icu.util.ULocale.forLocale(locale)).country
    },
): Pair<String, Boolean> {
    val locale = Locale.forLanguageTag(tag)
    // A generic resource folder (e.g. values-ja) has no region. Resolve its marker only,
    // leaving the language tag, choice identity and Android locale untouched.
    val country = if (region && flags && locale.country.isEmpty() && locale.language.isNotEmpty())
        likelyRegion(locale).uppercase(Locale.ROOT) else locale.country.uppercase(Locale.ROOT)
    if (region && flags && country.length == 2 && country.all { it in 'A'..'Z' }) {
        return buildString { country.forEach { appendCodePoint(0x1F1E6 + (it - 'A')) } } to true
    }
    val text = when {
        region && country.length == 2 -> country
        region && locale.script.isNotBlank() -> locale.script
        locale.language.isNotBlank() -> locale.language
        else -> tag.substringBefore('-')
    }
    return text.uppercase(Locale.ROOT).ifBlank { "—" } to false
}
