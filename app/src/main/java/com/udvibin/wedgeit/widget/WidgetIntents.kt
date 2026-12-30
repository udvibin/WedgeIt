package com.udvibin.wedgeit.widget

import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import com.udvibin.wedgeit.domain.DeepLinkBuilder
import com.udvibin.wedgeit.domain.MovieItem
import com.udvibin.wedgeit.domain.SparkType
import com.udvibin.wedgeit.domain.TicketingApp
import com.udvibin.wedgeit.ui.MainActivity
import com.udvibin.wedgeit.ui.QuickCaptureActivity

object WidgetIntents {

    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun openMain(context: Context, requestCode: Int, targetTab: String? = null): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (targetTab != null) putExtra(MainActivity.EXTRA_OPEN_TAB, targetTab)
        }
        return PendingIntent.getActivity(context, requestCode, intent, FLAGS)
    }

    fun openAlarms(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val resolved = intent.resolveActivity(context.packageManager) != null
        val target = if (resolved) intent else Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(context, requestCode, target, FLAGS)
    }

    fun openWeather(context: Context, requestCode: Int): PendingIntent {
        val pm = context.packageManager
        val weatherIntent = listOf(
            Intent("android.intent.action.MAIN").apply { setPackage("com.sec.android.daemonapp") },
            Intent(Intent.ACTION_VIEW, Uri.parse("dynact://velour/weather/ProxyActivity")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=weather"))
        ).firstOrNull { candidate ->
            candidate.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            candidate.resolveActivity(pm) != null
        } ?: Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(context, requestCode, weatherIntent, FLAGS)
    }

    fun openCalendar(context: Context, eventId: Long?, epochMs: Long, requestCode: Int): PendingIntent {
        val uri = if (eventId != null && eventId > 0L) {
            ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        } else {
            CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(epochMs.toString()).build()
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val resolved = intent.resolveActivity(context.packageManager) != null
        val target = if (resolved) intent else Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "HUB")
        }
        return PendingIntent.getActivity(context, requestCode, target, FLAGS)
    }

    fun openUrl(context: Context, url: String, requestCode: Int): PendingIntent {
        val safeUrl = url.takeIf { it.startsWith("http") } ?: "https://news.ycombinator.com"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(context, requestCode, intent, FLAGS)
    }

    fun openTicketing(
        context: Context,
        preferredApp: TicketingApp,
        cityName: String,
        requestCode: Int
    ): PendingIntent {
        val launch = context.packageManager.getLaunchIntentForPackage(preferredApp.packageName)
        val intent = if (launch != null) {
            launch.apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        } else {
            Intent(Intent.ACTION_VIEW, Uri.parse(DeepLinkBuilder.ticketingWebUrl(preferredApp, cityName))).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }
        return PendingIntent.getActivity(context, requestCode, intent, FLAGS)
    }

    fun openMovie(
        context: Context,
        movie: MovieItem,
        preferredApp: TicketingApp,
        cityName: String,
        isWatchlistTab: Boolean,
        requestCode: Int
    ): PendingIntent {
        return if (isWatchlistTab || !movie.inTheatres) {
            openUrl(context, DeepLinkBuilder.letterboxdFilmUrl(movie), requestCode)
        } else {
            openTicketing(context, preferredApp, cityName, requestCode)
        }
    }

    fun openQuickCapture(context: Context, type: SparkType, requestCode: Int): PendingIntent {
        val intent = Intent(context, QuickCaptureActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(QuickCaptureActivity.EXTRA_SPARK_TYPE, type.name)
        }
        return PendingIntent.getActivity(context, requestCode, intent, FLAGS)
    }

    fun broadcast(context: Context, receiverClass: Class<*>, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, receiverClass).apply { this.action = action }
        return PendingIntent.getBroadcast(context, requestCode, intent, FLAGS)
    }
}
