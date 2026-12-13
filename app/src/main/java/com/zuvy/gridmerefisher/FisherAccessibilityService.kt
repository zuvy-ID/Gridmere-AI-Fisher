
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
        // Belum memerlukan pemrosesan event aksesibilitas.
    }

    override fun onInterrupt() {
        // Lepaskan referensi saat layanan terganggu.
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    fun tapScreen(x: Float, y: Float): Boolean {
        return performTouch(x, y, 100L)
    }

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

    private fun performTouch(
        x: Float,
        y: Float,
        durationMs: Long
    ): Boolean {
        // Service hanya dapat mengirim gesture setelah terhubung.
        if (instance !== this) return false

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

    // Fungsi ini menahan sentuhan pada koordinat tombol panah.
    // Koordinat kiri dan kanan harus dikalibrasi terlebih dahulu.
    fun pressLeft(
        x: Float,
        y: Float,
        durationMs: Long
    ): Boolean {
        return holdScreen(x, y, durationMs)
    }

    fun pressRight(
        x: Float,
        y: Float,
        durationMs: Long
    ): Boolean {
        return holdScreen(x, y, durationMs)
    }
}
