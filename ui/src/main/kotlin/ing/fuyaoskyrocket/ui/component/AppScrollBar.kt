package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.eclair.*
import ing.fuyaoskyrocket.ui.AppControlFamily
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ing.fuyaoskyrocket.ui.AppUiTheme

/**
 * Position feedback for long lists, bound to the caller's [LazyListState] — never
 * a second scroll state. The miuix style renders the native scrollbar; Material
 * You keeps its scrollbar-free list idiom, so it renders nothing there.
 */
@OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)
@Composable
fun FuyaoScrollBar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.VerticalScrollBar(
            adapter = top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter(
                scrollState = listState,
            ),
            modifier = modifier,
        )

        AppControlFamily.Eclair -> ing.fuyaoskyrocket.ui.legacy.LegacyVerticalScrollBar(
            ing.fuyaoskyrocket.ui.eclair.rememberClassicDrawable(ing.fuyaoskyrocket.ui.R.drawable.eclair_scrollbar_handle_vertical),
            fadeDelayMillis = 300, fadeDurationMillis = 250, listState = listState, modifier = modifier,
        )
        AppControlFamily.Holo ->
            ing.fuyaoskyrocket.ui.holo.HoloVerticalScrollBar(
                listState = listState,
                modifier = modifier,
            )

        AppControlFamily.Lollipop -> ing.fuyaoskyrocket.ui.lollipop.LollipopVerticalScrollBar(listState, modifier)
        AppControlFamily.Mochi, AppControlFamily.Material2, AppControlFamily.Material3 -> Unit
    }
}
