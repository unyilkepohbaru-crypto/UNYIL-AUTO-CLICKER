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
    private var active = false
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_START -> { active = true; clickAgain() }
                ACTION_STOP -> { active = false; handler.removeCallbacksAndMessages(null) }
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onServiceConnected() {
        super.onServiceConnected()
        val filter = IntentFilter().apply { addAction(ACTION_START); addAction(ACTION_STOP) }
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, RECEIVER_NOT_EXPORTED)
        else registerReceiver(receiver, filter)
    }

    private fun clickAgain() {
        if (!active) return
        val prefs = getSharedPreferences("clicker", MODE_PRIVATE)
        if (!prefs.getBoolean("running", false)) { active = false; return }
        val x = prefs.getFloat("x", 500f)
        val y = prefs.getFloat("y", 800f)
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 60))
            .build()
        dispatchGesture(gesture, null, null)
        val delay = prefs.getLong("interval", 1000).coerceAtLeast(50)
        handler.postDelayed({ clickAgain() }, delay)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() { active = false; handler.removeCallbacksAndMessages(null) }
    override fun onDestroy() {
        try { unregisterReceiver(receiver) } catch (_: Exception) {}
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.unyil.autoclicker.START"
        const val ACTION_STOP = "com.unyil.autoclicker.STOP"
    }
}
