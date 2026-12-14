package ing.fuyaoskyrocket.ui.holo

import android.graphics.drawable.Drawable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import ing.fuyaoskyrocket.ui.legacy.legacyDrawable

typealias HoloDrawableBounds = ing.fuyaoskyrocket.ui.legacy.LegacyDrawableBounds
internal typealias HoloDrawableNode = ing.fuyaoskyrocket.ui.legacy.LegacyDrawableNode

/** ICS keeps its public bridge while sharing only drawable lifecycle mechanics. */
fun Modifier.holoDrawable(
    drawable: Drawable,
    state: HoloControlState = HoloControlState(),
    levelProvider: () -> Int = { 0 },
    alpha: Float? = null,
    boundsMode: HoloDrawableBounds = HoloDrawableBounds.Fill,
    alignment: Alignment = Alignment.Center,
): Modifier = legacyDrawable(drawable, state, levelProvider, alpha, boundsMode, alignment)

fun Modifier.holoBackground(
    drawable: Drawable,
    state: HoloControlState = HoloControlState(),
    levelProvider: () -> Int = { 0 },
): Modifier = holoDrawable(drawable, state, levelProvider, boundsMode = HoloDrawableBounds.Fill)
