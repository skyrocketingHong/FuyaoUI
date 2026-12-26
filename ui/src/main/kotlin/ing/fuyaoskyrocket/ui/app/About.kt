// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2023-2026 iamr0s, InstallerX Revived contributors
// Adapted from InstallerX-Revived f1750a1c AboutPage, StatusCard, FluidStatusCard
// and MiuixAboutPage. Host metadata and callbacks replace installer services.
package ing.fuyaoskyrocket.ui.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.DateFormat
import java.util.Date

private class Identity(
    val name: String, val version: String, val license: String, val openLicense: () -> Unit,
    val about: About = About(), val icon: ImageBitmap? = null, val packageName: String? = null,
)

/** The installed APK carries the build number. Never infer it from the upgrade code. */
@Composable
private fun installedBuildNumber(): String? {
    val context = LocalContext.current
    return remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
            ?.removeSuffix("-unsigned")?.takeIf(String::isNotBlank)
    }
}

internal fun formatAppVersion(product: String?, number: String?): String = when {
    product.isNullOrBlank() -> number.orEmpty()
    number.isNullOrBlank() || number == product || product.contains('(') -> product
    else -> "$product ($number)"
}

@Composable
internal fun appVersion(marketing: String? = null): String {
    val product = marketing?.takeIf(String::isNotBlank) ?: stringResource(R.string.fuyao_product_version)
    return formatAppVersion(product, installedBuildNumber())
}

@Composable
internal fun AboutScreen(about: About, iconRevision: Int = 0, back: () -> Unit, licenses: () -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    val version = appVersion(about.version)
    val uiMode = LocalConfiguration.current.uiMode
    val icon = remember(context, iconRevision, uiMode) {
        AppIconSwitcher.activeLauncherIcon(context).toBitmap(256, 256).asImageBitmap()
    }
    val app = Identity(pm.getApplicationLabel(context.applicationInfo).toString(), version,
        stringResource(R.string.fuyao_licenses), licenses, about, icon, context.packageName)
    val title = stringResource(R.string.fuyao_about)
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Material3 -> MaterialAbout(app, title, back)
        AppControlFamily.Miuix -> MiuixAbout(app, title, back)
        else -> FuyaoScaffold(topBar = { FuyaoTopAppBar(title, back = back) }) { padding ->
            Centered { FuyaoPage(padding = padding, safe = about.sections.all { it.safeToRecord }) { AboutContent(app) } }
        }
    }
}

/** Inline content already has a scroll owner. Do not attribute its version to the host package. */
@Composable
internal fun InlineAbout(name: String, version: String, license: String, onLicense: () -> Unit) {
    Column(Modifier.fillMaxWidth()) { AboutContent(Identity(name, version, license, onLicense)) }
}

@Composable
private fun Identity.Logo(size: Dp) {
    if (icon == null) AppSymbolIcon(AppSymbol.Info, null, Modifier.size(size))
    else Image(icon, null, Modifier.size(size))
}

@Composable
private fun AboutContent(app: Identity) {
    when (AppUiTheme.policy.controls) {
        AppControlFamily.Material3 -> FluidStatusCard(app)
        AppControlFamily.Mochi -> FuyaoSettingsGroup("") {
            ui.feice.mochi.list.MochiListRow(app.name, subtitle = app.about.description,
                leading = { app.Logo(40.dp) }, leadingSize = 40.dp,
                leadingStyle = ui.feice.mochi.list.MochiListLeadingStyle.Tile)
            FuyaoInfoRow(stringResource(R.string.fuyao_version), app.version)
        }
        AppControlFamily.Miuix -> MiuixIdentity(app, Modifier.padding(vertical = 24.dp)) { 0f }
        AppControlFamily.Material2 -> {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                app.Logo(72.dp)
                FuyaoText(app.name, style = AppUiTheme.textStyles.pageTitle, textAlign = TextAlign.Center)
                SelectionContainer { FuyaoText(app.version, color = AppUiTheme.palette.muted,
                    style = AppUiTheme.textStyles.body.copy(fontFamily = FontFamily.Monospace)) }
                app.about.description?.let { FuyaoText(it, textAlign = TextAlign.Center) }
            }
            FuyaoDivider()
        }
        AppControlFamily.Eclair, AppControlFamily.Holo, AppControlFamily.Lollipop -> {
            // The original rows supply era-specific icon slots, type, separators and padding.
            FuyaoPreference(app.name, summary = app.about.description, leading = { app.Logo(AppUiTheme.icons.heroSize) })
        }
    }
    AboutRows(app)
}

@Composable
private fun MaterialAbout(app: Identity, title: String, back: () -> Unit) {
    SettingsScaffold(title, back, safe = app.about.sections.all { it.safeToRecord }) { padding ->
        Centered {
            FuyaoLazyPage(padding = padding, safe = app.about.sections.all { it.safeToRecord }) {
                item { FluidStatusCard(app) }
                item { AboutRows(app) }
            }
        }
    }
}

@Composable
private fun FluidStatusCard(app: Identity) {
    val fluid = LocalAppearance.current.blur
    val base = MaterialTheme.colorScheme.primaryContainer
    ElevatedCard(
        modifier = Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 12.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (fluid) base.copy(alpha = .15f) else base,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        elevation = if (fluid) CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
            else CardDefaults.elevatedCardElevation(),
    ) {
        Box(Modifier.fillMaxWidth()) {
            if (fluid) AnimatedFluidBackground(base, Modifier.matchParentSize())
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                app.Logo(56.dp)
                Text(app.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                SelectionContainer {
                    Text(app.version, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center)
                }
                app.about.description?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun MiuixAbout(app: Identity, title: String, back: () -> Unit) {
    val list = rememberLazyListState()
    var height by remember { mutableIntStateOf(0) }
    val progress = remember(list) {
        {
            when {
                list.firstVisibleItemIndex > 0 -> 1f
                height == 0 -> 0f
                else -> (list.firstVisibleItemScrollOffset.toFloat() / height).coerceIn(0f, 1f)
            }
        }
    }
    SettingsScaffold(title, back, safe = app.about.sections.all { it.safeToRecord }) { padding ->
        MiuixAboutBackground(progress)
        Centered {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val room = (maxHeight - padding.calculateTopPadding() - padding.calculateBottomPadding())
                    .coerceAtLeast(0.dp)
                val short = room < 440.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
                val pin = !short && LocalAppMotionEnabled.current && height <= with(LocalDensity.current) { room.roundToPx() }
                FuyaoLazyPage(state = list, padding = padding, safe = app.about.sections.all { it.safeToRecord }) {
                    item {
                        MiuixIdentity(app, Modifier.onSizeChanged { height = it.height }
                            .graphicsLayer { if (pin) translationY = list.firstVisibleItemScrollOffset.toFloat() }
                            .padding(top = if (short) 12.dp else 92.dp, bottom = if (short) 24.dp else 126.dp),
                            if (pin) progress else ({ 0f }))
                    }
                    item {
                        Column(Modifier.heightIn(min = room)) { AboutRows(app) }
                    }
                }
            }
        }
    }
}

private fun Modifier.fadeIdentity(start: Float, progress: () -> Float) = graphicsLayer {
    val fraction = ((progress() - start) / .15f).coerceIn(0f, 1f)
    alpha = 1f - fraction
    scaleX = 1f - fraction * .05f
    scaleY = scaleX
}

@Composable
private fun MiuixIdentity(app: Identity, modifier: Modifier, progress: () -> Float) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(88.dp).fadeIdentity(.35f, progress), contentAlignment = Alignment.Center) {
            app.Logo(80.dp)
        }
        val colors = MiuixTheme.colorScheme
        top.yukonga.miuix.kmp.basic.Text(
            app.name, Modifier.padding(top = 12.dp, bottom = 5.dp).fadeIdentity(.20f, progress),
            color = colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 35.sp, textAlign = TextAlign.Center,
        )
        Column(Modifier.fadeIdentity(.05f, progress), horizontalAlignment = Alignment.CenterHorizontally) {
            SelectionContainer {
                top.yukonga.miuix.kmp.basic.Text(app.version, color = colors.onSurfaceVariantSummary,
                    fontFamily = FontFamily.Monospace, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            app.about.description?.let {
                top.yukonga.miuix.kmp.basic.Text(it, Modifier.padding(top = 4.dp), fontSize = 14.sp,
                    color = colors.onSurface, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun AboutRows(app: Identity) {
    val open = rememberProjectLink()
    val actions = app.about.actions + AppAction(app.license, AppSymbol.Info,
        Icons.AutoMirrored.Outlined.Article, run = app.openLicense)
    AppInformation(app, actions)
    val details = app.about
    Sections(listOf(
        AppSection(stringResource(R.string.fuyao_features), details.features),
        AppSection(stringResource(R.string.fuyao_usage), details.usage),
    ) + details.sections, open)
    // Inline component previews must never display Catalog's actual build.
    if (app.packageName != null) BuildInformation(details, open)
}

@Composable
private fun AppInformation(app: Identity, actions: List<AppAction>) {
    val title = stringResource(R.string.fuyao_about_info)
    val family = AppUiTheme.policy.controls
    val author = app.about.author
    val summary = if (app.packageName != null) stringResource(R.string.fuyao_license_summary) else null
    if (family == AppControlFamily.Material3) {
        val colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)
        val facts = listOfNotNull(
            author?.let { Triple(stringResource(R.string.fuyao_author), it, Icons.Outlined.Person) },
            app.packageName?.let { Triple(stringResource(R.string.fuyao_package), it, Icons.Outlined.Code) },
        )
        val size = facts.size + actions.size
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            Text(title, Modifier.padding(start = 16.dp, top = 8.dp, bottom = 16.dp).semantics { heading() },
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            facts.forEachIndexed { index, (name, value, icon) ->
                SegmentedListItem(
                    shapes = ListItemDefaults.segmentedShapes(index, size), colors = colors,
                    leadingContent = { Icon(icon, null) },
                    supportingContent = {
                        SelectionContainer {
                            Text(value, style = MaterialTheme.typography.bodyMedium,
                                fontFamily = if (value == app.packageName) FontFamily.Monospace else null)
                        }
                    },
                ) { Text(name, style = MaterialTheme.typography.titleMedium) }
            }
            actions.forEachIndexed { index, action ->
                ActionHandler(action) { enabled, click ->
                    val subtitle = action.busy ?: summary.takeIf { index == actions.lastIndex }
                    SegmentedListItem(
                        onClick = click, enabled = enabled, colors = colors,
                        shapes = ListItemDefaults.segmentedShapes(index + facts.size, size),
                        leadingContent = { Icon(action.image ?: AppSymbolVector(action.icon), null) },
                        supportingContent = subtitle?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
                        trailingContent = { FuyaoRowAffordance(true) },
                    ) { Text(action.label, style = MaterialTheme.typography.titleMedium) }
                }
            }
        }
        return
    }
    FuyaoSettingsGroup(title) {
        if (AppUiTheme.policy.continuousLists) {
            Box(Modifier.appListDivider()) { FuyaoInfoRow(stringResource(R.string.fuyao_version), app.version) }
        }
        author?.let { FuyaoPreference(stringResource(R.string.fuyao_author), summary = it,
            leading = preferenceLeading(Icons.Outlined.Person)) }
        app.packageName?.let {
            Box(Modifier.appListDivider()) { InfoRow(stringResource(R.string.fuyao_package), it, Icons.Outlined.Code) }
        }
        actions.forEachIndexed { index, action ->
            ActionHandler(action) { enabled, click ->
                val subtitle = action.busy ?: summary.takeIf { index == actions.lastIndex }
                if (family == AppControlFamily.Mochi) {
                    FuyaoListRow(action.label, subtitle, click, enabled,
                        materialIcon = action.image ?: AppSymbolVector(action.icon))
                } else if (family == AppControlFamily.Miuix) {
                    ArrowPreference(title = action.label, summary = subtitle, enabled = enabled, onClick = click,
                        startAction = preferenceLeading(action.image ?: AppSymbolVector(action.icon), enabled))
                } else {
                    val modifier = if (enabled) Modifier else Modifier.alpha(.5f).semantics { disabled() }
                    FuyaoPreference(action.label, modifier, subtitle, onClick = click.takeIf { enabled })
                }
            }
        }
    }
}

@Composable
private fun BuildInformation(about: About, open: (String) -> Unit) {
    val context = LocalContext.current
    val build = installedBuildNumber()
    val revision = stringResource(R.string.fuyao_build_revision)
    val epoch = stringResource(R.string.fuyao_build_epoch).toLongOrNull()
    val locale = LocalConfiguration.current.locales[0]
    val builtAt = remember(epoch, locale) {
        epoch?.let { DateFormat.getDateTimeInstance(DateFormat.DEFAULT, DateFormat.DEFAULT, locale).format(Date(it)) }
    }
    val rows = buildList {
        build?.let {
            add(AppRow.Info("fuyao.versionName", stringResource(R.string.fuyao_build_name), it, true))
        }
        val app = context.applicationInfo
        add(AppRow.Info("fuyao.sdk", stringResource(R.string.fuyao_sdk),
            "API ${app.minSdkVersion} / ${app.targetSdkVersion}", true))
        if (revision.isNotBlank()) {
            add(AppRow.Info("fuyao.commit", stringResource(R.string.fuyao_build_git_hash), revision, true))
        }
        if (builtAt != null) {
            add(AppRow.Info("fuyao.time", stringResource(R.string.fuyao_build_time), builtAt, true))
        }
        addAll(about.buildInfo)
    }
    Sections(listOf(AppSection(stringResource(R.string.fuyao_build_info), rows)), open)
}
