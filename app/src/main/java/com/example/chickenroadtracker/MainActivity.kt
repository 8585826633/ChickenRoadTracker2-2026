package com.example.chickenroadtracker

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private val captureRequest = 1001
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 45, 32, 30)
        }

        val title = TextView(this).apply {
            text = "CHICKEN ROAD TRACKER 4.0"
            textSize = 23f
            setPadding(0, 0, 0, 20)
        }

        status = TextView(this).apply {
            text = "Status: Ready"
            textSize = 16f
            setPadding(0, 10, 0, 20)
        }

        fun addButton(label: String, action: () -> Unit) {
            val button = Button(this).apply {
                text = label
                setOnClickListener { action() }
            }

            layout.addView(
                button,
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        addButton("START OVERLAY") {
            if (!Settings.canDrawOverlays(this)) {
                val permissionIntent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(permissionIntent)
                status.text = "Allow overlay permission first"
            } else {
                startService(
                    Intent(this, OverlayService::class.java)
                )
                status.text = "Overlay: Started"
            }
        }

        addButton("STOP OVERLAY") {
            stopService(
                Intent(this, OverlayService::class.java)
            )
            status.text = "Overlay: Stopped"
        }

        addButton("START SCREEN OBSERVATION") {
            val manager = getSystemService(
                MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            startActivityForResult(
                manager.createScreenCaptureIntent(),
                captureRequest
            )
        }

        addButton("STOP SCREEN OBSERVATION") {
            stopService(
                Intent(this, ScreenCaptureService::class.java)
            )
            status.text = "Screen Observation: Stopped"
        }

        val note = TextView(this).apply {
            text = """
                Instructions:
                1. Start Overlay.
                2. Start Screen Observation.
                3. Allow screen sharing.
                4. Turn Auto Analysis ON in the overlay.

                OCR reads visible text only.
                It cannot predict future game results.
            """.trimIndent()

            textSize = 13f
            setPadding(0, 20, 0, 0)
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(note)

        setContentView(layout)
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == captureRequest) {
            if (resultCode == RESULT_OK && data != null) {

                val serviceIntent = Intent(
                    this,
                    ScreenCaptureService::class.java
                ).apply {
                    putExtra("resultCode", resultCode)
                    putExtra("data", data)
                }

                if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }

                status.text = "Screen Observation: Starting"
            } else {
                status.text = "Screen sharing permission not granted"
            }
        }
    }
}
