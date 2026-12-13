
package com.zuvy.gridmerefisher

class FishingController(
    private val biteTimeoutMs: Long = 45000L,
    private val minigameTimeoutMs: Long = 12000L,
    private val deadbandPx: Int = 12,
    private val lostDetectionLimit: Int = 4
) {

    enum class State {
        STOPPED,
        WAIT_BITE,
        WAIT_MINIGAME,
        TRACKING
    }

    enum class Action {
        NONE,
        CAST,
        HOOK,
        LEFT,
        RIGHT,
        RELEASE_ARROWS,
        RECAST
    }

    var state: State = State.STOPPED
        private set

    private var stateStartedAt = 0L
    private var lostDetectionCount = 0

    fun start(now: Long = System.currentTimeMillis()): Action {
        state = State.WAIT_BITE
        stateStartedAt = now
        lostDetectionCount = 0
        return Action.CAST
    }

    fun stop(): Action {
        state = State.STOPPED
        lostDetectionCount = 0
        return Action.RELEASE_ARROWS
    }

    fun update(
        now: Long = System.currentTimeMillis(),
        biteDetected: Boolean = false,
        minigameDetected: Boolean = false,
        target: FishingVisionEngine.Detection? = null,
        fishCenterX: Int? = null,
        caught: Boolean = false,
        failed: Boolean = false
    ): Action {

        when (state) {

            State.STOPPED -> {
                return Action.NONE
            }

            State.WAIT_BITE -> {

                // Jika minigame sudah terlihat, berarti
                // proses umpan dan hook sudah dilewati.
                if (minigameDetected) {
                    state = State.TRACKING
                    stateStartedAt = now
                    lostDetectionCount = 0
                    return trackingAction(target, fishCenterX)
                }

                if (biteDetected) {
                    state = State.WAIT_MINIGAME
                    stateStartedAt = now
                    return Action.HOOK
                }

                if (now - stateStartedAt >= biteTimeoutMs) {
                    stateStartedAt = now
                    return Action.CAST
                }

                return Action.NONE
            }

            State.WAIT_MINIGAME -> {

                if (minigameDetected) {
                    state = State.TRACKING
                    stateStartedAt = now
                    lostDetectionCount = 0
                    return trackingAction(target, fishCenterX)
                }

                if (now - stateStartedAt >= minigameTimeoutMs) {
                    state = State.WAIT_BITE
                    stateStartedAt = now
                    return Action.RECAST
                }

                return Action.NONE
            }

            State.TRACKING -> {

                if (caught || failed) {
                    state = State.WAIT_BITE
                    stateStartedAt = now
                    lostDetectionCount = 0
                    return Action.RECAST
                }

                return trackingAction(target, fishCenterX)
            }
        }
    }

    private fun trackingAction(
        target: FishingVisionEngine.Detection?,
        fishCenterX: Int?
    ): Action {

        if (target == null || !target.found || fishCenterX == null) {
            lostDetectionCount++

            return if (lostDetectionCount >= lostDetectionLimit) {
                Action.RELEASE_ARROWS
            } else {
                Action.NONE
            }
        }

        lostDetectionCount = 0

        val difference = fishCenterX - target.centerX

        return when {
            difference < -deadbandPx -> Action.LEFT
            difference > deadbandPx -> Action.RIGHT
            else -> Action.RELEASE_ARROWS
        }
    }
}
