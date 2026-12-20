package com.example.chickenroadtracker

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }

        val title = TextView(this).apply {
            text = "Chicken Road Tracker 2.0"
            textSize = 24f
        }

        val startButton = Button(this).apply {
            text = "Start Overlay"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    startService(
                        Intent(this@MainActivity, OverlayService::class.java)
                    )
                }
            }
        }

        val stopButton = Button(this).apply {
            text = "Stop Overlay"
            setOnClickListener {
                stopService(
                    Intent(this@MainActivity, OverlayService::class.java)
                )
            }
        }

        val note = TextView(this).apply {
            text = "Note: This app does not predict future game results."
            textSize = 14f
        }

        layout.addView(title)
        layout.addView(startButton)
        layout.addView(stopButton)
        layout.addView(note)

        setContentView(layout)
    }
}
