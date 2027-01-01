package ing.fuyaoskyrocket.ui.component

import org.junit.Assert.*
import org.junit.Test

class LanguageTagsTest {
    @Test fun keepsSystemAndUnsupportedLanguagesDistinct() {
        val supported = listOf("en", "en-US", "zh-CN", "zh-TW", "pt-BR")
        assertNull(matchLanguage(null, supported))
        assertNull(matchLanguage("fr", supported))
        assertEquals("zh-CN", matchLanguage("zh", listOf("en", "zh-CN")))
        assertEquals("en-US", matchLanguage("en", listOf("en-US", "de")))
        assertNull(matchLanguage("zh", listOf("zh-CN", "zh-TW")))
        assertNull(matchLanguage("pt-PT", supported))
        assertEquals("en-US", matchLanguage("en-us", supported))
        assertEquals("en", matchLanguage("en-GB", supported))
        assertEquals("zh-CN", matchLanguage("zh-Hans-CN", supported))
        assertEquals("zh-TW", matchLanguage("zh-Hant", supported))
        assertEquals("zh-Hans", matchLanguage("zh-CN", listOf("zh-Hans", "en")))
    }

    @Test fun flagFallbackAffectsOnlyTheMarkerAndRespectsExplicitRegions() {
        assertEquals("🇯🇵" to true, localeMarker("ja",true,true) { "JP" })
        assertEquals("🇨🇳" to true, localeMarker("zh-CN",true,true) { error("explicit region") })
        assertEquals("EN" to false, localeMarker("en-001",true,true) { error("numeric region") })
        assertEquals("JA" to false, localeMarker("ja",true,false) { error("flags off") })
        assertEquals("UND" to false, localeMarker("und",true,true) { error("unknown language") })
        assertEquals("ja",matchLanguage("ja",listOf("ja","zh-CN")))
    }

    @Test fun regionMarkersRespectTheHostSetting() {
        assertEquals("EN" to false, localeMarker("en-001", true, false))
        assertEquals("BR" to false, localeMarker("pt-BR", true, false))
        assertEquals("PT" to false, localeMarker("pt-BR", false, true))
        assertEquals("HANS" to false, localeMarker("zh-Hans", true, false))
        assertEquals("FIL" to false, localeMarker("fil", false, false))
        assertEquals("🇧🇷" to true, localeMarker("pt-BR", true, true))
    }
}
