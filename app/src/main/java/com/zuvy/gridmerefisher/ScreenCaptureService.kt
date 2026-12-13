
package com.zuvy.gridmerefisher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.SystemClock
import android.util.Log

class ScreenCaptureService : Service() {

    companion object {
        const val EXTRA_RESULT_CODE = "capture_result_code"
        const val EXTRA_RESULT_DATA = "capture_result_data"

        private const val CHANNEL_ID = "gridmere_capture"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "GridmereCapture"

        private const val ANALYSIS_INTERVAL = 250L
        private const val LOG_INTERVAL = 1000L
    }

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private var workerThread: HandlerThread? = null
    private var workerHandler: Handler? = null

    private var lastFrameTime = 0L
    private var lastLogTime = 0L

    private val vision = FishingVisionEngine()
    private val controller = FishingController()

    private var controllerStarted = false

    private val projectionCallback =
        object : MediaProjection.Callback() {

            override fun onStop() {
                Log.i(TAG, "Screen capture stopped")
                releaseCaptureResources(stopProjection = false)
                stopSelf()
            }
        }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (projection != null) {
            Log.w(TAG, "Capture already running")
            return START_NOT_STICKY
        }

        val notification = buildNotification()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val resultCode = intent.getIntExtra(
            EXTRA_RESULT_CODE,
            0
        )

        val resultData =
            if (Build.VERSION.SDK_INT >= 33) {
                intent.getParcelableExtra(
                    EXTRA_RESULT_DATA,
                    Intent::class.java
                )
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(EXTRA_RESULT_DATA)
            }

        if (resultData == null || resultCode == 0) {
            Log.e(TAG, "Screen capture permission data missing")
            stopSelf()
            return START_NOT_STICKY
        }

        startCapture(resultCode, resultData)

        return START_NOT_STICKY
    }

    private fun startCapture(
        resultCode: Int,
        resultData: Intent
    ) {
        try {
            val manager = getSystemService(
                Context.MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            projection = manager.getMediaProjection(
                resultCode,
                resultData
            )

            val mediaProjection = projection ?: run {
                stopSelf()
                return
            }

            workerThread = HandlerThread(
                "GridmereScreenWorker"
            ).also {
                it.start()
            }

            workerHandler = Handler(workerThread!!.looper)

            val metrics = resources.displayMetrics

            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val density = metrics.densityDpi

            imageReader = ImageReader.newInstance(
                width,
                height,
                PixelFormat.RGBA_8888,
                2
            )

            mediaProjection.registerCallback(
                projectionCallback,
                workerHandler
            )

            imageReader?.setOnImageAvailableListener(
                { reader ->
                    processLatestFrame(reader)
                },
                workerHandler
            )

            virtualDisplay = mediaProjection.createVirtualDisplay(
                "Gridmere AI Fisher",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                workerHandler
            )

            Log.i(
                TAG,
                "Capture started: ${width}x${height}"
            )

        } catch (e: Exception) {
            Log.e(TAG, "Capture initialization failed", e)
            releaseCaptureResources()
            stopSelf()
        }
    }

    private fun processLatestFrame(reader: ImageReader) {

        val image = try {
            reader.acquireLatestImage()
        } catch (e: Exception) {
            Log.e(TAG, "Cannot acquire screen image", e)
            null
        } ?: return

        try {
            if (!FishingRuntime.isRunning) {
                stopControllerIfNeeded()
                return
            }

            val now = SystemClock.elapsedRealtime()

            if (now - lastFrameTime < ANALYSIS_INTERVAL) {
                return
            }

            lastFrameTime = now

            val bitmap = imageToBitmap(image) ?: return

            try {
                if (!FishingRuntime.isRunning) {
                    stopControllerIfNeeded()
                    return
                }

                analyzeFrame(bitmap)

            } finally {
                bitmap.recycle()
            }

        } catch (e: Exception) {
            Log.e(TAG, "Frame processing error", e)

        } finally {
            image.close()
        }
    }

    private fun stopControllerIfNeeded() {
        if (controllerStarted) {
            val action = controller.stop()

            Log.i(
                TAG,
                "Controller stopped: $action"
            )

            controllerStarted = false
        }
    }

    private fun imageToBitmap(image: Image): Bitmap? {

        return try {
            val plane = image.planes[0]
            val buffer = plane.buffer

            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride

            val width = image.width
            val height = image.height

            val rowPadding =
                rowStride - pixelStride * width

            val paddedWidth =
                width + rowPadding / pixelStride

            val paddedBitmap = Bitmap.createBitmap(
                paddedWidth,
                height,
                Bitmap.Config.ARGB_8888
            )

            buffer.rewind()
            paddedBitmap.copyPixelsFromBuffer(buffer)

            val bitmap = Bitmap.createBitmap(
                paddedBitmap,
                0,
                0,
                width,
                height
            )

            paddedBitmap.recycle()

            bitmap

        } catch (e: Exception) {
            Log.e(TAG, "Bitmap conversion failed", e)
            null
        }
    }

    private fun analyzeFrame(bitmap: Bitmap) {

        if (!controllerStarted) {
            val initialAction = controller.start()
            controllerStarted = true

            Log.i(
                TAG,
                "Controller started: $initialAction"
            )
        }

        val target = vision.detectGreenTarget(bitmap)
        val fish = vision.detectFishCenter(bitmap)

        // Minigame sementara dianggap terdeteksi jika
        // target dan ikan ditemukan bersamaan.
        val minigameDetected =
            target.found && fish.found

        val action = controller.update(
            now = SystemClock.elapsedRealtime(),
            minigameDetected = minigameDetected,
            target = target,
            fishCenterX = if (fish.found) {
                fish.centerX
            } else {
                null
            }
        )

        val now = SystemClock.elapsedRealtime()

        if (now - lastLogTime < LOG_INTERVAL) {
            return
        }

        lastLogTime = now

        Log.i(
            TAG,
            """
            GRIDMERE ANALYSIS
            Screen=${bitmap.width}x${bitmap.height}
            State=${controller.state}
            MinigameDetected=$minigameDetected
            TargetFound=${target.found}
            TargetX=${target.centerX}
            TargetY=${target.centerY}
            TargetSize=${target.width}x${target.height}
            FishFound=${fish.found}
            FishX=${fish.centerX}
            FishY=${fish.centerY}
            FishSize=${fish.width}x${fish.height}
            Decision=$action
            TouchExecution=DISABLED
            """.trimIndent()
        )
    }

    private fun releaseCaptureResources(
        stopProjection: Boolean = true
    ) {
        try {
            stopControllerIfNeeded()

            imageReader?.setOnImageAvailableListener(
                null,
                null
            )

            virtualDisplay?.release()
            virtualDisplay = null

            imageReader?.close()
            imageReader = null

            val currentProjection = projection
            projection = null

            if (currentProjection != null) {

                try {
                    currentProjection.unregisterCallback(
                        projectionCallback
                    )
                } catch (_: Exception) {
                }

                if (stopProjection) {
                    try {
                        currentProjection.stop()
                    } catch (_: Exception) {
                    }
                }
            }

            workerThread?.quitSafely()
            workerThread = null
            workerHandler = null

        } catch (e: Exception) {
            Log.e(TAG, "Error releasing capture resources", e)
        }
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Gridmere Screen Capture",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager = getSystemService(
                NotificationManager::class.java
            )

            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Gridmere AI Fisher")
                .setContentText("Screen monitoring is active")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setOngoing(true)
                .build()

        } else {

            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Gridmere AI Fisher")
                .setContentText("Screen monitoring is active")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setOngoing(true)
                .build()
        }
    }

    override fun onDestroy() {
        FishingRuntime.stop()
        stopControllerIfNeeded()
        releaseCaptureResources()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
