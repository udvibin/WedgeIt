package com.udvibin.wedgeit.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.udvibin.wedgeit.domain.CalendarEventItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Banking-safe read-only Calendar helper using CalendarContract.Instances.
 * Silently returns emptyList() when READ_CALENDAR permission is not granted.
 */
class CalendarHelper(private val context: Context) {

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED

    fun readUpcomingEvents(nowEpochMs: Long, windowHours: Long = 24L, maxCount: Int = 5): List<CalendarEventItem> {
        if (!hasPermission()) return emptyList()
        return runCatching {
            val startMs = nowEpochMs - 15L * 60_000L
            val endMs = nowEpochMs + windowHours * 3_600_000L
            val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(uriBuilder, startMs)
            ContentUris.appendId(uriBuilder, endMs)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.SELF_ATTENDEE_STATUS,
                CalendarContract.Instances.STATUS
            )
            val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
            val zone = ZoneId.systemDefault()
            val results = mutableListOf<CalendarEventItem>()

            context.contentResolver.query(
                uriBuilder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val attIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.SELF_ATTENDEE_STATUS)
                val statusIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.STATUS)

                while (cursor.moveToNext()) {
                    val status = cursor.getInt(statusIdx)
                    val att = cursor.getInt(attIdx)
                    if (status == CalendarContract.Events.STATUS_CANCELED) continue
                    if (att == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED) continue
                    val title = cursor.getString(titleIdx)?.trim().orEmpty()
                    if (title.isBlank()) continue
                    val begin = cursor.getLong(beginIdx)
                    val end = cursor.getLong(endIdx)
                    if (end < nowEpochMs) continue
                    val allDay = cursor.getInt(allDayIdx) == 1
                    val label = if (allDay) {
                        "All day"
                    } else {
                        Instant.ofEpochMilli(begin).atZone(zone).format(timeFmt)
                    }
                    results.add(
                        CalendarEventItem(
                            id = cursor.getLong(idIdx),
                            title = title,
                            startEpochMs = begin,
                            endEpochMs = end,
                            isAllDay = allDay,
                            timeLabel = label
                        )
                    )
                }
            }
            // Prefer upcoming timed events ahead of all-day banners
            results.sortedWith(compareBy<CalendarEventItem> { it.isAllDay }.thenBy { it.startEpochMs })
                .distinctBy { "${it.id}_${it.startEpochMs}" }
                .take(maxCount)
        }.getOrDefault(emptyList())
    }
}
