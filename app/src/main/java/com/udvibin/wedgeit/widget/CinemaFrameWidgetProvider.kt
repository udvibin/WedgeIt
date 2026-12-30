package com.udvibin.wedgeit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import com.udvibin.wedgeit.R
import com.udvibin.wedgeit.WedgeItApp
import com.udvibin.wedgeit.domain.CuratedFallbackMovies
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CinemaFrameWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SHUFFLE) {
            val pending = goAsync()
            scope.launch {
                try {
                    (context.applicationContext as? WedgeItApp)?.container?.shuffleCinemaFrame()
                } finally {
                    pending.finish()
                }
            }
        } else {
            super.onReceive(context, intent)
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
        const val ACTION_SHUFFLE = "com.udvibin.wedgeit.CINEMA_FRAME_SHUFFLE"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        suspend fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CinemaFrameWidgetProvider::class.java))
            if (ids.isEmpty()) return
            updateWidgets(context, manager, ids)
        }

        private suspend fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val app = context.applicationContext as? WedgeItApp ?: return
            val persisted = app.container.store.getCurrent()
            val pool = (persisted.cache.theatreMovies + persisted.cache.letterboxdWatchlist + persisted.customWatchlist)
                .distinctBy { it.title }
                .ifEmpty { CuratedFallbackMovies }

            val movie = pool[persisted.cinemaFrameIndex.coerceAtLeast(0) % pool.size]
            val backdropFile = movie.backdropPath?.let { app.container.syncRepository.getCachedBackdropFile(it) }
            val backdropBmp = backdropFile?.takeIf { it.exists() }?.let {
                runCatching {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeFile(it.absolutePath, opts)
                }.getOrNull()
            }
            val extractedPalette = backdropFile?.let { app.container.syncRepository.extractPaletteFromFile(it) }
                ?: movie.presetPaletteHex.takeIf { it.size >= 5 }
                ?: listOf(0xFF102430, 0xFF24757B, 0xFF7BB8B4, 0xFFE8B788, 0xFFF7E9D7)

            val rendered = TidalCanvasRenderer.renderCinemaFrame(backdropBmp, movie, extractedPalette, context)
            backdropBmp?.recycle()

            val rv = RemoteViews(context.packageName, R.layout.widget_cinema_frame)
            rv.setImageViewBitmap(R.id.iv_cinema_frame, rendered)
            rv.setOnClickPendingIntent(
                R.id.iv_cinema_frame,
                WidgetIntents.openMovie(context, movie, persisted.settings.ticketingApp, persisted.settings.manualCityName, true, 201)
            )
            rv.setOnClickPendingIntent(
                R.id.btn_cinema_shuffle,
                WidgetIntents.broadcast(context, CinemaFrameWidgetProvider::class.java, ACTION_SHUFFLE, 202)
            )
            manager.updateAppWidget(ids, rv)
        }
    }
}
