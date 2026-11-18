package com.quransunah.app.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.quransunah.app.MainActivity
import com.quransunah.app.R
import com.quransunah.app.core.ArabicRtl
import java.util.Calendar

/** An opt-in inexact alarm: never requests exact-alarm or battery exemptions. */
object DailyWirdReminder {
    private const val CHANNEL = "daily_wird"
    private const val ALARM = 4409
    private fun prefs(context: Context) = context.getSharedPreferences("daily_wird_reminder", Context.MODE_PRIVATE)
    fun enabled(context: Context) = prefs(context).getBoolean("enabled", false)
    fun permitted(context: Context) = (Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean("enabled", enabled && permitted(context)).apply()
        schedule(context)
    }

    private fun alarmIntent(context: Context) = PendingIntent.getBroadcast(context, ALARM,
        Intent(context, DailyWirdReceiver::class.java).setAction("${context.packageName}.DAILY_WIRD"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun schedule(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val pending = alarmIntent(context)
        manager.cancel(pending)
        if (!enabled(context) || !permitted(context)) return
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
    }

    fun notify(context: Context) {
        if (!enabled(context) || !permitted(context)) return
        val localized = ArabicRtl.wrap(context)
        if (Build.VERSION.SDK_INT >= 26) context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, "Daily wird", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, ALARM,
            Intent(context, MainActivity::class.java).putExtra("open_last_reading", true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try {
            NotificationManagerCompat.from(context).notify(ALARM, NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_playback)
                .setContentTitle(localized.getString(R.string.wird_reminder))
                .setContentText(localized.getString(R.string.wird_reminder_body))
                .setContentIntent(open).setAutoCancel(true).build())
        } catch (_: SecurityException) { /* Permission may be revoked between the check and notify. */ }
    }
}

class DailyWirdReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "${context.packageName}.DAILY_WIRD") DailyWirdReminder.notify(context)
        DailyWirdReminder.schedule(context)
    }
}
