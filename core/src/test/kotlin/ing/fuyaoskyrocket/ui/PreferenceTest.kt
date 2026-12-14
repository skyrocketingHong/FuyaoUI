package ing.fuyaoskyrocket.ui

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import org.junit.Assert.*
import org.junit.Test

class PreferenceTest {
    private val values = mutableMapOf<String, Any>()
    private val store = Proxy.newProxyInstance(
        javaClass.classLoader, arrayOf(SharedPreferences::class.java, SharedPreferences.Editor::class.java),
    ) { proxy, method, args ->
        when (method.name) {
            "getString", "getBoolean" -> values[args[0]] ?: args[1]
            "edit" -> proxy
            "putBoolean", "putString" -> { values[args[0] as String] = args[1]; proxy }
            "apply" -> Unit
            else -> error(method.name)
        }
    } as SharedPreferences

    @Test fun unrelatedWritePreservesUnknownPreferences() {
        values["style"] = "FUTURE"
        values["color_mode"] = "SCHEDULED"
        val catalog = ThemeCatalog()
        val old = catalog.read(store)
        assertEquals(2, values.size)
        catalog.save(store, old, old.copy(blur = true))
        assertEquals(mapOf("style" to "FUTURE", "color_mode" to "SCHEDULED", "more_blur" to true), values)
    }

    @Test fun catalogDefaultsDoNotOverwriteUserChoices() {
        val catalog = ThemeCatalog()
        val defaults = Appearance(blur = true, systemFont = false)
        val initial = catalog.read(store, defaults)
        assertTrue(initial.blur)
        assertFalse(initial.systemFont)
        assertTrue(values.isEmpty())
        val changed = initial.copy(blur = false, systemFont = true)
        catalog.save(store, initial, changed)
        assertEquals(changed, catalog.read(store, defaults))
        assertEquals(mapOf("more_blur" to false, "system_font_for_retro" to true), values)
    }

    @Test fun rememberBothSidesOfStyleChange() {
        values["style"] = "FROYO"
        val catalog = ThemeCatalog()
        val old = catalog.read(store)
        catalog.save(store, old, old.copy(style = FuyaoStyle.HOLO_KITKAT))
        assertEquals(FuyaoStyle.FROYO, catalog.previousVariant(FuyaoStyle.ECLAIR, store))
        assertEquals(FuyaoStyle.HOLO_KITKAT, catalog.previousVariant(FuyaoStyle.HOLO_ICS, store))
        assertEquals(FuyaoStyle.HOLO_KITKAT, catalog.read(store).style)
    }
}
