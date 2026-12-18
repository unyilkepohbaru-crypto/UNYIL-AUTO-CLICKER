package com.unyil.autoclicker

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var interval: EditText
    private lateinit var xInput: EditText
    private lateinit var yInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 32, 24, 24)
            setBackgroundColor(Color.rgb(239, 247, 255))
        }
        val title = TextView(this).apply {
            text = "UNYIL AUTO KLIK"
            textSize = 25f
            setTextColor(Color.rgb(20, 75, 145))
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWrap())
        root.addView(TextView(this).apply {
            text = "Atur titik dan kecepatan ketukan"
            textSize = 15f
            setPadding(0, 12, 0, 24)
        }, matchWrap())

        interval = field(root, "Jeda klik (ms)", "1000")
        xInput = field(root, "Posisi X (piksel)", "500")
        yInput = field(root, "Posisi Y (piksel)", "800")

        root.addView(Button(this).apply {
            text = "AKTIFKAN DUA GELEMBUNG"
            setOnClickListener {
                if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        android.net.Uri.parse("package:" + packageName))
                    startActivity(intent)
                    Toast.makeText(this@MainActivity,
                        "Aktifkan izin Tampilkan di atas aplikasi lain, lalu kembali ke aplikasi.",
                        Toast.LENGTH_LONG).show()
                } else {
                    startService(Intent(this@MainActivity, OverlayBubbleService::class.java))
                    Toast.makeText(this@MainActivity, "Gelembung robot dan gelembung klik langsung muncul.", Toast.LENGTH_SHORT).show()
                }
            }
        }, matchWrap())

        root.addView(Button(this).apply {
            text = "BUKA PENGATURAN AKSESIBILITAS"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }, matchWrap())

        root.addView(TextView(this).apply {
            text = "Izin gelembung hanya diminta saat tombol TAMPILKAN GELEMBUNG ditekan. Agar ketukan otomatis benar-benar bekerja, aktifkan layanan UNYIL AUTO KLIK secara manual di Pengaturan Aksesibilitas Android. Aplikasi tidak mengaktifkannya sendiri."
            textSize = 12f
            setPadding(0, 16, 0, 16)
        }, matchWrap())

        val start = Button(this).apply {
            text = "▶ MULAI KLIK"
            setOnClickListener {
                val ms = interval.text.toString().toLongOrNull()?.coerceAtLeast(50) ?: 1000
                val x = xInput.text.toString().toFloatOrNull() ?: 500f
                val y = yInput.text.toString().toFloatOrNull() ?: 800f
                getSharedPreferences("clicker", MODE_PRIVATE).edit()
                    .putLong("interval", ms).putFloat("x", x).putFloat("y", y).putBoolean("running", true).apply()
                sendBroadcast(Intent(AutoClickService.ACTION_START).setPackage(packageName))
                status.text = "Status: perintah mulai dikirim • jeda ${ms} ms"
            }
        }
        root.addView(start, matchWrap())
        val stop = Button(this).apply {
            text = "■ BERHENTI"
            setOnClickListener {
                getSharedPreferences("clicker", MODE_PRIVATE).edit().putBoolean("running", false).apply()
                sendBroadcast(Intent(AutoClickService.ACTION_STOP).setPackage(packageName))
                status.text = "Status: berhenti"
            }
        }
        root.addView(stop, matchWrap())
        status = TextView(this).apply { text = "Status: siap"; textSize = 16f; setPadding(0, 20, 0, 0) }
        root.addView(status, matchWrap())
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun field(root: LinearLayout, label: String, value: String): EditText {
        root.addView(TextView(this).apply { text = label; textSize = 14f; setPadding(0, 8, 0, 2) }, matchWrap())
        return EditText(this).also {
            it.setText(value); it.inputType = 2
            root.addView(it, matchWrap())
        }
    }
    private fun matchWrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
}
