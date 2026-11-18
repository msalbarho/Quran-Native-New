package com.quransunah.app.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.quransunah.app.R
import com.quransunah.app.reminders.DailyWirdReminder

@Composable
internal fun DailyWirdSetting() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(DailyWirdReminder.enabled(context) && DailyWirdReminder.permitted(context)) }
    var denied by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        DailyWirdReminder.setEnabled(context, allowed)
        enabled = allowed && DailyWirdReminder.permitted(context)
        denied = !enabled
    }
    SettingSwitchRow(stringResource(R.string.wird_reminder), stringResource(R.string.wird_reminder_hint), enabled) { value ->
        denied = false
        if (value && Build.VERSION.SDK_INT >= 33 && !DailyWirdReminder.permitted(context)) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            DailyWirdReminder.setEnabled(context, value)
            enabled = DailyWirdReminder.enabled(context)
            denied = value && !enabled
        }
    }
    if (denied) Text(stringResource(R.string.notification_permission_denied))
}
