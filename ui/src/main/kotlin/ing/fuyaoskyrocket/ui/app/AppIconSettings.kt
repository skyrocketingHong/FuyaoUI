package ing.fuyaoskyrocket.ui.app

import android.animation.ValueAnimator
import android.view.WindowManager
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import ing.fuyaoskyrocket.ui.motion.DetailEasing
import kotlin.math.abs
import kotlin.math.roundToInt
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.ContextThemeWrapper
import android.widget.ImageView
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.R as SplashR
import androidx.core.view.doOnAttach
import androidx.core.graphics.createBitmap
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*

@Composable
internal fun AppIconSettings(
    options: List<AppIconOption>,
    onIconChanged: () -> Unit,
    back: () -> Unit,
) {
    val context = LocalContext.current
    var activeId by remember(context, options) {
        mutableStateOf(AppIconSwitcher.active(context, options)?.id ?: options.firstOrNull()?.id.orEmpty())
    }
    val activity = LocalActivity.current
    var pendingId by rememberSaveable { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    val sources = remember { mutableMapOf<String, Offset>() }
    var window by remember { mutableStateOf(Offset.Zero) }
    var start by remember { mutableStateOf<Offset?>(null) }
    var end by remember { mutableStateOf<Offset?>(null) }
    var flying by remember { mutableStateOf<AppIconOption?>(null) }
    val flight = remember { Animatable(0f) }
    val motion = LocalAppMotionEnabled.current
    val duration = if (LocalConfiguration.current.screenWidthDp >= 600) 300 else 450
    LaunchedEffect(pendingId, end != null, motion) {
        val target = if (pendingId == null) 0f else 1f
        if (target == 1f && end == null) return@LaunchedEffect
        if (motion && start != null) flight.animateTo(target,
            tween((duration * abs(target - flight.value)).roundToInt(), easing = DetailEasing))
        else flight.snapTo(target)
        if (target == 0f) {
            flying = null
            end = null
        }
    }
    val selected = options.firstOrNull { it.id == activeId } ?: options.firstOrNull()
    SettingsPage(stringResource(R.string.fuyao_app_icon), back) {
        if (selected != null) {
            FuyaoSettingsGroup(stringResource(R.string.fuyao_app_icon_preview)) {
                AdaptiveIconPreviewRow(selected.previewRes)
            }
        }
        FuyaoSettingsGroup(stringResource(R.string.fuyao_app_icon_styles), Modifier.selectableGroup()) {
            options.forEach { option ->
                val isSelected = option.id == activeId
                val choose = {
                    failed = false
                    start = sources[option.id]
                    flying = option
                    pendingId = option.id
                }
                val leading: @Composable () -> Unit = {
                    AdaptiveIconBadge(option.previewRes, size = 44.dp, shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.onGloballyPositioned {
                            sources[option.id] = it.positionInWindow()
                            window = it.positionOnScreen() - it.positionInWindow()
                        }.graphicsLayer { alpha = if (motion && flying?.id == option.id && end != null) 0f else 1f })
                }
                skin.RadioRow(option.label, option.summary, isSelected, choose, Modifier, leading)
            }
        }
        FuyaoText(
            text = stringResource(R.string.fuyao_app_icon_hint),
            modifier = Modifier.padding(horizontal = AppUiTheme.spacing.paneOuterInset + 8.dp, vertical = 6.dp),
            color = AppUiTheme.palette.muted,
            style = AppUiTheme.textStyles.metadata,
        )
    }
    val pending = options.firstOrNull { it.id == pendingId }
    FuyaoDialog(
        show = pending != null,
        title = pending?.label,
        onDismissRequest = { pendingId = null },
    ) {
        if (pending != null) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IconComparison(pending, flight, motion && start != null) { end = it - window }
                if (failed) FuyaoText(stringResource(R.string.fuyao_icon_failed))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FuyaoTextButton(stringResource(R.string.fuyao_cancel), { pendingId = null }, Modifier.weight(1f))
                    FuyaoButton(stringResource(R.string.fuyao_icon_apply), {
                        if (pendingId != pending.id) return@FuyaoButton
                        val result = runCatching { AppIconSwitcher.apply(activity ?: context, options, pending.id) }
                        if (result.isSuccess) {
                            pendingId = null
                            activeId = pending.id
                            if (result.getOrThrow()) onIconChanged()
                        } else {
                            failed = true
                        }
                    }, Modifier.weight(1f))
                }
            }
        }
    }
    val from = start
    val to = end
    val option = flying
    if (motion && from != null && to != null && option != null && flight.value < 1f) {
        // A non-touchable popup bridges native dialog windows without recording the screen.
        val t = flight.value
        val position = from + (to - from) * t
        Popup(object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize,
                layoutDirection: LayoutDirection, popupContentSize: IntSize) = position.round()
        }, properties = PopupProperties(flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, dismissOnBackPress = false,
            dismissOnClickOutside = false, excludeFromSystemGesture = false)) {
            AdaptiveIconBadge(option.previewRes, (44 + 20 * t).dp, RoundedCornerShape((12 + 4 * t).dp))
        }
    }
}

@Composable
private fun IconComparison(option: AppIconOption, flight: Animatable<Float, AnimationVector1D>,
    moving: Boolean, locate: (Offset) -> Unit) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val theme = remember(context, option.aliasName) { AppIconSwitcher.splashTheme(context, option) }
    val motion = LocalAppMotionEnabled.current && ValueAnimator.areAnimatorsEnabled()
    var replay by remember(option.id) { mutableIntStateOf(0) }
    val night = LocalAppearance.current.mode.isDark()
    val reveal = Modifier.graphicsLayer { alpha = if (moving) (flight.value * 2 - 1).coerceIn(0f, 1f) else 1f }
    val modes = listOf(Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES)
    val previews = modes.map { mode ->
        remember(context, config, mode, theme) {
            val override = Configuration().apply { uiMode = mode }
            val localized = context.createConfigurationContext(override)
            ContextThemeWrapper(localized, theme.takeIf { it != 0 } ?: android.R.style.Theme_DeviceDefault)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        previews.forEachIndexed { i, themed ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FuyaoText(stringResource(if (i == 0) R.string.fuyao_light else R.string.fuyao_dark),
                    style = AppUiTheme.textStyles.metadata)
                CompositionLocalProvider(LocalContext provides themed) {
                    AdaptiveIconBadge(option.previewRes, 64.dp, RoundedCornerShape(16.dp),
                        if ((i == 1) == night) Modifier.onGloballyPositioned { locate(it.positionOnScreen()) }
                            .graphicsLayer { alpha = if (moving && flight.value < 1f) 0f else 1f }
                        else reveal)
                }
            }
        }
    }
    FuyaoText(stringResource(R.string.fuyao_icon_splash), reveal, style = AppUiTheme.textStyles.metadata)
    Row(reveal.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        previews.forEach { themed ->
            key(themed, option.id, motion, replay) {
                AndroidView(
                    modifier = Modifier.weight(1f).height(120.dp).clip(RoundedCornerShape(16.dp)),
                    factory = {
                        ImageView(themed).apply {
                            val background = SplashR.attr.windowSplashScreenBackground
                            val iconAttr = SplashR.attr.windowSplashScreenAnimatedIcon
                            val ids = intArrayOf(background, iconAttr).apply { sort() }
                            val attrs = themed.obtainStyledAttributes(ids)
                            val animation = try {
                                setBackgroundColor(attrs.getColor(ids.indexOf(background), android.graphics.Color.TRANSPARENT))
                                attrs.getDrawable(ids.indexOf(iconAttr)) as? AnimatedVectorDrawable
                            } finally {
                                attrs.recycle()
                            }
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            if (motion && animation != null) {
                                setImageDrawable(animation)
                                doOnAttach { postOnAnimation { if (isAttachedToWindow) animation.start() } }
                            } else {
                                val icon = themed.getDrawable(option.previewRes)
                                setImageDrawable((icon as? AdaptiveIconDrawable)?.foreground ?: icon)
                            }
                        }
                    },
                    onRelease = { view ->
                        (view.drawable as? AnimatedVectorDrawable)?.stop()
                        view.setImageDrawable(null)
                    },
                )
            }
        }
    }
    if (motion) {
        FuyaoTextButton(stringResource(R.string.fuyao_icon_replay), { replay++ }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun AdaptiveIconPreviewRow(iconRes: Int) {
    val palette = AppUiTheme.palette
    val hasMonochrome = rememberMonochromeAvailability(iconRes)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PreviewTile(stringResource(R.string.fuyao_app_icon_shape_rounded)) {
            AdaptiveIconBadge(iconRes, size = 60.dp, shape = RoundedCornerShape(16.dp))
        }
        PreviewTile(stringResource(R.string.fuyao_app_icon_shape_circle)) {
            AdaptiveIconBadge(iconRes, size = 60.dp, shape = CircleShape)
        }
        if (hasMonochrome) {
            PreviewTile(stringResource(R.string.fuyao_app_icon_shape_themed)) {
                MonochromeIconBadge(
                    iconRes = iconRes,
                    size = 60.dp,
                    containerColor = palette.selected,
                    tintColor = palette.accent,
                )
            }
        }
    }
}

@Composable
private fun PreviewTile(label: String, icon: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        icon()
        FuyaoText(
            text = label,
            color = AppUiTheme.palette.muted,
            style = AppUiTheme.textStyles.metadata,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AdaptiveIconBadge(iconRes: Int, size: Dp, shape: Shape, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uiMode = LocalConfiguration.current.uiMode
    val bitmap = remember(context, iconRes, uiMode) {
        renderAdaptiveViewport(context, iconRes, 192)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(0.5.dp, AppUiTheme.palette.divider, shape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, null, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun MonochromeIconBadge(
    iconRes: Int,
    size: Dp,
    containerColor: Color,
    tintColor: Color,
) {
    val context = LocalContext.current
    val uiMode = LocalConfiguration.current.uiMode
    val tintArgb = tintColor.toArgb()
    val bitmap = remember(context, iconRes, uiMode, tintArgb) {
        renderMonochromeViewport(context, iconRes, 192, tintArgb)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(0.5.dp, AppUiTheme.palette.divider, CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, null, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun rememberMonochromeAvailability(iconRes: Int): Boolean {
    val context = LocalContext.current
    val uiMode = LocalConfiguration.current.uiMode
    return remember(context, iconRes, uiMode) {
        Build.VERSION.SDK_INT >= 33 &&
            (ContextCompat.getDrawable(context, iconRes) as? AdaptiveIconDrawable)?.monochrome != null
    }
}

/**
 * Renders the canonical central 72dp viewport of a 108dp Android adaptive icon so the
 * host can preview arbitrary launcher masks without double-clipping.
 */
private fun renderAdaptiveViewport(context: Context, resId: Int, px: Int): ImageBitmap? {
    val drawable = ContextCompat.getDrawable(context, resId)?.mutate() ?: return null
    val bitmap = createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (drawable is AdaptiveIconDrawable) {
        val inset = px / 4
        drawable.background?.let { bg ->
            bg.setBounds(-inset, -inset, px + inset, px + inset)
            bg.draw(canvas)
        }
        drawable.foreground?.let { fg ->
            fg.setBounds(-inset, -inset, px + inset, px + inset)
            fg.draw(canvas)
        }
    } else {
        drawable.setBounds(0, 0, px, px)
        drawable.draw(canvas)
    }
    return bitmap.asImageBitmap()
}

private fun renderMonochromeViewport(
    context: Context,
    resId: Int,
    px: Int,
    tintArgb: Int,
): ImageBitmap? {
    if (Build.VERSION.SDK_INT < 33) return null
    val adaptive = ContextCompat.getDrawable(context, resId)?.mutate() as? AdaptiveIconDrawable ?: return null
    val mono: Drawable = adaptive.monochrome?.mutate() ?: return null
    val bitmap = createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val inset = px / 4
    mono.colorFilter = PorterDuffColorFilter(tintArgb, PorterDuff.Mode.SRC_IN)
    mono.setBounds(-inset, -inset, px + inset, px + inset)
    mono.draw(canvas)
    return bitmap.asImageBitmap()
}
