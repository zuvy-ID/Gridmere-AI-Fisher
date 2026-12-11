
package com.zuvy.gridmerefisher

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class FloatingOverlayService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: TextView? = null
    private var panel: LinearLayout? = null
    private var running = false
    private lateinit var bubbleParams: WindowManager.LayoutParams

    private fun overlayType() =
        if (Build.VERSION.SDK_INT >= 26)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

    private fun makeParams() = WindowManager.LayoutParams(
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

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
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
                        if (kotlin.math.abs(dx) > 8 ||
                            kotlin.math.abs(dy) > 8) moved = true

                        bubbleParams.x = startX + dx
                        bubbleParams.y = startY + dy
                        bubble?.let {
                            wm.updateViewLayout(it, bubbleParams)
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

        wm.addView(bubble, bubbleParams)
    }

    private var startX = 0
    private var startY = 0
    private var touchX = 0f
    private var touchY = 0f
    private var moved = false

    private fun togglePanel() {
        if (panel == null) showPanel() else hidePanel()
    }

    private fun showPanel() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 15, 18, 15)
            setBackgroundColor(Color.rgb(25, 32, 43))
        }

        val title = TextView(this).apply {
            text = "GRIDMERE AI FISHER v1.3"
            textSize = 16f
            setTextColor(Color.WHITE)
        }

        val status = TextView(this).apply {
            text = if (running) "Status: ON" else "Status: OFF"
            setTextColor(Color.YELLOW)
            tag = "status"
            setPadding(0, 12, 0, 8)
        }

        val start = Button(this).apply {
            text = if (running) "STOP" else "START"
            setOnClickListener {
                running = !running
                text = if (running) "STOP" else "START"
                status.text = if (running) "Status: ON" else "Status: OFF"
                status.setTextColor(
                    if (running) Color.GREEN else Color.YELLOW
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
        box.addView(start)
        box.addView(minimize)
        box.addView(close)

        panel = box
        wm.addView(box, makeParams())
    }

    private fun hidePanel() {
        panel?.let { wm.removeView(it) }
        panel = null
    }

    override fun onDestroy() {
        hidePanel()
        bubble?.let { wm.removeView(it) }
        bubble = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
