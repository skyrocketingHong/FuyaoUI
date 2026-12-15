package ing.fuyaoskyrocket.ui.app

import org.junit.Assert.*
import org.junit.Test

class AppSpecTest {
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

    @Test fun customViewsNeverBecomeImplicitBackdropSources() {
        val section = AppSection("Media", listOf(AppRow.Custom("video") {}))
        assertFalse(PageBody.Form(listOf(section)).safeToRecord)
        assertFalse(PageBody.Tabs(listOf(section)).safeToRecord)
        assertFalse(PageBody.Workspace {}.safeToRecord)
        assertTrue(PageBody.Form(listOf(AppSection("Info", listOf(AppRow.Info("a", "A", "B"))))).safeToRecord)
    }
}
