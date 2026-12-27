// SPDX-License-Identifier: Apache-2.0
// Adapted from Kyant0/AndroidLiquidGlass 1.0.6 (896a94a), with themed colors,
// cancellable selection and reduced-motion support. See assets/licenses.
package ing.fuyaoskyrocket.ui.glass.photos

import android.view.HapticFeedbackConstants
import androidx.compose.material3.MaterialTheme
import ing.fuyaoskyrocket.ui.LocalGlassStyle
import ing.fuyaoskyrocket.ui.app.LocalDockDrag
import ing.fuyaoskyrocket.ui.GlassStyle
import ing.fuyaoskyrocket.ui.GlassParameter
import ing.fuyaoskyrocket.ui.GlassParameter.*
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.luminance
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled as LocalPhotoMotionEnabled
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import ing.fuyaoskyrocket.ui.glass.installerx.installerXDispersionLens
import ing.fuyaoskyrocket.ui.glass.installerx.rememberGravityRotatedStroke
import ing.fuyaoskyrocket.ui.glass.installerx.rememberQuantizedGravityAngle
import top.yukonga.miuix.kmp.material.drawEdgeStroke

// Kyant subtracts lens height from its capture padding. Keep the requested overscan
// after refraction, including the outer capsule's 16 dp press reach.
private fun BackdropEffectScope.glassLens(
    height: Float, amount: Float, pressReach: Float = 0f,
    indicator: Boolean = false, dispersion: Boolean = false,
) {
    if (dispersion) {
        installerXDispersionLens(height, amount)
    } else {
        if (amount > 0f && height > 0f) padding = maxOf(padding, amount + pressReach) + height
        lens(height, amount, depthEffect = indicator)
    }
}

@Composable
fun LiquidBottomTabs(
    selectedTabIndex: Int,
    onTabSelected: (index: Int) -> Unit,
    backdrop: Backdrop,
    tabsCount: Int,
    modifier: Modifier = Modifier,
    blurEnabled: Boolean = true,
    enabled: Boolean = true,
    pagePosition: (() -> Float)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val motion = LocalPhotoMotionEnabled.current
    val tuning = LocalGlassStyle.current ?: GlassStyle.Default
    val inset = tuning[Inset].dp
    val stretch = if (motion) tuning[Stretch] / 100f else 0f
    val pressedScale = 1f + tuning[PressGrowth].toFloat() / tuning.contentHeight
    val magnification = tuning[Magnification] / 100f
    val blurRadius = tuning[Blur].dp
    val lensHeight = tuning[LensHeight].dp
    val lensAmount = tuning[LensAmount].dp
    val isLightTheme = MaterialTheme.colorScheme.surface.luminance() > .5f
    val accentColor = MaterialTheme.colorScheme.primary
    val containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = tuning[Opacity] / 100f)
    val highlight = tuning[GlassParameter.Highlight] / 100f
    val shadow = tuning[GlassParameter.Shadow] / 100f
    val gravity = if (highlight > 0f) rememberQuantizedGravityAngle(motion) else null
    val baseStroke = gravity?.let { rememberGravityRotatedStroke(it, -45f) }
    val pillStroke = gravity?.let { rememberGravityRotatedStroke(it, 90f) }
    val onSelected by rememberUpdatedState(onTabSelected)
    val selection by rememberUpdatedState(selectedTabIndex)
    val page by rememberUpdatedState(pagePosition)

    val tabsBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier,
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val horizontalInset = with(density) { inset.toPx() }
        val tabWidth = (constraints.maxWidth.toFloat() - horizontalInset * 2f) / tabsCount

        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val animationScope = rememberCoroutineScope()
        val host = LocalView.current
        val preview = LocalDockDrag.current
        val dampedDragAnimation = remember(animationScope, host, motion, horizontalInset, isLtr, tabWidth, tabsCount,
            preview, pressedScale) {
            DampedDragAnimation(
                scope = animationScope,
                initialIndex = selectedTabIndex,
                lastIndex = tabsCount - 1,
                tabWidth = tabWidth,
                inset = horizontalInset,
                isLtr = isLtr,
                animationsEnabled = motion,
                selection = { selection },
                page = { page?.invoke() },
                onCrossTab = { host.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) },
                onSelect = { onSelected(it) },
                onPreview = preview,
                pressedScale = pressedScale,
            )
        }
        LaunchedEffect(selectedTabIndex, dampedDragAnimation) {
            dampedDragAnimation.select(selectedTabIndex)
        }
        DisposableEffect(dampedDragAnimation) {
            onDispose { dampedDragAnimation.dispose() }
        }

        val interactiveHighlight = remember(animationScope, isLtr, tabWidth, dampedDragAnimation) {
            InteractiveHighlight(
                animationScope = animationScope,
                position = { size, offset ->
                    Offset(
                        if (isLtr) horizontalInset + (dampedDragAnimation.value + 0.5f) * tabWidth
                        else size.width - horizontalInset - (dampedDragAnimation.value + 0.5f) * tabWidth,
                        size.height / 2f
                    )
                }
            )
        }

        // InstallerX translates the glass, its tinted copy and the lens together.
        // The hit area itself stays fixed, so the offset never feeds back into the drag.
        val panelTranslation: () -> Float = {
            with(density) { 4.dp.toPx() } * dampedDragAnimation.panelOffset * stretch
        }
        Box(
            Modifier.fillMaxWidth().then(if (enabled) dampedDragAnimation.modifier else Modifier)
                .then(if (enabled && motion) interactiveHighlight.gestureModifier else Modifier),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier
                    .graphicsLayer { translationX = panelTranslation() }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { Capsule() },
                        effects = {
                            if (tuning[Vibrancy] == 1) vibrancy()
                            if (blurEnabled && tuning[Blur] > 0) blur(blurRadius.toPx())
                            glassLens(lensHeight.toPx(), lensAmount.toPx(), 16.dp.toPx() * stretch)
                        },
                        highlight = null,
                        onDrawFront = {
                            if (baseStroke != null) drawEdgeStroke(CircleShape, baseStroke.value, alpha = highlight)
                        },
                        shadow = {
                            Shadow(radius = 10.dp, offset = DpOffset.Zero,
                                color = Color.Black.copy(alpha = if (isLightTheme) .1f else .2f), alpha = shadow)
                        },
                        layerBlock = {
                            val progress = dampedDragAnimation.pressProgress
                            val scale = lerp(1f, 1f + 16f.dp.toPx() * stretch / size.width, progress)
                            scaleX = scale
                            scaleY = scale
                        },
                        onDrawSurface = { drawRect(containerColor) }
                    )
                    .then(if (motion) interactiveHighlight.modifier else Modifier)
                    .height(tuning[Height].dp)
                    .fillMaxWidth()
                    .padding(inset),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )

            CompositionLocalProvider(
                LocalLiquidBottomTabVisualCopy provides true,
                LocalLiquidBottomTabScale provides {
                    lerp(1f, 1f + magnification * stretch, dampedDragAnimation.pressProgress)
                }
            ) {
                Row(
                    Modifier
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop)
                        .graphicsLayer { translationX = panelTranslation() }
                        .drawBackdrop(
                            backdrop = backdrop,
                            shape = { Capsule() },
                            effects = {
                                if (tuning[Vibrancy] == 1) vibrancy()
                                if (blurEnabled && tuning[Blur] > 0) blur(blurRadius.toPx())
                                glassLens(lensHeight.toPx(), lensAmount.toPx())
                            },
                            shadow = null,
                            highlight = null,
                            onDrawSurface = { drawRect(containerColor) }
                        )
                        .then(if (motion) interactiveHighlight.modifier else Modifier)
                        .height(tuning.contentHeight.dp)
                        .fillMaxWidth()
                        .padding(horizontal = inset)
                        .graphicsLayer(colorFilter = ColorFilter.tint(accentColor)),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }

            Box(
                Modifier
                    .padding(horizontal = inset)
                    .graphicsLayer {
                        translationX = panelTranslation() + dampedDragAnimation.value * tabWidth * (if (isLtr) 1f else -1f)
                    }
                    .drawBackdrop(
                        backdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop),
                        shape = { Capsule() },
                        effects = {
                            val progress = dampedDragAnimation.pressProgress
                            glassLens(
                                tuning[SelectionHeight].dp.toPx() * progress,
                                tuning[SelectionAmount].dp.toPx() * progress,
                                indicator = true, dispersion = tuning[Dispersion] == 1
                            )
                        },
                        highlight = null,
                        onDrawFront = {
                            if (pillStroke != null) drawEdgeStroke(CircleShape, pillStroke.value,
                                alpha = dampedDragAnimation.pressProgress * (highlight / .75f).coerceAtMost(1f))
                        },
                        shadow = null,
                        innerShadow = {
                            val progress = dampedDragAnimation.pressProgress
                            InnerShadow(
                                radius = tuning[GlassParameter.InnerShadow].dp * progress,
                                color = Color.Black.copy(alpha = .15f),
                                alpha = if (tuning[GlassParameter.InnerShadow] == 0) 0f else progress
                            )
                        },
                        layerBlock = {
                            scaleX = lerp(1f, dampedDragAnimation.scaleX, stretch)
                            scaleY = lerp(1f, dampedDragAnimation.scaleY, stretch)
                            val velocity = dampedDragAnimation.velocity * stretch / 10f
                            scaleX /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                            scaleY *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                        },
                        onDrawSurface = {
                            val progress = dampedDragAnimation.pressProgress
                            drawRect(
                                if (isLightTheme) Color.Black.copy(tuning[SelectionOpacity] / 100f)
                                else Color.White.copy(tuning[SelectionOpacity] / 100f),
                                alpha = 1f - progress
                            )
                            drawRect(Color.Black.copy(alpha = 0.03f * progress))
                        }
                    )
                    .height(tuning.contentHeight.dp)
                    .fillMaxWidth(1f / tabsCount)
            )
        }
    }
}
