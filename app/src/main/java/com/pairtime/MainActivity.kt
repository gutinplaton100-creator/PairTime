package com.pairtime

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {
    private val pick = 44
    private lateinit var info: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 30, 28, 24)
            setBackgroundColor(0xFFF1F6FF.toInt())
        }
        val title = TextView(this).apply {
            text = "PairTime"
            textSize = 28f
            setTextColor(0xFF173B66.toInt())
        }
        info = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFF173B66.toInt())
            setPadding(0, 20, 0, 20)
        }
        val import = Button(this).apply { text = "Импортировать CSV расписание" }
        val refresh = Button(this).apply { text = "Обновить виджет и напоминания" }
        val help = TextView(this).apply {
            text = "PairTime обновляет виджет при начале и окончании занятий и периодически в фоне. Android может задерживать фоновые задачи в режиме энергосбережения.\n\nФормат CSV:\nweekday,start,end,subject,room\nMON,08:30,09:15,Название предмета,424\n\nДни: MON, TUE, WED, THU, FRI, SAT, SUN. Время — HH:mm. Названия предметов не должны содержать запятые."
            textSize = 14f
            setTextColor(0xFF496789.toInt())
            setPadding(0, 18, 0, 0)
        }
        root.addView(title)
        root.addView(info)
        root.addView(import)
        root.addView(refresh)
        root.addView(help)
        setContentView(ScrollView(this).apply { addView(root) })

        redraw()
        import.setOnClickListener {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "text/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(intent, pick)
        }
        refresh.setOnClickListener {
            ScheduleWidget.updateAll(this)
            AlarmPlanner.plan(this)
            RefreshScheduler.ensure(this)
            redraw()
            Toast.makeText(this, "Виджет и напоминания обновлены", Toast.LENGTH_SHORT).show()
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 55)
        }
        AlarmPlanner.plan(this)
        RefreshScheduler.ensure(this)
    }

    override fun onResume() {
        super.onResume()
        if (::info.isInitialized) {
            redraw()
            ScheduleWidget.updateAll(this)
        }
    }

    private fun redraw() {
        val now = LocalDateTime.now()
        val state = TimeEngine.state(ScheduleStore.lessons(this), now)
        val date = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru")))
        val current = state.current?.let {
            "СЕЙЧАС: ${it.subject}\n${it.start}–${it.end}, каб. ${it.room}"
        } ?: if (state.next != null) "Сейчас перемена или свободное время" else state.label
        val next = state.next?.let {
            "\nСледующая: ${it.subject}\n${it.start}–${it.end}, каб. ${it.room}"
        } ?: "\nСегодня больше занятий нет"
        val today = state.today.joinToString("\n") { "${it.start} ${it.subject} (${it.room})" }
        info.text = "$date\n\n$current$next\n\nРасписание:\n$today"
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pick && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return
            try {
                val text = contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                ScheduleStore.save(this, text)
                AlarmPlanner.plan(this)
                ScheduleWidget.updateAll(this)
                Toast.makeText(this, "Расписание импортировано", Toast.LENGTH_LONG).show()
                recreate()
            } catch (e: Exception) {
                Toast.makeText(this, "Ошибка CSV: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
