package ing.fuyaoskyrocket.ui.app

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppUiTheme
import ing.fuyaoskyrocket.ui.R
import ing.fuyaoskyrocket.ui.FuyaoStyle
import ing.fuyaoskyrocket.ui.component.*
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rememberProjectLink(): (String) -> Unit {
    val handler = LocalUriHandler.current
    val context = LocalContext.current
    val error = stringResource(R.string.fuyao_open_link_error)
    return remember(context, handler, error) {
        { url ->
            try {
                val uri = Uri.parse(url)
                require(uri.scheme == "https" && !uri.host.isNullOrBlank())
                handler.openUri(url)
            } catch (_: IllegalArgumentException) {
                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
            } catch (_: SecurityException) {
                Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
            }
        }
    }
}

internal fun notices(about: About) = (about.licenses + listOf(
    License("FuyaoUI", "NOTICE", "fuyaoui/NOTICE"),
    License("Fuyao Locale", "AGPL-3.0-only", "fuyaoui/FuyaoLocale-AGPL-3.0.txt"),
    License("Fcitx5 for Android", "LGPL-2.1-or-later", "fuyaoui/Fcitx5-LGPL-2.1-or-later.txt"),
    License("Fuyao Locale", "NOTICE", "fuyaoui/FuyaoLocale-NOTICE"),
    License("AndroidX, AOSP, LibChecker, Kyant", "Apache-2.0", "fuyaoui/Apache-2.0.txt"),
    License("Mochi Compose", "Apache-2.0", "fuyaoui/Apache-2.0.txt"),
    License("Mochi Compose", "NOTICE", "fuyaoui/Mochi-THIRD-PARTY-NOTICES.md"),
    License("Cresto", "NOTICE", "fuyaoui/Cresto-NOTICE"),
    License("MaterialKolor", "MIT", "fuyaoui/MaterialKolor-LICENSE"),
    License("Material Color Utilities", "Apache-2.0", "fuyaoui/MaterialColorUtilities-LICENSE"),
    License("InstallerX Revived", "GPL-3.0-only", "fuyaoui/InstallerX-Revived-GPL-3.0.txt"),
)).distinctBy { it.asset }

@Composable
internal fun Licenses(about: About, back: () -> Unit, read: (License) -> Unit) {
    val directory = rememberSaveable(saver = DirectoryState.Saver) { DirectoryState() }
    val list = rememberLazyListState()
    val title = stringResource(R.string.fuyao_licenses)
    val projects = stringResource(R.string.fuyao_credits)
    val source = stringResource(R.string.fuyao_project_source)
    val credits = remember(about.projectUrl, about.credits, source) {
        buildList {
            about.projectUrl?.let { add(Credit(source, it, it)) }
            addAll(about.credits)
            // The references travel with the renderer. Keep host descriptions for shared URLs.
            for (repo in listOf("LibChecker/LibChecker", "wxxsfxyzm/InstallerX-Revived",
                "feice11/mochi-compose", "Kyant0/AndroidLiquidGlass", "compose-miuix-ui/miuix", "NextAlone/Nagram",
                "concord-net/FlClash", "chen08209/prism_ui")) {
                val name = if (repo == "compose-miuix-ui/miuix") "Miuix" else repo.substringAfter('/')
                add(Credit(name, repo, "https://github.com/$repo"))
            }
        }.distinctBy { it.url ?: it.name }
    }
    val bundled = remember(about.licenses) { notices(about) }
    val loader by rememberUpdatedState(about.loadLibraries)
    var retry by remember { mutableIntStateOf(0) }
    val result by produceState<Result<List<LibraryNotice>>?>(null, retry, loader != null) {
        value = null
        val load = loader
        value = try {
            Result.success(if (load == null) emptyList() else withContext(Dispatchers.IO) { load() })
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    val open = rememberProjectLink()
    val notices = stringResource(R.string.fuyao_notices)
    val hint = stringResource(R.string.fuyao_search_licenses)
    val failed = stringResource(R.string.fuyao_library_error)
    val again = stringResource(R.string.fuyao_library_retry)
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val libraries = result?.getOrNull().orEmpty()
    var selectedCredit by rememberSaveable { mutableStateOf<String?>(null) }
    val body = remember(bundled, result, notices, hint, failed, again, credits, projects) {
        val entries = buildList {
            if (result?.isFailure == true) add(AppEntry("retry", again, summary = failed))
            credits.forEachIndexed { index, entry ->
                add(AppEntry("credit:$index", entry.name, projects, entry.description, entry.url.orEmpty()))
            }
            libraries.forEachIndexed { index, lib ->
                val summary = listOfNotNull(lib.version?.takeIf(String::isNotBlank),
                    lib.licenses.keys.joinToString().takeIf(String::isNotEmpty)).joinToString("\n")
                add(AppEntry("lib:$index", lib.name, lib.group, summary,
                    enabled = lib.licenses.values.any { !it.isNullOrBlank() }))
            }
            bundled.forEachIndexed { index, file ->
                add(AppEntry("asset:$index", file.name, notices, file.source))
            }
        }
        val groups = entries.map { it.group }.filter(String::isNotBlank).distinct()
        val filters = if (groups.size <= 1) emptyList() else groups.mapIndexed { index, group ->
            AppFilter("group:$index", group) { it.group == group }
        }
        PageBody.Directory(entries, searchHint = hint, filters = filters)
    }
    val close: () -> Unit = { if (directory.query.isNotEmpty()) directory.query = "" else back() }
    FuyaoBackHandler(directory.query.isNotEmpty(), close)
    SettingsScaffold(title, close) { padding ->
        if (result == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = androidx.compose.ui.Alignment.Center) {
                FuyaoCircularProgress()
            }
        } else Directory(body, directory, list, padding) { id ->
            when {
                id == "retry" -> retry++
                id.startsWith("credit:") -> {
                    val credit = credits[id.substringAfter(':').toInt()]
                    if (credit.url != null) open(credit.url) else selectedCredit = credit.name
                }
                id.startsWith("asset:") -> read(bundled[id.substringAfter(':').toInt()])
                else -> {
                    val lib = libraries[id.substringAfter(':').toInt()]
                    val link = lib.licenses.values.singleOrNull()
                    if (!link.isNullOrBlank()) open(link) else chosen = lib.name
                }
            }
        }
    }
    credits.firstOrNull { it.name == selectedCredit }?.let { credit ->
        FuyaoDialog(show = true, title = credit.name, onDismissRequest = { selectedCredit = null }) {
            SelectionContainer(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                FuyaoText(credit.description)
            }
            FuyaoTextButton(stringResource(android.R.string.ok), { selectedCredit = null }, Modifier.fillMaxWidth())
        }
    }
    val item = libraries.firstOrNull { it.name == chosen }
    if (item != null) {
        FuyaoDialog(show = true, title = item.name, onDismissRequest = { chosen = null }) {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                item.licenses.forEach { (name, url) ->
                    if (url.isNullOrBlank()) FuyaoPreference(name)
                    else FuyaoNavigationPreference(name, { chosen = null; open(url) })
                }
            }
            FuyaoTextButton(stringResource(android.R.string.cancel), { chosen = null }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun LicenseText(file: License, back: () -> Unit) {
    val assets = LocalContext.current.assets
    val error = stringResource(R.string.fuyao_license_error)
    // Long upstream notice bundles can exceed a single Android text layout.
    val blocks by produceState<List<String>?>(null, file.asset, assets) {
        value = withContext(Dispatchers.IO) {
            try {
                val lines = assets.open(file.asset).bufferedReader().use { it.readLines() }
                lines.chunked(32).map { it.joinToString("\n") }
            } catch (_: IOException) { listOf(error) }
        }
    }
    SettingsScaffold(file.name, back) { padding ->
        Centered {
            val inset = AppUiTheme.spacing.paneOuterInset + AppUiTheme.spacing.contentInset
            val type = AppUiTheme.textStyles.body.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
            FuyaoLazyPage(padding = padding) {
                item { FuyaoSectionHeading(file.source, Modifier.padding(horizontal = AppUiTheme.spacing.paneOuterInset)) }
                val loaded = blocks
                if (loaded == null) item { FuyaoCircularProgress(Modifier.padding(inset)) }
                else items(loaded) { block ->
                    SelectionContainer(Modifier.fillMaxWidth().padding(horizontal = inset)) {
                        FuyaoText(block, style = type)
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
