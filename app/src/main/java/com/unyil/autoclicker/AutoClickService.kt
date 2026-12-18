package com.unyil.autoclicker

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class AutoClickService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    @Volatile private var active = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_START -> beginClicking()
                ACTION_STOP -> stopClicking()
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        val filter = IntentFilter().apply {
            addAction(ACTION_START)
            addAction(ACTION_STOP)
        }
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
        if (getSharedPreferences("clicker", MODE_PRIVATE).getBoolean("running", false)) {
            beginClicking()
        }
    }

    private fun beginClicking() {
        active = true
        handler.removeCallbacks(clickRunnable)
        clickAgain()
    }

    private fun stopClicking() {
        active = false
        handler.removeCallbacks(clickRunnable)
    }

    private val clickRunnable = Runnable { clickAgain() }

    private fun clickAgain() {
        if (!active) return
        val prefs = getSharedPreferences("clicker", MODE_PRIVATE)
        if (!prefs.getBoolean("running", false)) {
            stopClicking()
            return
        }

        val x = prefs.getFloat("x", 500f)
        val y = prefs.getFloat("y", 800f)
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()

        dispatchGesture(gesture, null, null)
        val delay = prefs.getLong("interval", 1000L).coerceAtLeast(100L)
        handler.postDelayed(clickRunnable, delay)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        stopClicking()
    }

    override fun onDestroy() {
        stopClicking()
        try { unregisterReceiver(receiver) } catch (_: Exception) {}
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.unyil.autoclicker.START"
        const val ACTION_STOP = "com.unyil.autoclicker.STOP"

        @Volatile private var instance: AutoClickService? = null

        fun start(context: Context) {
            context.getSharedPreferences("clicker", Context.MODE_PRIVATE)
                .edit().putBoolean("running", true).apply()
            val service = instance
            if (service != null) {
                service.handler.post { service.beginClicking() }
            } else {
                context.sendBroadcast(Intent(ACTION_START).setPackage(context.packageName))
            }
        }

        fun stop(context: Context) {
            context.getSharedPreferences("clicker", Context.MODE_PRIVATE)
                .edit().putBoolean("running", false).apply()
            val service = instance
            if (service != null) {
                service.handler.post { service.stopClicking() }
            } else {
                context.sendBroadcast(Intent(ACTION_STOP).setPackage(context.packageName))
            }
        }
    }
}
