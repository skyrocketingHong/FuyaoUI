package ing.fuyaoskyrocket.ui.component

import ing.fuyaoskyrocket.ui.*
import ing.fuyaoskyrocket.ui.R
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import top.yukonga.miuix.kmp.basic.IconButton as MiIconButton

@Composable
internal fun MiuixBackButton(back: () -> Unit) {
    val glass = toolbarLens()
    MiIconButton(onClick = back, modifier = Modifier.size(48.dp), backgroundColor = Color.Transparent) {
        Box(Modifier.size(44.dp).then(glass ?: Modifier), contentAlignment = androidx.compose.ui.Alignment.Center) {
            AppSymbolIcon(AppSymbol.Back, stringResource(R.string.fuyao_back), Modifier.size(24.dp))
        }
    }
}
