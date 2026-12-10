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
import android.os.Bundle
import android.text.format.DateFormat
import android.util.TypedValue
import android.widget.RemoteViews
import com.quransunah.app.MainActivity
import com.quransunah.app.R
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.core.EasternArabic
import com.quransunah.app.core.loadDailyAyah
import com.quransunah.app.core.dailyAyahSlot
import com.quransunah.app.core.nextDailyAyahBoundary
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
import kotlin.math.roundToInt

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CalendarWidgetEntryPoint {
    fun preferences(): UserPreferences
    fun mushaf(): MushafRepository
    fun fonts(): QcfFontManager
}

internal enum class GlassKind(val layout: Int, val defaultWidthDp: Float, val defaultHeightDp: Float, val calendarLayout: GlassLayout? = null) {
    DAY(R.layout.glass_widget_day, 300f, 230f, GlassLayout.WITH_GREETING),
    CLOCK(R.layout.glass_widget_clock, 170f, 160f, GlassLayout.WITHOUT_GREETING),
    AYAH(R.layout.glass_widget_ayah, 320f, 90f);

    val showsAyah get() = this != CLOCK
}

/** The daily ayah exactly as the Home card picks it ([com.quransunah.app.core.dailyAyahRef] for the local four-hour period). */
internal data class WidgetDailyAyah(
    val slot: Long,
    val language: String,
    val text: String,
    val caption: String,
    val face: Typeface?,
    /** QCF4 Madinah page face for the ayah's page; null only while it is unavailable (Hafs text is shown meanwhile). */
    val pageFace: Typeface?,
    val glyphWords: List<String>,
)

internal data class GlassAppearance(val density: Float, val levantine: Boolean)

/** Per-widget calendar preferences. Written only when the user confirms the configure screen. */
internal object GlassPrefs {
    const val DEFAULT_DENSITY = .75f

    /** 4.3.3 and earlier stored a glass tint opacity under `alpha_<id>` in this range. */
    private const val LEGACY_MIN_ALPHA = .15f
    private const val LEGACY_DEFAULT_ALPHA = .38f
    private const val LEGACY_MAX_ALPHA = .70f
    private const val LEGACY_MIN_DENSITY = .45f

    private fun prefs(context: Context) = context.getSharedPreferences("glass_widget", Context.MODE_PRIVATE)
    private fun densityKey(id: Int) = "density_$id"
    private fun legacyAlphaKey(id: Int) = "alpha_$id"
    private fun levantineKey(id: Int) = "levantine_$id"

    fun appearance(context: Context, id: Int): GlassAppearance = prefs(context).let {
        val density = when {
            it.contains(densityKey(id)) -> it.getFloat(densityKey(id), DEFAULT_DENSITY)
            it.contains(legacyAlphaKey(id)) -> densityFromLegacyAlpha(it.getFloat(legacyAlphaKey(id), LEGACY_DEFAULT_ALPHA))
            else -> DEFAULT_DENSITY
        }
        GlassAppearance(density.coerceIn(0f, 1f), it.getBoolean(levantineKey(id), true))
    }

    fun save(context: Context, id: Int, appearance: GlassAppearance) {
        prefs(context).edit()
            .putFloat(densityKey(id), appearance.density.coerceIn(0f, 1f))
            .remove(legacyAlphaKey(id))
            .putBoolean(levantineKey(id), appearance.levantine)
            .apply()
    }

    fun remove(context: Context, ids: IntArray) {
        prefs(context).edit().apply {
            ids.forEach { remove(densityKey(it)); remove(legacyAlphaKey(it)); remove(levantineKey(it)) }
        }.apply()
    }

    /**
     * Maps the old tint opacity onto the new glass density so widgets placed before the redesign keep a
     * sensible look: the old default lands on the new default and the old maximum on full strength.
     */
    internal fun densityFromLegacyAlpha(alpha: Float): Float {
        val a = alpha.coerceIn(LEGACY_MIN_ALPHA, LEGACY_MAX_ALPHA)
        return if (a <= LEGACY_DEFAULT_ALPHA) {
            val t = (a - LEGACY_MIN_ALPHA) / (LEGACY_DEFAULT_ALPHA - LEGACY_MIN_ALPHA)
            LEGACY_MIN_DENSITY + (DEFAULT_DENSITY - LEGACY_MIN_DENSITY) * t
        } else {
            val t = (a - LEGACY_DEFAULT_ALPHA) / (LEGACY_MAX_ALPHA - LEGACY_DEFAULT_ALPHA)
            DEFAULT_DENSITY + (1f - DEFAULT_DENSITY) * t
        }
    }
}

/** Design 1: one glass card with greeting, day, clock, dates and the daily ayah. */
class CalendarWidget : GlassWidgetProvider()

/** Calendar and clock. */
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
            GlassWidgets.cancelAlarms(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            GlassWidgets.REFRESH, GlassWidgets.LEGACY_TICK, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED -> refreshFromReceiver(context)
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
    /** Inexact refresh for the greeting (morning/evening) and the date; the minutes come from TextClock. */
    const val REFRESH = "com.quransunah.app.widget.calendar.REFRESH"
    /** Old per-minute exact alarm, only cancelled now. */
    const val LEGACY_TICK = "com.quransunah.app.widget.calendar.CLOCK_TICK"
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
        val settings = entry(context).preferences().settings.first()
        val tint = GlassTint.resolve(settings.palette, settings.nightMode)
        val frame = frame(context, all.any { (id, kind) -> (onlyId == null || onlyId == id) && kind.showsAyah })
        for ((id, kind) in all) {
            if (onlyId != null && id != onlyId) continue
            runCatching { manager.updateAppWidget(id, views(context, manager, id, kind, frame, tint)) }
        }
        schedule(context, frame.now, all.any { it.second.showsAyah })
    }

    /** Bitmap of one widget as it looks now, for the configure preview. */
    suspend fun preview(context: Context, id: Int, appearance: GlassAppearance, tint: GlassTint): Bitmap? {
        val kind = kindOf(context, id) ?: return null
        val frame = frame(context, kind.showsAyah)
        val (wDp, hDp) = sizeDp(context, AppWidgetManager.getInstance(context).getAppWidgetOptions(id), kind)
        val size = WidgetSize.fromDp(wDp, hDp, 800_000f)
        val dp = size.width / wDp
        val art = art(context, kind, size, dp, appearance, frame, tint)
        val slot = clockSlot(kind, size.width.toFloat(), size.height.toFloat()) ?: return art
        val time = GlassArt.time(context, slot.width().roundToInt(), slot.height().roundToInt(), dp,
            frame.now, frame.twentyFour)
        Canvas(art).drawBitmap(time, slot.left, slot.top, null)
        return art
    }

    private class Frame(val now: ZonedDateTime, val snapshot: CalendarSnapshot,
                        val ayah: WidgetDailyAyah?, val ayahLabel: String, val twentyFour: Boolean)

    private suspend fun frame(context: Context, needsAyah: Boolean): Frame {
        val entry = entry(context)
        val now = ZonedDateTime.now()
        val localized = ArabicRtl.wrap(context)
        return Frame(
            now = now,
            snapshot = CalendarSnapshot.at(now),
            ayah = if (needsAyah) runCatching { dailyAyah(context, entry, dailyAyahSlot(now)) }.getOrNull() else null,
            ayahLabel = localized.getString(R.string.daily_ayah),
            twentyFour = DateFormat.is24HourFormat(context),
        )
    }

    private suspend fun dailyAyah(context: Context, entry: CalendarWidgetEntryPoint, slot: Long): WidgetDailyAyah? {
        val language = ArabicRtl.currentTag(context)
        cachedAyah?.takeIf { it.slot == slot && it.language == language }?.let { return it }
        val ayah = entry.mushaf().loadDailyAyah(slot)
        if (ayah.text.isBlank()) return null
        val localized = ArabicRtl.wrap(context)
        val arabic = ayah.surahName.ifBlank { localized.getString(R.string.surah_fallback, EasternArabic.format(ayah.ref.surah)) }
        val name = SurahNames.displayName(language, ayah.ref.surah, arabic)
        val caption = localized.getString(R.string.daily_ayah_meta, name, EasternArabic.format(ayah.ref.ayah))
        val fonts = entry.fonts()
        val face = runCatching { fonts.loadUthmanicTypeface() }.getOrNull()
        // Glass is dark-tinted with white ink, so the night palette of the page font reads best.
        val pageFace = runCatching { fonts.loadExactPageTypeface(ayah.page, night = true) }.getOrNull()
        val result = WidgetDailyAyah(slot, language, ayah.text, caption, face, pageFace, ayah.glyphWords)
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

    private fun clockSlot(kind: GlassKind, width: Float, height: Float) = kind.calendarLayout?.let {
        android.graphics.RectF(0f, height * it.clockStart, width * GlassArt.CLOCK_DIGIT_WIDTH, height * it.clockEnd)
    }

    private fun art(context: Context, kind: GlassKind, size: WidgetSize, dp: Float, appearance: GlassAppearance, frame: Frame, tint: GlassTint): Bitmap {
        val layout = kind.calendarLayout
        return if (layout == null) {
            GlassArt.ayah(context, size, dp, frame.ayah, frame.ayahLabel, tint, appearance.density)
        } else {
            GlassArt.calendar(
                context, size, dp, frame.snapshot, appearance.levantine, frame.ayah, frame.ayahLabel,
                layout, tint, appearance.density,
            )
        }
    }

    private fun views(context: Context, manager: AppWidgetManager, id: Int, kind: GlassKind, frame: Frame, tint: GlassTint): RemoteViews {
        val (wDp, hDp) = sizeDp(context, manager.getAppWidgetOptions(id), kind)
        val size = WidgetSize.fromDp(wDp, hDp)
        val dp = size.width / wDp
        val appearance = GlassPrefs.appearance(context, id)
        val views = RemoteViews(context.packageName, kind.layout)
        views.setImageViewBitmap(R.id.glass_art, art(context, kind, size, dp, appearance, frame, tint))
        val ayahText = frame.ayah?.takeIf { kind.showsAyah }?.let { "${frame.ayahLabel}: ${it.text} — ${it.caption}" }
        val description = if (kind.calendarLayout == null) {
            ayahText ?: frame.ayahLabel
        } else {
            listOfNotNull(GlassArt.description(ArabicRtl.wrap(context), frame.snapshot, appearance.levantine, showGreeting = kind == GlassKind.DAY), ayahText)
                .joinToString("، ")
        }
        views.setContentDescription(R.id.glass_art, description)
        clockSlot(kind, wDp, hDp)?.let { slot ->
            // The platform TextClock keeps the minutes current with the phone's own digits; no alarms needed.
            views.setTextViewTextSize(R.id.glass_textclock, TypedValue.COMPLEX_UNIT_DIP,
                GlassArt.clockTextSize(slot.width(), slot.height()))
            views.setViewPadding(R.id.glass_textclock, 0, 0,
                (GlassArt.CLOCK_DIGIT_PADDING_DP * context.resources.displayMetrics.density).roundToInt(), 0)
        }
        views.setOnClickPendingIntent(R.id.glass_root, openApp(context))
        if (kind.showsAyah) views.setOnClickPendingIntent(R.id.glass_ayah_hit, openDailyAyah(context))
        return views
    }

    private fun openApp(context: Context) = PendingIntent.getActivity(context, 700,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun openDailyAyah(context: Context) = PendingIntent.getActivity(context, 701,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(EXTRA_OPEN_DAILY_AYAH, true),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun refreshAlarm(context: Context): PendingIntent = PendingIntent.getBroadcast(context, 2,
        Intent(context, CalendarWidget::class.java).setAction(REFRESH), PendingIntent.FLAG_IMMUTABLE)

    private fun legacyTick(context: Context): PendingIntent = PendingIntent.getBroadcast(context, 1,
        Intent(context, CalendarWidget::class.java).setAction(LEGACY_TICK), PendingIntent.FLAG_IMMUTABLE)

    fun cancelAlarms(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        alarms.cancel(legacyTick(context))
        alarms.cancel(refreshAlarm(context))
    }

    /** Next greeting change or midnight, inexact (no exact-alarm permission). Also drops the old per-minute tick. */
    private fun schedule(context: Context, now: ZonedDateTime, needsAyah: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        alarms.cancel(legacyTick(context))
        val greetingOrDate = Greeting.nextWidgetRefresh(now)
        val next = if (needsAyah) minOf(greetingOrDate, nextDailyAyahBoundary(now)) else greetingOrDate
        alarms.setAndAllowWhileIdle(AlarmManager.RTC, next.toInstant().toEpochMilli(), refreshAlarm(context))
    }
}
