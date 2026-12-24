package io.github.bonfiglioalessio.openlauncher.ui.settings

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.bonfiglioalessio.openlauncher.R

/** Local-only Pro prompt used by Pro-gated Trellis features; no billing UI yet. */
@Composable
fun ProPromptDialog(
    onDismiss: () -> Unit,
    onOpenProSettings: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pro_prompt_title)) },
        text = { Text(stringResource(R.string.pro_prompt_message)) },
        confirmButton = {
            if (onOpenProSettings != null) {
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenProSettings()
                    },
                ) {
                    Text(stringResource(R.string.pro_prompt_open_settings))
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.pro_prompt_close))
                }
            }
        },
        dismissButton = if (onOpenProSettings != null) {
            {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.pro_prompt_close))
                }
            }
        } else {
            null
        },
    )
}
