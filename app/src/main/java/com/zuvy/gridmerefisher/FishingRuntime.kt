
package com.zuvy.gridmerefisher

/**
 * Status bersama antara overlay dan screen capture.
 * Tahap ini mengendalikan pemantauan layar,
 * belum menjalankan sentuhan otomatis.
 */
object FishingRuntime {

    @Volatile
    var isRunning: Boolean = false
        private set

    @Volatile
    var status: String = "STOPPED"
        private set

    fun start() {
        isRunning = true
        status = "MONITORING"
    }

    fun stop() {
        isRunning = false
        status = "STOPPED"
    }
}
