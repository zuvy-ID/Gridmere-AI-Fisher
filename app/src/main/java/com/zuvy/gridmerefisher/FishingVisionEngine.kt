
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

    private data class Component(
        val minX: Int,
        val minY: Int,
        val maxX: Int,
        val maxY: Int,
        val pixelCount: Int
    ) {
        val width get() = maxX - minX + 1
        val height get() = maxY - minY + 1
        val centerX get() = (minX + maxX) / 2
        val centerY get() = (minY + maxY) / 2
        val fillRatio get() =
            pixelCount.toFloat() / (width * height).coerceAtLeast(1)
        val aspectRatio get() =
            width.toFloat() / height.coerceAtLeast(1)
    }

    /*
     * Area pencarian diambil dari screenshot minigame.
     * Tidak mencari seluruh layar agar objek hijau lain
     * seperti indikator di pojok tidak ikut terdeteksi.
     */
    private fun getMinigameRegion(bitmap: Bitmap): IntArray {
        return intArrayOf(
            (bitmap.width * 0.27f).toInt(),
            (bitmap.height * 0.07f).toInt(),
            (bitmap.width * 0.73f).toInt(),
            (bitmap.height * 0.24f).toInt()
        )
    }

    private fun isGreenPixel(color: Int): Boolean {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)

        return g > 95 &&
            g > r * 1.20f &&
            g > b * 1.05f
    }

    /*
     * Mengelompokkan piksel hijau yang saling terhubung.
     * Setiap objek akan diperiksa berdasarkan ukuran dan bentuk.
     */
    private fun findGreenComponents(bitmap: Bitmap): List<Component> {
        val region = getMinigameRegion(bitmap)

        val left = region[0].coerceIn(0, bitmap.width - 1)
        val top = region[1].coerceIn(0, bitmap.height - 1)
        val right = region[2].coerceIn(left + 1, bitmap.width)
        val bottom = region[3].coerceIn(top + 1, bitmap.height)

        val regionWidth = right - left
        val regionHeight = bottom - top
        val total = regionWidth * regionHeight

        val visited = BooleanArray(total)
        val queue = IntArray(total)
        val components = mutableListOf<Component>()

        for (startY in 0 until regionHeight) {
            for (startX in 0 until regionWidth) {
                val startIndex = startY * regionWidth + startX

                if (visited[startIndex]) continue

                val color = bitmap.getPixel(
                    left + startX,
                    top + startY
                )

                if (!isGreenPixel(color)) {
                    visited[startIndex] = true
                    continue
                }

                var head = 0
                var tail = 0

                queue[tail++] = startIndex
                visited[startIndex] = true

                var minX = startX
                var minY = startY
                var maxX = startX
                var maxY = startY
                var count = 0

                while (head < tail) {
                    val current = queue[head++]
                    val x = current % regionWidth
                    val y = current / regionWidth

                    count++

                    minX = minOf(minX, x)
                    minY = minOf(minY, y)
                    maxX = maxOf(maxX, x)
                    maxY = maxOf(maxY, y)

                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            if (dx == 0 && dy == 0) continue

                            val nx = x + dx
                            val ny = y + dy

                            if (
                                nx !in 0 until regionWidth ||
                                ny !in 0 until regionHeight
                            ) continue

                            val nextIndex = ny * regionWidth + nx

                            if (visited[nextIndex]) continue

                            visited[nextIndex] = true

                            if (
                                isGreenPixel(
                                    bitmap.getPixel(
                                        left + nx,
                                        top + ny
                                    )
                                )
                            ) {
                                queue[tail++] = nextIndex
                            }
                        }
                    }
                }

                if (count >= 12) {
                    components.add(
                        Component(
                            minX = left + minX,
                            minY = top + minY,
                            maxX = left + maxX,
                            maxY = top + maxY,
                            pixelCount = count
                        )
                    )
                }
            }
        }

        return components
    }

    /*
     * Kotak target:
     * - Lebar dan tinggi relatif besar.
     * - Bentuk mendekati persegi panjang.
     * - Bagian dalam relatif kosong karena berupa bingkai.
     */
    fun detectGreenTarget(bitmap: Bitmap): Detection {
        val components = findGreenComponents(bitmap)

        val candidates = components.filter {
            it.width >= bitmap.width * 0.035f &&
            it.height >= bitmap.height * 0.055f &&
            it.aspectRatio in 0.85f..1.75f &&
            it.fillRatio in 0.025f..0.48f
        }

        val target = candidates.maxByOrNull {
            it.width * it.height
        } ?: return Detection(false, 0, 0, 0, 0, 0f)

        return Detection(
            found = true,
            centerX = target.centerX,
            centerY = target.centerY,
            width = target.width,
            height = target.height,
            confidence = target.fillRatio.coerceIn(0f, 1f)
        )
    }

    /*
     * Ikan:
     * - Berwarna hijau terang.
     * - Bentuk lebih padat daripada bingkai target.
     * - Berada di dalam jalur minigame.
     */
    fun detectFishCenter(bitmap: Bitmap): Detection {
        val components = findGreenComponents(bitmap)

        val candidates = components.filter {
            it.width >= bitmap.width * 0.025f &&
            it.height >= bitmap.height * 0.025f &&
            it.aspectRatio in 1.0f..2.5f &&
            it.fillRatio >= 0.20f
        }

        val fish = candidates.maxByOrNull {
            it.pixelCount
        } ?: return Detection(false, 0, 0, 0, 0, 0f)

        return Detection(
            found = true,
            centerX = fish.centerX,
            centerY = fish.centerY,
            width = fish.width,
            height = fish.height,
            confidence = fish.fillRatio.coerceIn(0f, 1f)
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
