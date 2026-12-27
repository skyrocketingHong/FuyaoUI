package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Position feedback for long lists, bound to the caller's [LazyListState] — never
 * a second scroll state. The miuix style renders the native scrollbar; Material
 * You keeps its scrollbar-free list idiom, so it renders nothing there.
 */
@Composable
fun FuyaoScrollBar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    skin.RenderScrollBar(listState, modifier)
}
