package io.hibihako.app.ui.components.controls

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.hibihako.app.ui.layout.contentHorizontalPadding
import io.hibihako.app.ui.layout.contentMaxWidth
import io.hibihako.app.ui.layout.spacingExtraLarge
import io.hibihako.app.ui.layout.spacingMedium

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeBottomSheet(
    @StringRes title: Int,
    onDismiss: () -> Unit,
    dismissEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val canDismiss by rememberUpdatedState(dismissEnabled)
    ModalBottomSheet(
        onDismissRequest = { if (canDismiss) onDismiss() },
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden || canDismiss },
        ),
        sheetMaxWidth = contentMaxWidth + contentHorizontalPadding * 2,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScrollWithScrollbar()
                .padding(start = contentHorizontalPadding, end = contentHorizontalPadding, bottom = spacingExtraLarge),
            verticalArrangement = Arrangement.spacedBy(spacingMedium),
        ) {
            Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}
