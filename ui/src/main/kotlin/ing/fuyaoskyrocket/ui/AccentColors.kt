package ing.fuyaoskyrocket.ui

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource

@Composable
internal fun Accent.seed(): Color? = when (this) {
    Accent.Default -> null
    Accent.Wallpaper -> if (Build.VERSION.SDK_INT >= 31) colorResource(android.R.color.system_accent1_500) else null
    Accent.Indigo -> Color(0xff4055ba)
    Accent.Sky -> Color(0xff1475c4)
    Accent.Jade -> Color(0xff007961)
    Accent.Rose -> Color(0xffba345c)
    Accent.Amber -> Color(0xffa65a00)
    Accent.Violet -> Color(0xff7a47c0)
}
