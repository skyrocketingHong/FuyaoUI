// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2023-2026 iamr0s, InstallerX Revived contributors
// Adapted from InstallerX-Revived f1750a1c AboutPage, StatusCard, FluidStatusCard
// and MiuixAboutPage. Host metadata and callbacks replace installer services.
package ing.fuyaoskyrocket.ui.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.toBitmap
import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.component.*
import java.text.DateFormat
import java.util.Date

internal class Identity(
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
    skin.AboutPage(app, title, back)
}

/** Inline content already has a scroll owner. Do not attribute its version to the host package. */
@Composable
internal fun InlineAbout(name: String, version: String, license: String, onLicense: () -> Unit) {
    Column(Modifier.fillMaxWidth()) { AboutContent(Identity(name, version, license, onLicense)) }
}

@Composable
internal fun Identity.Logo(size: Dp) {
    if (icon == null) AppSymbolIcon(AppSymbol.Info, null, Modifier.size(size))
    else Image(icon, null, Modifier.size(size))
}

@Composable
internal fun AboutContent(app: Identity) {
    skin.IdentityHeader(app)
    AboutRows(app)
}

@Composable
internal fun AboutRows(app: Identity) {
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

    val author = app.about.author
    val summary = if (app.packageName != null) stringResource(R.string.fuyao_license_summary) else null
    skin.AboutInformation(app, actions, title, author, summary)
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
