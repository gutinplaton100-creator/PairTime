package com.pairtime

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.*

object AlarmPlanner {
    fun plan(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = LocalDateTime.now()
        val lessons = ScheduleStore.lessons(context)
        // Plan reminders and refreshes for the coming 8 days. Exact alarms are used only for
        // meaningful timetable events, not a per-second ticking loop.
        for (offset in 0..8) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            val key = ScheduleStore.key(date.dayOfWeek.value)
            lessons.filter { it.weekday == key }.forEachIndexed { index, lesson ->
                schedule(manager, context, date.atTime(lesson.start).minusMinutes(10), 10000 + offset * 1000 + index * 3, true, lesson)
                schedule(manager, context, date.atTime(lesson.start), 10001 + offset * 1000 + index * 3, false, lesson)
                schedule(manager, context, date.atTime(lesson.end), 10002 + offset * 1000 + index * 3, false, lesson)
            }
        }
    }
    private fun schedule(m: AlarmManager, c: Context, at: LocalDateTime, id: Int, reminder: Boolean, lesson: Lesson) {
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (millis <= System.currentTimeMillis()) return
        val i = Intent(c, AlarmReceiver::class.java).apply {
            putExtra("reminder", reminder); putExtra("subject", lesson.subject); putExtra("start", lesson.start.toString()); putExtra("room", lesson.room)
        }
        val pi = PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (android.os.Build.VERSION.SDK_INT >= 31 && !m.canScheduleExactAlarms()) {
            m.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        } else {
            m.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }
    }
}
