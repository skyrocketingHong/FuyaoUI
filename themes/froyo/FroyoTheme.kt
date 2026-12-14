package ing.fuyaoskyrocket.ui

import androidx.compose.runtime.Composable
import ing.fuyaoskyrocket.ui.eclair.EclairAppTheme

@Composable
internal fun FroyoTheme(dark: Boolean, content: @Composable () -> Unit) =
    EclairAppTheme(dark, era = FuyaoStyle.FROYO, content = content)
