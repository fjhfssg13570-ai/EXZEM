package com.exzem.app

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var panel: LinearLayout
    private lateinit var body: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var params: WindowManager.LayoutParams

    private val green = Color.rgb(0, 255, 120)
    private val dark = Color.rgb(7, 12, 10)
    private val card = Color.rgb(16, 27, 21)
    private val white = Color.WHITE
    private val history = mutableListOf<Int>()

    private var page = "DICE"
    private var collapsed = false

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()

    private fun background(
        color: Int,
        stroke: Int = green,
        radius: Int = 16
    ) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }

    private fun label(
        value: String,
        size: Float = 14f,
        color: Int = white
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        setPadding(dp(10), dp(9), dp(10), dp(9))
    }

    private fun button(
        value: String,
        action: () -> Unit
    ) = Button(this).apply {
        text = value
        textSize = 11f
        isAllCaps = false
        setTextColor(white)
        background = background(card, green, 12)
        minHeight = dp(44)
        setPadding(dp(4), 0, dp(4), 0)
        setOnClickListener { action() }
    }

    private fun section(value: String) {
        body.addView(
            label(value, 16f, green).apply {
                setTypeface(null, Typeface.BOLD)
            }
        )
    }

    private fun line() {
        val divider = View(this).apply {
            setBackgroundColor(Color.rgb(35, 75, 50))
        }
        body.addView(
            divider,
            LinearLayout.LayoutParams(
                -1, dp(1)
            )
        )
    }

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        params = WindowManager.LayoutParams(
            dp(330),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(8)
            y = dp(100)
        }

        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = background(dark, green, 20)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), dp(4), dp(5), dp(4))
        }

        val logo = label("👑 EXZEM", 23f, green).apply {
            setTypeface(null, Typeface.BOLD)
        }

        val online = label("● ONLINE", 10f, green)

        val collapse = button("−") {
            collapsed = !collapsed
            scroll.visibility =
                if (collapsed) View.GONE else View.VISIBLE
        }

        val close = button("✕") {
            stopSelf()
        }

        header.addView(
            logo,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )
        header.addView(online)
        header.addView(collapse)
        header.addView(close)

        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(8), dp(4), dp(8))
        }

        scroll = ScrollView(this).apply {
            addView(body)
        }

        panel.addView(header)
        panel.addView(
            scroll,
            LinearLayout.LayoutParams(-1, dp(440))
        )

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        listOf("DICE", "BLACKJACK", "INFO").forEach { tab ->
            tabs.addView(
                button(tab) {
                    page = tab
                    render()
                },
                LinearLayout.LayoutParams(0, dp(44), 1f)
            )
        }

        body.addView(tabs)
        line()

        val drag = object : View.OnTouchListener {
            var sx = 0
            var sy = 0
            var tx = 0f
            var ty = 0f

            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        sx = params.x
                        sy = params.y
                        tx = e.rawX
                        ty = e.rawY
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        params.x = sx + (tx - e.rawX).toInt()
                        params.y = sy + (e.rawY - ty).toInt()
                        wm.updateViewLayout(panel, params)
                        return true
                    }
                }
                return true
            }
        }

        logo.setOnTouchListener(drag)
        online.setOnTouchListener(drag)

        wm.addView(panel, params)
        render()
    }

    private fun render() {
        while (body.childCount > 1) {
            body.removeViewAt(1)
        }

        when (page) {
            "DICE" -> dicePage()
            "BLACKJACK" -> blackjackPage()
            else -> infoPage()
        }
    }

    private fun dicePage() {
        section("🎲 DICE ANALYZER")
        body.addView(label("Выбери выпавшую сумму:"))

        for (group in (2..12).toList().chunked(4)) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL

            group.forEach { number ->
                row.addView(
                    button(number.toString()) {
                        history.add(number)
                        render()
                    },
                    LinearLayout.LayoutParams(0, dp(45), 1f)
                )
            }

            while (row.childCount < 4) {
                row.addView(
                    View(this),
                    LinearLayout.LayoutParams(0, dp(45), 1f)
                )
            }

            body.addView(row)
        }

        line()

        body.addView(
            label("Всего бросков: ${history.size}", 16f, green)
        )

        val recent = if (history.isEmpty()) {
            "История пока пустая"
        } else {
            history.takeLast(15).joinToString(" • ")
        }

        body.addView(label("Последние результаты:\n$recent"))

        section("СТАТИСТИКА")

        for (n in 2..12) {
            val ways = when (n) {
                2, 12 -> 1
                3, 11 -> 2
                4, 10 -> 3
                5, 9 -> 4
                6, 8 -> 5
                else -> 6
            }

            val count = history.count { it == n }
            val percent = ways / 36.0 * 100

            body.addView(
                label(
                    "$n  |  Выпало: $count  |  Теория: %.2f%%".format(percent),
                    12f
                )
            )
        }

        line()

        val controls = LinearLayout(this)

        controls.addView(
            button("ОТМЕНИТЬ") {
                if (history.isNotEmpty()) {
                    history.removeAt(history.lastIndex)
                    render()
                }
            },
            LinearLayout.LayoutParams(0, dp(45), 1f)
        )

        controls.addView(
            button("СБРОСИТЬ") {
                history.clear()
                render()
            },
            LinearLayout.LayoutParams(0, dp(45), 1f)
        )

        body.addView(controls)

        body.addView(
            label(
                "Теория рассчитана для двух честных кубиков. " +
                "Прошлые результаты не предсказывают следующий бросок.",
                10f,
                Color.LTGRAY
            )
        )
    }

    private fun blackjackPage() {
        section("♠ BLACKJACK ANALYZER")
        body.addView(
            label("Введи сумму очков своих карт.")
        )

        val input = android.widget.EditText(this).apply {
            hint = "Например: 16"
            setHintTextColor(Color.GRAY)
            setTextColor(white)
            textSize = 18f
            inputType = 2
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = background(card, green)
        }

        body.addView(input)

        body.addView(
            label("Открытая карта дилера:")
        )

        val dealer = android.widget.EditText(this).apply {
            hint = "Например: 10"
            setHintTextColor(Color.GRAY)
            setTextColor(white)
            textSize = 18f
            inputType = 2
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = background(card, green)
        }

        body.addView(dealer)

        val result = label(
            "Здесь появится подсказка.",
            16f,
            green
        )

        body.addView(
            button("РАССЧИТАТЬ") {
                val total = input.text.toString().toIntOrNull()
                val enemy = dealer.text.toString().toIntOrNull()

                result.text = when {
                    total == null || enemy == null ->
                        "Введи оба значения."

                    total !in 2..31 || enemy !in 1..11 ->
                        "Проверь введённые значения."

                    total > 21 ->
                        "ПЕРЕБОР!"

                    total == 21 ->
                        "21! Обычно стоит остановиться."

                    total >= 17 ->
                        "Совет: остановиться."

                    total <= 11 ->
                        "Совет: взять карту."

                    enemy in 2..6 ->
                        "Совет: рассмотреть остановку."

                    else ->
                        "Совет: рассмотреть ещё одну карту."
                }
            }
        )

        body.addView(result)

        body.addView(
            label(
                "Это упрощённая подсказка. Она не гарантирует выигрыш " +
                "и не учитывает все правила конкретного стола.",
                10f,
                Color.LTGRAY
            )
        )
    }

    private fun infoPage() {
        section("⚙ EXZEM ULTIMATE")
        body.addView(label("Версия: 1.0"))
        body.addView(label("Оформление: BLACK • NEON GREEN"))
        body.addView(label("Статус: локальная панель"))
        line()
        section("ВОЗМОЖНОСТИ")
        body.addView(label("✓ Плавающее меню"))
        body.addView(label("✓ Перемещение панели"))
        body.addView(label("✓ DICE Analyzer"))
        body.addView(label("✓ Blackjack Analyzer"))
        body.addView(label("✓ История результатов"))
        line()
        body.addView(
            label(
                "EXZEM — вспомогательное приложение. " +
                "Оно не изменяет серверные параметры игры.",
                11f,
                Color.LTGRAY
            )
        )
    }

    override fun onDestroy() {
        if (::panel.isInitialized && panel.isAttachedToWindow) {
            wm.removeView(panel)
        }
        super.onDestroy()
    }
}
