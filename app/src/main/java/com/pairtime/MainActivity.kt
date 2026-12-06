package com.pairtime

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {

    private val pick = 44
    private lateinit var page: LinearLayout
    private lateinit var theme: PairTheme

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        theme = ThemeManager.current(this)
        render()

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                55
            )
        }

        AlarmPlanner.plan(this)
        RefreshScheduler.ensure(this)
    }

    override fun onResume() {
        super.onResume()
        if (::page.isInitialized) {
            render()
            ScheduleWidget.updateAll(this)
        }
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
            } else {
                0
            }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(theme.background)
            isFillViewport = true
            clipToPadding = false
        }

        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(26), dp(22), dp(32))
        }

        scroll.addView(
            page,
            android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(scroll)

        val now = LocalDateTime.now()
        val state = TimeEngine.state(ScheduleStore.lessons(this), now)

        // Заголовок
        addText(page, "PairTime", 30f, theme.text, true)
        addText(
            page,
            "ТВОЁ УЧЕБНОЕ РАСПИСАНИЕ",
            11f,
            theme.secondary,
            true,
            top = 3
        )

        val date = now.format(
            DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru"))
        ).replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale("ru")) else it.toString()
        }

        addText(page, date, 15f, theme.secondary, top = 16, bottom = 20)

        // Карточка текущего / следующего занятия
        val mainCard = card(page)

        val current = state.current
        val next = state.next

        when {
            current != null -> {
                addText(mainCard, "СЕЙЧАС ИДЁТ ЗАНЯТИЕ", 11f, theme.accent, true)
                addText(mainCard, current.subject, 25f, theme.text, true, top = 12)
                addText(
                    mainCard,
                    "${current.start} — ${current.end}  •  Кабинет ${current.room}",
                    14f,
                    theme.secondary,
                    top = 7
                )

                val total = Duration.between(current.start, current.end)
                    .seconds.coerceAtLeast(1)
                val elapsed = Duration.between(
                    current.start,
                    now.toLocalTime()
                ).seconds.coerceIn(0, total)

                val progress = ProgressBar(
                    this,
                    null,
                    android.R.attr.progressBarStyleHorizontal
                ).apply {
                    max = 1000
                    this.progress = ((elapsed * 1000) / total).toInt()
                    progressTintList = ColorStateList.valueOf(theme.accent)
                    progressBackgroundTintList =
                        ColorStateList.valueOf(theme.outline)
                }

                mainCard.addView(
                    progress,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(7)
                    ).apply {
                        topMargin = dp(20)
                    }
                )

                addText(
                    mainCard,
                    "До конца занятия: ${minutesUntil(now.toLocalDate().atTime(current.end))} мин.",
                    14f,
                    theme.secondary,
                    top = 10
                )
            }

            next != null -> {
                addText(mainCard, "СЛЕДУЮЩЕЕ ЗАНЯТИЕ", 11f, theme.accent, true)
                addText(mainCard, next.subject, 25f, theme.text, true, top = 12)
                addText(
                    mainCard,
                    "${next.start} — ${next.end}  •  Кабинет ${next.room}",
                    14f,
                    theme.secondary,
                    top = 7
                )
                addText(
                    mainCard,
                    "Начнётся через ${minutesUntil(now.toLocalDate().atTime(next.start))} мин.",
                    14f,
                    theme.accent,
                    true,
                    top = 16
                )
            }

            else -> {
                addText(mainCard, "СЕГОДНЯ", 11f, theme.accent, true)
                addText(
                    mainCard,
                    state.label,
                    22f,
                    theme.text,
                    true,
                    top = 12
                )
                addText(
                    mainCard,
                    if (state.today.isEmpty()) {
                        "Сегодня можно отдохнуть — занятий нет."
                    } else {
                        "Все занятия на сегодня завершены."
                    },
                    14f,
                    theme.secondary,
                    top = 8
                )

                if (state.tomorrow.isNotEmpty()) {
                    val first = state.tomorrow.first()
                    addText(
                        mainCard,
                        "Ближайшее занятие: ${first.subject}, ${first.start}",
                        14f,
                        theme.accent,
                        true,
                        top = 16
                    )
                }
            }
        }

        // Расписание
        val showToday = state.today.isNotEmpty() &&
            (current != null || next != null)

        val lessons = if (showToday) state.today else state.tomorrow
        val scheduleTitle = when {
            showToday -> "Расписание на сегодня"
            lessons.isNotEmpty() -> "Следующий учебный день"
            else -> "Расписание"
        }

        addText(page, scheduleTitle, 20f, theme.text, true, top = 8, bottom = 12)

        if (lessons.isEmpty()) {
            val emptyCard = card(page)
            addText(
                emptyCard,
                "Пока нет занятий для отображения.",
                14f,
                theme.secondary
            )
        } else {
            lessons.forEach { lesson ->
                addLessonRow(page, lesson)
            }
        }
                 // Домашние задания
        val homeworkItems = HomeworkStore.all(this)
        val pendingHomework = homeworkItems.count { !it.completed }

        val homeworkCard = card(page)

        addText(
            homeworkCard,
            "Домашние задания",
            18f,
            theme.text,
            true
        )

        addText(
            homeworkCard,
            if (pendingHomework == 0) {
                "Все задания выполнены. Отличная работа!"
            } else {
                "Заданий осталось: $pendingHomework"
            },
            14f,
            theme.secondary,
            top = 7
        )

        addActionButton(
            homeworkCard,
            "Открыть задания",
            true
        ) {
            startActivity(Intent(this, HomeworkActivity::class.java))
        }

        // Быстрые действия
        addText(page, "Быстрые действия", 20f, theme.text, true, top = 14, bottom = 12)

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        page.addView(
            actions,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(18)
            }
        )

        addActionButton(actions, "Импорт CSV", false) {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "text/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(intent, pick)
        }

        addActionButton(actions, "Обновить", true) {
            ScheduleWidget.updateAll(this)
            AlarmPlanner.plan(this)
            RefreshScheduler.ensure(this)
            Toast.makeText(
                this,
                "Виджет и напоминания обновлены",
                Toast.LENGTH_SHORT
            ).show()
            render()
        }

        // Выбор темы
        val themeCard = card(page)
        addText(themeCard, "Внешний вид", 19f, theme.text, true)
        addText(
            themeCard,
            "Выбери оформление PairTime",
            13f,
            theme.secondary,
            top = 5,
            bottom = 14
        )

        val choices = PairTheme.entries.toList()
        choices.chunked(2).forEach { group ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            themeCard.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(8)
                }
            )

            group.forEach { option ->
                addThemeChoice(row, option)
            }

            if (group.size == 1) {
                row.addView(
                    View(this),
                    LinearLayout.LayoutParams(0, dp(48), 1f)
                )
            }
        }

        addText(
            page,
            "PairTime • расписание всегда под рукой",
            12f,
            theme.secondary,
            top = 8
        )
    }

    private fun addLessonRow(parent: LinearLayout, lesson: Lesson) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(theme.card, 17)
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }

        parent.addView(
            row,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(8)
            }
        )

        val time = TextView(this).apply {
            text = lesson.start.toString()
            textSize = 14f
            setTextColor(theme.accent)
            typeface = Typeface.DEFAULT_BOLD
        }

        row.addView(
            time,
            LinearLayout.LayoutParams(dp(64), LinearLayout.LayoutParams.WRAP_CONTENT)
        )

        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        row.addView(
            details,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )

        addText(details, lesson.subject, 15f, theme.text, true)
        addText(
            details,
            "${lesson.start}–${lesson.end}  •  Каб. ${lesson.room}",
            12f,
            theme.secondary,
            top = 4
        )
    }

    private fun addThemeChoice(parent: LinearLayout, option: PairTheme) {
        val selected = option == theme

        val chip = TextView(this).apply {
            text = if (selected) "✓  ${option.title}" else option.title
            textSize = 14f
            gravity = Gravity.CENTER
            typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            setTextColor(if (selected) theme.onAccent else theme.text)
            background = rounded(
                if (selected) theme.accent else theme.surface,
                15
            )
            isClickable = true
            isFocusable = true
            setPadding(dp(8), dp(10), dp(8), dp(10))
            setOnClickListener {
                ThemeManager.set(this@MainActivity, option)
                theme = option
                ScheduleWidget.updateAll(this@MainActivity)
                render()
                Toast.makeText(
                    this@MainActivity,
                    "Тема: ${option.title}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        parent.addView(
            chip,
            LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginEnd = dp(8)
            }
        )
    }

    private fun addActionButton(
        parent: LinearLayout,
        label: String,
        primary: Boolean,
        action: () -> Unit
    ) {
        val button = TextView(this).apply {
            text = label
            textSize = 14f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (primary) theme.onAccent else theme.text)
            background = rounded(
                if (primary) theme.accent else theme.surface,
                16
            )
            isClickable = true
            isFocusable = true
            setPadding(dp(8), dp(16), dp(8), dp(16))
            setOnClickListener { action() }
        }

        parent.addView(
            button,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8)
            }
        )
    }

    private fun card(parent: LinearLayout): LinearLayout {
        val result = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(theme.card, 23)
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }

        parent.addView(
            result,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(14)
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
    ): TextView {
        val view = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            includeFontPadding = false
        }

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

        return view
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), theme.outline)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun minutesUntil(target: LocalDateTime): Long {
        val seconds = Duration.between(LocalDateTime.now(), target)
            .seconds.coerceAtLeast(0)
        return (seconds + 59) / 60
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == pick && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return

            try {
                val text = contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: error("Не удалось прочитать файл")

                ScheduleStore.save(this, text)
                AlarmPlanner.plan(this)
                RefreshScheduler.ensure(this)
                ScheduleWidget.updateAll(this)
                render()

                Toast.makeText(
                    this,
                    "Расписание импортировано",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Ошибка CSV: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
