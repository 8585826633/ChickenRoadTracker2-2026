package com.example.chickenroadtracker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.ImageFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.view.Surface
import android.view.WindowManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean

class ScreenCaptureService : Service() {

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var worker: HandlerThread? = null
    private var handler: Handler? = null

    private val processing = AtomicBoolean(false)

    private val recognizer by lazy {
        TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS
        )
    }

    private var callback: MediaProjection.Callback? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (projection != null) return START_NOT_STICKY

        val channelId = "screen_capture"

        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                channelId,
                "Screen Observation",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, channelId)
        } else {
            Notification.Builder(this)
        }
            .setContentTitle("Chicken Road Tracker 4.0")
            .setContentText("Screen observation active")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                10,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(10, notification)
        }

        val resultCode = intent?.getIntExtra("resultCode", 0) ?: 0

        val data: Intent? = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra("data", Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra("data")
        }

        if (resultCode != RESULT_OK_CODE || data == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            val manager = getSystemService(
                MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            projection = manager.getMediaProjection(resultCode, data)

            callback = object : MediaProjection.Callback() {
                override fun onStop() {
                    releaseCapture()
                    stopSelf()
                }
            }

            projection?.registerCallback(
                callback!!,
                Handler(mainLooper)
            )

            worker = HandlerThread("ScreenObserver").also {
                it.start()
            }

            handler = Handler(worker!!.looper)

            val metrics = resources.displayMetrics
            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val density = metrics.densityDpi

            imageReader = ImageReader.newInstance(
                width,
                height,
                ImageFormat.YUV_420_888,
                2
            )

            imageReader?.setOnImageAvailableListener(
                { reader -> processLatestImage(reader) },
                handler
            )

            virtualDisplay = projection?.createVirtualDisplay(
                "ChickenRoadObservation",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                handler
            )

            getSharedPreferences("tracker", MODE_PRIVATE)
                .edit()
                .putBoolean("capture_active", true)
                .putString("ocr_text", "Screen observation started")
                .apply()

        } catch (e: Exception) {
            getSharedPreferences("tracker", MODE_PRIVATE)
                .edit()
                .putBoolean("capture_active", false)
                .putString("ocr_text", "Capture error: ${e.message}")
                .apply()

            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun processLatestImage(reader: ImageReader) {

        val image = try {
            reader.acquireLatestImage()
        } catch (e: Exception) {
            null
        } ?: return

        val autoEnabled = getSharedPreferences(
            "tracker",
            MODE_PRIVATE
        ).getBoolean("auto_analysis", false)

        if (!autoEnabled || !processing.compareAndSet(false, true)) {
            image.close()
            return
        }

        val rotation = when (
            (getSystemService(WINDOW_SERVICE) as WindowManager)
                .defaultDisplay.rotation
        ) {
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }

        try {
            val input = InputImage.fromMediaImage(image, rotation)

            recognizer.process(input)
                .addOnSuccessListener { result ->

                    val detectedText = result.text.trim()

                    if (detectedText.isNotEmpty()) {
                        getSharedPreferences("tracker", MODE_PRIVATE)
                            .edit()
                            .putString(
                                "ocr_text",
                                detectedText.take(1200)
                            )
                            .apply()
                    }
                }
                .addOnFailureListener {
                    getSharedPreferences("tracker", MODE_PRIVATE)
                        .edit()
                        .putString(
                            "ocr_text",
                            "OCR could not read the screen"
                        )
                        .apply()
                }
                .addOnCompleteListener {
                    image.close()
                    processing.set(false)
                }

        } catch (e: Exception) {
            image.close()
            processing.set(false)
        }
    }

    private fun releaseCapture() {

        getSharedPreferences("tracker", MODE_PRIVATE)
            .edit()
            .putBoolean("capture_active", false)
            .apply()

        virtualDisplay?.release()
        virtualDisplay = null

        imageReader?.setOnImageAvailableListener(null, null)
        imageReader?.close()
        imageReader = null

        callback?.let {
            projection?.unregisterCallback(it)
        }

        callback = null
        projection = null

        worker?.quitSafely()
        worker = null
        handler = null

        processing.set(false)
    }

    override fun onDestroy() {
        releaseCapture()
        recognizer.close()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val RESULT_OK_CODE = -1
    }
}
