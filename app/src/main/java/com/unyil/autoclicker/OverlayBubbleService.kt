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
import android.widget.SeekBar
import android.app.AlertDialog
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

private class ClickBubbleView(context: android.content.Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var running = false
        set(value) { field = value; invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = minOf(width, height).toFloat()
        canvas.save()
        canvas.translate((width - s) / 2f, (height - s) / 2f)
        canvas.scale(s / 100f, s / 100f)
        paint.style = Paint.Style.FILL
        paint.color = if (running) Color.rgb(220, 55, 55) else Color.rgb(25, 170, 95)
        canvas.drawCircle(50f, 50f, 49f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        paint.color = Color.WHITE
        canvas.drawCircle(50f, 50f, 43f, paint)
        canvas.drawCircle(50f, 50f, 29f, paint)
        canvas.drawCircle(50f, 50f, 14f, paint)
        paint.style = Paint.Style.FILL
        if (running) {
            paint.color = Color.WHITE
            canvas.drawRoundRect(RectF(38f, 34f, 46f, 66f), 3f, 3f, paint)
            canvas.drawRoundRect(RectF(54f, 34f, 62f, 66f), 3f, 3f, paint)
        } else {
            paint.color = Color.WHITE
            val path = android.graphics.Path().apply {
                moveTo(41f, 31f); lineTo(41f, 69f); lineTo(72f, 50f); close()
            }
            canvas.drawPath(path, paint)
        }
        canvas.restore()
    }
}

class OverlayBubbleService : Service() {
    private lateinit var wm: WindowManager
    private var robotBubble: View? = null
    private var clickBubble: ClickBubbleView? = null
    private var panel: View? = null
    private lateinit var robotParams: WindowManager.LayoutParams
    private lateinit var clickParams: WindowManager.LayoutParams

    private fun params(width: Int, height: Int, x: Int = 24, y: Int = 240) =
        WindowManager.LayoutParams(
            width, height,
            if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; this.x = x; this.y = y }

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        showRobotBubble()
        showClickBubble()
    }

    private fun attachDraggable(view: View, lp: WindowManager.LayoutParams, onTap: () -> Unit) {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = lp.x; startY = lp.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (event.rawX - downX).toInt()
                    lp.y = startY + (event.rawY - downY).toInt()
                    try { wm.updateViewLayout(view, lp) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (kotlin.math.abs(event.rawX - downX) < 8 && kotlin.math.abs(event.rawY - downY) < 8) onTap()
                    true
                }
                else -> true
            }
        }
    }

    private fun showRobotBubble() {
        if (robotBubble != null) return
        val icon = RobotBubbleView(this).apply { elevation = 12f }
        robotParams = params(58, 58, 24, 240)
        robotBubble = icon
        wm.addView(icon, robotParams)
        attachDraggable(icon, robotParams) { showRobotPanel() }
    }

    private fun showClickBubble() {
        if (clickBubble != null) return
        val prefs = getSharedPreferences("clicker", MODE_PRIVATE)
        val icon = ClickBubbleView(this).apply {
            elevation = 14f
            running = prefs.getBoolean("running", false)
        }
        clickParams = params(62, 62, 24, 320)
        clickBubble = icon
        wm.addView(icon, clickParams)

        // Gelembung hijau adalah penanda sasaran. Titik klik disimpan tepat
        // di tengah gelembung, dan ikut berpindah saat gelembung digeser.
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var moved = false
        icon.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = clickParams.x
                    startY = clickParams.y
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (kotlin.math.abs(dx) > 6 || kotlin.math.abs(dy) > 6) moved = true
                    clickParams.x = (startX + dx).toInt()
                        .coerceIn(0, (resources.displayMetrics.widthPixels - 62).coerceAtLeast(0))
                    clickParams.y = (startY + dy).toInt().coerceAtLeast(0)
                    try { wm.updateViewLayout(icon, clickParams) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP -> {
                    val targetX = clickParams.x + 31f
                    val targetY = clickParams.y + 31f
                    prefs.edit().putFloat("x", targetX).putFloat("y", targetY).apply()
                    // Gelembung hijau hanya penanda titik; mulai/berhenti dari menu robot.
                    true
                }
                MotionEvent.ACTION_CANCEL -> true
                else -> true
            }
        }
        // Simpan posisi awal sebagai titik sasaran sampai pengguna menggesernya.
        prefs.edit().putFloat("x", clickParams.x + 31f)
            .putFloat("y", clickParams.y + 31f).apply()
    }

    private fun hideClickBubble() {
        clickBubble?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        clickBubble = null
    }

    private fun showRobotPanel() {
        if (panel != null) { hidePanel(); return }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius = 22f; setStroke(2, Color.rgb(20, 105, 190))
            }
        }
        val header = TextView(this).apply {
            text = "PENGATURAN"
            textSize = 14f; setTextColor(Color.rgb(20, 75, 145))
            gravity = Gravity.CENTER; setPadding(4, 8, 4, 14)
        }
        box.addView(header)
        box.addView(Button(this).apply {
            text = "MULAI KLIK"
            setOnClickListener {
                clickBubble?.running = true
                AutoClickService.start(this@OverlayBubbleService)
                hidePanel()
            }
        })
        box.addView(Button(this).apply {
            text = "BERHENTI"
            setOnClickListener {
                clickBubble?.running = false
                AutoClickService.stop(this@OverlayBubbleService)
                hidePanel()
            }
        })
        box.addView(Button(this).apply {
            text = "PENGATURAN KECEPATAN"
            setOnClickListener { showSpeedDialog() }
        })
        box.addView(Button(this).apply {
            text = "TUTUP GELEMBUNG ROBOT"
            setOnClickListener { hidePanel(); hideRobotBubble() }
        })
        panel = box
        val px = if (::robotParams.isInitialized) robotParams.x else 24
        val py = if (::robotParams.isInitialized) robotParams.y else 240
        val p = params(250, WindowManager.LayoutParams.WRAP_CONTENT,
            px.coerceAtMost((resources.displayMetrics.widthPixels - 260).coerceAtLeast(0)), py)
        wm.addView(box, p)
        attachPanelDraggable(header, box, p)
    }

    private fun attachPanelDraggable(handle: View, box: View, lp: WindowManager.LayoutParams) {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = lp.x
                    startY = lp.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = (startX + event.rawX - downX).toInt()
                        .coerceIn(0, (resources.displayMetrics.widthPixels - box.width).coerceAtLeast(0))
                    lp.y = (startY + event.rawY - downY).toInt()
                        .coerceAtLeast(0)
                    try { wm.updateViewLayout(box, lp) } catch (_: Exception) {}
                    true
                }
                else -> true
            }
        }
    }

    private fun showSpeedDialog() {
        hidePanel()
        val prefs = getSharedPreferences("clicker", MODE_PRIVATE)
        val current = prefs.getLong("interval", 1000L).coerceIn(100L, 5000L)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 14)
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 22f
                setStroke(2, Color.rgb(20, 105, 190))
            }
        }
        val header = TextView(this).apply {
            text = "ATUR KECEPATAN KLIK"
            textSize = 15f
            setTextColor(Color.rgb(20, 75, 145))
            gravity = Gravity.CENTER
            setPadding(4, 8, 4, 14)
        }
        val valueLabel = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            text = "Jeda klik: ${current} ms"
        }
        val speed = SeekBar(this).apply {
            max = 490
            progress = ((current - 100L) / 10L).toInt()
        }
        speed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                valueLabel.text = "Jeda klik: ${100 + progress * 10} ms"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        val save = Button(this).apply {
            text = "SIMPAN KECEPATAN"
            setOnClickListener {
                prefs.edit().putLong("interval", 100L + speed.progress * 10L).apply()
                hidePanel()
            }
        }
        val back = Button(this).apply {
            text = "KEMBALI"
            setOnClickListener {
                hidePanel()
                showRobotPanel()
            }
        }
        content.addView(header)
        content.addView(valueLabel)
        content.addView(speed)
        content.addView(save)
        content.addView(back)

        val px = if (::robotParams.isInitialized) robotParams.x else 24
        val py = if (::robotParams.isInitialized) robotParams.y else 240
        val lp = params(
            270,
            WindowManager.LayoutParams.WRAP_CONTENT,
            px.coerceAtMost((resources.displayMetrics.widthPixels - 280).coerceAtLeast(0)),
            py
        )
        panel = content
        wm.addView(content, lp)
        attachPanelDraggable(header, content, lp)
    }

    private fun hideRobotBubble() {
        robotBubble?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        robotBubble = null
        if (clickBubble == null) stopSelf()
    }

    private fun hidePanel() {
        panel?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        panel = null
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (robotBubble == null) showRobotBubble()
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        hidePanel()
        hideClickBubble()
        robotBubble?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        robotBubble = null
        super.onDestroy()
    }
}
