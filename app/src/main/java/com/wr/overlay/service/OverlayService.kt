package com.wr.overlay.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.wr.overlay.engine.EnemyProfile
import com.wr.overlay.engine.RecommendationEngine

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var container: LinearLayout
    private lateinit var cardView: TextView
    private var isExpanded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(1, createNotification())

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 220
        }

        container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val bubble = TextView(this).apply {
            text = "WR"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E3A8A"))
            setPadding(28, 22, 28, 22)
            textSize = 14f
        }

        cardView = TextView(this).apply {
            visibility = View.GONE
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#E6111827"))
            setPadding(28, 24, 28, 24)
            textSize = 12f
            text = buildSampleText()
        }

        container.addView(bubble)
        container.addView(cardView)

        bubble.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f
            private var moved = false

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) {
                            moved = true
                            params.x = initialX + dx
                            params.y = initialY + dy
                            windowManager.updateViewLayout(container, params)
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) {
                            isExpanded = !isExpanded
                            cardView.visibility = if (isExpanded) View.VISIBLE else View.GONE
                        }
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(container, params)
    }

    private fun buildSampleText(): String {
        val engine = RecommendationEngine()
        val enemies = listOf(
            EnemyProfile("Soraka", setOf("heavy_heal")),
            EnemyProfile("Aatrox", setOf("heavy_heal")),
            EnemyProfile("Nautilus", setOf("engage_tank")),
            EnemyProfile("Leona", setOf("engage_tank")),
            EnemyProfile("Ezreal", emptySet())
        )
        val plan = engine.generatePlan(
            enemies = enemies,
            baseLane = listOf("Foice Espectral", "Botas da Lucidez"),
            baseSkirmish = listOf("Ecos de Helia", "Redenção"),
            baseKeystone = "Invocar Aery"
        )
        return buildString {
            appendLine("Rota (1º buy): ${plan.laneFirstBuy.joinToString(" • ")}")
            appendLine("1º Confronto: ${plan.firstSkirmish.joinToString(" • ")}")
            appendLine("Runas: ${plan.keystone} | ${plan.runeAdjustments.joinToString("; ")}")
            append("Pré-objetivo: ${plan.preObjectiveTips.joinToString(" ")}")
        }
    }

    private fun createNotification(): Notification {
        val channelId = "wr_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "WR Análise Overlay",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            return Notification.Builder(this, channelId)
                .setContentTitle("WR Análise ativo")
                .setContentText("Bolha flutuante em execução")
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .build()
        }
        @Suppress("DEPRECATION")
        return Notification.Builder(this)
            .setContentTitle("WR Análise ativo")
            .setContentText("Bolha flutuante em execução")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::container.isInitialized) {
            windowManager.removeView(container)
        }
    }
}
