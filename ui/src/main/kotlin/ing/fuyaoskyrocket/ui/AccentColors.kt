package ing.fuyaoskyrocket.ui

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource

@Composable
internal fun Accent.seed(): Color? =
    if (this == Accent.Wallpaper && Build.VERSION.SDK_INT >= 31) colorResource(android.R.color.system_accent1_500)
    else presetSeed()

internal fun Accent.presetSeed(): Color? = when (this) {
    Accent.Default, Accent.Wallpaper -> null
    Accent.Indigo -> Color(0xff4055ba)
    Accent.Sky -> Color(0xff1475c4)
    Accent.Jade -> Color(0xff007961)
    Accent.Rose -> Color(0xffba345c)
    Accent.Amber -> Color(0xffa65a00)
    Accent.Violet -> Color(0xff7a47c0)
    // Additional seed values from InstallerX-Revived dev PresetColors.kt (f1750a1c).
    Accent.Pink -> Color(0xffb94073)
    Accent.Red -> Color(0xffba1a1a)
    Accent.Orange -> Color(0xff944a00)
    Accent.Yellow -> Color(0xff795900)
    Accent.Lime -> Color(0xff5e6400)
    Accent.Green -> Color(0xff006d39)
    Accent.Cyan -> Color(0xff006a64)
    Accent.Teal -> Color(0xff006874)
    Accent.DeepPurple -> Color(0xff7e42a4)
    Accent.BlueGrey -> Color(0xff575d7e)
    Accent.Brown -> Color(0xff7d524a)
    Accent.Grey -> Color(0xff5f6162)
}

// Fixed Material roles. Android 5 pairs the first two shades with white toolbar
// text. Material 2 uses the pale shade with dark ink in its dark theme.
internal data class MaterialTones(val primary: Color, val deep: Color, val pale: Color)

internal fun Accent.materialTones(): MaterialTones? = when (this) {
    Accent.Default, Accent.Wallpaper -> null
    Accent.Indigo -> MaterialTones(Color(0xff303f9f), Color(0xff1a237e), Color(0xff9fa8da))
    Accent.Sky -> MaterialTones(Color(0xff1565c0), Color(0xff0d47a1), Color(0xff90caf9))
    Accent.Jade -> MaterialTones(Color(0xff00796b), Color(0xff004d40), Color(0xff80cbc4))
    Accent.Rose -> MaterialTones(Color(0xffc2185b), Color(0xff880e4f), Color(0xfff48fb1))
    Accent.Amber -> MaterialTones(Color(0xffa05200), Color(0xff773900), Color(0xffffcc80))
    Accent.Violet -> MaterialTones(Color(0xff673ab7), Color(0xff4527a0), Color(0xffb39ddb))
    Accent.Pink -> MaterialTones(Color(0xffad1457), Color(0xff880e4f), Color(0xfff48fb1))
    Accent.Red -> MaterialTones(Color(0xffc62828), Color(0xffb71c1c), Color(0xffef9a9a))
    Accent.Orange -> MaterialTones(Color(0xffbf360c), Color(0xff8d2b05), Color(0xffffab91))
    Accent.Yellow -> MaterialTones(Color(0xff805600), Color(0xff634100), Color(0xfffff59d))
    Accent.Lime -> MaterialTones(Color(0xff606600), Color(0xff494e00), Color(0xffe6ee9c))
    Accent.Green -> MaterialTones(Color(0xff2e7d32), Color(0xff1b5e20), Color(0xffa5d6a7))
    Accent.Cyan -> MaterialTones(Color(0xff00695c), Color(0xff004d40), Color(0xff80deea))
    Accent.Teal -> MaterialTones(Color(0xff006064), Color(0xff004448), Color(0xff80cbc4))
    Accent.DeepPurple -> MaterialTones(Color(0xff6a1b9a), Color(0xff4a148c), Color(0xffce93d8))
    Accent.BlueGrey -> MaterialTones(Color(0xff455a64), Color(0xff263238), Color(0xffb0bec5))
    Accent.Brown -> MaterialTones(Color(0xff5d4037), Color(0xff3e2723), Color(0xffbcaaa4))
    Accent.Grey -> MaterialTones(Color(0xff616161), Color(0xff424242), Color(0xffeeeeee))
}
