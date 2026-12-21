package com.exzem.app

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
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
    private lateinit var nav: LinearLayout
    private lateinit var bubble: TextView
    private lateinit var panelParams: WindowManager.LayoutParams
    private lateinit var bubbleParams: WindowManager.LayoutParams

    private val green = Color.rgb(0, 255, 120)
    private val greenDark = Color.rgb(0, 120, 55)
    private val dark = Color.rgb(5, 8, 7)
    private val card = Color.rgb(15, 22, 18)
    private val card2 = Color.rgb(20, 32, 24)
    private val white = Color.rgb(240, 255, 245)
    private val gray = Color.rgb(145, 165, 150)

    private val history = mutableListOf<Int>()
    private val navViews = mutableListOf<Pair<String, TextView>>()

    private var page = "DICE"
    private var minimized = false
    private var panelAdded = false
    private var bubbleAdded = false

    private var handTotal = 16
    private var dealerCard = 10
    private var blackjackResult = "Выбери значения и нажми «РАССЧИТАТЬ»"

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun shape(
        color: Int,
        radius: Int = 14,
        strokeColor: Int = green,
        strokeWidth: Int = 1
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(strokeWidth), strokeColor)
        }
    }

    private fun label(
        value: String,
        size: Float = 13f,
        color: Int = white,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(9), dp(7), dp(9), dp(7))
            if (bold) setTypeface(null, Typeface.BOLD)
        }
    }

    private fun actionButton(
        value: String,
        action: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(white)
            setTypeface(null, Typeface.BOLD)
            background = shape(card2, 12, greenDark)
            setPadding(dp(5), dp(8), dp(5), dp(8))
            minHeight = dp(42)
            isClickable = true
            setOnClickListener { action() }
        }
    }

    private fun heading(value: String) {
        content.addView(
            label(value, 16f, green, true).apply {
                setPadding(dp(5), dp(12), dp(5), dp(8))
            }
        )
    }

    private fun description(value: String) {
        content.addView(
            label(value, 11f, gray).apply {
                setPadding(dp(6), dp(3), dp(6), dp(7))
            }
        )
    }

    private fun divider(parent: LinearLayout = content) {
        parent.addView(
            View(this).apply {
                background = shape(greenDark, 2, greenDark, 0)
            },
            LinearLayout.LayoutParams(-1, dp(1)).apply {
                topMargin = dp(5)
                bottomMargin = dp(5)
            }
        )
    }

    private fun addGap(parent: LinearLayout, height: Int = 7) {
        parent.addView(
            View(this),
            LinearLayout.LayoutParams(1, dp(height))
        )
    }

    private fun cardBox(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = shape(card, 14, Color.rgb(35, 75, 48))
        }
    }

    private fun addCard(parent: LinearLayout, box: LinearLayout) {
        parent.addView(
            box,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(9)
            }
        )
    }

    override fun onCreate() {
        super.onCreate()

        try {
            wm = getSystemService(WINDOW_SERVICE) as WindowManager

            panelParams = WindowManager.LayoutParams(
                dp(340),
                dp(480),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(5)
                y = dp(55)
            }

            createPanel()
            createBubble()

            render()

            wm.addView(panel, panelParams)
            panelAdded = true

            panel.alpha = 0f
            panel.scaleX = 0.96f
            panel.scaleY = 0.96f

            panel.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220)
                .start()

        } catch (e: Exception) {
            Log.e("EXZEM", "Ошибка запуска панели", e)

            Toast.makeText(
                this,
                "Ошибка EXZEM: ${e.javaClass.simpleName}",
                Toast.LENGTH_LONG
            ).show()

            stopSelf()
        }
    }

    private fun createPanel() {
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = shape(dark, 20, greenDark, 2)
            elevation = dp(15).toFloat()
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val logo = label("EXZEM", 23f, green, true)

        header.addView(
            logo,
            LinearLayout.LayoutParams(0, dp(43), 1f)
        )

        header.addView(
            label("ULTIMATE", 9f, gray, true)
        )

        header.addView(
            actionButton("−") { minimizePanel() },
            LinearLayout.LayoutParams(dp(38), dp(38)).apply {
                leftMargin = dp(5)
            }
        )

        header.addView(
            actionButton("×") { stopSelf() },
            LinearLayout.LayoutParams(dp(38), dp(38)).apply {
                leftMargin = dp(5)
            }
        )

        panel.addView(header)

        val subtitle = label(
            "NEON EDITION  •  GAME TOOLS",
            9f,
            gray,
            true
        )

        panel.addView(subtitle)
        divider(panel)

        val main = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        nav = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(5), dp(5), dp(5))
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isVerticalScrollBarEnabled = false
        }

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(7), dp(5), dp(4), dp(12))
        }

        scroll.addView(content)

        main.addView(
            nav,
            LinearLayout.LayoutParams(dp(105), -1)
        )

        main.addView(
            scroll,
            LinearLayout.LayoutParams(0, -1, 1f)
        )

        panel.addView(
            main,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        createNavigation()
    }

    private fun createNavigation() {
        nav.removeAllViews()
        navViews.clear()

        val items = listOf(
            Triple("🎲", "КОСТИ", "DICE"),
            Triple("♠", "БЛЭКДЖЕК", "BLACKJACK"),
            Triple("⚙", "НАСТРОЙКИ", "SETTINGS"),
            Triple("▤", "СТАТИСТИКА", "STATS"),
            Triple("ⓘ", "О EXZEM", "ABOUT")
        )

        items.forEach { item ->
            val itemView = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(2), dp(8), dp(2), dp(8))
                isClickable = true
                setOnClickListener {
                    page = item.third
                    render()
                }
            }

            val icon = label(item.first, 19f, green, true).apply {
                gravity = Gravity.CENTER
            }

            val name = label(item.second, 8f, white, true).apply {
                gravity = Gravity.CENTER
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                maxLines = 2
            }

            itemView.addView(
                icon,
                LinearLayout.LayoutParams(-1, dp(27))
            )

            itemView.addView(
                name,
                LinearLayout.LayoutParams(-1, dp(30))
            )

            nav.addView(
                itemView,
                LinearLayout.LayoutParams(-1, dp(67)).apply {
                    bottomMargin = dp(5)
                }
            )

            navViews.add(Pair(item.third, name))
        }

        updateNavigation()
    }

    private fun updateNavigation() {
        navViews.forEach { pair ->
            val selected = pair.first == page

            pair.second.setTextColor(
                if (selected) green else gray
            )

            pair.second.background = if (selected) {
                shape(card2, 8, greenDark)
            } else {
                shape(dark, 8, dark, 0)
            }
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
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            setTextColor(green)
            gravity = Gravity.CENTER
            background = shape(Color.BLACK, 100, green, 2)
            elevation = dp(12).toFloat()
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

                            if (bubbleAdded) {
                                wm.updateViewLayout(bubble, bubbleParams)
                            }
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
        try {
            if (!minimized && panelAdded) {
                if (!bubbleAdded) {
                    wm.addView(bubble, bubbleParams)
                    bubbleAdded = true
                }

                panel.animate()
                    .alpha(0f)
                    .setDuration(130)
                    .withEndAction {
                        if (panelAdded) panel.visibility = View.GONE
                    }
                    .start()

                minimized = true
            }
        } catch (e: Exception) {
            Log.e("EXZEM", "Ошибка сворачивания", e)
        }
    }

    private fun restorePanel() {
        try {
            if (minimized && panelAdded) {
                panel.visibility = View.VISIBLE
                panel.alpha = 0f

                panel.animate()
                    .alpha(1f)
                    .setDuration(180)
                    .start()

                if (bubbleAdded) {
                    wm.removeView(bubble)
                    bubbleAdded = false
                }

                minimized = false
            }
        } catch (e: Exception) {
            Log.e("EXZEM", "Ошибка открытия", e)
        }
    }

    private fun render() {
        content.removeAllViews()
        updateNavigation()

        when (page) {
            "DICE" -> dicePage()
            "BLACKJACK" -> blackjackPage()
            "SETTINGS" -> settingsPage()
            "STATS" -> statsPage()
            "ABOUT" -> aboutPage()
        }
    }

    private fun dicePage() {
        heading("🎲 АНАЛИЗАТОР КОСТЕЙ")
        description("Записывай результаты бросков и смотри статистику.")

        val info = cardBox()
        info.addView(label("ВСЕГО БРОСКОВ", 10f, gray, true))
        info.addView(
            label(history.size.toString(), 27f, green, true)
        )
        addCard(content, info)

        heading("ВЫБЕРИ ВЫПАВШУЮ СУММУ")

        (2..12).toList().chunked(3).forEach { group ->
            val row = LinearLayout(this)

            group.forEach { number ->
                row.addView(
                    actionButton(number.toString()) {
                        history.add(number)
                        render()
                    },
                    LinearLayout.LayoutParams(0, dp(43), 1f).apply {
                        rightMargin = dp(4)
                        bottomMargin = dp(5)
                    }
                )
            }

            while (row.childCount < 3) {
                row.addView(
                    View(this),
                    LinearLayout.LayoutParams(0, dp(43), 1f)
                )
            }

            content.addView(row)
        }

        divider()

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
            val percent = ways / 36.0 * 100.0

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            row.addView(
                label(number.toString(), 12f, green, true),
                LinearLayout.LayoutParams(dp(25), dp(29))
            )

            row.addView(
                label(
                    "Выпало: $count",
                    10f,
                    white
                ),
                LinearLayout.LayoutParams(0, dp(29), 1f)
            )

            row.addView(
                label(
                    String.format(Locale.US, "%.2f%%", percent),
                    10f,
                    gray
                )
            )

            content.addView(row)
        }

        heading("ПОСЛЕДНИЕ РЕЗУЛЬТАТЫ")

        val historyText = if (history.isEmpty()) {
            "Пока нет записанных бросков"
        } else {
            history.takeLast(12).joinToString("  •  ")
        }

        addCard(
            content,
            cardBox().apply {
                addView(label(historyText, 12f, white))
            }
        )

        val controls = LinearLayout(this)

        controls.addView(
            actionButton("ОТМЕНИТЬ") {
                if (history.isNotEmpty()) {
                    history.removeAt(history.lastIndex)
                    render()
                }
            },
            LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                rightMargin = dp(4)
            }
        )

        controls.addView(
            actionButton("СБРОСИТЬ") {
                history.clear()
                render()
            },
            LinearLayout.LayoutParams(0, dp(42), 1f)
        )

        content.addView(controls)

        description(
            "Теория рассчитана для двух честных кубиков. " +
                "Предыдущие броски не предсказывают следующий."
        )
    }

    private fun blackjackPage() {
        heading("♠ BLACKJACK")
        description("Простой помощник для расчёта очков.")

        val handBox = cardBox()
        handBox.addView(label("ТВОИ ОЧКИ", 11f, gray, true))

        handBox.addView(
            label(handTotal.toString(), 29f, green, true).apply {
                gravity = Gravity.CENTER
            }
        )

        val handControls = LinearLayout(this)

        handControls.addView(
            actionButton("−") {
                if (handTotal > 2) handTotal--
                render()
            },
            LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                rightMargin = dp(5)
            }
        )

        handControls.addView(
            actionButton("+") {
                if (handTotal < 31) handTotal++
                render()
            },
            LinearLayout.LayoutParams(0, dp(40), 1f)
        )

        handBox.addView(handControls)
        addCard(content, handBox)

        val dealerBox = cardBox()
        dealerBox.addView(
            label("ОТКРЫТАЯ КАРТА ДИЛЕРА", 11f, gray, true)
        )

        dealerBox.addView(
            label(dealerCard.toString(), 27f, green, true).apply {
                gravity = Gravity.CENTER
            }
        )

        val dealerControls = LinearLayout(this)

        dealerControls.addView(
            actionButton("−") {
                if (dealerCard > 1) dealerCard--
                render()
            },
            LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                rightMargin = dp(5)
            }
        )

        dealerControls.addView(
            actionButton("+") {
                if (dealerCard < 11) dealerCard++
                render()
            },
            LinearLayout.LayoutParams(0, dp(40), 1f)
        )

        dealerBox.addView(dealerControls)
        addCard(content, dealerBox)

        content.addView(
            actionButton("РАССЧИТАТЬ") {
                blackjackResult = when {
                    handTotal > 21 -> "Перебор — больше 21."
                    handTotal == 21 -> "У тебя 21 очко."
                    handTotal >= 17 -> "Упрощённая подсказка: остановиться."
                    handTotal <= 11 -> "Упрощённая подсказка: взять карту."
                    dealerCard in 2..6 ->
                        "Можно рассмотреть остановку."
                    else ->
                        "Можно рассмотреть ещё одну карту."
                }
                render()
            }
        )

        addGap(content, 8)

        addCard(
            content,
            cardBox().apply {
                addView(label("РЕЗУЛЬТАТ", 10f, gray, true))
                addView(label(blackjackResult, 13f, green, true))
            }
        )

        description(
            "Это упрощённая подсказка, а не гарантия выигрыша. " +
                "Решение зависит от правил стола и карт."
        )
    }

    private fun settingsPage() {
        heading("⚙ НАСТРОЙКИ")
        description("Настройки внешнего вида панели EXZEM.")

        addCard(
            content,
            cardBox().apply {
                addView(label("ОФОРМЛЕНИЕ", 11f, green, true))
                addGap(this, 5)
                addView(label("Чёрный глянцевый фон", 12f))
                addView(label("Неоновые зелёные акценты", 12f))
                addView(label("Светящиеся рамки карточек", 12f))
            }
        )

        addCard(
            content,
            cardBox().apply {
                addView(label("УПРАВЛЕНИЕ", 11f, green, true))
                addGap(this, 5)
                addView(label("Круглая кнопка EX", 12f))
                addView(label("Перемещение кнопки по экрану", 12f))
                addView(label("Плавное открытие и закрытие", 12f))
            }
        )

        content.addView(
            actionButton("СВЕРНУТЬ В КРУЖОК EX") {
                minimizePanel()
            }
        )

        description("Нажми на кружок EX, чтобы вернуть панель.")
    }

    private fun statsPage() {
        heading("▤ СТАТИСТИКА")
        description("Твоя записанная история бросков.")

        val total = cardBox()
        total.addView(label("ВСЕГО БРОСКОВ", 10f, gray, true))
        total.addView(
            label(history.size.toString(), 29f, green, true)
        )
        addCard(content, total)

        for (number in 2..12) {
            val count = history.count { it == number }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            row.addView(
                label("Сумма $number", 12f, white, true),
                LinearLayout.LayoutParams(0, dp(32), 1f)
            )

            row.addView(
                label("$count раз", 12f, green, true)
            )

            content.addView(row)
        }

        divider()

        content.addView(
            actionButton("ОЧИСТИТЬ ИСТОРИЮ") {
                history.clear()
                render()
            }
        )
    }

    private fun aboutPage() {
        heading("ⓘ EXZEM ULTIMATE")

        val logo = cardBox()
        logo.gravity = Gravity.CENTER
        logo.addView(
            label("EXZEM", 28f, green, true).apply {
                gravity = Gravity.CENTER
            }
        )
        logo.addView(
            label("NEON EDITION", 10f, gray, true).apply {
                gravity = Gravity.CENTER
            }
        )
        addCard(content, logo)

        heading("О ПРОЕКТЕ")

        description(
            "EXZEM — плавающая панель с тёмным оформлением, " +
                "неоновыми элементами и вспомогательными инструментами."
        )

        heading("ВОЗМОЖНОСТИ")

        listOf(
            "Калькулятор и анализатор костей",
            "Помощник Blackjack",
            "История и статистика",
            "Плавающая кнопка EX",
            "Перемещение панели по экрану",
            "Неоновый интерфейс"
        ).forEach {
            addCard(
                content,
                cardBox().apply {
                    addView(label("✓  $it", 12f, white))
                }
            )
        }

        heading("ВАЖНО")

        description(
            "Панель не изменяет серверные параметры игры " +
                "и не вмешивается в работу чужих игровых серверов."
        )

        description("EXZEM • ULTIMATE EDITION")
    }

    override fun onDestroy() {
        try {
            if (::wm.isInitialized) {
                if (::bubble.isInitialized && bubbleAdded) {
                    wm.removeView(bubble)
                    bubbleAdded = false
                }

                if (::panel.isInitialized && panelAdded) {
                    wm.removeView(panel)
                    panelAdded = false
                }
            }
        } catch (e: Exception) {
            Log.e("EXZEM", "Ошибка закрытия панели", e)
        }

        super.onDestroy()
    }
}
