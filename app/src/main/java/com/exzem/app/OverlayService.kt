package com.exzem.app

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class OverlayService : Service() {

    data class Card(
        val name: String,
        val value: Int,
        val ace: Boolean = false
    )

    private lateinit var wm: WindowManager
    private lateinit var panel: LinearLayout

    private val playerCards = mutableListOf<Card>()
    private var dealerCard: Card? = null

    private val diceHistory = mutableListOf<Int>()

    private val green = Color.rgb(0, 255, 110)
    private val dark = Color.rgb(10, 20, 15)
    private val lighter = Color.rgb(20, 38, 28)

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    private fun text(
        value: String,
        size: Float = 14f,
        color: Int = Color.WHITE
    ) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        setPadding(dp(8), dp(7), dp(8), dp(7))
    }

    private fun button(
        name: String,
        action: () -> Unit
    ) = Button(this).apply {
        text = name
        textSize = 10f
        minWidth = 0
        minHeight = dp(42)
        setPadding(dp(2), 0, dp(2), 0)
        setTextColor(Color.WHITE)
        setBackgroundColor(lighter)
        setOnClickListener { action() }
    }

    private fun score(cards: List<Card>): Pair<Int, Boolean> {
        var total = cards.sumOf { it.value }
        var aces = cards.count { it.ace }

        while (total > 21 && aces > 0) {
            total -= 10
            aces--
        }

        val soft = cards.any { it.ace } &&
                cards.sumOf { it.value } == total

        return total to soft
    }

    private fun strategy(
        total: Int,
        dealer: Int,
        soft: Boolean
    ): String {
        if (total > 21) return "ПЕРЕБОР!"
        if (total == 21) return "21! ОСТАНОВИТЬСЯ."

        if (soft) {
            return when {
                total <= 17 && dealer in 5..6 ->
                    "УДВОИТЬ, если разрешено. Иначе взять."

                total <= 17 -> "ВЗЯТЬ КАРТУ."

                total == 18 && dealer in 3..6 ->
                    "УДВОИТЬ, если разрешено."

                total == 18 && dealer in 2..8 ->
                    "ОСТАНОВИТЬСЯ."

                total == 18 -> "ВЗЯТЬ КАРТУ."

                else -> "ОСТАНОВИТЬСЯ."
            }
        }

        return when {
            total <= 8 -> "ВЗЯТЬ КАРТУ."
            total == 9 && dealer in 3..6 ->
                "УДВОИТЬ, если разрешено. Иначе взять."

            total == 9 -> "ВЗЯТЬ КАРТУ."

            total == 10 && dealer in 2..9 ->
                "УДВОИТЬ, если разрешено. Иначе взять."

            total == 10 -> "ВЗЯТЬ КАРТУ."
            total == 11 -> "УДВОИТЬ, если разрешено."
            total == 12 && dealer in 4..6 -> "ОСТАНОВИТЬСЯ."
            total in 13..16 && dealer in 2..6 -> "ОСТАНОВИТЬСЯ."
            total >= 17 -> "ОСТАНОВИТЬСЯ."
            else -> "ВЗЯТЬ КАРТУ."
        }
    }

    override fun onCreate() {
        super.onCreate()

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val params = WindowManager.LayoutParams(
            dp(320),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(10)
            y = dp(120)
        }

        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setBackgroundColor(dark)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = text("EXZEM", 22f, green)
        val collapse = text("−", 22f)
        val close = text("✕", 20f)

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            addView(body)
        }

        // Вкладки
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val dicePage = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val blackjackPage = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun showPage(dice: Boolean) {
            dicePage.visibility = if (dice) View.VISIBLE else View.GONE
            blackjackPage.visibility =
                if (dice) View.GONE else View.VISIBLE
        }

        tabs.addView(
            button("DICE") { showPage(true) },
            LinearLayout.LayoutParams(0, dp(44), 1f)
        )

        tabs.addView(
            button("BLACKJACK") { showPage(false) },
            LinearLayout.LayoutParams(0, dp(44), 1f)
        )

        body.addView(text("CASINO ANALYZER", 18f, green))
        body.addView(tabs)

        // =========================
        // DICE ANALYZER
        // =========================

        val diceCountText = text("Всего бросков: 0", 16f, green)
        val diceHistoryText = text("История: пока пусто")
        val diceStatsText = text("Статистика появится после бросков.")

        fun theoretical(sum: Int): Double {
            val ways = when (sum) {
                2, 12 -> 1
                3, 11 -> 2
                4, 10 -> 3
                5, 9 -> 4
                6, 8 -> 5
                7 -> 6
                else -> 0
            }
            return ways / 36.0 * 100.0
        }

        fun updateDice() {
            diceCountText.text =
                "Всего бросков: ${diceHistory.size}"

            diceHistoryText.text =
                if (diceHistory.isEmpty()) {
                    "История: пока пусто"
                } else {
                    "Последние результаты: " +
                            diceHistory.takeLast(15)
                                .joinToString(" • ")
                }

            val stats = StringBuilder()

            for (sum in 2..12) {
                val count = diceHistory.count { it == sum }
                val frequency =
                    if (diceHistory.isEmpty()) 0.0
                    else count.toDouble() / diceHistory.size * 100.0

                stats.append(
                    "$sum: $count раз · " +
                            "частота ${"%.1f".format(frequency)}% · " +
                            "теория ${"%.1f".format(theoretical(sum))}%\n"
                )
            }

            diceStatsText.text = stats.toString()
        }

        dicePage.addView(
            text("DICE ANALYZER", 18f, green)
        )

        dicePage.addView(
            text("Выбери выпавшую сумму двух кубиков:")
        )

        for (group in (2..12).toList().chunked(4)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            group.forEach { sum ->
                row.addView(
                    button(sum.toString()) {
                        diceHistory.add(sum)
                        updateDice()
                    },
                    LinearLayout.LayoutParams(0, dp(46), 1f)
                )
            }

            while (row.childCount < 4) {
                row.addView(
                    View(this),
                    LinearLayout.LayoutParams(0, dp(46), 1f)
                )
            }

            dicePage.addView(row)
        }

        dicePage.addView(diceCountText)
        dicePage.addView(diceHistoryText)
        dicePage.addView(
            text("СТАТИСТИКА СУММ", 15f, green)
        )
        dicePage.addView(diceStatsText)

        val diceControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        diceControls.addView(
            button("ОТМЕНИТЬ") {
                if (diceHistory.isNotEmpty()) {
                    diceHistory.removeAt(diceHistory.lastIndex)
                    updateDice()
                }
            },
            LinearLayout.LayoutParams(0, dp(46), 1f)
        )

        diceControls.addView(
            button("СБРОС") {
                diceHistory.clear()
                updateDice()
            },
            LinearLayout.LayoutParams(0, dp(46), 1f)
        )

        dicePage.addView(diceControls)

        dicePage.addView(
            text(
                "Важно: частота прошлых бросков не предсказывает " +
                        "следующий результат. Теоретические проценты " +
                        "рассчитаны для двух честных кубиков.",
                11f,
                Color.LTGRAY
            )
        )

        // =========================
        // BLACKJACK ANALYZER
        // =========================

        val playerCardsText = text("Твои карты: нет")
        val totalText = text("Очки: —", 17f, green)
        val dealerText = text("Карта дилера: не выбрана")
        val resultText = text("Выбери свои карты.", 15f, green)

        val cards = listOf(
            Card("2", 2),
            Card("3", 3),
            Card("4", 4),
            Card("5", 5),
            Card("6", 6),
            Card("7", 7),
            Card("8", 8),
            Card("9", 9),
            Card("10", 10),
            Card("Валет", 10),
            Card("Дама", 10),
            Card("Король", 10),
            Card("Туз", 11, true)
        )

        fun updateBlackjack() {
            playerCardsText.text =
                if (playerCards.isEmpty()) "Твои карты: нет"
                else "Твои карты: " +
                        playerCards.joinToString(" + ") { it.name }

            val (total, soft) = score(playerCards)

            totalText.text =
                if (playerCards.isEmpty()) "Очки: —"
                else "Очки: $total"

            dealerText.text = dealerCard?.let {
                "Карта дилера: ${it.name}"
            } ?: "Карта дилера: не выбрана"

            resultText.text = when {
                playerCards.isEmpty() ->
                    "Выбери свои карты."

                total > 21 ->
                    "ПЕРЕБОР! У тебя больше 21."

                total == 21 ->
                    "21 очко! Обычно остановиться."

                dealerCard == null ->
                    "Выбери открытую карту дилера."

                else ->
                    "СОВЕТ: " +
                            strategy(total, dealerCard!!.value, soft)
            }
        }

        val playerButtons = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val dealerButtons = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun addCardButtons(
            target: LinearLayout,
            action: (Card) -> Unit
        ) {
            cards.chunked(4).forEach { group ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                }

                group.forEach { card ->
                    row.addView(
                        button(card.name) {
                            action(card)
                            updateBlackjack()
                        },
                        LinearLayout.LayoutParams(0, dp(44), 1f)
                    )
                }

                while (row.childCount < 4) {
                    row.addView(
                        View(this),
                        LinearLayout.LayoutParams(0, dp(44), 1f)
                    )
                }

                target.addView(row)
            }
        }

        addCardButtons(playerButtons) {
            playerCards.add(it)
        }

        addCardButtons(dealerButtons) {
            dealerCard = it
        }

        blackjackPage.addView(
            text("BLACKJACK ANALYZER", 17f, green)
        )
        blackjackPage.addView(playerCardsText)
        blackjackPage.addView(totalText)
        blackjackPage.addView(
            text("ТВОИ КАРТЫ", 14f, green)
        )
        blackjackPage.addView(playerButtons)
        blackjackPage.addView(
            text("КАРТА ДИЛЕРА", 14f, green)
        )
        blackjackPage.addView(dealerButtons)
        blackjackPage.addView(dealerText)
        blackjackPage.addView(resultText)

        val blackjackControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        blackjackControls.addView(
            button("ОТМЕНИТЬ") {
                if (playerCards.isNotEmpty()) {
                    playerCards.removeAt(playerCards.lastIndex)
                    updateBlackjack()
                }
            },
            LinearLayout.LayoutParams(0, dp(46), 1f)
        )

        blackjackControls.addView(
            button("СБРОСИТЬ") {
                playerCards.clear()
                dealerCard = null
                updateBlackjack()
            },
            LinearLayout.LayoutParams(0, dp(46), 1f)
        )

        blackjackPage.addView(blackjackControls)

        blackjackPage.addView(
            text(
                "Подсказки основаны на упрощённой базовой стратегии. " +
                        "Точные правила конкретного стола могут отличаться.",
                11f,
                Color.LTGRAY
            )
        )

        body.addView(dicePage)
        body.addView(blackjackPage)

        // =========================
        // HEADER / PANEL
        // =========================

        collapse.setOnClickListener {
            val hidden = scroll.visibility == View.VISIBLE
            scroll.visibility =
                if (hidden) View.GONE else View.VISIBLE
            collapse.text = if (hidden) "+" else "−"
        }

        close.setOnClickListener {
            stopSelf()
        }

        header.addView(
            title,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )
        header.addView(collapse)
        header.addView(close)

        title.setOnTouchListener(object : View.OnTouchListener {
            var startX = 0
            var startY = 0
            var touchX = 0f
            var touchY = 0f

            override fun onTouch(
                v: View,
                event: MotionEvent
            ): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX +
                                (event.rawX - touchX).toInt()
                        params.y = startY +
                                (event.rawY - touchY).toInt()

                        wm.updateViewLayout(panel, params)
                        return true
                    }
                }
                return true
            }
        })

        panel.addView(header)
        panel.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(430)
            )
        )

        wm.addView(panel, params)

        showPage(true)
        updateDice()
        updateBlackjack()
    }

    override fun onDestroy() {
        if (::panel.isInitialized && panel.isAttachedToWindow) {
            wm.removeView(panel)
        }
        super.onDestroy()
    }
}
