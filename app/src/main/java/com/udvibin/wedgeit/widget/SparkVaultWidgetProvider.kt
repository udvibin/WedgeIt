package com.udvibin.wedgeit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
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
            val sparks = SparkRouter.pruneExpiredSparks(persisted.sparks, System.currentTimeMillis()).take(3)
            val isDark = app.container.uiState.value.resolvedMood == ResolvedMood.MIDNIGHT_TIDE

            val cardBg = if (isDark) R.drawable.bg_tidal_card_midnight else R.drawable.bg_tidal_card_day
            val primary = if (isDark) 0xFFF4EFE6.toInt() else 0xFF162933.toInt()
            val secondary = if (isDark) 0xFFA9BEC6.toInt() else 0xFF4A626D.toInt()
            val pillBg = if (isDark) R.drawable.bg_tidal_pill_dark else R.drawable.bg_tidal_pill_light

            val rv = RemoteViews(context.packageName, R.layout.widget_spark_vault)
            rv.setInt(R.id.spark_root, "setBackgroundResource", cardBg)
            rv.setTextColor(R.id.tv_spark_header, secondary)
            rv.setInt(R.id.btn_spark_watch, "setBackgroundResource", pillBg)
            rv.setInt(R.id.btn_spark_task, "setBackgroundResource", pillBg)
            rv.setTextColor(R.id.btn_spark_watch, primary)
            rv.setTextColor(R.id.btn_spark_task, primary)

            val rowIds = intArrayOf(R.id.tv_spark_0, R.id.tv_spark_1, R.id.tv_spark_2)
            rowIds.forEach {
                rv.setTextViewText(it, "")
                rv.setTextColor(it, primary)
            }
            if (sparks.isEmpty()) {
                rv.setTextViewText(R.id.tv_spark_0, "• Clear horizon — capture a spark below")
            } else {
                sparks.forEachIndexed { idx, s ->
                    val prefix = if (s.pinned) "★ " else "• "
                    rv.setTextViewText(rowIds[idx], "$prefix${s.text}")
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
