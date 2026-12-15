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
}
