package ing.fuyaoskyrocket.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ing.fuyaoskyrocket.ui.AppControlFamily
import ing.fuyaoskyrocket.ui.AppUiTheme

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
    val family = AppUiTheme.policy.controls
    val field = if (isError && supportingText != null) modifier.semantics { error(supportingText) } else modifier
    val single = maxLines == 1
    val hint = if (label.isBlank()) placeholder.orEmpty() else label
    if (family == AppControlFamily.Material3) {
        androidx.compose.material3.OutlinedTextField(
            value, onValueChange, field, enabled = enabled, singleLine = single, maxLines = maxLines,
            keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, isError = isError,
            label = label.takeIf(String::isNotBlank)?.let { { androidx.compose.material3.Text(it) } },
            placeholder = placeholder?.let { { androidx.compose.material3.Text(it) } },
            suffix = suffix?.let { { androidx.compose.material3.Text(it) } },
            supportingText = supportingText?.let { { androidx.compose.material3.Text(it) } },
            trailingIcon = trailingIcon,
        )
        return
    }
    val title = if (suffix == null) hint else "$hint ($suffix)"
    val palette = AppUiTheme.palette
    Column(field) {
        when (family) {
            AppControlFamily.Mochi -> {
                if (label.isNotBlank()) FuyaoText(title, style = AppUiTheme.textStyles.label)
                ui.feice.mochi.basic.MochiTextField(value, onValueChange,
                    Modifier.fillMaxWidth().semantics { contentDescription = hint }, enabled = enabled,
                    placeholder = placeholder ?: hint, singleLine = single, maxLines = maxLines,
                    error = if (isError) supportingText.orEmpty() else null,
                    keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
                    trailing = trailingIcon)
            }
            AppControlFamily.Miuix -> top.yukonga.miuix.kmp.basic.TextField(
                value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(), enabled = enabled,
                label = title, useLabelAsPlaceholder = label.isBlank(), singleLine = single, maxLines = maxLines,
                keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, trailingIcon = trailingIcon,
            )
            AppControlFamily.Material2 -> androidx.compose.material.OutlinedTextField(
                value, onValueChange, Modifier.fillMaxWidth(), enabled = enabled, singleLine = single, maxLines = maxLines,
                keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, isError = isError,
                label = label.takeIf(String::isNotBlank)?.let { { androidx.compose.material.Text(title) } },
                placeholder = placeholder?.let { { androidx.compose.material.Text(it) } }, trailingIcon = trailingIcon,
            )
            else -> {
                if (label.isNotBlank()) FuyaoText(title, style = AppUiTheme.textStyles.label, color = palette.muted)
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(value, onValueChange, Modifier.weight(1f).semantics { contentDescription = hint },
                        enabled = enabled, singleLine = single, maxLines = maxLines,
                        textStyle = AppUiTheme.textStyles.body.copy(color = if (enabled) palette.foreground else palette.muted),
                        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, cursorBrush = SolidColor(palette.accent),
                        decorationBox = { inner ->
                            Box {
                                if (value.isEmpty() && placeholder != null) FuyaoText(placeholder, color = palette.muted)
                                inner()
                            }
                        })
                    trailingIcon?.invoke()
                }
                FuyaoDivider()
            }
        }
        if (supportingText != null && !(family == AppControlFamily.Mochi && isError)) FuyaoText(supportingText, Modifier.padding(top = 4.dp),
            style = AppUiTheme.textStyles.metadata, color = if (isError) AppUiTheme.errorText else palette.muted)
    }
}
