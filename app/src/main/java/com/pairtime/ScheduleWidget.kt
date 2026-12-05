package com.pairtime

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class ScheduleWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
        AlarmPlanner.plan(context)
    }
    companion object {
        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val s = TimeEngine.state(ScheduleStore.lessons(context))
            val v = RemoteViews(context.packageName, R.layout.widget)
            val date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM"))
            v.setTextViewText(R.id.widget_day, "PairTime • $date")
            val c = s.current
            val n = s.next
            v.setTextViewText(R.id.widget_current, if (c != null) "СЕЙЧАС: ${c.subject}\n${c.start}–${c.end} • каб. ${c.room}" else if (n != null) "СЕЙЧАС: Перемена\nСледующее занятие в ${n.start}" else s.label)
            v.setTextViewText(R.id.widget_next, if (n != null) "ДАЛЕЕ: ${n.subject} • ${n.start} • каб. ${n.room}" else if (c != null) "Следующего занятия сегодня нет" else "Завтра: ${s.tomorrow.firstOrNull()?.subject ?: "нет занятий"}")
            val list = if (s.today.isNotEmpty() && (c != null || n != null)) s.today else s.tomorrow
            val caption = if (list === s.today) "Сегодня" else "Далее"
            val lines = list.take(7).joinToString("\n") { "${it.start}  ${it.subject}" }
            v.setTextViewText(R.id.widget_today, "$caption:\n$lines")
            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.widget_refresh, open)
            manager.updateAppWidget(id, v)
        }
        fun updateAll(context: Context) {
            val m = AppWidgetManager.getInstance(context)
            m.getAppWidgetIds(android.content.ComponentName(context, ScheduleWidget::class.java)).forEach { update(context, m, it) }
        }
    }
}
