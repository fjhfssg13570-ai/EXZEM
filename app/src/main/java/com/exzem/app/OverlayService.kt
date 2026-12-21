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

    data class PlayingCard(
        val label: String,
        val points: Int,
        val ace: Boolean = false
    )

    private lateinit var windowManager: WindowManager
    private lateinit var panel: LinearLayout

    private val playerCards = mutableListOf<PlayingCard>()
    private var dealerCard: PlayingCard? = null
    private var expanded = true

    private val green = Color.rgb(0, 255, 110)
    private val white = Color.WHITE
    private val dark = Color.rgb(10, 20, 15)

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            setBackgroundColor(dark)
        }

        val params = WindowManager.LayoutParams(
            dp(320),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = dp(15)
            y = dp(150)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "EXZEM"
            textSize = 22f
            setTextColor(green)
            setPadding(dp(8), dp(10), dp(8), dp(10))
        }

        val collapse = TextView(this).apply {
            text = "−"
            textSize = 24f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }

        val close = TextView(this).apply {
            text = "✕"
            textSize = 20f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(8), dp(6))
            setOnClickListener { stopSelf() }
        }

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            addView(
                body,
                ScrollView.LayoutParams(
                    ScrollView.LayoutParams.MATCH_PARENT,
                    ScrollView.LayoutParams.WRAP_CONTENT
                )
            )
        }

        val sectionTitle = TextView(this).apply {
            text = "BLACKJACK ANALYZER 2.0"
            textSize = 16f
            setTextColor(green)
            setPadding(dp(8), dp(12), dp(8), dp(8))
        }

        val cardsText = TextView(this).apply {
            text = "Твои карты: пока нет"
            textSize = 14f
            setTextColor(white)
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }

        val totalText = TextView(this).apply {
            text = "Очки: —"
            textSize = 16f
            setTextColor(green)
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }

        val dealerText = TextView(this).apply {
            text = "Карта дилера: не выбрана"
            textSize = 14f
            setTextColor(white)
            setPadding(dp(8), dp(6), dp(8), dp(6))
        }

        val resultText = TextView(this).apply {
            text = "Выбери свои карты и карту дилера."
            textSize = 14f
            setTextColor(green)
            setPadding(dp(8), dp(12), dp(8), dp(12))
        }

        val cards = listOf(
            PlayingCard("2", 2),
            PlayingCard("3", 3),
            PlayingCard("4", 4),
            PlayingCard("5", 5),
            PlayingCard("6", 6),
            PlayingCard("7", 7),
            PlayingCard("8", 8),
            PlayingCard("9", 9),
            PlayingCard("10", 10),
            PlayingCard("Валет", 10),
            PlayingCard("Дама", 10),
            PlayingCard("Король", 10),
            PlayingCard("Туз", 11, true)
        )

        fun handValue(hand: List<PlayingCard>): Pair<Int, Boolean> {
            var total = hand.sumOf { it.points }
            var aces = hand.count { it.ace }

            while (total > 21 && aces > 0) {
                total -= 10
                aces--
            }

            val soft = hand.any { it.ace } &&
                hand.sumOf { it.points } == total

            return Pair(total, soft)
        }

        val updateDisplay: () -> Unit = {
            cardsText.text = if (playerCards.isEmpty()) {
                "Твои карты: пока нет"
            } else {
                "Твои карты: " + playerCards.joinToString(" + ") { it.label }
            }

            val total = handValue(playerCards).first

            totalText.text = if (playerCards.isEmpty()) {
                "Очки: —"
            } else {
                "Очки: $total"
            }

            dealerText.text = dealerCard?.let {
                "Карта дилера: ${it.label}"
            } ?: "Карта дилера: не выбрана"

            resultText.text = when {
                playerCards.isEmpty() ->
                    "Выбери свои карты."

                total > 21 ->
                    "ПЕРЕБОР! У тебя больше 21 очка."

                total == 21 ->
                    "21 очко! Обычно стоит остановиться."

                dealerCard == null ->
                    "Теперь выбери открытую карту дилера."

                else -> {
                    val dealer = if (dealerCard!!.ace) {
                        11
                    } else {
                        dealerCard!!.points
                    }

                    val soft = handValue(playerCards).second

                    when {
                        soft && total <= 17 -> {
                            val shouldDouble = when (total) {
                                13, 14 -> dealer in 5..6
                                15, 16 -> dealer in 4..6
                                17 -> dealer in 3..6
                                else -> false
                            }

                            if (shouldDouble) {
                                "СОВЕТ: удвоить, если разрешено. Иначе взять карту."
                            } else {
                                "СОВЕТ: взять карту."
                            }
                        }

                        soft && total == 18 -> when {
                            dealer in 3..6 ->
                                "СОВЕТ: удвоить, если разрешено. Иначе остановиться."
                            dealer == 2 || dealer == 7 || dealer == 8 ->
                                "СОВЕТ: остановиться."
                            else ->
                                "СОВЕТ: взять карту."
                        }

                        soft && total >= 19 ->
                            "СОВЕТ: остановиться."

                        total <= 8 ->
                            "СОВЕТ: взять карту."

                        total == 9 -> {
                            if (dealer in 3..6)
                                "СОВЕТ: удвоить, если разрешено. Иначе взять карту."
                            else
                                "СОВЕТ: взять карту."
                        }

                        total == 10 -> {
                            if (dealer in 2..9)
                                "СОВЕТ: удвоить, если разрешено. Иначе взять карту."
                            else
                                "СОВЕТ: взять карту."
                        }

                        total == 11 -> {
                            if (dealer in 2..10)
                                "СОВЕТ: удвоить, если разрешено. Иначе взять карту."
                            else
                                "СОВЕТ: взять карту."
                        }

                        total == 12 -> {
                            if (dealer in 4..6)
                                "СОВЕТ: остановиться."
                            else
                                "СОВЕТ: взять карту."
                        }

                        total in 13..16 -> {
                            if (dealer in 2..6)
                                "СОВЕТ: остановиться."
                            else
                                "СОВЕТ: взять карту."
                        }

                        else ->
                            "СОВЕТ: остановиться."
                    }
                }
            }
        }

        fun makeButton(label: String, action: () -> Unit): Button {
            return Button(this).apply {
                text = label
                textSize = 10f
                minWidth = 0
                minHeight = dp(42)
                setPadding(0, 0, 0, 0)
                setOnClickListener { action() }
            }
        }

        fun addCardRows(
            target: LinearLayout,
            onSelect: (PlayingCard) -> Unit
        ) {
            val groups = cards.chunked(4)

            groups.forEach { group ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                }

                group.forEach { card ->
                    val button = makeButton(card.label) {
                        onSelect(card)
                    }

                    row.addView(
                        button,
                        LinearLayout.LayoutParams(
                            0,
                            dp(44),
                            1f
                        ).apply {
                            setMargins(dp(2), dp(2), dp(2), dp(2))
                        }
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

        val playerTitle = TextView(this).apply {
            text = "ТВОИ КАРТЫ"
            textSize = 14f
            setTextColor(green)
            setPadding(dp(8), dp(10), dp(8), dp(4))
        }

        val dealerTitle = TextView(this).apply {
            text = "КАРТА ДИЛЕРА"
            textSize = 14f
            setTextColor(green)
            setPadding(dp(8), dp(12), dp(8), dp(4))
        }

        val playerButtons = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val dealerButtons = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        addCardRows(playerButtons) { card ->
            playerCards.add(card)
            updateDisplay()
        }

        addCardRows(dealerButtons) { card ->
            dealerCard = card
            updateDisplay()
        }

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val undo = makeButton("Отменить") {
            if (playerCards.isNotEmpty()) {
                playerCards.removeAt(playerCards.lastIndex)
                updateDisplay()
            }
        }

        val reset = makeButton("Сбросить всё") {
            playerCards.clear()
            dealerCard = null
            updateDisplay()
        }

        controls.addView(
            undo,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        controls.addView(
            reset,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        val note = TextView(this).apply {
            text = "Подсказки основаны на упрощённой базовой стратегии. Правила стола могут влиять на решение."
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        body.addView(sectionTitle)
        body.addView(cardsText)
        body.addView(totalText)
        body.addView(playerTitle)
        body.addView(playerButtons)
        body.addView(dealerTitle)
        body.addView(dealerButtons)
        body.addView(dealerText)
        body.addView(resultText)
        body.addView(controls)
        body.addView(note)

        collapse.setOnClickListener {
            expanded = !expanded
            scroll.visibility = if (expanded) View.VISIBLE else View.GONE
            collapse.text = if (expanded) "−" else "+"
        }

        header.addView(
            title,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )
        header.addView(collapse)
        header.addView(close)

        title.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f

            override fun onTouch(view: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX + (event.rawX - touchX).toInt()
                        params.y = startY + (event.rawY - touchY).toInt()
                        windowManager.updateViewLayout(panel, params)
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

        windowManager.addView(panel, params)
    }

    override fun onDestroy() {
        if (::panel.isInitialized && panel.isAttachedToWindow) {
            windowManager.removeView(panel)
        }
        super.onDestroy()
    }
}
