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
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var panel: LinearLayout

    private var playerCards = mutableListOf<Int>()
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
            setPadding(16, 12, 16, 12)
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
            setPadding(12, 6, 12, 6)
        }

        val close = TextView(this).apply {
            text = "✕"
            textSize = 20f
            setTextColor(white)
            setPadding(12, 6, 8, 6)
            setOnClickListener { stopSelf() }
        }

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val blackjackTitle = TextView(this).apply {
            text = "BLACKJACK ANALYZER"
            textSize = 16f
            setTextColor(green)
            setPadding(8, 14, 8, 10)
        }

        val cardsText = TextView(this).apply {
            text = "Карты игрока: ещё не выбраны"
            textSize = 14f
            setTextColor(white)
        }

        val dealerText = TextView(this).apply {
            text = "Карта дилера: 10"
            textSize = 14f
            setTextColor(white)
            setPadding(8, 8, 8, 8)
        }

        val resultText = TextView(this).apply {
            text = "Выбери свои карты"
            textSize = 14f
            setTextColor(green)
            setPadding(8, 10, 8, 10)
        }

        val cardsRow = LinearLayout(this)

        fun cardButton(value: Int, label: String): Button {
            return Button(this).apply {
                text = label
                textSize = 12f
                setOnClickListener {
                    playerCards.add(value)
                    cardsText.text = "Карты игрока: " + playerCards.joinToString(" + ")
                    updateResult()
                }
            }
        }

        fun updateResult() {
            if (playerCards.isEmpty()) return

            val total = playerCards.sum()
            resultText.text = when {
                total > 21 -> "Перебор! Нужно начать заново."
                total == 21 -> "21 очко! Отличный результат."
                total >= 17 -> "Совет: остановиться."
                total <= 11 -> "Совет: взять карту."
                else -> "Совет: решение зависит от карты дилера."
            }
        }

        cardsRow.addView(cardButton(2, "2"))
        cardsRow.addView(cardButton(3, "3"))
        cardsRow.addView(cardButton(4, "4"))
        cardsRow.addView(cardButton(5, "5"))
        cardsRow.addView(cardButton(6, "6"))

        val cardsRow2 = LinearLayout(this)
        cardsRow2.addView(cardButton(7, "7"))
        cardsRow2.addView(cardButton(8, "8"))
        cardsRow2.addView(cardButton(9, "9"))
        cardsRow2.addView(cardButton(10, "10"))
        cardsRow2.addView(cardButton(11, "Туз"))

        val reset = Button(this).apply {
            text = "Сбросить карты"
            setOnClickListener {
                playerCards.clear()
                cardsText.text = "Карты игрока: ещё не выбраны"
                resultText.text = "Выбери свои карты"
            }
        }

        body.addView(blackjackTitle)
        body.addView(cardsText)
        body.addView(cardsRow)
        body.addView(cardsRow2)
        body.addView(dealerText)
        body.addView(resultText)
        body.addView(reset)

        collapse.setOnClickListener {
            expanded = !expanded
            body.visibility = if (expanded) View.VISIBLE else View.GONE
            collapse.text = if (expanded) "−" else "+"
        }

        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(collapse)
        header.addView(close)

        title.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f

            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = e.rawX
                        touchY = e.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX + (e.rawX - touchX).toInt()
                        params.y = startY + (e.rawY - touchY).toInt()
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
