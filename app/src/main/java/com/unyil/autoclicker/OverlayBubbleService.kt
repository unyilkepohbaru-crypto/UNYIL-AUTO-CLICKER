package com.unyil.autoclicker

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color

class OverlayBubbleService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var panel: View? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams
    private var downX = 0f
    private var downY = 0f
    private var startX = 0
    private var startY = 0

    private fun params(width: Int, height: Int) = WindowManager.LayoutParams(
        width, height,
        if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.START; x = 24; y = 240 }

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun showBubble() {
        if (bubble != null) return
        val icon = TextView(this).apply {
            text = "🤖"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(20, 105, 190))
            elevation = 12f
        }
        bubbleParams = params(58, 58).apply { width = 58; height = 58 }
        icon.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(Color.rgb(20, 105, 190))
            setStroke(3, Color.WHITE)
        }
        icon.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = bubbleParams.x; startY = bubbleParams.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    bubbleParams.x = startX + (event.rawX - downX).toInt()
                    bubbleParams.y = startY + (event.rawY - downY).toInt()
                    wm.updateViewLayout(icon, bubbleParams)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (kotlin.math.abs(event.rawX - downX) < 8 && kotlin.math.abs(event.rawY - downY) < 8) showPanel()
                    true
                }
                else -> true
            }
        }
        bubble = icon
        wm.addView(icon, bubbleParams)
    }

    private fun showPanel() {
        if (panel != null) { hidePanel(); return }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius = 22f; setStroke(2, Color.rgb(20,105,190))
            }
        }
        box.addView(TextView(this).apply {
            text = "UNYIL AUTO KLIK"; textSize = 17f; setTextColor(Color.rgb(20,75,145))
            gravity = Gravity.CENTER; setPadding(4, 4, 4, 10)
        })
        box.addView(Button(this).apply {
            text = "▶ MULAI"
            setOnClickListener { getSharedPreferences("clicker", MODE_PRIVATE).edit().putBoolean("running", true).apply(); sendBroadcast(Intent(AutoClickService.ACTION_START).setPackage(packageName)); hidePanel() }
        })
        box.addView(Button(this).apply {
            text = "■ BERHENTI"
            setOnClickListener {
                getSharedPreferences("clicker", MODE_PRIVATE).edit().putBoolean("running", false).apply()
                sendBroadcast(Intent(AutoClickService.ACTION_STOP).setPackage(packageName)); hidePanel()
            }
        })
        box.addView(Button(this).apply { text = "TUTUP PANEL"; setOnClickListener { hidePanel() } })
        box.addView(Button(this).apply {
            text = "X TUTUP GELEMBUNG"
            setOnClickListener { hidePanel(); stopSelf() }
        })
        panel = box
        val p = params(230, WindowManager.LayoutParams.WRAP_CONTENT).apply {
            x = bubbleParams.x.coerceAtMost((resources.displayMetrics.widthPixels - 240).coerceAtLeast(0))
            y = bubbleParams.y
        }
        wm.addView(box, p)
    }

    private fun hidePanel() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        hidePanel()
        bubble?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        bubble = null
        super.onDestroy()
    }
}