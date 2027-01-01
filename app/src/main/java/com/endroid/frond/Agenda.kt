package com.endroid.frond

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Instances
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class Event(val title: String, val time: String)

/** The next events of the coming week. Read on the device only; Frond has no internet access. */
object Agenda {
    fun allowed(context: Context) =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun next(context: Context): List<Event> {
        if (!allowed(context)) return emptyList()
        val now = System.currentTimeMillis()
        val uri = Instances.CONTENT_URI.buildUpon().let {
            ContentUris.appendId(it, now)
            ContentUris.appendId(it, now + 7 * 24 * 60 * 60 * 1000L)
            it.build()
        }
        val events = mutableListOf<Event>()
        try {
            context.contentResolver.query(
                uri,
                arrayOf(Instances.TITLE, Instances.BEGIN, Instances.ALL_DAY),
                "${Instances.VISIBLE} = 1",
                null,
                "${Instances.BEGIN} ASC",
            )?.use {
                while (events.size < 3 && it.moveToNext()) {
                    val start = Date(it.getLong(1))
                    val day = SimpleDateFormat("EEE", Locale.getDefault())
                    val time = if (it.getInt(2) == 1) {
                        // All-day events are stored as midnight UTC.
                        day.timeZone = TimeZone.getTimeZone("UTC")
                        day.format(start)
                    } else {
                        day.format(start) + " " + DateFormat.getTimeFormat(context).format(start)
                    }
                    events += Event(it.getString(0).orEmpty().ifEmpty { "Busy" }, time)
                }
            }
        } catch (e: SecurityException) {
            return emptyList()
        }
        return events
    }
}
