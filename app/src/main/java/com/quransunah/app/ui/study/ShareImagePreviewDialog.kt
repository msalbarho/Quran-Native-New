package com.quransunah.app.ui.study

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.key
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.quransunah.app.R
import com.quransunah.app.ui.theme.ModernMadinahTheme
import kotlinx.coroutines.CancellationException

@Composable
internal fun ShareImagePreviewDialog(
    range: IntRange,
    load: suspend (Int, Int) -> Bitmap?,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
) {
    val preview by produceState<Result<Bitmap?>?>(null, range) {
        value = try {
            Result.success(load(range.first, range.last))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
    val bitmap = preview?.getOrNull()
    val configuration = LocalConfiguration.current
    key(configuration.orientation) {
        ModernMadinahTheme {
            Dialog(
                onDismissRequest = onDismiss,
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            when {
                                bitmap != null -> Image(
                                    bitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.madinah_image_title),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                )
                                preview == null -> CircularProgressIndicator()
                                else -> Text(
                                    stringResource(R.string.madinah_image_preview_error),
                                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                                )
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.close))
                            }
                            Button(onClick = onShare, enabled = bitmap != null, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(stringResource(R.string.word_share_image))
                            }
                        }
                    }
                }
            }
        }
    }
}
