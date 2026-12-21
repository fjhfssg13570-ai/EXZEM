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
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs
import java.util.Locale

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var panel: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var bubble: TextView
    private lateinit var panelParams: WindowManager.LayoutParams
    private lateinit var bubbleParams: WindowManager.LayoutParams

    private val green = Color.rgb(0, 255, 105)
    private val dark = Color.rgb(4, 10, 7)
    private val card = Color.rgb(13, 25, 17)
    private val white = Color.WHITE

    private val history = mutableListOf<Int>()
    private var page = "DICE"
    private var minimized = false

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Int = 14) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), green)
        }

    private fun text(
        value: String,
        size: Float = 13f,
        color: Int = white
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        setPadding(dp(8), dp(7), dp(8), dp(7))
    }

    private fun button(value: String, action: () -> Unit) =
        Button(this).apply {
            text = value
            textSize = 11f
            isAllCaps = false
            setTextColor(white)
            background = shape(card, 12)
            minHeight = dp(42)
            setPadding(dp(3), 0, dp(3), 0)
            setOnClickListener { action() }
        }

    private fun heading(value: String) {
        content.addView(
            text(value, 16f, green).apply {
                setTypeface(null, Typeface.BOLD)
            }
        )
    }

    private fun divider() {
        content.addView(
            View(this).apply {
                setBackgroundColor(Color.rgb(30, 75, 43))
            },
            LinearLayout.LayoutParams(-1, dp(1))
        )
    }

    override fun onCreate() {
        super.onCreate()

        try {
            wm = getSystemService(WINDOW_SERVICE) as WindowManager

            panelParams = WindowManager.LayoutParams(
                dp(350),
                dp(430),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(5)
                y = dp(70)
            }

            panel = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(7), dp(7), dp(7), dp(7))
                background = shape(dark, 20)
            }

            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val logo = text("♛  EXZEM ULTIMATE", 20f, green).apply {
                setTypeface(null, Typeface.BOLD)
            }

            header.addView(
                logo,
                LinearLayout.LayoutParams(0, dp(48), 1f)
            )

            header.addView(
                button("−") { minimizePanel() },
                LinearLayout.LayoutParams(dp(42), dp(42))
            )

            header.addView(
                button("×") { stopSelf() },
                LinearLayout.LayoutParams(dp(42), dp(42))
            )

            panel.addView(header)
            divider()

            val main = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val nav = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(5), dp(5), 0)
            }

            val scroll = ScrollView(this)

            content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(7), dp(5), dp(3), dp(5))
            }

            scroll.addView(content)

            val items = listOf(
                "🎲 DICE" to "DICE",
                "♠ BLACKJACK" to "BLACKJACK",
                "⚙ НАСТРОЙКИ" to "SETTINGS",
                "▥ СТАТИСТИКА" to "STATS",
                "ⓘ О ПРИЛОЖЕНИИ" to "ABOUT"
            )

            items.forEach { item ->
                nav.addView(
                    button(item.first) {
                        page = item.second
                        render()
                    },
                    LinearLayout.LayoutParams(-1, dp(48)).apply {
                        bottomMargin = dp(5)
                    }
                )
            }

            main.addView(
                nav,
                LinearLayout.LayoutParams(dp(112), -1)
            )

            main.addView(
                scroll,
                LinearLayout.LayoutParams(0, -1, 1f)
            )

            panel.addView(
                main,
                LinearLayout.LayoutParams(-1, 0, 1f)
            )

            val drag = object : View.OnTouchListener {
                var startX = 0
                var startY = 0
                var touchX = 0f
                var touchY = 0f

                override fun onTouch(
                    view: View,
                    event: MotionEvent
                ): Boolean {
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            startX = panelParams.x
                            startY = panelParams.y
                            touchX = event.rawX
                            touchY = event.rawY
                            return true
                        }

                        MotionEvent.ACTION_MOVE -> {
                            panelParams.x =
                                startX + (event.rawX - touchX).toInt()
                            panelParams.y =
                                startY + (event.rawY - touchY).toInt()

                            wm.updateViewLayout(panel, panelParams)
                            return true
                        }
                    }
                    return true
                }
            }

            logo.setOnTouchListener(drag)

            createBubble()
            render()

            wm.addView(panel, panelParams)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Ошибка EXZEM: ${e.javaClass.simpleName}: ${e.message ?: "нет подробностей"}",
                Toast.LENGTH_LONG
            ).show()

            stopSelf()
        }
    }

    private fun createBubble() {
        bubbleParams = WindowManager.LayoutParams(
            dp(58),
            dp(58),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(140)
        }

        bubble = TextView(this).apply {
            text = "EX"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(green)
            gravity = Gravity.CENTER
            background = shape(Color.BLACK, 100)
            elevation = dp(10).toFloat()
        }

        bubble.setOnTouchListener(
            object : View.OnTouchListener {
                var downX = 0f
                var downY = 0f
                var startX = 0
                var startY = 0
                var moved = false

                override fun onTouch(
                    view: View,
                    event: MotionEvent
                ): Boolean {
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = event.rawX
                            downY = event.rawY
                            startX = bubbleParams.x
                            startY = bubbleParams.y
                            moved = false
                            return true
                        }

                        MotionEvent.ACTION_MOVE -> {
                            val dx = (event.rawX - downX).toInt()
                            val dy = (event.rawY - downY).toInt()

                            if (abs(dx) + abs(dy) > dp(5)) {
                                moved = true
                            }

                            bubbleParams.x = startX + dx
                            bubbleParams.y = startY + dy

                            wm.updateViewLayout(bubble, bubbleParams)
                            return true
                        }

                        MotionEvent.ACTION_UP -> {
                            if (!moved) restorePanel()
                            return true
                        }
                    }
                    return true
                }
            }
        )
    }

    private fun minimizePanel() {
        if (!minimized) {
            if (bubble.parent == null) {
                wm.addView(bubble, bubbleParams)
            }

            panel.visibility = View.GONE
            minimized = true
        }
    }

    private fun restorePanel() {
        if (minimized) {
            panel.visibility = View.VISIBLE

            if (bubble.parent != null) {
                wm.removeView(bubble)
            }

            minimized = false
        }
    }

    private fun render() {
        content.removeAllViews()

        when (page) {
            "DICE" -> dicePage()
            "BLACKJACK" -> blackjackPage()
            "SETTINGS" -> settingsPage()
            "STATS" -> statsPage()
            else -> aboutPage()
        }
    }

    private fun dicePage() {
        heading("🎲 DICE АНАЛИЗАТОР")
        content.addView(text("Выбери выпавшую сумму:"))

        (2..12).toList().chunked(4).forEach { group ->
            val row = LinearLayout(this)

            group.forEach { number ->
                row.addView(
                    button(number.toString()) {
                        history.add(number)
                        render()
                    },
                    LinearLayout.LayoutParams(0, dp(43), 1f)
                )
            }

            while (row.childCount < 4) {
                row.addView(
                    View(this),
                    LinearLayout.LayoutParams(0, dp(43), 1f)
                )
            }

            content.addView(row)
        }

        divider()
        content.addView(text("Бросков: ${history.size}", 15f, green))

        content.addView(
            text(
                if (history.isEmpty()) "История пока пустая"
                else history.takeLast(15).joinToString(" • ")
            )
        )

        heading("ТЕОРЕТИЧЕСКИЕ ШАНСЫ")

        for (number in 2..12) {
            val ways = when (number) {
                2, 12 -> 1
                3, 11 -> 2
                4, 10 -> 3
                5, 9 -> 4
                6, 8 -> 5
                else -> 6
            }

            val count = history.count { it == number }
            val percent = ways / 36.0 * 100

            content.addView(
                text(
                    "$number • Выпало: $count • Теория: ${
                        String.format(Locale.US, "%.2f", percent)
                    }%",
                    11f
                )
            )
        }

        val row = LinearLayout(this)

        row.addView(
            button("ОТМЕНИТЬ") {
                if (history.isNotEmpty()) {
                    history.removeAt(history.lastIndex)
                    render()
                }
            },
            LinearLayout.LayoutParams(0, dp(43), 1f)
        )

        row.addView(
            button("СБРОСИТЬ") {
                history.clear()
                render()
            },
            LinearLayout.LayoutParams(0, dp(43), 1f)
        )

        content.addView(row)

        content.addView(
            text(
                "Расчёт подходит для двух честных кубиков. " +
                "История не предсказывает следующий бросок.",
                10f,
                Color.LTGRAY
            )
        )
    }

    private fun blackjackPage() {
        heading("♠ BLACKJACK")
        content.addView(text("Сумма очков твоих карт:"))

        val hand = EditText(this).apply {
            hint = "Например, 16"
            setTextColor(white)
            setHintTextColor(Color.GRAY)
            inputType = 2
            background = shape(card)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }

        content.addView(hand)
        content.addView(text("Открытая карта дилера:"))

        val dealer = EditText(this).apply {
            hint = "Например, 10"
            setTextColor(white)
            setHintTextColor(Color.GRAY)
            inputType = 2
            background = shape(card)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }

        content.addView(dealer)

        val result = text("Здесь появится подсказка.", 14f, green)

        content.addView(
            button("РАССЧИТАТЬ") {
                val total = hand.text.toString().toIntOrNull()
                val up = dealer.text.toString().toIntOrNull()

                result.text = when {
                    total == null || up == null ->
                        "Введи оба значения."
                    total !in 2..31 || up !in 1..11 ->
                        "Проверь значения."
                    total > 21 -> "Перебор."
                    total == 21 -> "21 — обычно стоит остановиться."
                    total >= 17 -> "Упрощённая подсказка: остановиться."
                    total <= 11 -> "Упрощённая подсказка: взять карту."
                    up in 2..6 -> "Можно рассмотреть остановку."
                    else -> "Можно рассмотреть ещё одну карту."
                }
            }
        )

        content.addView(result)
        content.addView(
            text(
                "Подсказка упрощённая, не гарантирует выигрыш " +
                "и зависит от правил стола.",
                10f,
                Color.LTGRAY
            )
        )
    }

    private fun settingsPage() {
        heading("⚙ НАСТРОЙКИ ПАНЕЛИ")
        content.addView(
            text("Оформление: чёрный фон • неоново-зелёные элементы")
        )
        content.addView(
            button("СВЕРНУТЬ В КРУЖОК EX") {
                minimizePanel()
            }
        )
        content.addView(
            text("Круглую кнопку можно перетаскивать по экрану.", 11f, Color.LTGRAY)
        )
    }

    private fun statsPage() {
        heading("▥ СТАТИСТИКА")
        content.addView(
            text("Всего записано бросков: ${history.size}", 15f, green)
        )

        for (number in 2..12) {
            content.addView(
                text("Сумма $number: ${history.count { it == number }} раз")
            )
        }

        content.addView(
            button("ОЧИСТИТЬ ИСТОРИЮ") {
                history.clear()
                render()
            }
        )
    }

    private fun aboutPage() {
        heading("ⓘ EXZEM ULTIMATE")
        content.addView(text("Чёрный • Неоново-зелёный"))
        content.addView(text("Плавающая панель с круглым значком EX"))
        content.addView(text("DICE и BLACKJACK — вспомогательные анализаторы"))
        content.addView(
            text(
                "Приложение не меняет серверные параметры игры " +
                "и не вмешивается в её работу.",
                11f,
                Color.LTGRAY
            )
        )
    }

    override fun onDestroy() {
        try {
            if (::bubble.isInitialized && bubble.parent != null) {
                wm.removeView(bubble)
            }

            if (::panel.isInitialized && panel.parent != null) {
                wm.removeView(panel)
            }
        } catch (_: Exception) {
        }

        super.onDestroy()
    }
}
