package com.udvibin.wedgeit.widget

import android.content.Context

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching { OnePagerWidgetProvider.updateAll(context) }
        runCatching { CinemaFrameWidgetProvider.updateAll(context) }
        runCatching { AiRadarWidgetProvider.updateAll(context) }
        runCatching { SparkVaultWidgetProvider.updateAll(context) }
    }
}
