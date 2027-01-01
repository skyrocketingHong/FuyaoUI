package ing.fuyaoskyrocket.ui

/** Presentation only. Style identity, preference keys and source directories stay flat. */
internal val FuyaoStyle.sectionTitle: Int get() = when (this) {
    FuyaoStyle.ECLAIR, FuyaoStyle.FROYO, FuyaoStyle.GINGERBREAD -> R.string.fuyao_styles_classic
    FuyaoStyle.HOLO_HONEYCOMB, FuyaoStyle.HOLO_ICS, FuyaoStyle.HOLO_KITKAT -> R.string.fuyao_styles_holo
    FuyaoStyle.MATERIAL_LOLLIPOP, FuyaoStyle.MATERIAL_ROUNDED -> R.string.fuyao_styles_material
    FuyaoStyle.MATERIAL_YOU, FuyaoStyle.MATERIAL3_EXPRESSIVE -> R.string.fuyao_styles_modern
    FuyaoStyle.MOCHI -> R.string.fuyao_styles_mochi
    FuyaoStyle.MIUIX, FuyaoStyle.MIUIX_OS4 -> R.string.fuyao_styles_miuix
}

internal val FuyaoStyle.hasAccent get() = capabilities.accent

/** Resolve the style being edited independently of the skin rendering the editor. */
internal data class SkinCapabilities(
    val accent: Boolean = false,
    val dynamicColor: Boolean = false,
    val customSeed: Boolean = false,
    val fixedPaletteSpec: Boolean = false,
    val paletteNeedsAccent: Boolean = false,
    val displayPreviews: Boolean = false,
    val backdrop: Boolean = false,
    val collapsingTitle: Boolean = false,
    val motion: Boolean = false,
    val roboto: Boolean = false,
    val cards: Boolean = false,
    val preferenceFilter: Boolean = false,
    val bottomSelection: Boolean = false,
    val dock: Boolean = false,
)

private val classic = SkinCapabilities(bottomSelection = true)
private val tablet = SkinCapabilities()
private val holographic = SkinCapabilities(roboto = true)
private val toolbar = holographic.copy(accent = true)
private val rounded = SkinCapabilities(accent = true, dock = true)
private val dynamic = rounded.copy(dynamicColor = true, displayPreviews = true, backdrop = true,
    collapsingTitle = true, motion = true, cards = true)
private val you = dynamic.copy(customSeed = true)
private val expressive = you.copy(cards = false)
private val preference = dynamic.copy(preferenceFilter = true)
private val miuixOptions = preference.copy(paletteNeedsAccent = true)
private val mochiOptions = preference.copy(fixedPaletteSpec = true)

internal val FuyaoStyle.capabilities: SkinCapabilities
    get() = when (this) {
        FuyaoStyle.ECLAIR, FuyaoStyle.FROYO, FuyaoStyle.GINGERBREAD -> classic
        FuyaoStyle.HOLO_HONEYCOMB -> tablet
        FuyaoStyle.HOLO_ICS, FuyaoStyle.HOLO_KITKAT -> holographic
        FuyaoStyle.MATERIAL_LOLLIPOP -> toolbar
        FuyaoStyle.MATERIAL_ROUNDED -> rounded
        FuyaoStyle.MATERIAL_YOU -> you
        FuyaoStyle.MATERIAL3_EXPRESSIVE -> expressive
        FuyaoStyle.MIUIX, FuyaoStyle.MIUIX_OS4 -> miuixOptions
        FuyaoStyle.MOCHI -> mochiOptions
    }

internal val AppUiTheme.capabilities: SkinCapabilities
    @androidx.compose.runtime.Composable get() = LocalAppUiTheme.current.style.capabilities

internal val FuyaoStyle.availablePalettes: Collection<Palette>
    get() = if (capabilities.fixedPaletteSpec) ing.fuyaoskyrocket.ui.mochi.mochiPalettes.keys else Palette.entries

internal val Appearance.effectivePalette: Palette
    get() = palette.takeIf { it in style.availablePalettes } ?: Palette.Tonal

/** Resource identity follows the stable style ID, never an index in a filtered catalog. */
internal val FuyaoStyle.descriptionRes: Int
    get() = when (this) {
        FuyaoStyle.ECLAIR -> R.string.fuyao_style_eclair_description
        FuyaoStyle.FROYO -> R.string.fuyao_style_froyo_description
        FuyaoStyle.GINGERBREAD -> R.string.fuyao_style_gingerbread_description
        FuyaoStyle.HOLO_HONEYCOMB -> R.string.fuyao_style_holo_honeycomb_description
        FuyaoStyle.HOLO_ICS -> R.string.fuyao_style_holo_ics_description
        FuyaoStyle.HOLO_KITKAT -> R.string.fuyao_style_holo_kitkat_description
        FuyaoStyle.MATERIAL_LOLLIPOP -> R.string.fuyao_style_material_lollipop_description
        FuyaoStyle.MATERIAL_ROUNDED -> R.string.fuyao_style_material_rounded_description
        FuyaoStyle.MATERIAL_YOU -> R.string.fuyao_style_material_you_description
        FuyaoStyle.MATERIAL3_EXPRESSIVE -> R.string.fuyao_style_material3_expressive_description
        FuyaoStyle.MIUIX -> R.string.fuyao_style_miuix_description
        FuyaoStyle.MIUIX_OS4 -> R.string.fuyao_style_miuix_os4_description
        FuyaoStyle.MOCHI -> R.string.fuyao_style_mochi_description
    }
