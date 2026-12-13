
package com.zuvy.gridmerefisher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    companion object {
        private const val REQUEST_OVERLAY = 100
        private const val REQUEST_CAPTURE = 101
    }

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showMainScreen()
    }

    private fun showMainScreen() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.rgb(20, 25, 35))
        }

        val title = TextView(this).apply {
            text = "GRIDMERE AI FISHER"
            textSize = 25f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val description = TextView(this).apply {
            text = "Automatic Fishing Assistant"
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 15, 0, 25)
        }

        val startButton = Button(this).apply {
            text = "AKTIFKAN SCREEN MONITOR"
            setOnClickListener {
                checkOverlayPermission()
            }
        }

        statusText = TextView(this).apply {
            text = "Status: Belum aktif"
            textSize = 14f
            setTextColor(Color.YELLOW)
            gravity = Gravity.CENTER
            setPadding(0, 25, 0, 0)
        }

        val info = TextView(this).apply {
            text = "Izinkan overlay dan rekam layar saat diminta Android."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 0)
        }

        layout.addView(title)
        layout.addView(description)
        layout.addView(startButton)
        layout.addView(statusText)
        layout.addView(info)

        setContentView(layout)
    }

    private fun checkOverlayPermission() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, REQUEST_OVERLAY)
            return
        }

        requestScreenCapture()
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(
            Context.MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        val captureIntent = manager.createScreenCaptureIntent()

        startActivityForResult(
            captureIntent,
            REQUEST_CAPTURE
        )
    }

    @Deprecated("Using activity result for compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        when (requestCode) {

            REQUEST_OVERLAY -> {
                if (Settings.canDrawOverlays(this)) {
                    requestScreenCapture()
                } else {
                    statusText.text =
                        "Status: Izin overlay belum diberikan"
                }
            }

            REQUEST_CAPTURE -> {
                if (resultCode == RESULT_OK && data != null) {
                    startCaptureService(resultCode, data)
                } else {
                    statusText.text =
                        "Status: Izin rekam layar ditolak"
                }
            }
        }
    }

    private fun startCaptureService(
        resultCode: Int,
        data: Intent
    ) {
        try {
            val serviceIntent = Intent(
                this,
                ScreenCaptureService::class.java
            ).apply {
                putExtra(
                    ScreenCaptureService.EXTRA_RESULT_CODE,
                    resultCode
                )
                putExtra(
                    ScreenCaptureService.EXTRA_RESULT_DATA,
                    data
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }

            startService(
                Intent(
                    this,
                    FloatingOverlayService::class.java
                )
            )

            statusText.text =
                "Status: Screen monitoring dimulai"

        } catch (e: Exception) {
            statusText.text =
                "Gagal memulai: ${e.message}"
        }
    }
}
