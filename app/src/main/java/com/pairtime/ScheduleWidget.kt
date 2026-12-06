package com.pairtime

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class ScheduleWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
        AlarmPlanner.plan(context)
        RefreshScheduler.ensure(context)
    }

    companion object {
        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val now = LocalDateTime.now()
            val state = TimeEngine.state(ScheduleStore.lessons(context), now)
            val views = RemoteViews(context.packageName, R.layout.widget)
            val theme = ThemeManager.current(context)

            // Цвета выбранной темы
            views.setInt(R.id.widget_root, "setBackgroundColor", theme.background)
            views.setInt(R.id.widget_header, "setBackgroundColor", theme.accent)
            views.setInt(R.id.widget_refresh, "setBackgroundColor", theme.accent)

            views.setTextColor(R.id.widget_day, theme.onAccent)
            views.setTextColor(R.id.widget_refresh, theme.onAccent)
            views.setTextColor(R.id.widget_current, theme.text)
            views.setTextColor(R.id.widget_next, theme.secondary)
            views.setTextColor(R.id.widget_today, theme.secondary)

            val date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru")))
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("ru")) else it.toString() }
            views.setTextViewText(R.id.widget_day, "PairTime • $date")

            val current = state.current
            val next = state.next

            // Прогресс текущего занятия от 0 до 100%
            if (current != null) {
                val total = Duration.between(current.start, current.end).toMillis()
                val elapsed = Duration.between(
                    current.start,
                    now.toLocalTime()
                ).toMillis()

                val progress = if (total > 0) {
                    ((elapsed * 100) / total).toInt().coerceIn(0, 100)
                } else {
                    0
                }

                views.setViewVisibility(
                    R.id.widget_progress,
                    android.view.View.VISIBLE
                )
                views.setProgressBar(
                    R.id.widget_progress,
                    100,
                    progress,
                    false
                )
            } else {
                views.setViewVisibility(
                    R.id.widget_progress,
                    android.view.View.GONE
                )
                views.setProgressBar(
                    R.id.widget_progress,
                    100,
                    0,
                    false
                )
            }
            val currentText = when {
                current != null -> {
                    val left = minutesUntil(now, now.toLocalDate().atTime(current.end))
                    "СЕЙЧАС: ${current.subject}\nДо конца: $left мин • каб. ${current.room}"
                }
                next != null -> {
                    val left = minutesUntil(now, now.toLocalDate().atTime(next.start))
                    "Сейчас свободное время\nДо занятия: $left мин"
                }
                state.today.isEmpty() -> "Сегодня занятий нет"
                else -> "На сегодня занятия закончились"
            }
            views.setTextViewText(R.id.widget_current, currentText)

            val nextText = when {
                next != null -> "ДАЛЕЕ: ${next.subject} • ${next.start} • каб. ${next.room}"
                current != null -> "Следующего занятия сегодня нет"
                state.tomorrow.isNotEmpty() -> "Завтра/далее: ${state.tomorrow.first().subject} • ${state.tomorrow.first().start}"
                else -> "Ближайших занятий нет"
            }
            views.setTextViewText(R.id.widget_next, nextText)

            val showToday = state.today.isNotEmpty() && (current != null || next != null)
            val list = if (showToday) state.today else state.tomorrow
            val heading = if (showToday) "Сегодня" else if (list.isNotEmpty()) "Далее" else "Расписание"
            val lines = list.take(8).joinToString("\n") { "${it.start}  ${it.subject}" }
            views.setTextViewText(R.id.widget_today,
                if (lines.isBlank()) "$heading: занятий нет" else "$heading:\n$lines")

            val open = PendingIntent.getActivity(
                context, 7001, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, open)

            val refresh = PendingIntent.getBroadcast(
                context, 7002, Intent(context, WidgetRefreshReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh, refresh)
            manager.updateAppWidget(id, views)
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, ScheduleWidget::class.java))
                .forEach { update(context, manager, it) }
        }

        private fun minutesUntil(now: LocalDateTime, target: LocalDateTime): Long {
            val seconds = Duration.between(now, target).seconds.coerceAtLeast(0)
            return (seconds + 59) / 60
        }
    }
}
