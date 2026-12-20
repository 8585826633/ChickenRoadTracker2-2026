package com.example.chickenroadtracker

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.SeekBar

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var panel: LinearLayout? = null
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var ocrText: TextView
    private lateinit var statusText: TextView
    private lateinit var autoButton: TextView

    private val handler = Handler(Looper.getMainLooper())
    private var autoEnabled = false

    private val refresh = object : Runnable {
        override fun run() {
            val prefs = getSharedPreferences("tracker", MODE_PRIVATE)
            val latest = prefs.getString("ocr_text", "No screen text detected")
            val active = prefs.getBoolean("capture_active", false)

            statusText.text = if (active) {
                "● SCREEN OBSERVATION ACTIVE"
            } else {
                "● SCREEN OBSERVATION STOPPED"
            }

            ocrText.text = latest ?: "No screen text detected"
            autoEnabled = prefs.getBoolean("auto_analysis", false)
            autoButton.text = if (autoEnabled) {
                "AUTO ANALYSIS: ON"
            } else {
                "AUTO ANALYSIS: OFF"
            }

            handler.postDelayed(this, 1000)
        }
    }

    private fun text(value: String, size: Float): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(Color.WHITE)
            setPadding(8, 8, 8, 8)
        }
    }

    override fun onStartCommand(
        intent: Intent?, flags: Int, startId: Int
    ): Int {
        if (panel != null) return START_NOT_STICKY

        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 10, 14, 10)
            setBackgroundColor(0xEE172331.toInt())
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = text("CHICKEN ROAD 4.0", 15f)
        title.layoutParams = LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        )

        val close = text("×", 25f)
        close.setOnClickListener { stopSelf() }

        header.addView(title)
        header.addView(close)

        statusText = text("● WAITING FOR SCREEN OBSERVATION", 12f)
        autoButton = text("AUTO ANALYSIS: OFF", 14f)
        autoButton.setOnClickListener {
            autoEnabled = !autoEnabled
            getSharedPreferences("tracker", MODE_PRIVATE)
                .edit()
                .putBoolean("auto_analysis", autoEnabled)
                .apply()

            autoButton.text = if (autoEnabled) {
                "AUTO ANALYSIS: ON"
            } else {
                "AUTO ANALYSIS: OFF"
            }
        }

        val ocrTitle = text("SCREEN TEXT (OCR)", 13f)
        ocrText = text("No screen text detected yet", 12f)

        val signal = text("SIGNAL: OBSERVATION ONLY", 13f)
        val risk = text("RISK: UNKNOWN", 13f)
        val confidence = text("OCR CONFIDENCE: NOT AVAILABLE", 12f)

        val historyTitle = text("SESSION HISTORY", 13f)
        val history = text(
            "Observed text will appear above. No prediction.",
            11f
        )

        val transparencyLabel = text("Transparency", 12f)
        val transparency = SeekBar(this).apply {
            max = 100
            progress = 90
            setOnSeekBarChangeListener(
                object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(
                        seekBar: SeekBar?,
                        progress: Int,
                        fromUser: Boolean
                    ) {
                        root.alpha = 0.3f + (progress / 100f) * 0.7f
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                }
            )
        }

        val note = text(
            "OCR reads visible text only. Game outcomes cannot be predicted.",
            10f
        )

        root.addView(header)
        root.addView(statusText)
        root.addView(autoButton)
        root.addView(ocrTitle)
        root.addView(ocrText)
        root.addView(signal)
        root.addView(risk)
        root.addView(confidence)
        root.addView(historyTitle)
        root.addView(history)
        root.addView(transparencyLabel)
        root.addView(transparency)
        root.addView(note)

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 25
            y = 150
        }

        var startX = 0f
        var startY = 0f
        var initialX = 0
        var initialY = 0

        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    initialX = params.x
                    initialY = params.y
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - startX).toInt()
                    params.y = initialY + (event.rawY - startY).toInt()
                    wm.updateViewLayout(root, params)
                    true
                }
                else -> true
            }
        }

        panel = root
        wm.addView(root, params)
        handler.post(refresh)

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(refresh)
        panel?.let {
            if (::wm.isInitialized) wm.removeView(it)
        }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
