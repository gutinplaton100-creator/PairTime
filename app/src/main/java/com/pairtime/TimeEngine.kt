package com.pairtime

import java.time.*

data class DayState(val current: Lesson?, val next: Lesson?, val today: List<Lesson>, val tomorrow: List<Lesson>, val label: String)

object TimeEngine {
    fun state(lessons: List<Lesson>, now: LocalDateTime = LocalDateTime.now()): DayState {
        val key = ScheduleStore.key(now.dayOfWeek.value)
        val today = lessons.filter { it.weekday == key }
        val current = today.firstOrNull { !now.toLocalTime().isBefore(it.start) && now.toLocalTime().isBefore(it.end) }
        val next = today.firstOrNull { now.toLocalTime().isBefore(it.start) }
        val tomorrowDate = now.toLocalDate().plusDays(1)
        var d = tomorrowDate
        var tomorrow = emptyList<Lesson>()
        repeat(7) {
            if (tomorrow.isEmpty()) {
                tomorrow = lessons.filter { it.weekday == ScheduleStore.key(d.dayOfWeek.value) }
                if (tomorrow.isEmpty()) d = d.plusDays(1)
            }
        }
        val label = when {
            current != null -> "Сейчас идёт"
            next != null -> "До следующего занятия"
            today.isEmpty() -> "Сегодня занятий нет"
            else -> "На сегодня занятия закончились"
        }
        return DayState(current, next, today, tomorrow, label)
    }
}
