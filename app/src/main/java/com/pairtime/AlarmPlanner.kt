package com.pairtime

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object AlarmPlanner {
    fun plan(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = LocalDateTime.now()
        val lessons = ScheduleStore.lessons(context)
        // Remove previously planned alarms first, so deleted/changed lessons cannot
        // leave stale notifications behind after a CSV import.
        for (offset in 0..8) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            for (index in 0 until 40) {
                for (kind in 0..2) {
                    val existing = PendingIntent.getBroadcast(
                        context, alarmId(date, index, kind),
                        Intent(context, AlarmReceiver::class.java),
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                    if (existing != null) {
                        manager.cancel(existing)
                        existing.cancel()
                    }
                }
            }
        }
        for (offset in 0..8) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            val dayLessons = lessons.filter { it.weekday == ScheduleStore.key(date.dayOfWeek.value) }.sortedBy { it.start }
            dayLessons.forEachIndexed { index, lesson ->
                val continuation = index > 0 && run {
                    val previous = dayLessons[index - 1]
                    previous.subject == lesson.subject && previous.room == lesson.room &&
                        previous.end.plusMinutes(10) == lesson.start
                }
                if (!continuation) {
                    schedule(manager, context, date.atTime(lesson.start).minusMinutes(10), alarmId(date, index, 0), true, lesson)
                }
                schedule(manager, context, date.atTime(lesson.start), alarmId(date, index, 1), false, lesson)
                schedule(manager, context, date.atTime(lesson.end), alarmId(date, index, 2), false, lesson)
            }
        }
    }

    private fun alarmId(date: LocalDate, index: Int, kind: Int): Int =
        date.toEpochDay().rem(100000).toInt() * 100 + index * 3 + kind

    private fun schedule(manager: AlarmManager, context: Context, at: LocalDateTime, id: Int, reminder: Boolean, lesson: Lesson) {
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (millis <= System.currentTimeMillis()) return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("reminder", reminder); putExtra("subject", lesson.subject)
            putExtra("start", lesson.start.toString()); putExtra("room", lesson.room)
        }
        val pending = PendingIntent.getBroadcast(context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (android.os.Build.VERSION.SDK_INT >= 31 && !manager.canScheduleExactAlarms()) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
        } else {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
        }
    }
}
