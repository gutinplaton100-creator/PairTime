package com.pairtime

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class HomeworkActivity : Activity() {

    private lateinit var theme: PairTheme
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::list.isInitialized) render()
    }

    private fun render() {
        theme = ThemeManager.current(this)

        window.statusBarColor = theme.background
        window.navigationBarColor = theme.background

        val light = theme == PairTheme.SNOW || theme == PairTheme.AURORA
        window.decorView.systemUiVisibility =
            if (light) {
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                    View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            } else 0

        val scroll = ScrollView(this).apply {
            setBackgroundColor(theme.background)
            isFillViewport = true
        }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(32))
        }

        scroll.addView(
            page,
            ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(scroll)

        val back = text("‹  Назад", 16f, theme.accent, true).apply {
            setPadding(0, 0, 0, dp(18))
            setOnClickListener { finish() }
        }
        page.addView(back)

        addText(page, "Домашние задания", 26f, theme.text, true)
        addText(
            page,
            "Все задания и сроки сдачи в одном месте",
            14f,
            theme.secondary,
            top = 6,
            bottom = 18
        )

        button(page, "+ Добавить задание", true) {
            showEditor(null)
        }

        val items = HomeworkStore.all(this)
            .sortedWith(compareBy<Homework>({ it.completed }, { it.dueAt }))

        val pending = items.count { !it.completed }
        val completed = items.count { it.completed }

        addText(
            page,
            "В работе: $pending   •   Выполнено: $completed",
            14f,
            theme.secondary,
            true,
            top = 20,
            bottom = 12
        )

        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        page.addView(list)

        if (items.isEmpty()) {
            val empty = card()
            addText(empty, "Пока нет заданий", 17f, theme.text, true)
            addText(
                empty,
                "Нажми «Добавить задание», чтобы записать домашнюю работу.",
                14f,
                theme.secondary,
                top = 8
            )
        } else {
            items.forEach { addHomeworkCard(it) }
        }
    }

    private fun addHomeworkCard(item: Homework) {
        val container = card()
        val overdue = !item.completed && item.dueAt.isBefore(LocalDateTime.now())

        addText(
            container,
            item.subject,
            18f,
            if (item.completed) theme.secondary else theme.text,
            true
        )

        if (item.description.isNotBlank()) {
            addText(
                container,
                item.description,
                14f,
                theme.secondary,
                top = 7
            )
        }

        val formatter = DateTimeFormatter.ofPattern(
            "d MMMM, HH:mm",
            Locale("ru")
        )

        val dueLabel = when {
            item.completed -> "Выполнено"
            overdue -> "Просрочено • ${item.dueAt.format(formatter)}"
            else -> "Срок: ${item.dueAt.format(formatter)}"
        }

        addText(
            container,
            dueLabel,
            13f,
            if (overdue) 0xFFE05A5A.toInt() else theme.accent,
            true,
            top = 12
        )

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val completeLabel = if (item.completed) "Вернуть" else "Выполнено"
        smallAction(actions, completeLabel) {
            HomeworkStore.setCompleted(this, item.id, !item.completed)
            render()
        }

        smallAction(actions, "Изменить") {
            showEditor(item)
        }

        smallAction(actions, "Удалить") {
            AlertDialog.Builder(this)
                .setTitle("Удалить задание?")
                .setMessage(item.subject)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить") { _, _ ->
                    HomeworkStore.delete(this, item.id)
                    render()
                }
                .show()
        }

        container.addView(
            actions,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(14)
            }
        )
    }

    private fun showEditor(existing: Homework?) {
        var dueAt = existing?.dueAt
            ?: LocalDateTime.now().plusDays(1)
                .withHour(18).withMinute(0).withSecond(0).withNano(0)

        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(12), dp(22), dp(4))
        }

        val subjectInput = EditText(this).apply {
            hint = "Предмет"
            setSingleLine(true)
            setText(existing?.subject ?: "")
            setTextColor(theme.text)
            setHintTextColor(theme.secondary)
        }

        val descriptionInput = EditText(this).apply {
            hint = "Что нужно сделать?"
            setText(existing?.description ?: "")
            setTextColor(theme.text)
            setHintTextColor(theme.secondary)
            minLines = 2
            maxLines = 4
            gravity = Gravity.TOP
        }

        val dateButton = text("", 15f, theme.accent, true)
        val timeButton = text("", 15f, theme.accent, true)

        fun updateDateTime() {
            dateButton.text = "Дата сдачи: " +
                dueAt.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
            timeButton.text = "Время сдачи: " +
                dueAt.format(DateTimeFormatter.ofPattern("HH:mm"))
        }

        dateButton.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, day ->
                    dueAt = dueAt.withYear(year)
                        .withMonth(month + 1)
                        .withDayOfMonth(day)
                    updateDateTime()
                },
                dueAt.year,
                dueAt.monthValue - 1,
                dueAt.dayOfMonth
            ).show()
        }

        timeButton.setOnClickListener {
            TimePickerDialog(
                this,
                { _, hour, minute ->
                    dueAt = dueAt.withHour(hour).withMinute(minute)
                    updateDateTime()
                },
                dueAt.hour,
                dueAt.minute,
                true
            ).show()
        }

        updateDateTime()

        form.addView(subjectInput)
        form.addView(descriptionInput)
        form.addView(dateButton)
        form.addView(timeButton)

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Новое задание" else "Изменить задание")
            .setView(form)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val subject = subjectInput.text.toString().trim()

                if (subject.isBlank()) {
                    subjectInput.error = "Укажи предмет"
                    return@setOnClickListener
                }

                HomeworkStore.save(
                    this,
                    Homework(
                        id = existing?.id ?: System.currentTimeMillis(),
                        subject = subject,
                        description = descriptionInput.text.toString().trim(),
                        dueAt = dueAt,
                        completed = existing?.completed ?: false
                    )
                )

                dialog.dismiss()
                render()
            }
        }

        dialog.show()
    }

    private fun card(): LinearLayout {
        val result = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(16), dp(17), dp(16))
            background = rounded(theme.card, 20)
        }

        list.addView(
            result,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }
        )

        return result
    }

    private fun addText(
        parent: LinearLayout,
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false,
        top: Int = 0,
        bottom: Int = 0
    ) {
        val view = text(value, size, color, bold)
        parent.addView(
            view,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(top)
                bottomMargin = dp(bottom)
            }
        )
    }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun button(
        parent: LinearLayout,
        label: String,
        primary: Boolean,
        action: () -> Unit
    ) {
        val view = text(
            label,
            15f,
            if (primary) theme.onAccent else theme.accent,
            true
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = rounded(
                if (primary) theme.accent else theme.card,
                16
            )
            setOnClickListener { action() }
        }

        parent.addView(
            view,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
        )
    }

    private fun smallAction(
        parent: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val view = text(label, 12f, theme.accent, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(9), dp(9), dp(9), dp(9))
            setOnClickListener { action() }
        }

        parent.addView(
            view,
            LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        )
    }

    private fun rounded(color: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), theme.outline)
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
