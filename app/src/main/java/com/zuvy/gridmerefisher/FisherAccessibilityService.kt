
package com.zuvy.gridmerefisher

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class FisherAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: FisherAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Event layar dapat diproses jika diperlukan.
    }

    override fun onInterrupt() {
        // Layanan terganggu.
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    // Tap satu kali pada koordinat layar.
    fun tapScreen(x: Float, y: Float): Boolean {
        return performTouch(x, y, 100L)
    }

    // Menahan sentuhan selama durasi tertentu.
    fun holdScreen(
        x: Float,
        y: Float,
        durationMs: Long
    ): Boolean {
        return performTouch(
            x,
            y,
            durationMs.coerceIn(100L, 1500L)
        )
    }

    // Mengirim sentuhan melalui Accessibility Gesture.
    private fun performTouch(
        x: Float,
        y: Float,
        durationMs: Long
    ): Boolean {

        if (!isEnabled) return false

        val path = Path().apply {
            moveTo(x, y)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    path,
                    0L,
                    durationMs
                )
            )
            .build()

        return dispatchGesture(gesture, null, null)
    }

    // Koordinat panah harus dikalibrasi dari layar pengguna.
    fun pressLeft(x: Float, y: Float, durationMs: Long): Boolean {
        return holdScreen(x, y, durationMs)
    }

    fun pressRight(x: Float, y: Float, durationMs: Long): Boolean {
        return holdScreen(x, y, durationMs)
    }
}
