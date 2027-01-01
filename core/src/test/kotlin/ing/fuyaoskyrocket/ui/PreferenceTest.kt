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
            "getString", "getBoolean", "getInt" -> values[args[0]] ?: args[1]
            "edit" -> proxy
            "putBoolean", "putString", "putInt" -> { values[args[0] as String] = args[1]; proxy }
            "apply" -> Unit
            else -> error(method.name)
        }
    } as SharedPreferences

    @Test fun os4PreservesTheExistingMiuixPreferenceAndSurvivesRestrictedCatalogs() {
        val all = ThemeCatalog()
        values["style"] = "MIUIX"
        val original = all.read(store)
        assertEquals(FuyaoStyle.MIUIX, original.style)
        val os4 = original.copy(style = FuyaoStyle.MIUIX_OS4)
        all.save(store, original, os4)
        assertEquals(os4, all.read(store))
        assertEquals(os4.style, all.previousVariant(original.style, store))
        val legacy = ThemeCatalog(listOf(original.style), original.style)
        val fallback = legacy.read(store)
        assertEquals(original, fallback)
        legacy.save(store, fallback, fallback.copy(blur = true))
        assertEquals(os4.copy(blur = true), all.read(store))
    }

    @Test fun mochiSurvivesRestrictedCatalogsAndUnrelatedWrites() {
        val all = ThemeCatalog()
        val saved = Appearance(style = FuyaoStyle.MOCHI, mode = DisplayMode.DARK,
            pureBlack = true, palette = Palette.Cmf, colorSpec = ColorSpecVersion.V2026,
            customSeed = 0xff446688.toInt(), glass = true)
        all.save(store, all.read(store), saved)
        assertEquals(saved, all.read(store))
        assertEquals("MOCHI", values["last_variant.MOCHI"])
        val restricted = ThemeCatalog(listOf(FuyaoStyle.MATERIAL_YOU))
        val fallback = restricted.read(store)
        assertEquals(FuyaoStyle.MATERIAL_YOU, fallback.style)
        restricted.save(store, fallback, fallback.copy(motion = false))
        assertEquals(saved.copy(motion = false), all.read(store))
    }

    @Test fun toolbarIsOnByDefaultAndIndependentOfDockBlurAndMotion() {
        val catalog = ThemeCatalog()
        values["liquid_glass_navigation_bar"] = false
        val initial = catalog.read(store)
        assertTrue(initial.toolbarGlass)
        catalog.save(store, initial, initial.copy(toolbarGlass = false))
        val off = catalog.read(store)
        assertFalse(off.toolbarGlass)
        catalog.save(store, off, off.copy(glass = true, blur = true, motion = false))
        val changed = catalog.read(store)
        assertFalse(changed.toolbarGlass)
        catalog.save(store, changed, changed.copy(toolbarGlass = true))
        assertEquals(changed.copy(toolbarGlass = true), catalog.read(store))
    }

    @Test fun splashKeepsOnlyTheRequestedMinimum() {
        assertEquals(0L, LaunchDuration.remaining(0, 0))
        assertEquals(600L, LaunchDuration.remaining(800, 200))
        assertEquals(0L, LaunchDuration.remaining(800, 850))
        assertEquals(220L, LaunchDuration.iconRemaining(1000, 720, 1500))
        assertEquals(0L, LaunchDuration.iconRemaining(1000, 720, 1800))
        assertEquals(0L, LaunchDuration.iconRemaining(0, 720, 300))
        assertEquals(0L, LaunchDuration.iconRemaining(1000, 720, 999))
        assertEquals(3000L, LaunchDuration.iconRemaining(1000, Long.MAX_VALUE, 1000))
        LaunchDuration.save(store, Int.MAX_VALUE)
        assertEquals(3000, LaunchDuration.read(store))
    }

    @Test fun tuningIsBoundedAndOnlyExplicitSaveChangesStorage() {
        val edited = GlassStyle.Original.with(GlassParameter.Height, 0).with(GlassParameter.Inset, 200)
            .with(GlassParameter.Blur, 0)
        assertTrue(edited.contentHeight >= 48)
        assertEquals(GlassStyle.Default, GlassStyle.read(store))
        assertEquals(edited, GlassStyle.restore(edited.snapshot()))
        edited.save(store)
        assertEquals(edited, GlassStyle.read(store))
        assertEquals(GlassParameter.entries.size, GlassParameter.entries.map { it.key }.distinct().size)
    }

    @Test fun localeGeometryKeepsInstallerXOpticsAndPreservesEarlierDrafts() {
        val defaults = GlassStyle.read(store)
        assertTrue(values.isEmpty())
        assertEquals(19, defaults.snapshot().size)
        assertEquals(65, defaults[GlassParameter.Height])
        assertEquals(4, defaults[GlassParameter.Inset])
        assertEquals(57, defaults.contentHeight)
        assertEquals(79, defaults.contentHeight + defaults[GlassParameter.PressGrowth])
        assertEquals(20, defaults[GlassParameter.Magnification])
        assertEquals(40, defaults[GlassParameter.Opacity])
        assertEquals(4, defaults[GlassParameter.Blur])
        assertEquals(75, defaults[GlassParameter.Highlight])
        assertEquals(0, defaults[GlassParameter.Bottom])
        assertEquals(16, defaults[GlassParameter.Sides])
        val previous = defaults.with(GlassParameter.Height, 64).with(GlassParameter.Bottom, 12).with(GlassParameter.Sides, 0)
        previous.save(store)
        assertEquals(previous, GlassStyle.read(store))
        val legacy = GlassStyle.Default.with(GlassParameter.Blur, 9).with(GlassParameter.Sides, 20)
        assertEquals(legacy, GlassStyle.restore(legacy.snapshot().copyOf(17)))
        legacy.save(store)
        values.remove("glass.press_growth")
        values.remove("glass.magnification")
        assertEquals(legacy, GlassStyle.read(store))
        assertEquals(legacy, GlassStyle.restore(legacy.snapshot()))
        defaults.save(store)
        assertEquals(defaults, GlassStyle.read(store))
        assertEquals(defaults, GlassStyle.restore(defaults.snapshot()))
    }

    @Test fun effectiveColorSpecAndWallpaperDoNotEraseChoices() {
        val catalog = ThemeCatalog()
        val custom = Appearance(accent = Accent.Jade, colorSpec = ColorSpecVersion.V2025)
        catalog.save(store, Appearance(), custom)
        val wallpaper = custom.copy(accent = Accent.Wallpaper, palette = Palette.Cmf)
        catalog.save(store, custom, wallpaper)
        val restored = catalog.read(store)
        assertEquals(wallpaper, restored)
        assertEquals(Accent.Jade, catalog.previousManualAccent(store))
        assertEquals(ColorSpecVersion.V2026, restored.palette.effectiveSpec(restored.colorSpec))
        assertEquals(ColorSpecVersion.V2021, Palette.Content.effectiveSpec(restored.colorSpec))
        assertEquals(ColorSpecVersion.V2025, Palette.Tonal.effectiveSpec(restored.colorSpec))
        values["color_spec"] = "FUTURE"
        val fallback = catalog.read(store)
        catalog.save(store, fallback, fallback.copy(pureBlack = true))
        assertEquals("FUTURE", values["color_spec"])
    }

    @Test fun customSeedSurvivesWallpaperAndExplicitPresetOverridesHostDefaults() {
        val catalog = ThemeCatalog()
        val initial = Appearance(customSeed = 0xff123456.toInt(), contrast = ColorContrast.High)
        assertEquals(initial, catalog.read(store, initial))
        val wallpaper = initial.copy(accent = Accent.Wallpaper)
        catalog.save(store, initial, wallpaper)
        assertEquals(wallpaper, catalog.read(store, initial))
        val preset = wallpaper.copy(accent = Accent.Teal, customSeed = null, contrast = ColorContrast.Medium)
        catalog.save(store, wallpaper, preset)
        assertEquals(preset, catalog.read(store, initial))
        val custom = preset.copy(accent = Accent.Default, customSeed = 0xff000000.toInt())
        catalog.save(store, preset, custom)
        assertEquals(custom, catalog.read(store))
    }

    @Test fun advancedAppearancePersistsWithoutChangingOtherKeys() {
        val catalog = ThemeCatalog()
        val before = catalog.read(store)
        val after = before.copy(accent = Accent.Jade, palette = Palette.Expressive, pureBlack = true,
            navigationBlur = 0, barOpacity = 12, transparentBar = true, edgeRadius = 22,
            backAnimation = BackAnimation.Scale)
        catalog.save(store, before, after)
        assertEquals(after, catalog.read(store))
        assertFalse(values.containsKey("style"))
        assertFalse(values.containsKey("more_blur"))
    }

    @Test fun unrelatedWritePreservesUnknownPreferences() {
        values["style"] = "FUTURE"
        values["color_mode"] = "SCHEDULED"
        val catalog = ThemeCatalog()
        val old = catalog.read(store)
        assertEquals(2, values.size)
        catalog.save(store, old, old.copy(blur = true))
        assertEquals(mapOf("style" to "FUTURE", "color_mode" to "SCHEDULED", "more_blur" to true, "transparent_navigation" to false), values)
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
        assertEquals(mapOf("more_blur" to false, "transparent_navigation" to true, "system_font_for_retro" to true), values)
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
