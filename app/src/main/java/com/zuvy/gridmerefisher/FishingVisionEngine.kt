package com.zuvy.gridmerefisher

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

class FishingVisionEngine {

    data class Detection(
        val found: Boolean,
        val centerX: Int,
        val centerY: Int,
        val width: Int,
        val height: Int,
        val confidence: Float
    )

    fun detectGreenTarget(bitmap: Bitmap): Detection {
        val width = bitmap.width
        val height = bitmap.height

        val startY = (height * 0.05f).toInt()
        val endY = (height * 0.45f).toInt()

        var minX = width
        var minY = height
        var maxX = 0
        var maxY = 0
        var count = 0

        for (y in startY until endY step 2) {
            for (x in 0 until width step 2) {
                val pixel = bitmap.getPixel(x, y)

                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                val isGreen =
                    g > 130 &&
                    g > r * 1.35 &&
                    g > b * 1.15

                if (isGreen) {
                    minX = minOf(minX, x)
                    minY = minOf(minY, y)
                    maxX = maxOf(maxX, x)
                    maxY = maxOf(maxY, y)
                    count++
                }
            }
        }

        if (count < 20 || maxX <= minX || maxY <= minY) {
            return Detection(false, 0, 0, 0, 0, 0f)
        }

        return Detection(
            true,
            (minX + maxX) / 2,
            (minY + maxY) / 2,
            maxX - minX,
            maxY - minY,
            (count / 100f).coerceAtMost(1f)
        )
    }

    fun isSimilarPosition(
        firstX: Int,
        firstY: Int,
        secondX: Int,
        secondY: Int,
        tolerance: Int
    ): Boolean {
        return abs(firstX - secondX) <= tolerance &&
               abs(firstY - secondY) <= tolerance
    }
}
