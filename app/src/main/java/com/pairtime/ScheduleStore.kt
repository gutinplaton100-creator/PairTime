
package com.pairtime

import android.content.Context
import java.time.LocalTime

object ScheduleStore {
    private const val PREF = "pairtime"
    private const val KEY = "csv"

    fun csv(context: Context): String {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val saved = p.getString(KEY, null)

        if (saved != null) return saved

        return context.assets.open("schedule.csv")
            .bufferedReader()
            .use { it.readText() }
    }

    fun save(context: Context, text: String) {
        parse(text)
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, text)
            .apply()
    }

    fun lessons(context: Context): List<Lesson> {
        return parse(csv(context))
    }

    fun parse(text: String): List<Lesson> {
        return text.lineSequence()
            .drop(1)
            .filter { it.isNotBlank() }
            .mapIndexed { i, line ->
                val p = line.split(",", limit = 5)

                require(p.size == 5) {
                    "Строка ${i + 2}: нужно 5 столбцов"
                }

                Lesson(
                    p[0].trim().uppercase(),
                    LocalTime.parse(p[1].trim()),
                    LocalTime.parse(p[2].trim()),
                    p[3].trim(),
                    p[4].trim()
                )
            }
            .sortedWith(
                compareBy<Lesson>(
                    { dayIndex(it.weekday) },
                    { it.start }
                )
            )
            .toList()
    }

    fun dayIndex(day: String) =
        listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
            .indexOf(day)
            .let { if (it < 0) 7 else it }

    fun key(day: Int) =
        listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")[day - 1]
}
