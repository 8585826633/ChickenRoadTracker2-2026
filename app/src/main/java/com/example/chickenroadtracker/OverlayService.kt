package com.example.chickenroadtracker

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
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

        val title = text("CHICKEN ROAD 3.0", 15f)
        title.layoutParams = LinearLayout.LayoutParams(
            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
        )

        val close = text("×", 25f)
        close.setOnClickListener { stopSelf() }

        header.addView(title)
        header.addView(close)

        val status = text("● OVERLAY ACTIVE", 13f)
        status.setTextColor(Color.GREEN)

        val signal = text("SIGNAL: OBSERVATION ONLY", 14f)
        val risk = text("RISK: UNKNOWN", 14f)
        val confidence = text("CONFIDENCE: NOT AVAILABLE", 13f)

        val historyTitle = text("SESSION HISTORY", 13f)
        val history = text(
            "No rounds observed yet", 12f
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

                    override fun onStartTrackingTouch(
                        seekBar: SeekBar?
                    ) {}

                    override fun onStopTrackingTouch(
                        seekBar: SeekBar?
                    ) {}
                }
            )
        }

        val note = text(
            "Game outcome cannot be predicted reliably.",
            11f
        )

        root.addView(header)
        root.addView(status)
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
                    params.x = initialX +
                        (event.rawX - startX).toInt()
                    params.y = initialY +
                        (event.rawY - startY).toInt()
                    wm.updateViewLayout(root, params)
                    true
                }
                else -> true
            }
        }

        panel = root
        wm.addView(root, params)

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        panel?.let {
            if (::wm.isInitialized) {
                wm.removeView(it)
            }
        }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
