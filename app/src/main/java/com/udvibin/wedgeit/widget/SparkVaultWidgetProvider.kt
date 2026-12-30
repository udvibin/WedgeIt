package com.udvibin.wedgeit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.udvibin.wedgeit.R
import com.udvibin.wedgeit.WedgeItApp
import com.udvibin.wedgeit.domain.ResolvedMood
import com.udvibin.wedgeit.domain.SparkRouter
import com.udvibin.wedgeit.domain.SparkType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SparkVaultWidgetProvider : AppWidgetProvider() {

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
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SparkVaultWidgetProvider::class.java))
            if (ids.isEmpty()) return
            updateWidgets(context, manager, ids)
        }

        private suspend fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val app = context.applicationContext as? WedgeItApp ?: return
            val persisted = app.container.store.getCurrent()
            val sparks = SparkRouter.pruneExpiredSparks(persisted.sparks, System.currentTimeMillis()).take(2)
            val mood = app.container.uiState.value.resolvedMood

            val cardBg = when (mood) {
                ResolvedMood.SUMMER_DAY -> R.drawable.bg_tidal_card_day
                ResolvedMood.GOLDEN_HOUR -> R.drawable.bg_tidal_card_golden
                ResolvedMood.MIDNIGHT_TIDE -> R.drawable.bg_tidal_card_midnight
            }
            val skyBmp = TidalCanvasRenderer.renderTidalSky(360, 180, mood)

            val rv = RemoteViews(context.packageName, R.layout.widget_spark_vault)
            rv.setInt(R.id.spark_root, "setBackgroundResource", cardBg)
            rv.setImageViewBitmap(R.id.iv_spark_backdrop, skyBmp)
            rv.setViewVisibility(R.id.pb_spark_sunset, if (mood == ResolvedMood.GOLDEN_HOUR) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_spark_noon, if (mood == ResolvedMood.SUMMER_DAY) View.VISIBLE else View.GONE)
            rv.setViewVisibility(R.id.pb_spark_midnight, if (mood == ResolvedMood.MIDNIGHT_TIDE) View.VISIBLE else View.GONE)

            rv.setTextViewText(R.id.tv_spark_0, "")
            rv.setTextViewText(R.id.tv_spark_1, "")
            if (sparks.isEmpty()) {
                rv.setTextViewText(R.id.tv_spark_0, "Clear horizon — capture a spark")
            } else {
                sparks.forEachIndexed { idx, s ->
                    val prefix = if (s.pinned) "★ " else ""
                    rv.setTextViewText(if (idx == 0) R.id.tv_spark_0 else R.id.tv_spark_1, "$prefix${s.text}")
                }
            }

            rv.setOnClickPendingIntent(R.id.spark_list_box, WidgetIntents.openMain(context, 401, "HUB"))
            rv.setOnClickPendingIntent(R.id.btn_spark_idea, WidgetIntents.openQuickCapture(context, SparkType.IDEA, 402))
            rv.setOnClickPendingIntent(R.id.btn_spark_watch, WidgetIntents.openQuickCapture(context, SparkType.WATCH, 403))
            rv.setOnClickPendingIntent(R.id.btn_spark_task, WidgetIntents.openQuickCapture(context, SparkType.TASK, 404))
            manager.updateAppWidget(ids, rv)
        }
    }
}
