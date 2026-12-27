package ing.fuyaoskyrocket.ui

/** Presentation only. Style identity, preference keys and source directories stay flat. */
internal val FuyaoStyle.sectionTitle: Int get() = when (this) {
    FuyaoStyle.ECLAIR, FuyaoStyle.FROYO, FuyaoStyle.GINGERBREAD -> R.string.fuyao_styles_classic
    FuyaoStyle.HOLO_HONEYCOMB, FuyaoStyle.HOLO_ICS, FuyaoStyle.HOLO_KITKAT -> R.string.fuyao_styles_holo
    FuyaoStyle.MATERIAL_LOLLIPOP, FuyaoStyle.MATERIAL_ROUNDED -> R.string.fuyao_styles_material
    FuyaoStyle.MATERIAL_YOU, FuyaoStyle.MATERIAL3_EXPRESSIVE -> R.string.fuyao_styles_modern
    FuyaoStyle.MOCHI -> R.string.fuyao_styles_mochi
    FuyaoStyle.MIUIX -> R.string.fuyao_styles_miuix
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
        FuyaoStyle.MIUIX -> miuixOptions
        FuyaoStyle.MOCHI -> mochiOptions
    }

internal val AppUiTheme.capabilities: SkinCapabilities
    @androidx.compose.runtime.Composable get() = LocalAppUiTheme.current.style.capabilities

internal val FuyaoStyle.availablePalettes: Collection<Palette>
    get() = if (capabilities.fixedPaletteSpec) ing.fuyaoskyrocket.ui.mochi.mochiPalettes.keys else Palette.entries

internal val Appearance.effectivePalette: Palette
    get() = palette.takeIf { it in style.availablePalettes } ?: Palette.Tonal
