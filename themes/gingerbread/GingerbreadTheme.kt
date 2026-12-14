package ing.fuyaoskyrocket.ui

import androidx.compose.runtime.Composable
import ing.fuyaoskyrocket.ui.eclair.EclairAppTheme

@Composable
internal fun GingerbreadTheme(dark: Boolean, content: @Composable () -> Unit) =
    EclairAppTheme(dark, era = FuyaoStyle.GINGERBREAD, content = content)
