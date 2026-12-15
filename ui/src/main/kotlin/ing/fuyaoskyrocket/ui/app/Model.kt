package ing.fuyaoskyrocket.ui.app

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import ing.fuyaoskyrocket.ui.component.AppPreferenceOption
import ing.fuyaoskyrocket.ui.component.AppSymbol

/** Only application data and events belong here. Keep callbacks free of rendering side effects. */
class AppSpec(
    val pages: List<AppPage>,
    val settings: List<AppSection> = emptyList(),
    val about: About = About(),
    val detail: (String) -> AppPage? = { null },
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
    class Form(val sections: List<AppSection>, val compareStyles: Boolean = false) : PageBody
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

    /** Unrecorded extension point for media, native surfaces and application-only tools. */
    class Workspace(val content: @Composable (PaddingValues) -> Unit) : PageBody
}

data class AppEntry(
    val id: String,
    val title: String,
    val group: String = "",
    val summary: String? = null,
    val keywords: String = "",
    val enabled: Boolean = true,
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

    class Toggle(id: String, val title: String, val checked: Boolean, val summary: String? = null,
                 val enabled: Boolean = true, val change: (Boolean) -> Unit) : AppRow(id)
    class Choice(id: String, val title: String, val selected: String,
                 val options: List<AppPreferenceOption<String>>, val change: (String) -> Unit) : AppRow(id)
    class Check(id: String, val title: String, val checked: Boolean, val change: (Boolean) -> Unit) : AppRow(id)
    class Radio(id: String, val title: String, val selected: Boolean, val choose: () -> Unit) : AppRow(id)
    class Field(id: String, val title: String, val value: String, val error: String? = null,
                val change: (String) -> Unit) : AppRow(id)
    class Slider(id: String, val title: String, val fraction: Float, val change: (Float) -> Unit) : AppRow(id)
    class Info(id: String, val title: String, val value: String, val technical: Boolean = false) : AppRow(id)
    class Link(id: String, val title: String, val target: String, val summary: String? = null) : AppRow(id)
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
