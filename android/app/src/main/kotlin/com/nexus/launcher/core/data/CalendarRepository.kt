package com.nexus.launcher.core.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

data class UpcomingCalendarEvent(
    val id: Long,
    val title: String,
    val start: LocalDateTime,
    val allDay: Boolean
)

class CalendarRepository(private val context: Context) {
    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun loadUpcomingEvents(limit: Int = 3): List<UpcomingCalendarEvent> =
        withContext(Dispatchers.IO) {
            if (!hasCalendarPermission()) return@withContext emptyList()
            val nowMillis = System.currentTimeMillis()
            val endMillis = nowMillis + 7L * 24L * 60L * 60L * 1000L

            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, nowMillis)
            ContentUris.appendId(builder, endMillis)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY
            )

            runCatching {
                val results = mutableListOf<UpcomingCalendarEvent>()
                context.contentResolver.query(
                    builder.build(),
                    projection,
                    null,
                    null,
                    "${CalendarContract.Instances.BEGIN} ASC"
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                    val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                    val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                    val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                    while (cursor.moveToNext() && results.size < limit) {
                        val title = cursor.getString(titleIdx).orEmpty().ifBlank { "Untitled event" }
                        val begin = cursor.getLong(beginIdx)
                        val allDay = cursor.getInt(allDayIdx) == 1
                        results += UpcomingCalendarEvent(
                            id = cursor.getLong(idIdx),
                            title = title,
                            start = LocalDateTime.ofInstant(
                                Instant.ofEpochMilli(begin),
                                ZoneId.systemDefault()
                            ),
                            allDay = allDay
                        )
                    }
                }
                results
            }.getOrDefault(emptyList())
        }
}
