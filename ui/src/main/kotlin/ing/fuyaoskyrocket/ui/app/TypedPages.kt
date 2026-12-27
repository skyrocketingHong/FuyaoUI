// SPDX-License-Identifier: GPL-3.0-only
package ing.fuyaoskyrocket.ui.app

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlin.reflect.KClass

/** Keep Navigation's typed arguments and saved state inside the shared page transition. */
fun <T : Any> NavGraphBuilder.fuyaoPage(
    route: KClass<T>,
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable(route) { entry -> PageContent(entry, content) }
}
