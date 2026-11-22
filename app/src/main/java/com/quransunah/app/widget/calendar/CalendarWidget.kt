package com.quransunah.app.widget.calendar

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.quransunah.app.MainActivity
import com.quransunah.app.R
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.loadDailyAyah
import com.quransunah.app.core.localEpochDay
import com.quransunah.app.data.prefs.UserPreferences
import com.quransunah.app.domain.repository.MushafRepository
import com.quransunah.app.fonts.QcfFontManager
import com.quransunah.app.ui.index.SurahNames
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
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.min
import kotlin.math.roundToInt

internal fun Context.hasMinuteAlarms(): Boolean =
    Build.VERSION.SDK_INT < 31 || getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CalendarWidgetEntryPoint {
    fun preferences(): UserPreferences
    fun mushaf(): MushafRepository
    fun fonts(): QcfFontManager
}

internal enum class GlassKind(val layout: Int, val defaultWidthDp: Float, val defaultHeightDp: Float) {
    DAY(R.layout.glass_widget_day, 300f, 230f),
    CLOCK(R.layout.glass_widget_clock, 170f, 160f),
    AYAH(R.layout.glass_widget_ayah, 320f, 90f),
}

/** The daily ayah exactly as the Home card picks it ([com.quransunah.app.core.dailyAyahRef] for the local day). */
internal data class WidgetDailyAyah(
    val epochDay: Long,
    val language: String,
    val text: String,
    val caption: String,
    val face: Typeface?,
    /** QCF4 Madinah page face for the ayah's page; null only while it is unavailable (Hafs text is shown meanwhile). */
    val pageFace: Typeface?,
    val glyphWords: List<String>,
)

/** Per-widget glass tint opacity, chosen on the configure screen. */
internal object GlassPrefs {
    const val MIN_ALPHA = .15f
    const val MAX_ALPHA = .70f
    const val DEFAULT_ALPHA = .38f
    private fun prefs(context: Context) = context.getSharedPreferences("glass_widget", Context.MODE_PRIVATE)
    fun alpha(context: Context, id: Int) = prefs(context).getFloat("alpha_$id", DEFAULT_ALPHA).coerceIn(MIN_ALPHA, MAX_ALPHA)
    fun setAlpha(context: Context, id: Int, value: Float) {
        prefs(context).edit().putFloat("alpha_$id", value.coerceIn(MIN_ALPHA, MAX_ALPHA)).apply()
    }
    /** Gregorian month names: Levantine (كانون الثاني، شباط…) by default, or يناير، فبراير… */
    fun levantine(context: Context, id: Int) = prefs(context).getBoolean("levantine_$id", true)
    fun setLevantine(context: Context, id: Int, value: Boolean) {
        prefs(context).edit().putBoolean("levantine_$id", value).apply()
    }
    fun remove(context: Context, ids: IntArray) {
        prefs(context).edit().apply { ids.forEach { remove("alpha_$it"); remove("levantine_$it") } }.apply()
    }
}

/** Design 1: one glass card with greeting, day, clock, dates and the daily ayah. */
class CalendarWidget : GlassWidgetProvider()

/** Design 2: compact clock and dates. */
class GlassClockWidget : GlassWidgetProvider()

/** Design 2: 4x1 daily ayah. */
class GlassAyahWidget : GlassWidgetProvider()

abstract class GlassWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isNotEmpty()) refreshFromReceiver(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        refreshFromReceiver(context)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        GlassPrefs.remove(context, ids)
    }

    override fun onDisabled(context: Context) {
        if (GlassWidgets.placed(context).isEmpty()) {
            context.getSystemService(AlarmManager::class.java).cancel(GlassWidgets.tick(context))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            GlassWidgets.TICK, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> refreshFromReceiver(context)
        }
    }

    private fun refreshFromReceiver(context: Context) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { GlassWidgets.refresh(context.applicationContext) }
            finally { pending?.finish() }
        }
    }
}

internal object GlassWidgets {
    const val TICK = "com.quransunah.app.widget.calendar.CLOCK_TICK"
    const val EXTRA_OPEN_DAILY_AYAH = "open_daily_ayah"

    private val refreshMutex = Mutex()
    @Volatile private var cachedAyah: WidgetDailyAyah? = null

    private val providers = listOf(
        CalendarWidget::class.java to GlassKind.DAY,
        GlassClockWidget::class.java to GlassKind.CLOCK,
        GlassAyahWidget::class.java to GlassKind.AYAH,
    )

    fun placed(context: Context): List<Pair<Int, GlassKind>> {
        val manager = AppWidgetManager.getInstance(context)
        return providers.flatMap { (type, kind) ->
            manager.getAppWidgetIds(ComponentName(context, type)).map { it to kind }
        }
    }

    fun kindOf(context: Context, id: Int): GlassKind? {
        val provider = AppWidgetManager.getInstance(context).getAppWidgetInfo(id)?.provider ?: return null
        return providers.firstOrNull { it.first.name == provider.className }?.second
    }

    private fun entry(context: Context) =
        EntryPointAccessors.fromApplication(context.applicationContext, CalendarWidgetEntryPoint::class.java)

    /** Re-renders every placed glass widget, or only [onlyId]. */
    suspend fun refresh(context: Context, onlyId: Int? = null) = refreshMutex.withLock {
        val all = placed(context)
        if (all.isEmpty()) return@withLock
        val manager = AppWidgetManager.getInstance(context)
        val frame = frame(context, needsAyah = all.any { it.second != GlassKind.CLOCK })
        for ((id, kind) in all) {
            if (onlyId != null && id != onlyId) continue
            runCatching { manager.updateAppWidget(id, views(context, manager, id, kind, frame)) }
        }
        schedule(context, frame.now, frame.exact)
    }

    /** Bitmap of one widget as it looks now, for the configure preview. */
    suspend fun preview(context: Context, id: Int, alpha: Float): Bitmap? {
        // Reads the saved month style; callers save it before asking for a preview.
        val kind = kindOf(context, id) ?: return null
        val frame = frame(context, needsAyah = kind != GlassKind.CLOCK)
        val (wDp, hDp) = sizeDp(context, AppWidgetManager.getInstance(context).getAppWidgetOptions(id), kind)
        val size = WidgetSize.fromDp(wDp, hDp, 200_000f)
        val dp = size.width / wDp
        val art = art(context, kind, size, dp, alpha, GlassPrefs.levantine(context, id), frame)
        val slot = clockSlot(kind, wDp, hDp) ?: return art
        val time = GlassArt.time(context, (slot.width() * dp).roundToInt(), (slot.height() * dp).roundToInt(), dp,
            frame.colors, frame.now, frame.twentyFour)
        Canvas(art).drawBitmap(time, slot.left * dp, slot.top * dp, null)
        return art
    }

    private class Frame(val now: ZonedDateTime, val snapshot: CalendarSnapshot, val colors: GlassColors,
                        val ayah: WidgetDailyAyah?, val ayahLabel: String, val exact: Boolean, val twentyFour: Boolean)

    private suspend fun frame(context: Context, needsAyah: Boolean): Frame {
        val entry = entry(context)
        val settings = entry.preferences().settings.first()
        val now = ZonedDateTime.now()
        val localized = ArabicRtl.wrap(context)
        return Frame(
            now = now,
            snapshot = CalendarSnapshot.at(now),
            colors = GlassColors.resolve(settings.palette, settings.nightMode),
            ayah = if (needsAyah) runCatching { dailyAyah(context, entry) }.getOrNull() else null,
            ayahLabel = localized.getString(R.string.daily_ayah),
            exact = context.hasMinuteAlarms(),
            twentyFour = DateFormat.is24HourFormat(context),
        )
    }

    private suspend fun dailyAyah(context: Context, entry: CalendarWidgetEntryPoint): WidgetDailyAyah? {
        val day = localEpochDay()
        val language = ArabicRtl.currentTag(context)
        cachedAyah?.takeIf { it.epochDay == day && it.language == language }?.let { return it }
        val ayah = entry.mushaf().loadDailyAyah(day)
        if (ayah.text.isBlank()) return null
        val localized = ArabicRtl.wrap(context)
        val arabic = ayah.surahName.ifBlank { localized.getString(R.string.surah_fallback, EasternArabic.format(ayah.ref.surah)) }
        val name = SurahNames.displayName(language, ayah.ref.surah, arabic)
        val caption = localized.getString(R.string.daily_ayah_meta, name, EasternArabic.format(ayah.ref.ayah))
        val fonts = entry.fonts()
        val face = runCatching { fonts.loadUthmanicTypeface() }.getOrNull()
        // Glass is dark-tinted with white ink, so the night palette of the page font reads best.
        val pageFace = runCatching { fonts.loadExactPageTypeface(ayah.page, night = true) }.getOrNull()
        val result = WidgetDailyAyah(day, language, ayah.text, caption, face, pageFace, ayah.glyphWords)
        // Without the page font, keep retrying on later refreshes instead of caching the fallback.
        if (pageFace != null) cachedAyah = result
        return result
    }

    private fun sizeDp(context: Context, options: Bundle, kind: GlassKind): Pair<Float, Float> {
        val portrait = context.resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val widthKey = if (portrait) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
        val heightKey = if (portrait) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
        val width = options.getInt(widthKey, 0).takeIf { it > 0 }?.toFloat() ?: kind.defaultWidthDp
        val height = options.getInt(heightKey, 0).takeIf { it > 0 }?.toFloat() ?: kind.defaultHeightDp
        return width to height
    }

    /** Clock slot in dp, matching the weights in the widget layouts. */
    private fun clockSlot(kind: GlassKind, wDp: Float, hDp: Float): android.graphics.RectF? = when (kind) {
        GlassKind.DAY -> android.graphics.RectF(0f, hDp * GlassLayout.DAY_GREETING_END, wDp * .5f, hDp * GlassLayout.DAY_CLOCK_END)
        GlassKind.CLOCK -> android.graphics.RectF(0f, hDp * GlassLayout.CLOCK_DAY_END, wDp, hDp * GlassLayout.CLOCK_TIME_END)
        GlassKind.AYAH -> null
    }

    private fun art(context: Context, kind: GlassKind, size: WidgetSize, dp: Float, alpha: Float, levantine: Boolean, frame: Frame): Bitmap =
        when (kind) {
            GlassKind.DAY -> GlassArt.day(context, size, dp, alpha, frame.colors, frame.snapshot, levantine, frame.ayah, frame.ayahLabel)
            GlassKind.CLOCK -> GlassArt.clock(context, size, dp, alpha, frame.colors, frame.snapshot, levantine)
            GlassKind.AYAH -> GlassArt.ayah(context, size, dp, alpha, frame.colors, frame.ayah, frame.ayahLabel)
        }

    private fun views(context: Context, manager: AppWidgetManager, id: Int, kind: GlassKind, frame: Frame): RemoteViews {
        val (wDp, hDp) = sizeDp(context, manager.getAppWidgetOptions(id), kind)
        val size = WidgetSize.fromDp(wDp, hDp)
        val dp = size.width / wDp
        val views = RemoteViews(context.packageName, kind.layout)
        views.setImageViewBitmap(R.id.glass_art, art(context, kind, size, dp, GlassPrefs.alpha(context, id), GlassPrefs.levantine(context, id), frame))
        val ayahText = frame.ayah?.let { "${frame.ayahLabel}: ${it.text} — ${it.caption}" }
        val description = when (kind) {
            GlassKind.DAY -> listOfNotNull(GlassArt.description(frame.snapshot), ayahText).joinToString("، ")
            GlassKind.CLOCK -> GlassArt.description(frame.snapshot)
            GlassKind.AYAH -> ayahText ?: frame.ayahLabel
        }
        views.setContentDescription(R.id.glass_art, description)
        clockSlot(kind, wDp, hDp)?.let { slot ->
            if (frame.exact) {
                views.setViewVisibility(R.id.glass_textclock, View.GONE)
                views.setViewVisibility(R.id.glass_clock, View.VISIBLE)
                views.setImageViewBitmap(R.id.glass_clock, GlassArt.time(context, (slot.width() * dp).roundToInt(),
                    (slot.height() * dp).roundToInt(), dp, frame.colors, frame.now, frame.twentyFour))
                views.setContentDescription(R.id.glass_clock, GlassArt.timeText(frame.now, frame.twentyFour))
            } else {
                // Without exact alarms the platform TextClock keeps the minutes current.
                views.setViewVisibility(R.id.glass_clock, View.GONE)
                views.setViewVisibility(R.id.glass_textclock, View.VISIBLE)
                views.setTextViewTextSize(R.id.glass_textclock, TypedValue.COMPLEX_UNIT_DIP,
                    min(slot.height() * .62f, slot.width() * .86f / 2.8f).coerceAtLeast(12f))
            }
        }
        views.setOnClickPendingIntent(R.id.glass_root, openApp(context))
        if (kind != GlassKind.CLOCK) views.setOnClickPendingIntent(R.id.glass_ayah_hit, openDailyAyah(context))
        return views
    }

    private fun openApp(context: Context) = PendingIntent.getActivity(context, 700,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun openDailyAyah(context: Context) = PendingIntent.getActivity(context, 701,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(EXTRA_OPEN_DAILY_AYAH, true),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun tick(context: Context): PendingIntent = PendingIntent.getBroadcast(context, 1,
        Intent(context, CalendarWidget::class.java).setAction(TICK), PendingIntent.FLAG_IMMUTABLE)

    private fun schedule(context: Context, now: ZonedDateTime, exact: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        if (exact) {
            try {
                val next = now.plusMinutes(1).truncatedTo(ChronoUnit.MINUTES).toInstant().toEpochMilli()
                alarms.setExact(AlarmManager.RTC, next, tick(context))
                return
            } catch (_: SecurityException) {
                // Permission can change after this update has started.
            }
        }
        val next = listOf(Greeting.MORNING_START, Greeting.EVENING_START).firstOrNull { it > now.hour }?.let {
            now.toLocalDate().atTime(it, 0).atZone(now.zone)
        } ?: now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        alarms.set(AlarmManager.RTC, next.toInstant().toEpochMilli(), tick(context))
    }
}
