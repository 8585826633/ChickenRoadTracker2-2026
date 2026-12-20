package com.example.chickenroadtracker

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: LinearLayout? = null
    private lateinit var params: WindowManager.LayoutParams

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (overlayView == null) {

            windowManager =
                getSystemService(WINDOW_SERVICE) as WindowManager

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(18, 12, 18, 12)
                setBackgroundColor(0xDD202A35.toInt())
            }

            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val title = TextView(this).apply {
                text = "Chicken Road Tracker 2.0"
                textSize = 14f
                setTextColor(Color.WHITE)
            }

            val close = TextView(this).apply {
                text = "  ×  "
                textSize = 24f
                setTextColor(Color.WHITE)
                setOnClickListener {
                    stopSelf()
                }
            }

            header.addView(title)
            header.addView(close)

            val status = TextView(this).apply {
                text = "Overlay Active"
                textSize = 13f
                setTextColor(Color.GREEN)
                setPadding(0, 10, 0, 0)
            }

            val info = TextView(this).apply {
                text = "Screen analysis: Not active"
                textSize = 12f
                setTextColor(Color.WHITE)
            }

            root.addView(header)
            root.addView(status)
            root.addView(info)

            params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 30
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
                        params.x =
                            initialX + (event.rawX - startX).toInt()
                        params.y =
                            initialY + (event.rawY - startY).toInt()

                        windowManager.updateViewLayout(root, params)
                        true
                    }

                    else -> true
                }
            }

            overlayView = root
            windowManager.addView(root, params)
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        overlayView?.let {
            if (::windowManager.isInitialized) {
                windowManager.removeView(it)
            }
        }
        overlayView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
