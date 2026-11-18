package com.quransunah.app.ui.shell

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quransunah.app.R
import com.quransunah.app.data.audio.PlaybackNetwork

/**
 * Turns a raw failure into something a reader understands: when the device is offline (or the
 * failure is a network one) the shared «no internet» text, otherwise the original message.
 */
fun friendlyErrorMessage(context: Context, raw: String?): String {
    val text = raw.orEmpty()
    val networkish = listOf("UnknownHost", "Unable to resolve", "timeout", "timed out", "ConnectException", "Failed to connect", "SSL", "HTTP", "network")
        .any { text.contains(it, ignoreCase = true) }
    return when {
        !PlaybackNetwork.isOnline(context) || networkish -> context.getString(R.string.error_offline)
        text.isBlank() -> context.getString(R.string.error_generic_retry)
        else -> text
    }
}

/** Calm inline error with an optional 48dp «إعادة المحاولة»; announced by TalkBack when it appears. */
@Composable
fun OfflineErrorState(
    message: String,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    Column(
        modifier.fillMaxWidth().padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(message, color = color, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        if (onRetry != null) {
            OutlinedButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.hydration_retry))
            }
        }
    }
}