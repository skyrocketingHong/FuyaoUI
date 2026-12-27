package ing.fuyaoskyrocket.ui.app

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.FuyaoSettingsGroup
import ing.fuyaoskyrocket.ui.component.MiniControls
import ing.fuyaoskyrocket.ui.component.PreviewChoice
import kotlin.math.abs

enum class TabAnimation(val spec: TweenSpec<Float>) {
    Slide(AppMotion.TabScroll),
    // Prism motion.dart: fadeTabDuration and Flutter Curves.easeInOut.
    Fade(tween(220, easing = CubicBezierEasing(.42f, 0f, .58f, 1f))),
}

/** Bind a click or an explicit next-step action to the same pager used for gestures. */
@Composable
fun rememberTabSelection(pager: PagerState): (Int) -> Unit {
    val scope = rememberCoroutineScope()
    val motion = LocalAppMotionEnabled.current
    val style = LocalTabAnimation.current
    return remember(scope, pager, motion, style) {
        { index: Int ->
            if (index in 0 until pager.pageCount) {
                scope.launch {
                    if (motion) pager.animateScrollToPage(index, animationSpec = style.spec)
                    else pager.scrollToPage(index)
                }
            }
        }
    }
}

/** FlClash's _FadeTabPage translation and opacity applied to live Compose content.
 * Keep native page placement and gesture handling for slides. */
@Composable
internal fun Modifier.pageFrame(
    pager: PagerState, index: Int, fade: Boolean, record: Boolean,
): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val placed = if (!fade) this else zIndex(index.toFloat()).graphicsLayer {
        val displacement = pager.currentPage - index + pager.currentPageOffsetFraction
        translationX = displacement * size.width * if (rtl) -1f else 1f
    }
    // Register only approved SDR pages. The captured frame includes its actual
    // opacity and shares the same stacking order as the on-screen pager.
    val layer = if (record) placed.FuyaoNavigationBackdrop(priority = index) else placed
    return if (!fade) layer else layer.graphicsLayer {
        val displacement = pager.currentPage - index + pager.currentPageOffsetFraction
        alpha = (1f - abs(displacement)).coerceIn(0f, 1f)
    }
}

@Composable
internal fun TabAnimationChoices(selected: TabAnimation, change: (TabAnimation) -> Unit) {
    val motion = LocalAppMotionEnabled.current
    FuyaoSettingsGroup(stringResource(R.string.fuyao_tab_animation), Modifier.selectableGroup()) {
        TabAnimation.entries.forEach { style ->
            val fade = style == TabAnimation.Fade
            val name = stringResource(if (fade) R.string.fuyao_tab_fade else R.string.fuyao_tab_slide)
            PreviewChoice(name, selected == style, { if (selected != style) change(style) }) {
                val preview = rememberPagerState(initialPageOffsetFraction = .36f) { 2 }
                LaunchedEffect(selected, motion) {
                    val page = if (style == selected) 1 else 0
                    val fraction = if (page == 1) -.36f else .36f
                    if (motion) preview.animateScrollToPage(page, fraction, animationSpec = style.spec)
                    else preview.scrollToPage(page, fraction)
                }
                HorizontalPager(preview, userScrollEnabled = false) { index ->
                    Box(Modifier.fillMaxSize().pageFrame(preview, index, fade, record = false)) {
                        MiniControls(alternate = index == 1)
                    }
                }
            }
        }
    }
}
