package ing.fuyaoskyrocket.ui.material

import android.os.Build
import androidx.compose.animation.core.snap
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import ing.fuyaoskyrocket.ui.Accent
import ing.fuyaoskyrocket.ui.ColorSpecVersion
import ing.fuyaoskyrocket.ui.ColorContrast
import ing.fuyaoskyrocket.ui.Palette
import ing.fuyaoskyrocket.ui.LocalAppearance
import ing.fuyaoskyrocket.ui.LocalAppMotionEnabled
import ing.fuyaoskyrocket.ui.seed
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import ing.fuyaoskyrocket.ui.AppPalette
import ing.fuyaoskyrocket.ui.AppPickerPresentation
import ing.fuyaoskyrocket.ui.AppControlFamily
import ing.fuyaoskyrocket.ui.AppNavigationPresentation
import ing.fuyaoskyrocket.ui.AppPresentationPolicy
import ing.fuyaoskyrocket.ui.AppTextStyles
import ing.fuyaoskyrocket.ui.FuyaoStyle
import ing.fuyaoskyrocket.ui.AppUiMetrics
import ing.fuyaoskyrocket.ui.AppUiThemeValues
import ing.fuyaoskyrocket.ui.LocalAppUiTheme

// Honor the in-app motion switch as well as the system animation preference.
private object StillMotion : MotionScheme {
    override fun <T> defaultSpatialSpec() = snap<T>()
    override fun <T> fastSpatialSpec() = snap<T>()
    override fun <T> slowSpatialSpec() = snap<T>()
    override fun <T> defaultEffectsSpec() = snap<T>()
    override fun <T> fastEffectsSpec() = snap<T>()
    override fun <T> slowEffectsSpec() = snap<T>()
}

/** The modern presentation contract shared by the Material You backend. */
internal val ModernPresentationPolicy = AppPresentationPolicy(
    controls = AppControlFamily.Material3,
    navigation = AppNavigationPresentation.AdaptiveBottomOrRail,
    picker = AppPickerPresentation.NativeBottomSheet,
    supportsBackdropEffects = true,
    showsModernEffectSettings = true,
    usesContextualActions = false,
)

/**
 * Material You backend theme installation: dynamic colour on Android 12+
 * (minSdk 26) with the static schemes as fallback, plus the neutral
 * [LocalAppUiTheme] roles derived from the Material scheme and typography.
 */
@Composable
internal fun MaterialAppTheme(
    darkTheme: Boolean,
    expressive: Boolean = false,
    colors: ColorScheme? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val appearance = LocalAppearance.current
    val customPalette = appearance.palette != Palette.Tonal || appearance.colorSpec != ColorSpecVersion.V2021
    val manual = appearance.customSeed?.takeIf { appearance.accent != Accent.Wallpaper }
    val seed = manual?.let { Color(it) } ?: appearance.accent.seed()
        ?: if (customPalette || appearance.contrast != ColorContrast.Standard) Accent.Wallpaper.seed() ?: DefaultMaterialSeed else null
    val base = colors ?: when {
        seed != null -> remember(seed, appearance.palette, darkTheme, appearance.colorSpec, appearance.contrast) {
            seededColors(seed.toArgb(), darkTheme, appearance.palette, appearance.colorSpec, appearance.contrast)
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> androidx.compose.material3.darkColorScheme()
        else -> androidx.compose.material3.lightColorScheme()
    }
    val target = if (darkTheme && appearance.pureBlack && colors == null) {
        base.copy(background = Color.Black, surface = Color.Black, surfaceDim = Color.Black,
            surfaceContainer = Color.Black, surfaceContainerLowest = Color.Black)
    } else base
    val colorScheme = if (LocalAppMotionEnabled.current && colors == null) target.animateAsState() else target
    val providedContent: @Composable () -> Unit = {
        CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            LocalAppUiTheme provides AppUiThemeValues(
                palette = MaterialTheme.colorScheme.toAppPalette(),
                textStyles = materialAppTextStyles(expressive),
                style = if (expressive) FuyaoStyle.MATERIAL3_EXPRESSIVE else FuyaoStyle.MATERIAL_YOU,
                metrics = AppUiMetrics.Modern.copy(toolbarHeight = if (expressive) 64.dp else 48.dp),
                policy = ModernPresentationPolicy,
            ),
        ) {
            content()
        }
    }
    if (expressive) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = ExpressiveAppTypography,
            motionScheme = if (LocalAppMotionEnabled.current) MotionScheme.expressive() else StillMotion,
            content = providedContent,
        )
    } else {
        MaterialTheme(
            colorScheme = colorScheme,
            motionScheme = if (LocalAppMotionEnabled.current) MotionScheme.standard() else StillMotion,
            content = providedContent,
        )
    }
}

private val ExpressiveBaseTypography = Typography()
private val ExpressiveAppTypography = Typography(
    titleLarge = ExpressiveBaseTypography.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = ExpressiveBaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = ExpressiveBaseTypography.labelLarge.copy(fontWeight = FontWeight.Bold),
)

/** Material source of the neutral roles, per plans/round-4/012-native-miuix.md. */
internal fun ColorScheme.toAppPalette(): AppPalette = AppPalette(
    background = surfaceContainer,
    foreground = onSurface,
    surface = surface,
    surfaceContent = onSurface,
    secondarySurface = surfaceContainerLow,
    secondaryContent = onSurface,
    muted = onSurfaceVariant,
    accent = primary,
    onAccent = onPrimary,
    selected = secondaryContainer,
    onSelected = onSecondaryContainer,
    quietContainer = surfaceContainerHigh,
    quietContent = onSurfaceVariant,
    error = errorContainer,
    onError = onErrorContainer,
    divider = outlineVariant,
)

@Composable
internal fun materialAppTextStyles(expressive: Boolean = false): AppTextStyles {
    val typography = MaterialTheme.typography
    return AppTextStyles(
        pageTitle = if (expressive) typography.headlineSmall.copy(fontWeight = FontWeight.Bold) else typography.titleLarge,
        itemTitle = typography.titleMedium,
        body = typography.bodyMedium,
        metadata = typography.bodySmall,
        label = typography.labelMedium,
    )
}
