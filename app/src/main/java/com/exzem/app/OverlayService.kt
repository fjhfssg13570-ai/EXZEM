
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
import android.widget.TextView

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var panel: LinearLayout

    private val playerCards = mutableListOf<Int>()
    private var dealerCard = 10
    private var expanded = true

    private val green = Color.rgb(0, 255, 100)
    private val white = Color.WHITE

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 10, 12, 10)
            setBackgroundColor(Color.rgb(10, 35, 20))
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20
            y = 180
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "EXZEM"
            textSize = 21f
            setTextColor(green)
            setPadding(8, 10, 18, 10)
        }

        val collapse = TextView(this).apply {
            text = "−"
            textSize = 24f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(12, 6, 12, 6)
        }

        val close = TextView(this).apply {
            text = "✕"
            textSize = 20f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(12, 6, 8, 6)
            setOnClickListener { stopSelf() }
        }

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val sectionTitle = TextView(this).apply {
            text = "BLACKJACK ANALYZER"
            textSize = 16f
            setTextColor(green)
            setPadding(8, 14, 8, 10)
        }

        val cardsText = TextView(this).apply {
            text = "Карты игрока: не выбраны"
            textSize = 14f
            setTextColor(white)
            setPadding(8, 6, 8, 6)
        }

        val dealerText = TextView(this).apply {
            text = "Открытая карта дилера: 10"
            textSize = 14f
            setTextColor(white)
            setPadding(8, 6, 8, 6)
        }

        val resultText = TextView(this).apply {
            text = "Выбери свои карты"
            textSize = 14f
            setTextColor(green)
            setPadding(8, 10, 8, 10)
        }

        fun cardTotal(): Int {
            var total = 0
            var aces = 0

            for (card in playerCards) {
                if (card == 11) {
                    total += 11
                    aces++
                } else {
                    total += card
                }
            }

            while (total > 21 && aces > 0) {
                total -= 10
                aces--
            }

            return total
        }

        fun updateResult() {
            if (playerCards.isEmpty()) {
                resultText.text = "Выбери свои карты"
                return
            }

            val total = cardTotal()

            resultText.text = when {
                total > 21 ->
                    "Перебор: больше 21 очка."

                total == 21 ->
                    "21 очко! Проверь правила стола."

                total >= 17 ->
                    "Базовая подсказка: обычно стоит остановиться."

                total <= 11 ->
                    "Базовая подсказка: обычно стоит взять карту."

                else ->
                    "Решение зависит от карты дилера и правил стола."
            }
        }

        fun cardButton(value: Int, label: String): Button {
            return Button(this).apply {
                text = label
                textSize = 11f
                setOnClickListener {
                    playerCards.add(value)
                    cardsText.text =
                        "Карты игрока: " + playerCards.joinToString(" + ")
                    updateResult()
                }
            }
        }

        fun makeRow(): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
        }

        val row1 = makeRow()
        row1.addView(cardButton(2, "2"))
        row1.addView(cardButton(3, "3"))
        row1.addView(cardButton(4, "4"))
        row1.addView(cardButton(5, "5"))
        row1.addView(cardButton(6, "6"))

        val row2 = makeRow()
        row2.addView(cardButton(7, "7"))
        row2.addView(cardButton(8, "8"))
        row2.addView(cardButton(9, "9"))
        row2.addView(cardButton(10, "10"))
        row2.addView(cardButton(11, "Туз"))

        val dealerTitle = TextView(this).apply {
            text = "КАРТА ДИЛЕРА"
            textSize = 14f
            setTextColor(green)
            setPadding(8, 12, 8, 4)
        }

        val dealerRow = makeRow()

        for (value in 2..11) {
            val label = if (value == 11) "Т" else value.toString()

            dealerRow.addView(Button(this).apply {
                text = label
                textSize = 10f
                setOnClickListener {
                    dealerCard = value
                    dealerText.text =
                        "Открытая карта дилера: " +
                        if (value == 11) "Туз" else value.toString()
                    updateResult()
                }
            })
        }

        val reset = Button(this).apply {
            text = "Сбросить карты"
            setOnClickListener {
                playerCards.clear()
                cardsText.text = "Карты игрока: не выбраны"
                dealerCard = 10
                dealerText.text = "Открытая карта дилера: 10"
                resultText.text = "Выбери свои карты"
            }
        }

        body.addView(sectionTitle)
        body.addView(cardsText)
        body.addView(row1)
        body.addView(row2)
        body.addView(dealerTitle)
        body.addView(dealerRow)
        body.addView(dealerText)
        body.addView(resultText)
        body.addView(reset)

        collapse.setOnClickListener {
            expanded = !expanded
            body.visibility = if (expanded) View.VISIBLE else View.GONE
            collapse.text = if (expanded) "−" else "+"
        }

        header.addView(
            title,
            LinearLayout.LayoutParams(0, -2, 1f)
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
                        params.x =
                            startX + (event.rawX - touchX).toInt()
                        params.y =
                            startY + (event.rawY - touchY).toInt()

                        windowManager.updateViewLayout(panel, params)
                        return true
                    }
                }
                return true
            }
        })

        panel.addView(header)
        panel.addView(body)

        windowManager.addView(panel, params)
    }

    override fun onDestroy() {
        if (::panel.isInitialized && panel.isAttachedToWindow) {
            windowManager.removeView(panel)
        }
        super.onDestroy()
    }
}
