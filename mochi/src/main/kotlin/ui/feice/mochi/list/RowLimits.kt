package ui.feice.mochi.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/** Applies only to the row's title glyphs. Never include the subtitle, chevron or touch target. */
val LocalRowTitleModifier = compositionLocalOf<Modifier> { Modifier }
internal val LocalRowTitleLines = compositionLocalOf { Int.MAX_VALUE }
internal val LocalRowSummaryLines = compositionLocalOf { Int.MAX_VALUE }

@Composable
fun MochiRowLimits(title: Int, summary: Int, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalRowTitleLines provides title, LocalRowSummaryLines provides summary, content = content,
    )
}
