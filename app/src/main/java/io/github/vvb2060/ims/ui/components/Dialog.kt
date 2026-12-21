package io.github.vvb2060.ims.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.vvb2060.ims.ui.prism.PrismAlertDialog
import io.github.vvb2060.ims.ui.prism.PrismGroupedDivider
import io.github.vvb2060.ims.ui.prism.PrismSelectionRow

@Composable
fun <T> SingleChoiceDialog(
    openDialog: Boolean,
    title: String,
    list: List<T>,
    initialValue: T? = null,
    converter: (T) -> String = { it.toString() },
    confirmText: String = stringResource(android.R.string.ok),
    dismissText: String = stringResource(android.R.string.cancel),
    onDismiss: () -> Unit,
    onConfirm: (T) -> Unit,
) {
    if (!openDialog) return
    var selected by remember { mutableStateOf(initialValue) }
    LaunchedEffect(initialValue) {
        selected = initialValue
    }
    PrismAlertDialog(
        title = title,
        confirmText = confirmText,
        dismissText = dismissText,
        onDismissRequest = onDismiss,
        onConfirm = {
            selected?.let(onConfirm)
            onDismiss()
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            list.forEachIndexed { index, item ->
                PrismSelectionRow(
                    title = converter(item),
                    selected = selected == item,
                    onClick = { selected = item },
                )
                if (index < list.lastIndex) {
                    PrismGroupedDivider()
                }
            }
        }
    }
}
