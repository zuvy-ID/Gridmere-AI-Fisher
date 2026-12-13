
package com.zuvy.gridmerefisher

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class FloatingOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams

    private var startX = 0
    private var startY = 0
    private var touchX = 0f
    private var touchY = 0f
    private var moved = false

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= 26) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun makeParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 250
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showBubble()
    }

    private fun showBubble() {
        bubbleParams = makeParams()

        bubble = TextView(this).apply {
            text = "🎣"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(20, 130, 90))
            setPadding(20, 15, 20, 15)

            setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = bubbleParams.x
                        startY = bubbleParams.y
                        touchX = event.rawX
                        touchY = event.rawY
                        moved = false
                        true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchX).toInt()
                        val dy = (event.rawY - touchY).toInt()

                        if (abs(dx) > 8 || abs(dy) > 8) {
                            moved = true
                        }

                        bubbleParams.x = startX + dx
                        bubbleParams.y = startY + dy

                        bubble?.let {
                            windowManager.updateViewLayout(it, bubbleParams)
                        }
                        true
                    }

                    MotionEvent.ACTION_UP -> {
                        if (!moved) togglePanel()
                        true
                    }

                    else -> false
                }
            }
        }

        windowManager.addView(bubble, bubbleParams)
    }

    private fun togglePanel() {
        if (panel == null) showPanel() else hidePanel()
    }

    private fun showPanel() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 18)
            setBackgroundColor(Color.rgb(25, 32, 43))
        }

        val title = TextView(this).apply {
            text = "GRIDMERE AI FISHER"
            textSize = 17f
            setTextColor(Color.WHITE)
        }

        val status = TextView(this).apply {
            text = if (FishingRuntime.isRunning) {
                "Status: MONITORING"
            } else {
                "Status: STOPPED"
            }
            textSize = 14f
            setTextColor(
                if (FishingRuntime.isRunning) Color.GREEN else Color.YELLOW
            )
            setPadding(0, 15, 0, 12)
        }

        val startStop = Button(this).apply {
            text = if (FishingRuntime.isRunning) "STOP" else "START"

            setOnClickListener {
                if (FishingRuntime.isRunning) {
                    FishingRuntime.stop()
                } else {
                    FishingRuntime.start()
                }

                text = if (FishingRuntime.isRunning) "STOP" else "START"

                status.text = if (FishingRuntime.isRunning) {
                    "Status: MONITORING"
                } else {
                    "Status: STOPPED"
                }

                status.setTextColor(
                    if (FishingRuntime.isRunning) Color.GREEN else Color.YELLOW
                )
            }
        }

        val minimize = Button(this).apply {
            text = "MINIMIZE"
            setOnClickListener { hidePanel() }
        }

        val close = Button(this).apply {
            text = "CLOSE OVERLAY"
            setOnClickListener { stopSelf() }
        }

        box.addView(title)
        box.addView(status)
        box.addView(startStop)
        box.addView(minimize)
        box.addView(close)

        panel = box
        windowManager.addView(box, makeParams())
    }

    private fun hidePanel() {
        panel?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        panel = null
    }

    override fun onDestroy() {
        FishingRuntime.stop()
        hidePanel()

        bubble?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }

        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
