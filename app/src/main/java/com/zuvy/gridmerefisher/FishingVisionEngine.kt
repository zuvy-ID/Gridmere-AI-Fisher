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

    // Mendeteksi kotak hijau pada area minigame.
    fun detectGreenTarget(bitmap: Bitmap): Detection {
        val w = bitmap.width
        val h = bitmap.height

        val left = (w * 0.20f).toInt()
        val right = (w * 0.80f).toInt()
        val top = (h * 0.04f).toInt()
        val bottom = (h * 0.40f).toInt()

        var minX = w
        var minY = h
        var maxX = 0
        var maxY = 0
        var count = 0

        for (y in top until bottom step 2) {
            for (x in left until right step 2) {
                val c = bitmap.getPixel(x, y)
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)

                if (g > 125 && g > r * 1.35 &&
                    g > b * 1.15) {
                    minX = minOf(minX, x)
                    minY = minOf(minY, y)
                    maxX = maxOf(maxX, x)
                    maxY = maxOf(maxY, y)
                    count++
                }
            }
        }

        if (count < 12 || maxX <= minX || maxY <= minY) {
            return Detection(false, 0, 0, 0, 0, 0f)
        }

        return Detection(
            true,
            (minX + maxX) / 2,
            (minY + maxY) / 2,
            maxX - minX,
            maxY - minY,
            (count / 80f).coerceIn(0f, 1f)
        )
    }

    // Memperkirakan posisi ikan dari piksel gelap
    // pada jalur minigame. Hasilnya masih perlu kalibrasi.
    fun detectFishCenter(bitmap: Bitmap): Detection {
        val w = bitmap.width
        val h = bitmap.height

        val left = (w * 0.25f).toInt()
        val right = (w * 0.75f).toInt()
        val top = (h * 0.06f).toInt()
        val bottom = (h * 0.32f).toInt()

        val columnScores = IntArray(right - left)
        var total = 0
        var minY = h
        var maxY = 0

        for (y in top until bottom step 2) {
            for (x in left until right step 2) {
                val c = bitmap.getPixel(x, y)
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)

                val darkFishPixel =
                    r < 95 && g < 115 && b < 155 &&
                    (b > r || g > r)

                if (darkFishPixel) {
                    columnScores[x - left]++
                    total++
                    minY = minOf(minY, y)
                    maxY = maxOf(maxY, y)
                }
            }
        }

        if (total < 8 || minY >= maxY) {
            return Detection(false, 0, 0, 0, 0, 0f)
        }

        var bestX = -1
        var bestScore = 0

        for (i in columnScores.indices) {
            if (columnScores[i] > bestScore) {
                bestScore = columnScores[i]
                bestX = i
            }
        }

        if (bestX < 0 || bestScore < 2) {
            return Detection(false, 0, 0, 0, 0, 0f)
        }

        return Detection(
            true,
            left + bestX,
            (minY + maxY) / 2,
            bestScore * 2,
            maxY - minY,
            (total / 40f).coerceIn(0f, 1f)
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
