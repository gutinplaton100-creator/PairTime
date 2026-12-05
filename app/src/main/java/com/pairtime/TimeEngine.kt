package com.pairtime

import java.time.LocalDateTime

data class DayState(
    val current: Lesson?, val next: Lesson?, val today: List<Lesson>,
    val tomorrow: List<Lesson>, val label: String
)

object TimeEngine {
    fun state(lessons: List<Lesson>, now: LocalDateTime = LocalDateTime.now()): DayState {
        val today = lessons.filter { it.weekday == ScheduleStore.key(now.dayOfWeek.value) }
        val time = now.toLocalTime()
        val current = today.firstOrNull { !time.isBefore(it.start) && time.isBefore(it.end) }
        val next = today.firstOrNull { time.isBefore(it.start) }
        var tomorrow = emptyList<Lesson>()
        for (offset in 1..7) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            val found = lessons.filter { it.weekday == ScheduleStore.key(date.dayOfWeek.value) }
            if (found.isNotEmpty()) { tomorrow = found; break }
        }
        val label = when {
            current != null -> "Сейчас идёт занятие"
            next != null -> "До следующего занятия"
            today.isEmpty() -> "Сегодня занятий нет"
            else -> "На сегодня занятия закончились"
        }
        return DayState(current, next, today, tomorrow, label)
    }
}
