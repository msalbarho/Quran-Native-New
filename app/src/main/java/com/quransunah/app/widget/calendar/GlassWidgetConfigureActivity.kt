package com.quransunah.app.widget.calendar

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quransunah.app.R
import com.quransunah.app.core.AppLog
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.ui.theme.HolyQuranTheme
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Configure / reconfigure screen for the glass widgets.
 *
 * Nothing is written until the user taps Done. Back or Cancel returns RESULT_CANCELED, so the launcher
 * drops a widget that is being added and leaves an existing one exactly as it was.
 */
class GlassWidgetConfigureActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ArabicRtl.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // Until the user confirms, leaving the screen cancels.
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        enableEdgeToEdge()
        val preferences = EntryPointAccessors.fromApplication(applicationContext, CalendarWidgetEntryPoint::class.java).preferences()
        setContent {
            val settings by preferences.settings.collectAsState(initial = null)
            val current = settings ?: return@setContent
            HolyQuranTheme(paletteId = current.palette, nightMode = current.nightMode) {
                GlassConfigureScreen(
                    id = id,
                    tint = GlassTint.resolve(current.palette, current.nightMode),
                    onCancel = ::finish,
                    onConfirmed = {
                        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                        finish()
                    },
                )
            }
        }
    }
}

@Composable
private fun GlassConfigureScreen(id: Int, tint: GlassTint, onCancel: () -> Unit, onConfirmed: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext
    val scope = rememberCoroutineScope()
    val initial = remember(id) { GlassPrefs.appearance(context, id) }
    var density by rememberSaveable(id) { mutableStateOf(initial.density) }
    var levantine by rememberSaveable(id) { mutableStateOf(initial.levantine) }
    var preview by remember(id) { mutableStateOf<Bitmap?>(null) }
    var saving by remember { mutableStateOf(false) }
    // Live preview of the unsaved choice. The short pause lets a fast slider drag settle before rendering.
    LaunchedEffect(id, tint, density, levantine) {
        if (preview != null) delay(40)
        val appearance = GlassAppearance(density, levantine)
        val rendered = withContext(Dispatchers.Default) {
            runCatching { GlassWidgets.preview(app, id, appearance, tint) }
                .onFailure { AppLog.e("GlassConfigure", "preview failed", it) }
                .getOrNull()
        }
        if (rendered != null) preview = rendered
    }
    val confirm: () -> Unit = {
        if (!saving) {
            saving = true
            scope.launch {
                GlassPrefs.save(app, id, GlassAppearance(density, levantine))
                withContext(Dispatchers.IO) {
                    runCatching { GlassWidgets.refresh(app, onlyId = id) }
                        .onFailure { AppLog.e("GlassConfigure", "refresh failed", it) }
                }
                onConfirmed()
            }
        }
    }
    val colors = MaterialTheme.colorScheme
    val previewDescription = stringResource(R.string.glass_widget_config_title)
    Box(Modifier.fillMaxSize().background(colors.background)) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.glass_widget_config_title), style = MaterialTheme.typography.titleLarge,
                color = colors.onBackground)
            // A light-to-dark sample backdrop shows how the glass reads on any wallpaper.
            Box(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFF4E9D8), Color(0xFF9BB7D4), Color(0xFF2B2F38))))
                    .padding(18.dp),
                contentAlignment = Alignment.Center,
            ) {
                val bitmap = preview
                if (bitmap != null) {
                    Image(
                        bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(bitmap.width.toFloat() / bitmap.height)
                            .semantics { contentDescription = previewDescription },
                    )
                } else {
                    Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.glass_widget_opacity), style = MaterialTheme.typography.titleMedium,
                    color = colors.onBackground, modifier = Modifier.weight(1f))
                Text(EasternArabic.format((density * 100).roundToInt()) + "%", style = MaterialTheme.typography.titleMedium,
                    color = colors.primary)
            }
            Slider(
                value = density,
                onValueChange = { density = it },
                valueRange = 0f..1f,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
            )
            if (GlassWidgets.kindOf(context, id) != GlassKind.AYAH) {
                Text(stringResource(R.string.glass_widget_months), style = MaterialTheme.typography.titleMedium,
                    color = colors.onBackground, modifier = Modifier.fillMaxWidth())
                Column(Modifier.fillMaxWidth().selectableGroup()) {
                    for ((value, label) in listOf(true to R.string.glass_widget_months_levantine,
                        false to R.string.glass_widget_months_international)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(selected = levantine == value, enabled = !saving, role = Role.RadioButton) { levantine = value },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = levantine == value, onClick = null)
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(label), style = MaterialTheme.typography.bodyLarge, color = colors.onBackground)
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onCancel, enabled = !saving, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(android.R.string.cancel))
                }
                Button(onClick = confirm, enabled = !saving, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.glass_widget_done))
                }
            }
        }
    }
}
