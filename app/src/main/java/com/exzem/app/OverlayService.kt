package com.exzem.app

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var panel: LinearLayout

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 16, 20, 16)
            setBackgroundColor(Color.rgb(10, 35, 20))
        }

        val title = TextView(this).apply {
            text = "EXZEM  ✕"
            textSize = 22f
            setTextColor(Color.GREEN)
            setPadding(10, 10, 10, 10)
            setOnClickListener {
                stopSelf()
            }
        }

        val blackjack = TextView(this).apply {
            text = "Blackjack Analyzer"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(10, 14, 10, 14)
        }

        val dice = TextView(this).apply {
            text = "Dice Analyzer"
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(10, 14, 10, 14)
        }

        panel.addView(title)
        panel.addView(blackjack)
        panel.addView(dice)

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

        windowManager.addView(panel, params)
    }

    override fun onDestroy() {
        if (::panel.isInitialized && panel.isAttachedToWindow) {
            windowManager.removeView(panel)
        }
        super.onDestroy()
    }
}
