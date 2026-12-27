package ing.fuyaoskyrocket.ui

import android.content.SharedPreferences

/** Stable keys and bounds for both the live editor and Photos renderer. */
enum class GlassParameter(val key: String, val range: IntRange, val original: Int) {
    Height("height", 60..88, 65),
    Inset("inset", 2..6, 4),
    Sides("sides", 0..40, 16), // Zero fits the capsule to the widest label.
    Bottom("bottom", 0..32, 0),
    Opacity("opacity", 10..100, 40),
    Blur("blur", 0..36, 4),
    LensHeight("lens_height", 0..30, 24),
    LensAmount("lens_amount", 0..40, 24),
    SelectionOpacity("selection_opacity", 0..40, 10),
    SelectionHeight("selection_height", 0..24, 10),
    SelectionAmount("selection_amount", 0..36, 14),
    Highlight("highlight", 0..100, 75),
    Shadow("shadow", 0..100, 100),
    InnerShadow("inner_shadow", 0..20, 8),
    Stretch("stretch", 0..100, 100),
    Vibrancy("vibrancy", 0..1, 1),
    Dispersion("dispersion", 0..1, 1),
    // Append only. Older drafts store values by ordinal.
    PressGrowth("press_growth", 0..32, 22),
    Magnification("magnification", 0..30, 20),
}

class GlassStyle private constructor(private val values: Map<GlassParameter, Int>) {
    operator fun get(key: GlassParameter) = values.getValue(key)

    fun with(key: GlassParameter, value: Int): GlassStyle =
        GlassStyle(values + (key to value.coerceIn(key.range)))

    val contentHeight get() = get(GlassParameter.Height) - get(GlassParameter.Inset) * 2

    fun save(store: SharedPreferences) {
        val editor = store.edit()
        values.forEach { (key, value) -> editor.putInt("glass." + key.key, value) }
        editor.apply()
    }

    fun snapshot() = GlassParameter.entries.map { this[it] }.toIntArray()
    override fun equals(other: Any?) = other is GlassStyle && values == other.values
    override fun hashCode() = values.hashCode()

    companion object {
        // Fuyao Locale geometry with InstallerX-Revived dev f1750a1c optics.
        // The stored bottom key is the extra gap outside the capsule, excluding system insets.
        val Default = GlassStyle(GlassParameter.entries.associateWith { it.original })
        val Original = Default

        /** Opt-in comparison. Existing presets, keys and positional drafts are unchanged. */
        val Refined = Default.with(GlassParameter.Opacity, 36).with(GlassParameter.Blur, 6)
            .with(GlassParameter.LensHeight, 22).with(GlassParameter.LensAmount, 20)
            .with(GlassParameter.Highlight, 60).with(GlassParameter.Shadow, 70)
            .with(GlassParameter.InnerShadow, 6).with(GlassParameter.PressGrowth, 18)
            .with(GlassParameter.Magnification, 15)

        fun restore(saved: IntArray) = GlassStyle(GlassParameter.entries.associateWith {
            (saved.getOrNull(it.ordinal) ?: it.original).coerceIn(it.range)
        })
        fun read(store: SharedPreferences) = GlassStyle(GlassParameter.entries.associateWith {
            store.getInt("glass." + it.key, it.original).coerceIn(it.range)
        })
    }
}
