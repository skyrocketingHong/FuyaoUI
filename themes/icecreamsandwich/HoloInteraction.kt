package ing.fuyaoskyrocket.ui.holo

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.Composable
import ing.fuyaoskyrocket.ui.legacy.legacyControlState

@Composable
fun holoControlState(
    source: InteractionSource,
    enabled: Boolean = true,
    checked: Boolean = false,
    selected: Boolean = false,
    activated: Boolean = false,
): HoloControlState = legacyControlState(source, enabled, checked, selected, activated)
