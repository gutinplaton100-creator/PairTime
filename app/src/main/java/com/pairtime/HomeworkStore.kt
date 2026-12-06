package com.pairtime

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime

data class Homework(
    val id: Long,
    val subject: String,
    val description: String,
    val dueAt: LocalDateTime,
    val completed: Boolean = false
)

object HomeworkStore {
    private const val PREFS = "pairtime_homework"
    private const val KEY = "homework_list"

    fun all(context: Context): List<Homework> {
        val raw = context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).getString(KEY, "[]") ?: "[]"

        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                try {
                    val item = array.getJSONObject(index)
                    Homework(
                        id = item.getLong("id"),
                        subject = item.getString("subject"),
                        description = item.optString("description", ""),
                        dueAt = LocalDateTime.parse(item.getString("dueAt")),
                        completed = item.optBoolean("completed", false)
                    )
                } catch (_: Exception) {
                    null
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(context: Context, homework: Homework) {
        val items = all(context).toMutableList()
        val index = items.indexOfFirst { it.id == homework.id }

        if (index >= 0) {
            items[index] = homework
        } else {
            items.add(homework)
        }

        write(context, items)
    }

    fun delete(context: Context, id: Long) {
        write(context, all(context).filterNot { it.id == id })
    }

    fun setCompleted(context: Context, id: Long, completed: Boolean) {
        val item = all(context).firstOrNull { it.id == id } ?: return
        save(context, item.copy(completed = completed))
    }

    private fun write(context: Context, items: List<Homework>) {
        val array = JSONArray()

        items.forEach { homework ->
            array.put(
                JSONObject().apply {
                    put("id", homework.id)
                    put("subject", homework.subject)
                    put("description", homework.description)
                    put("dueAt", homework.dueAt.toString())
                    put("completed", homework.completed)
                }
            )
        }

        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .putString(KEY, array.toString())
            .apply()
    }
}
