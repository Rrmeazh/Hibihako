package io.hibihako.app.ui.components.controls

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import io.hibihako.app.ui.layout.spacingLarge
import io.hibihako.app.ui.text.LocalUserText
import io.hibihako.app.ui.text.noteTransformation
import io.hibihako.app.ui.theme.disabledContentColor

@Composable
internal fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    label: @Composable () -> Unit,
    enabled: Boolean = true,
    isError: Boolean = false,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        singleLine = true,
        visualTransformation = fontTransformation(),
        textStyle = MaterialTheme.typography.bodyLarge,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        isError = isError,
        supportingText = supportingText,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
    )
}

// Keep the label inside the row and use its indicator as the divider in a shared outline.
@Composable
internal fun GroupedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    placeholder: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        visualTransformation = fontTransformation(),
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { AppText(label) },
        placeholder = placeholder,
        trailingIcon = trailingIcon,
        colors = OutlinedTextFieldDefaults.colors(),
    )
}

// The caller owns the selection and IME composition when editing an existing value.
@Composable
internal fun AppTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier,
    placeholder: @Composable () -> Unit,
    supportingText: @Composable () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        visualTransformation = fontTransformation(),
        textStyle = MaterialTheme.typography.bodyLarge,
        placeholder = placeholder,
        supportingText = supportingText,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppNoteField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    placeholder: String,
    enabled: Boolean,
    error: String?,
) {
    val focusManager = LocalFocusManager.current
    val imeVisible = WindowInsets.isImeVisible
    var focused by remember { mutableStateOf(false) }
    val display = LocalUserText.current
    val transformation = remember(display, focused) { display.noteTransformation(focused) }
    var keyboardWasVisible by remember { mutableStateOf(false) }
    LaunchedEffect(focused, imeVisible) {
        if (focused && keyboardWasVisible && !imeVisible) focusManager.clearFocus()
        keyboardWasVisible = focused && imeVisible
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        visualTransformation = fontTransformation(transformation),
        enabled = enabled,
        textStyle = MaterialTheme.typography.bodyLarge,
        placeholder = { AppText(placeholder) },
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = Color.Transparent,
            disabledBorderColor = Color.Transparent,
            errorBorderColor = if (focused) MaterialTheme.colorScheme.error else Color.Transparent,
        ),
        isError = error != null,
        supportingText = if (error != null) { { AppText(error) } } else null,
    )
}

@Composable
internal fun InlineNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    label: String,
    placeholder: String,
    error: String?,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        visualTransformation = fontTransformation(),
        leadingIcon = { AppText(label, Modifier.padding(start = spacingLarge)) },
        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.End),
        placeholder = { AppText(placeholder, Modifier.fillMaxWidth(), textAlign = TextAlign.End) },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            errorBorderColor = Color.Transparent,
        ),
        isError = error != null,
        supportingText = if (error != null) { { AppText(error) } } else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
    )
}

@Composable
internal fun SettingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    label: String,
    enabled: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.semantics { contentDescription = label },
        enabled = enabled,
        singleLine = true,
        visualTransformation = fontTransformation(),
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            color = if (enabled) colors.primary else colors.disabledContentColor,
            textAlign = TextAlign.End,
        ),
        cursorBrush = SolidColor(colors.primary),
    )
}
