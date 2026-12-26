package com.easypuzzlebox.games.ads

/**
 * When a full-screen ad may appear. This is the one place to tune how the app earns.
 *
 * LIGHT:    no full-screen ads. New players get this first, so they come to like the app.
 * BALANCED: one full-screen ad after a finished round, never closer together than [MIN_GAP_MS].
 *
 * The banner and the "watch an ad for more help" rewards are there in both.
 *
 * Full-screen ads only ever show after a round ends. Google Play removes apps that show them
 * during play or when a round starts.
 */
object AdPolicy {
    enum class Mode { LIGHT, BALANCED }

    /** A player's first rounds, counted over all four games, are LIGHT. */
    const val LIGHT_ROUNDS = 3

    const val MIN_GAP_MS = 3 * 60_000L

    /** Someone who opens the app and finishes a saved round at once is not met by an ad. */
    const val QUIET_AFTER_START_MS = 60_000L

    /** How long to wait after a failed request: 15 s, 30 s, 1 min, 2 min, then every 4 minutes. */
    fun retryDelayMs(failuresBefore: Int) = 15_000L shl failuresBefore.coerceIn(0, 4)

    fun mode(roundsFinished: Int) = if (roundsFinished <= LIGHT_ROUNDS) Mode.LIGHT else Mode.BALANCED

    /**
     * @param roundsFinished all rounds ever finished, including the one that just ended
     * @param lastFullScreenAdMs when the last full-screen or reward ad closed, or null if none since the app started
     */
    fun mayShowFullScreen(roundsFinished: Int, nowMs: Long, appStartMs: Long, lastFullScreenAdMs: Long?): Boolean {
        if (mode(roundsFinished) == Mode.LIGHT) return false
        if (nowMs - appStartMs < QUIET_AFTER_START_MS) return false
        return lastFullScreenAdMs == null || nowMs - lastFullScreenAdMs >= MIN_GAP_MS
    }
}
