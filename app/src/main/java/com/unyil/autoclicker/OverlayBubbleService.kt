package com.unyil.autoclicker

import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

private class RobotBubbleView(context: android.content.Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var blink = false
    private val blinkTask = object : Runnable {
        override fun run() {
            blink = true
            invalidate()
            postDelayed({
                blink = false
                invalidate()
                postDelayed(this, 2300L)
            }, 140L)
        }
    }

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        postDelayed(blinkTask, 900L)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = minOf(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        canvas.save()
        canvas.translate((width - s) / 2f, (height - s) / 2f)
        canvas.scale(s / 100f, s / 100f)

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(5, 105, 210)
        canvas.drawCircle(50f, 50f, 49f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = Color.WHITE
        canvas.drawCircle(50f, 50f, 46f, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(20, 35, 65)
        canvas.drawRoundRect(RectF(17f, 19f, 83f, 78f), 20f, 20f, paint)
        paint.color = Color.rgb(30, 185, 255)
        canvas.drawRoundRect(RectF(22f, 24f, 78f, 73f), 15f, 15f, paint)

        // Antena dan sisi kepala robot
        paint.color = Color.WHITE
        canvas.drawRoundRect(RectF(47f, 8f, 53f, 22f), 3f, 3f, paint)
        canvas.drawCircle(50f, 8f, 5f, paint)
        canvas.drawRoundRect(RectF(10f, 37f, 20f, 62f), 5f, 5f, paint)
        canvas.drawRoundRect(RectF(80f, 37f, 90f, 62f), 5f, 5f, paint)

        // Mata terbuka atau berkedip
        paint.color = Color.rgb(3, 24, 52)
        if (blink) {
            paint.strokeWidth = 5f
            paint.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(31f, 48f, 43f, 48f, paint)
            canvas.drawLine(57f, 48f, 69f, 48f, paint)
        } else {
            canvas.drawOval(RectF(29f, 37f, 44f, 56f), paint)
            canvas.drawOval(RectF(56f, 37f, 71f, 56f), paint)
            paint.color = Color.WHITE
            canvas.drawCircle(34f, 42f, 3f, paint)
            canvas.drawCircle(61f, 42f, 3f, paint)
        }
        paint.color = Color.rgb(255, 190, 30)
        canvas.drawArc(RectF(42f, 54f, 58f, 66f), 10f, 160f, false, paint.apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
        })
        paint.style = Paint.Style.FILL
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(blinkTask)
        super.onDetachedFromWindow()
    }
}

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
        val icon = RobotBubbleView(this).apply { elevation = 12f }
        bubbleParams = params(58, 58).apply { width = 58; height = 58 }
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