package com.udvibin.wedgeit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.udvibin.wedgeit.R
import com.udvibin.wedgeit.WedgeItApp
import com.udvibin.wedgeit.domain.ResolvedMood
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AiRadarWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? WedgeItApp
        when (intent.action) {
            ACTION_QUIET -> {
                val pending = goAsync()
                scope.launch {
                    try {
                        app?.container?.dismissCurrentRadarDrops()
                    } finally {
                        pending.finish()
                    }
                }
            }
            ACTION_REFRESH -> {
                val pending = goAsync()
                scope.launch {
                    try {
                        app?.container?.refreshAll(force = true)
                    } finally {
                        pending.finish()
                    }
                }
            }
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val pending = goAsync()
        scope.launch {
            try {
                updateWidgets(context, manager, ids)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_QUIET = "com.udvibin.wedgeit.RADAR_QUIET"
        const val ACTION_REFRESH = "com.udvibin.wedgeit.RADAR_REFRESH"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, AiRadarWidgetProvider::class.java))
            if (ids.isEmpty()) return
            updateWidgets(context, manager, ids)
        }

        private suspend fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val app = context.applicationContext as? WedgeItApp ?: return
            val persisted = app.container.store.getCurrent()
            val activeDrops = persisted.cache.radarDrops.filterNot { it.id in persisted.dismissedRadarIds }
            val mood = app.container.uiState.value.resolvedMood

            val cardBg = when (mood) {
                ResolvedMood.SUMMER_DAY -> R.drawable.bg_tidal_card_day
                ResolvedMood.GOLDEN_HOUR -> R.drawable.bg_tidal_card_golden
                ResolvedMood.MIDNIGHT_TIDE -> R.drawable.bg_tidal_card_midnight
            }
            val skyBmp = TidalCanvasRenderer.renderTidalSky(360, 180, mood)

            val rv = RemoteViews(context.packageName, R.layout.widget_ai_radar)
            rv.setInt(R.id.radar_root, "setBackgroundResource", cardBg)
            rv.setImageViewBitmap(R.id.iv_radar_backdrop, skyBmp)
            rv.setViewVisibility(R.id.pb_radar_sunset, if (mood == ResolvedMood.GOLDEN_HOUR) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_radar_noon, if (mood == ResolvedMood.SUMMER_DAY) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_radar_midnight, if (mood == ResolvedMood.MIDNIGHT_TIDE) View.VISIBLE else View.GONE)

            if (activeDrops.isEmpty()) {
                rv.setTextViewText(R.id.tv_radar_label, "RADAR")
                rv.setTextViewText(R.id.tv_radar_headline, "All quiet")
                rv.setTextViewTextSize(R.id.tv_radar_headline, TypedValue.COMPLEX_UNIT_SP, 26f)
                rv.setTextViewText(R.id.tv_radar_sub, "OpenAI · Android Dev")
                rv.setTextViewText(R.id.btn_radar_action, "↻")
                rv.setOnClickPendingIntent(R.id.tv_radar_headline, WidgetIntents.openMain(context, 301, "HUB"))
                rv.setOnClickPendingIntent(
                    R.id.btn_radar_action,
                    WidgetIntents.broadcast(context, AiRadarWidgetProvider::class.java, ACTION_REFRESH, 302)
                )
            } else {
                val top = activeDrops.first()
                rv.setTextViewText(R.id.tv_radar_label, "DROP · ${top.tag}")
                rv.setTextViewText(R.id.tv_radar_headline, top.title)
                rv.setTextViewTextSize(R.id.tv_radar_headline, TypedValue.COMPLEX_UNIT_SP, 17f)
                val extra = if (activeDrops.size > 1) " · +${activeDrops.size - 1}" else ""
                rv.setTextViewText(R.id.tv_radar_sub, "${top.source}$extra")
                rv.setTextViewText(R.id.btn_radar_action, "Quiet")
                rv.setOnClickPendingIntent(R.id.tv_radar_headline, WidgetIntents.openUrl(context, top.url, 303))
                rv.setOnClickPendingIntent(
                    R.id.btn_radar_action,
                    WidgetIntents.broadcast(context, AiRadarWidgetProvider::class.java, ACTION_QUIET, 304)
                )
            }
            manager.updateAppWidget(ids, rv)
        }
    }
}
