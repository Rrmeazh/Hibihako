package io.hibihako.app.ui.components.controls

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import io.hibihako.app.ui.theme.cardBorder

@Composable
internal fun AppScaffold(
    topBar: @Composable () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = topBar,
        bottomBar = bottomBar,
        content = content,
    )
}

@Composable
internal fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (onClick == null) {
        Surface(modifier = modifier, shape = shape, border = cardBorder(), content = content)
    } else {
        Surface(onClick = onClick, modifier = modifier, shape = shape, border = cardBorder(), content = content)
    }
}

@Composable
internal fun AppDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    outlined: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = if (outlined) Modifier.border(cardBorder(), AlertDialogDefaults.shape) else Modifier,
        containerColor = if (outlined) MaterialTheme.colorScheme.surface else AlertDialogDefaults.containerColor,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
    )
}
