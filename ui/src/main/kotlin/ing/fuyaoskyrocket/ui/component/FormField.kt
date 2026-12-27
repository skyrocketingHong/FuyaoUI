package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics

/** Controlled forms keep their validation, focus order and uncommitted input in the host. */
@Composable
fun FuyaoFormField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier,
    label: String = "", enabled: Boolean = true, maxLines: Int = 1, isError: Boolean = false,
    supportingText: String? = null, placeholder: String? = null, suffix: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val field = if (isError && supportingText != null) modifier.semantics { error(supportingText) } else modifier
    skin.renderFormField(value, onValueChange, field, label, enabled, maxLines, isError, supportingText, placeholder, suffix, keyboardOptions, keyboardActions, trailingIcon)
}
