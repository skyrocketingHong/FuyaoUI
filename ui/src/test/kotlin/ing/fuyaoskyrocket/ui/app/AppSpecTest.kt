package ing.fuyaoskyrocket.ui.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Info
import org.junit.Assert.*
import org.junit.Test

class AppSpecTest {
    @Test fun displaysTheInstalledBuildAlongsideTheProductVersion() {
        assertEquals("27 (1A9123)", formatAppVersion("27", "1A9123"))
        assertEquals("27.1 (1B3)", formatAppVersion("27.1", "1B3"))
        assertEquals("1A9", formatAppVersion(null, "1A9"))
        assertEquals("27.1", formatAppVersion("27.1", "27.1"))
        assertEquals("27 (1A9)", formatAppVersion("27 (1A9)", "1A9"))
    }

    private fun page(id: String) = AppPage(id, "Page", PageBody.Form(emptyList()))

    @Test fun singleWorkspaceDoesNotGetAPrimaryBar() {
        assertFalse(AppSpec(listOf(page("editor"))).hasPrimaryNavigation)
        assertTrue(AppSpec(listOf(page("editor"), page("history"))).hasPrimaryNavigation)
        assertThrows(IllegalArgumentException::class.java) { AppSpec(listOf(page("x"), page("x"))) }
        assertThrows(IllegalArgumentException::class.java) { AppSpec(emptyList()) }
    }

    @Test fun directoryUsesStableIdsAndCombinesQueryWithFilter() {
        val entries = listOf(AppEntry("a", "Audio", keywords = "wave"), AppEntry("b", "Video"))
        val directory = PageBody.Directory(entries, filters = listOf(AppFilter("media", "Audio") { it.id == "a" }))
        assertEquals(listOf("a"), directory.filtered(" WAVE ", "media").map { it.id })
        assertTrue(directory.filtered("video", "media").isEmpty())
        assertEquals(entries, directory.filtered("", "removed-filter"))
        assertThrows(IllegalArgumentException::class.java) { PageBody.Directory(entries + entries) }
    }

    @Test fun optionalIconsKeepPreviousPositionalCallsAndRowIds() {
        val icon = Icons.TwoTone.Info
        val calls = mutableListOf<Boolean>()
        val submit: (Boolean) -> Unit = { calls.add(it) }
        val existing = AppRow.Toggle("logging", "Log", false, null, true, submit)
        val enriched = AppRow.Toggle("logging", "Log", false, materialIcon = icon, change = submit)
        assertEquals(existing.id, enriched.id)
        assertNull(existing.materialIcon)
        assertSame(icon, enriched.materialIcon)
        enriched.change(true)
        assertEquals(listOf(true), calls)
        val entry = AppEntry("logging", "Log", materialIcon = icon)
        assertSame(icon, PageBody.Directory(listOf(entry)).filtered("log", "").single().materialIcon)
    }

    @Test fun customViewsNeverBecomeImplicitBackdropSources() {
        val section = AppSection("Media", listOf(AppRow.Custom("video") {}))
        assertFalse(PageBody.Form(listOf(section)).safeToRecord)
        assertFalse(PageBody.Tabs(listOf(section)).safeToRecord)
        assertFalse(PageBody.Workspace {}.safeToRecord)
        assertTrue(PageBody.Form(listOf(AppSection("Info", listOf(AppRow.Info("a", "A", "B"))))).safeToRecord)
    }
}
