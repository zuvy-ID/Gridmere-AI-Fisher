package com.zuvy.gridmerefisher

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var statusText: TextView
    private var isRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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

        statusText = TextView(this).apply {
            text = "Status: STOPPED"
            textSize = 18f
            setTextColor(Color.YELLOW)
            gravity = Gravity.CENTER
            setPadding(0, 35, 0, 35)
        }

        val startButton = Button(this).apply {
            text = "START FISHING"
            setOnClickListener {
                isRunning = true
                statusText.text = "Status: STARTED"
            }
        }

        val stopButton = Button(this).apply {
            text = "STOP FISHING"
            setOnClickListener {
                isRunning = false
                statusText.text = "Status: STOPPED"
            }
        }

        val info = TextView(this).apply {
            text = "Gridmere AI Fisher v1.0\nPrototype"
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 35, 0, 0)
        }

        layout.addView(title)
        layout.addView(statusText)
        layout.addView(startButton)
        layout.addView(stopButton)
        layout.addView(info)

        setContentView(layout)
    }
}
