@file:OptIn(ExperimentalVersionOverloading::class)

package ing.fuyaoskyrocket.ui.app

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import ing.fuyaoskyrocket.ui.AppIconOption
import ing.fuyaoskyrocket.ui.FuyaoStyle
import ing.fuyaoskyrocket.ui.component.AppPreferenceOption
import ing.fuyaoskyrocket.ui.component.AppSymbol

/** Only application data and events belong here. Keep callbacks free of rendering side effects. */
class AppSpec(
    val pages: List<AppPage>,
    val settings: List<AppSection> = emptyList(),
    val about: About = About(),
    val detail: (String) -> AppPage? = { null },
    @param:IntroducedAt("27.0.1") val appIcons: List<AppIconOption> = emptyList(),
) {
    val hasPrimaryNavigation get() = pages.size > 1

    init {
        require(pages.isNotEmpty() && pages.map { it.id }.distinct().size == pages.size) {
            "Supply at least one page and unique top-level IDs"
        }
    }
}

class About(
    val description: String? = null,
    val author: String? = null,
    val actions: List<AppAction> = emptyList(),
    val licenses: List<License> = emptyList(),
    @param:IntroducedAt("27.0.0") val version: String? = null,
    @param:IntroducedAt("27.0.0") val projectUrl: String? = null,
    /** Additional content below the identity. Links in this context are HTTPS project links. */
    @param:IntroducedAt("27.0.0") val sections: List<AppSection> = emptyList(),
    /** Read bundled metadata on the IO dispatcher only when the license directory is opened. */
    @param:IntroducedAt("27.0.0") val loadLibraries: (() -> List<LibraryNotice>)? = null,
    /** The host supplies facts. FuyaoUI owns headings, placement and package metadata. */
    @param:IntroducedAt("27.0.1") val features: List<AppRow.Info> = emptyList(),
    @param:IntroducedAt("27.0.1") val usage: List<AppRow.Info> = emptyList(),
    @param:IntroducedAt("27.0.1") val buildInfo: List<AppRow.Info> = emptyList(),
    @param:IntroducedAt("27.0.1") val credits: List<Credit> = emptyList(),
)

/** Acknowledgements stay searchable even when a project has no online resource. */
data class Credit(val name: String, val description: String, val url: String? = null)

/** An artifact can have multiple SPDX licenses. A missing URL keeps its attribution visible. */
data class LibraryNotice(
    val name: String, val group: String, val version: String? = null,
    val licenses: Map<String, String?> = emptyMap(),
)

data class License(val name: String, val source: String, val asset: String)

class AppAction(
    val label: String,
    val icon: AppSymbol = AppSymbol.Check,
    val image: ImageVector? = null,
    val enabled: Boolean = true,
    val confirmation: String? = null,
    val busy: String? = null,
    val run: () -> Unit,
)

class AppPage(
    val id: String,
    val title: String,
    val body: PageBody,
    val icon: ImageVector? = null,
    @param:DrawableRes val classicIcon: Int? = null,
    val actions: List<AppAction> = emptyList(),
    /** When present, leaving via Back or a tab asks before discarding the host's draft. */
    val discard: AppAction? = null,
) {
    init { require(id.isNotBlank()) }
}

sealed interface PageBody {
    /** Comparison is local to each preview. Read-only details stay in the host theme. */
    class Form(
        val sections: List<AppSection>,
        val compareStyles: Boolean = false,
        @param:IntroducedAt("27.0.0") val details: ((FuyaoStyle) -> List<AppRow.Info>)? = null,
    ) : PageBody
    class Directory(
        val entries: List<AppEntry>,
        val searchHint: String? = null,
        val filters: List<AppFilter> = emptyList(),
        val selectable: Boolean = false,
        val batchAction: ((Set<String>) -> AppAction)? = null,
    ) : PageBody {
        init {
            require(entries.all { it.id.isNotBlank() } && entries.map { it.id }.distinct().size == entries.size)
            require(filters.all { it.id.isNotBlank() } && filters.map { it.id }.distinct().size == filters.size)
        }
    }
    class Tabs(val panels: List<AppSection>) : PageBody {
        init { require(panels.isNotEmpty()) }
    }
    data class Loading(val message: String) : PageBody
    data class Empty(val message: String, val action: AppAction) : PageBody
    data class Error(val message: String, val retry: AppAction) : PageBody

    /** Unrecorded media or application work area. A compact title keeps fixed sampling
     * geometry when a nested results list scrolls. Retain the original constructor. */
    class Workspace(val compactTitle: Boolean, val content: @Composable (PaddingValues) -> Unit) : PageBody {
        constructor(content: @Composable (PaddingValues) -> Unit) : this(false, content)
    }
}

data class AppEntry(
    val id: String,
    val title: String,
    val group: String = "",
    val summary: String? = null,
    val keywords: String = "",
    val enabled: Boolean = true,
    @param:IntroducedAt("27.0.0") val materialIcon: ImageVector? = null,
)

class AppFilter(val id: String, val label: String, val matches: (AppEntry) -> Boolean)

class AppSection(
    val title: String,
    val rows: List<AppRow>,
    val collapsible: Boolean = false,
) {
    init { require(rows.map { it.id }.distinct().size == rows.size) }
}

sealed class AppRow(val id: String) {
    init { require(id.isNotBlank()) }

    // Keep the positional callback constructors for existing callers. Supplying a
    // Material glyph is optional and never changes a row's identity or callback.
    class Toggle(
        id: String, val title: String, val checked: Boolean, val summary: String? = null,
        val enabled: Boolean = true, val materialIcon: ImageVector?, val change: (Boolean) -> Unit,
    ) : AppRow(id) {
        constructor(id: String, title: String, checked: Boolean, summary: String? = null,
                    enabled: Boolean = true, change: (Boolean) -> Unit) :
            this(id, title, checked, summary, enabled, null, change)
    }
    class Choice(
        id: String, val title: String, val selected: String, val options: List<AppPreferenceOption<String>>,
        val materialIcon: ImageVector?, val change: (String) -> Unit,
    ) : AppRow(id) {
        constructor(id: String, title: String, selected: String, options: List<AppPreferenceOption<String>>,
                    change: (String) -> Unit) : this(id, title, selected, options, null, change)
    }
    class Check(id: String, val title: String, val checked: Boolean, val materialIcon: ImageVector?,
                val change: (Boolean) -> Unit) : AppRow(id) {
        constructor(id: String, title: String, checked: Boolean, change: (Boolean) -> Unit) :
            this(id, title, checked, null, change)
    }
    class Radio(id: String, val title: String, val selected: Boolean, val materialIcon: ImageVector?,
                val choose: () -> Unit) : AppRow(id) {
        constructor(id: String, title: String, selected: Boolean, choose: () -> Unit) :
            this(id, title, selected, null, choose)
    }
    class Field(id: String, val title: String, val value: String, val error: String? = null,
                val materialIcon: ImageVector?, val change: (String) -> Unit) : AppRow(id) {
        constructor(id: String, title: String, value: String, error: String? = null, change: (String) -> Unit) :
            this(id, title, value, error, null, change)
    }
    class Slider(id: String, val title: String, val fraction: Float, val materialIcon: ImageVector?,
                 val change: (Float) -> Unit) : AppRow(id) {
        constructor(id: String, title: String, fraction: Float, change: (Float) -> Unit) :
            this(id, title, fraction, null, change)
    }
    class Info(id: String, val title: String, val value: String, val technical: Boolean = false,
               @param:IntroducedAt("27.0.0") val materialIcon: ImageVector? = null) : AppRow(id)
    class Link(id: String, val title: String, val target: String, val summary: String? = null,
               @param:IntroducedAt("27.0.0") val materialIcon: ImageVector? = null) : AppRow(id)
    class Button(id: String, val action: AppAction) : AppRow(id)
    /** Excluded by default. Only opt in for ordinary SDR controls, never a media viewport. */
    class Custom(id: String, val safeUi: Boolean = false, val content: @Composable () -> Unit) : AppRow(id)
}

internal fun PageBody.Directory.filtered(query: String, filter: String): List<AppEntry> {
    val predicate = filters.firstOrNull { it.id == filter }
    val term = query.trim()
    return entries.filter { entry ->
        (term.isEmpty() || entry.title.contains(term, true) || entry.id.contains(term, true) ||
            entry.group.contains(term, true) || entry.summary?.contains(term, true) == true ||
            entry.keywords.contains(term, true)) && (predicate == null || predicate.matches(entry))
    }
}

internal val PageBody.safeToRecord: Boolean
    get() = when (this) {
        is PageBody.Workspace -> false
        is PageBody.Form -> sections.all { it.safeToRecord }
        is PageBody.Tabs -> panels.all { it.safeToRecord }
        else -> true
    }

internal val AppSection.safeToRecord: Boolean
    get() = rows.none { it is AppRow.Custom && !it.safeUi }
