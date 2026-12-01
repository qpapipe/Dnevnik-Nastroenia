package com.example.mooddiary

import android.app.AlertDialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// График настроения: каждая запись это точка, точки соединены линией
class ChartView(
    context: Context,
    private val moods: List<Int>,
    private val first: String,
    private val last: String,
    private val colors: IntArray,
    private val names: Array<String>
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = context.resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val left = 96f * d
        val right = 16f * d
        val top = 16f * d
        val bottom = 32f * d
        val plotW = w - left - right
        val plotH = h - top - bottom
        paint.textSize = 11f * d
        for (level in 1..5) {
            val y = top + plotH - (level - 1) / 4f * plotH
            paint.color = Color.parseColor("#E0DDD5")
            paint.strokeWidth = 1f * d
            canvas.drawLine(left, y, w - right, y, paint)
            paint.color = Color.GRAY
            canvas.drawText(names[level - 1], 4f * d, y + 4f * d, paint)
        }
        val n = moods.size
        val xs = FloatArray(n)
        val ys = FloatArray(n)
        for (i in 0 until n) {
            xs[i] = if (n > 1) left + plotW * i / (n - 1) else left + plotW / 2
            ys[i] = top + plotH - (moods[i] - 1) / 4f * plotH
        }
        paint.color = Color.parseColor("#3F4FA8")
        paint.strokeWidth = 3f * d
        for (i in 1 until n) {
            canvas.drawLine(xs[i - 1], ys[i - 1], xs[i], ys[i], paint)
        }
        for (i in 0 until n) {
            paint.color = colors[moods[i] - 1]
            canvas.drawCircle(xs[i], ys[i], 8f * d, paint)
        }
        paint.color = Color.GRAY
        canvas.drawText(first, left, h - 8f * d, paint)
        canvas.drawText(last, w - right - paint.measureText(last), h - 8f * d, paint)
    }
}

class MainActivity : AppCompatActivity() {

    private lateinit var db: Db
    private val names = arrayOf("Очень плохо", "Плохо", "Нейтрально", "Хорошо", "Отлично")
    private val colors = intArrayOf(
        Color.parseColor("#4F5D95"), Color.parseColor("#7BA7D1"), Color.parseColor("#BFC7A8"),
        Color.parseColor("#F2C46D"), Color.parseColor("#F08A5D")
    )
    private val accent = Color.parseColor("#3F4FA8")
    private val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val fullFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = Db(this)
        showHome()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun text(s: String, size: Float, bold: Boolean = false, color: Int = Color.parseColor("#23262B")): TextView {
        val t = TextView(this)
        t.text = s
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, android.graphics.Typeface.BOLD)
        t.setPadding(0, dp(4), 0, dp(4))
        return t
    }

    private fun button(s: String, primary: Boolean, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = s
        b.isAllCaps = false
        b.textSize = 16f
        val d = GradientDrawable()
        d.cornerRadius = dp(16).toFloat()
        d.setColor(if (primary) accent else Color.WHITE)
        d.setStroke(dp(1), accent)
        b.background = d
        b.setTextColor(if (primary) Color.WHITE else accent)
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52))
        lp.setMargins(0, dp(6), 0, dp(6))
        b.layoutParams = lp
        b.setOnClickListener { onClick() }
        return b
    }

    private fun circle(color: Int, size: Int, selected: Boolean): View {
        val v = View(this)
        val d = GradientDrawable()
        d.shape = GradientDrawable.OVAL
        d.setColor(color)
        if (selected) d.setStroke(dp(4), accent)
        v.background = d
        v.layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
        return v
    }

    private fun block(color: Int, height: Int): View {
        val v = View(this)
        val d = GradientDrawable()
        d.cornerRadius = dp(20).toFloat()
        d.setColor(color)
        v.background = d
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(height))
        lp.setMargins(0, dp(8), 0, dp(12))
        v.layoutParams = lp
        return v
    }

    // Общий каркас экрана: содержимое + нижняя навигация (tab -1 = без навигации)
    private fun screen(tab: Int, build: LinearLayout.() -> Unit) {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.parseColor("#F6F4F0"))
        val content = LinearLayout(this)
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(20), dp(40), dp(20), dp(20))
        content.build()
        val scroll = ScrollView(this)
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        if (tab >= 0) {
            val nav = LinearLayout(this)
            nav.orientation = LinearLayout.HORIZONTAL
            nav.setBackgroundColor(Color.WHITE)
            val items = arrayOf("Главная", "История", "Статистика")
            for (i in items.indices) {
                val t = TextView(this)
                t.text = items[i]
                t.gravity = Gravity.CENTER
                t.textSize = 14f
                t.setTextColor(if (i == tab) accent else Color.GRAY)
                if (i == tab) t.setTypeface(t.typeface, android.graphics.Typeface.BOLD)
                t.setOnClickListener {
                    when (i) {
                        0 -> showHome()
                        1 -> showHistory()
                        else -> showStats(7)
                    }
                }
                nav.addView(t, LinearLayout.LayoutParams(0, dp(64), 1f))
            }
            root.addView(nav)
        }
        setContentView(root)
    }

    // SCR-03 Главный экран
    private fun showHome() {
        val last = db.all().firstOrNull()
        screen(0) {
            addView(text(SimpleDateFormat("d MMMM", Locale("ru")).format(Date()), 14f, false, Color.GRAY))
            addView(text("Оттенки дня", 28f, true))
            if (last != null) {
                addView(text("Последняя запись: " + names[last.mood - 1], 16f))
                addView(block(colors[last.mood - 1], 120))
            } else {
                addView(text("Как вы сегодня? Отметьте первое настроение.", 16f))
            }
            addView(button("Добавить запись", true) { showForm(null) })
        }
    }

    // SCR-06 Создание и редактирование записи
    private fun showForm(edit: Entry?) {
        var selected = if (edit != null) edit.mood - 1 else -1
        screen(-1) {
            addView(button("Назад", false) { if (edit != null) showDetails(edit) else showHome() })
            addView(text(if (edit != null) "Изменить запись" else "Новая запись", 26f, true))
            addView(text("Как вы себя чувствуете?", 16f))
            val row = LinearLayout(this@MainActivity)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER
            val labels = TextView(this@MainActivity)
            fun draw() {
                row.removeAllViews()
                for (i in 0..4) {
                    val c = circle(colors[i], 52, i == selected)
                    val lp = LinearLayout.LayoutParams(dp(52), dp(52))
                    lp.setMargins(dp(6), dp(12), dp(6), dp(12))
                    c.layoutParams = lp
                    c.setOnClickListener {
                        selected = i
                        labels.text = names[i]
                        draw()
                    }
                    row.addView(c)
                }
            }
            labels.text = if (selected >= 0) names[selected] else "Настроение не выбрано"
            labels.textSize = 16f
            draw()
            addView(row)
            addView(labels)
            addView(text("Заметка", 14f, false, Color.GRAY))
            val note = EditText(this@MainActivity)
            note.setText(edit?.note ?: "")
            note.hint = "Что произошло сегодня?"
            note.minLines = 4
            note.gravity = Gravity.TOP
            addView(note)
            addView(button("Сохранить", true) {
                if (selected < 0) {
                    Toast.makeText(this@MainActivity, "Выберите настроение", Toast.LENGTH_SHORT).show()
                } else if (edit != null) {
                    db.update(edit.id, selected + 1, note.text.toString().trim())
                    showHistory()
                } else {
                    val ok = db.add(fullFmt.format(Date()), selected + 1, note.text.toString().trim())
                    if (ok) showResult(selected + 1) else showError()
                }
            })
        }
    }

    // SCR-10 Оттенок дня
    private fun showResult(mood: Int) {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER
        root.setBackgroundColor(colors[mood - 1])
        root.setPadding(dp(24), dp(24), dp(24), dp(24))
        root.addView(text("Ваш оттенок дня", 16f))
        root.addView(text(names[mood - 1], 40f, true))
        root.addView(button("Готово", false) { showHome() })
        setContentView(root)
    }

    // SCR-08 Ошибка сохранения
    private fun showError() {
        screen(-1) {
            addView(text("Не удалось сохранить запись", 24f, true, Color.parseColor("#B3261E")))
            addView(text("Попробуйте ещё раз.", 16f))
            addView(button("Повторить", true) { showForm(null) })
        }
    }

    // SCR-04 История + пустое состояние SCR-08
    private fun showHistory() {
        val all = db.all()
        screen(1) {
            addView(text("История", 28f, true))
            if (all.isEmpty()) {
                addView(text("Пока нет записей", 20f, true))
                addView(text("Отметьте первое настроение, и здесь появится история.", 16f))
                addView(button("Добавить запись", true) { showForm(null) })
            } else {
                for (e in all) {
                    val row = LinearLayout(this@MainActivity)
                    row.orientation = LinearLayout.HORIZONTAL
                    row.gravity = Gravity.CENTER_VERTICAL
                    row.setPadding(0, dp(8), 0, dp(8))
                    row.addView(circle(colors[e.mood - 1], 40, false))
                    val col = LinearLayout(this@MainActivity)
                    col.orientation = LinearLayout.VERTICAL
                    col.setPadding(dp(14), 0, 0, 0)
                    col.addView(text(names[e.mood - 1], 16f, true))
                    col.addView(text(e.date, 13f, false, Color.GRAY))
                    if (e.note.isNotEmpty()) col.addView(text(e.note, 14f))
                    row.addView(col)
                    row.setOnClickListener { showDetails(e) }
                    addView(row)
                }
            }
        }
    }

    // SCR-05 Детали записи
    private fun showDetails(e: Entry) {
        screen(-1) {
            addView(button("Назад", false) { showHistory() })
            addView(text(e.date, 14f, false, Color.GRAY))
            addView(text(names[e.mood - 1], 28f, true))
            addView(block(colors[e.mood - 1], 120))
            addView(text(if (e.note.isEmpty()) "Заметки нет" else e.note, 16f))
            addView(button("Редактировать", true) { showForm(e) })
            addView(button("Удалить", false) {
                AlertDialog.Builder(this@MainActivity)
                    .setMessage("Удалить запись?")
                    .setPositiveButton("Удалить") { _, _ ->
                        db.delete(e.id)
                        showHistory()
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            })
        }
    }

    // SCR-07 Статистика (неделя / месяц) + экран «мало данных»
    private fun showStats(days: Int) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        val start = dayFmt.format(cal.time)
        val period = db.all().filter { it.date >= start }.reversed()
        screen(2) {
            addView(text("Статистика", 28f, true))
            val row = LinearLayout(this@MainActivity)
            row.orientation = LinearLayout.HORIZONTAL
            val b1 = button("Неделя", days == 7) { showStats(7) }
            val b2 = button("Месяц", days == 30) { showStats(30) }
            row.addView(b1, LinearLayout.LayoutParams(0, dp(52), 1f))
            row.addView(b2, LinearLayout.LayoutParams(0, dp(52), 1f))
            addView(row)
            if (period.size < 2) {
                addView(text("Мало данных", 20f, true))
                addView(text("Нужно хотя бы две записи за выбранный период, чтобы построить график.", 16f))
                addView(button("Добавить запись", true) { showForm(null) })
            } else {
                val f = period.first().date
                val l = period.last().date
                val firstLabel = f.substring(8, 10) + "." + f.substring(5, 7)
                val lastLabel = l.substring(8, 10) + "." + l.substring(5, 7)
                addView(text("Динамика настроения по записям", 14f, false, Color.GRAY))
                val chart = ChartView(this@MainActivity, period.map { it.mood }, firstLabel, lastLabel, colors, names)
                addView(chart, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(260)))
                val common = period.groupBy { it.mood }.maxByOrNull { it.value.size }!!.key
                addView(text("Чаще всего: " + names[common - 1], 18f, true))
                addView(text("Записей за период: " + period.size, 14f, false, Color.GRAY))
            }
        }
    }
}
