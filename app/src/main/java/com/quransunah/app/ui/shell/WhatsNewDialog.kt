package com.quransunah.app.ui.shell

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quransunah.app.R

@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.whats_new)) },
        text = { Text(stringResource(R.string.whats_new_body)) },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } })
}
