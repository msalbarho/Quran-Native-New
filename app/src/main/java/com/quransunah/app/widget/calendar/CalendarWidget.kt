package com.quransunah.app.widget.calendar

import com.quransunah.app.R
import com.quransunah.app.data.prefs.UserPreferences
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

internal fun Context.hasMinuteAlarms(): Boolean =
    Build.VERSION.SDK_INT < 31 || getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

private const val AYAH_LAYOUT_MIN_HEIGHT_DP = 160f

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CalendarWidgetEntryPoint {
    fun preferences(): UserPreferences
    fun ayahs(): CalendarAyahStore
}

class CalendarWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isNotEmpty()) refreshFromReceiver(context)
    }

    private fun refreshFromReceiver(context: Context) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { refresh(context.applicationContext) }
            finally { pending?.finish() }
        }
    }

    private fun render(context: Context, manager: AppWidgetManager, ids: IntArray,
                       colors: CalendarWidgetColors, ayah: WidgetAyah?) {
        val now = ZonedDateTime.now()
        val exact = context.hasMinuteAlarms()
        val provider = ComponentName(context, CalendarWidget::class.java)
        for (id in ids) {
            if (manager.getAppWidgetInfo(id)?.provider != provider) continue
            val options = manager.getAppWidgetOptions(id)
            val remote = if (Build.VERSION.SDK_INT >= 31) {
                val sizes = options.getParcelableArrayList<android.util.SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                    .orEmpty().filter { it.width > 0 && it.height > 0 }.distinct()
                if (sizes.size in 2..3) RemoteViews(sizes.associateWith {
                    views(context, now, colors, WidgetSize.fromDp(it.width,it.height, 200_000f / sizes.size), it.width, exact, ayah)
                }) else singleView(context, now, colors, options, exact, ayah)
            } else singleView(context, now, colors, options, exact, ayah)
            manager.updateAppWidget(id,remote)
        }
        schedule(context,now,exact)
    }

    private fun singleView(context: Context, now: ZonedDateTime, colors: CalendarWidgetColors,
                           options: Bundle, exact: Boolean, ayah: WidgetAyah?): RemoteViews {
        val portrait = context.resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val widthKey = if (portrait) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
        val heightKey = if (portrait) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
        val size = WidgetSize.fromDp(options.getInt(widthKey,275).takeIf { it > 0 }?.toFloat() ?: 275f,
            options.getInt(heightKey,142).takeIf { it > 0 }?.toFloat() ?: 142f)
        val widthDp = options.getInt(widthKey, 275).takeIf { it > 0 }?.toFloat() ?: 275f
        return views(context, now, colors, size, widthDp, exact, ayah)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        onUpdate(context,manager,intArrayOf(id))
    }

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(tick(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context,intent)
        when (intent.action) {
            TICK, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> refreshFromReceiver(context)
        }
    }

    private fun schedule(context: Context, now: ZonedDateTime, exact: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        if (exact) {
            try {
                val next = now.plusMinutes(1).truncatedTo(ChronoUnit.MINUTES).toInstant().toEpochMilli()
                alarms.setExact(AlarmManager.RTC,next,tick(context))
                return
            } catch (_: SecurityException) {
                // Permission can change after this update has started.
            }
        }
        val next = listOf(Greeting.MORNING_START, Greeting.EVENING_START).firstOrNull { it > now.hour }?.let {
            now.toLocalDate().atTime(it,0).atZone(now.zone)
        } ?: now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        alarms.set(AlarmManager.RTC,next.toInstant().toEpochMilli(),tick(context))
    }

    private fun tick(context: Context) = PendingIntent.getBroadcast(context,1,
        Intent(context,CalendarWidget::class.java).setAction(TICK),PendingIntent.FLAG_IMMUTABLE)

    companion object {
        private const val TICK = "com.quransunah.app.widget.calendar.CLOCK_TICK"

        private val refreshMutex = Mutex()

        internal suspend fun refresh(context: Context) = refreshMutex.withLock {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context,CalendarWidget::class.java))
            if (ids.isEmpty()) return@withLock
            val entryPoint = EntryPointAccessors.fromApplication(
                context.applicationContext, CalendarWidgetEntryPoint::class.java)
            val preferences = entryPoint.preferences()
            val settings = preferences.settings.first()
            val widths = ids.asSequence().mapNotNull { id ->
                val options = manager.getAppWidgetOptions(id)
                val portrait = context.resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE
                val widthKey = if (portrait) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                val heightKey = if (portrait) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                val height = options.getInt(heightKey, 142).takeIf { it > 0 }?.toFloat() ?: 142f
                options.getInt(widthKey, 275).takeIf { it > 0 && height >= AYAH_LAYOUT_MIN_HEIGHT_DP }?.toFloat()
            }.toSet()
            val selected = entryPoint.ayahs().choose(System.currentTimeMillis(), widths).ayah
            CalendarWidget().render(context, manager, ids,
                CalendarWidgetColors.resolve(settings.palette, settings.nightMode), selected)
        }

        private fun views(context: Context, time: ZonedDateTime, colors: CalendarWidgetColors,
                          size: WidgetSize, widthDp: Float, exact: Boolean, ayah: WidgetAyah?): RemoteViews {
            val snapshot = CalendarSnapshot.at(time)
            val twentyFour = DateFormat.is24HourFormat(context)
            val scale = size.width / widthDp
            val heightDp = size.height / scale
            val showAyah = ayah != null && heightDp >= AYAH_LAYOUT_MIN_HEIGHT_DP
            val layout = if (showAyah) R.layout.quran_calendar_with_ayah else R.layout.quran_calendar_ayah_compact
            val views = RemoteViews(context.packageName, layout)
            return views.apply {
                setImageViewBitmap(R.id.quran_calendar_art,WidgetArt.card(context,size,snapshot,colors))
                setContentDescription(R.id.quran_calendar_art,WidgetArt.description(snapshot))
                setViewVisibility(R.id.quran_calendar_clock,if (exact) View.GONE else View.VISIBLE)
                setViewVisibility(R.id.quran_calendar_arabic_clock,if (exact) View.VISIBLE else View.GONE)
                if (exact) {
                    setImageViewBitmap(R.id.quran_calendar_arabic_clock,WidgetArt.clock(context,size,time,twentyFour,colors))
                    val period = if (twentyFour) "" else if (time.hour < 12) " صباحًا" else " مساءً"
                    setContentDescription(R.id.quran_calendar_arabic_clock,WidgetArt.timeText(time,twentyFour)+period)
                } else {
                    setTextViewTextSize(R.id.quran_calendar_clock,android.util.TypedValue.COMPLEX_UNIT_DIP,
                        (size.height*.12f).coerceIn(15f,33f))
                    setTextColor(R.id.quran_calendar_clock, colors.ink)
                }
                if (showAyah) {
                    setViewVisibility(R.id.quran_calendar_ayah, View.VISIBLE)
                    setImageViewBitmap(R.id.quran_calendar_ayah,
                        CalendarAyahArt.render(ayah, widthDp, size.width,
                            (AYAH_BAND_DP * scale).roundToInt().coerceAtLeast(1), colors))
                } else {
                    setTextColor(R.id.quran_calendar_ayah_resize, colors.ink)
                }
            }
        }
    }
}
