package com.pairtime

import java.time.LocalTime

data class Lesson(val weekday: String, val start: LocalTime, val end: LocalTime, val subject: String, val room: String) {
    fun timeLabel() = "${start}–${end}"
}
