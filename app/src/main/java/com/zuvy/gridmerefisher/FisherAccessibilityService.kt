package com.zuvy.gridmerefisher

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class FisherAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Menerima event dari layar jika diperlukan.
    }

    override fun onInterrupt() {
        // Dipanggil ketika layanan dihentikan.
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
    }

    fun tapScreen(x: Float, y: Float) {
        val path = Path().apply {
            moveTo(x, y)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(path, 0, 100)
            )
            .build()

        dispatchGesture(gesture, null, null)
    }
}
