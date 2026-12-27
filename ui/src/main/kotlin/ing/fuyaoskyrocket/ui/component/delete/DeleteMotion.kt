package ing.fuyaoskyrocket.ui.component.delete

import android.content.SharedPreferences
import android.os.Build
import androidx.compose.runtime.compositionLocalOf

internal enum class Exit(val millis: Int, val close: Int) {
    Burn(2000, 900), Plume(1400, 720), Blocks(1500, 240), Peel(1200, 640), Off(0, 0), Fade(220, 0);
    val fire get() = this == Burn || this == Plume
}

internal enum class Ink { Mixed, Theme, Fixed }

internal data class DeleteMotion(
    val exit: Exit = Exit.Blocks, val ink: Ink = Ink.Mixed, val neighbors: Boolean = true, val heat: Boolean = true,
) {
    fun resolve(hardware: Boolean, reduced: Boolean, count: Int, api: Int = Build.VERSION.SDK_INT): Exit = when {
        exit == Exit.Off -> Exit.Off
        count >= 3 || reduced || !hardware || (exit.fire && api < 33) -> Exit.Fade
        else -> exit
    }

    companion object {
        const val Style = "delete.style"
        const val Color = "delete.color"
        const val Link = "delete.link"
        const val Heat = "delete.heat"
        fun read(store: SharedPreferences) = DeleteMotion(
            Exit.entries.firstOrNull { it != Exit.Fade && it.name == store.getString(Style, null) } ?: Exit.Blocks,
            Ink.entries.firstOrNull { it.name == store.getString(Color, null) } ?: Ink.Mixed,
            store.getBoolean(Link, true), store.getBoolean(Heat, true),
        )
    }
}

internal val LocalDeleteMotion = compositionLocalOf { DeleteMotion() }
