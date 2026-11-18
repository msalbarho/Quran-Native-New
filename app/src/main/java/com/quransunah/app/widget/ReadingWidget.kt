package com.quransunah.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.quransunah.app.MainActivity
import com.quransunah.app.R
import com.quransunah.app.core.ArabicRtl
import com.quransunah.app.data.prefs.UserPreferences
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReadingWidgetEntryPoint { fun preferences(): UserPreferences }

class ReadingWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val preferences = EntryPointAccessors.fromApplication(context.applicationContext, ReadingWidgetEntryPoint::class.java).preferences()
                refresh(context, preferences.settings.first().lastPage, ids)
            } finally { pending.finish() }
        }
    }

    companion object {
        fun refresh(context: Context, page: Int, ids: IntArray? = null) {
            val manager = AppWidgetManager.getInstance(context)
            val widgetIds = ids ?: manager.getAppWidgetIds(ComponentName(context, ReadingWidget::class.java))
            if (widgetIds.isEmpty()) return
            val localized = ArabicRtl.wrap(context)
            val open = PendingIntent.getActivity(context, 604,
                Intent(context, MainActivity::class.java).putExtra("open_last_reading", true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val views = RemoteViews(context.packageName, R.layout.reading_widget).apply {
                setTextViewText(R.id.widget_title, localized.getString(R.string.widget_reading))
                setTextViewText(R.id.widget_page, localized.getString(R.string.widget_page, page))
                setOnClickPendingIntent(R.id.widget_root, open)
                setContentDescription(R.id.widget_root, localized.getString(R.string.widget_reading) + " · " + localized.getString(R.string.widget_page, page))
            }
            manager.updateAppWidget(widgetIds, views)
        }
    }
}
