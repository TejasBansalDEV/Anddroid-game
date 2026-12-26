package com.easypuzzlebox.games

import com.easypuzzlebox.games.ads.AdPolicy
import org.junit.Assert.*
import org.junit.Test

class AdPolicyTest {
    private val hour = 3_600_000L

    @Test fun `new players start light, then balanced`() {
        for (round in 1..AdPolicy.LIGHT_ROUNDS) assertFalse(AdPolicy.mayShowFullScreen(round, hour, 0, null))
        assertTrue(AdPolicy.mayShowFullScreen(AdPolicy.LIGHT_ROUNDS + 1, hour, 0, null))
    }

    @Test fun `ads keep their distance from each other and from opening the app`() {
        assertFalse(AdPolicy.mayShowFullScreen(50, 30_000, 0, null))
        assertFalse(AdPolicy.mayShowFullScreen(50, hour, 0, hour - AdPolicy.MIN_GAP_MS + 1))
        assertTrue(AdPolicy.mayShowFullScreen(50, hour, 0, hour - AdPolicy.MIN_GAP_MS))
    }

    @Test fun `failed requests are tried again, less and less often`() {
        assertEquals(listOf(15L, 30L, 60L, 120L, 240L, 240L), (0..5).map { AdPolicy.retryDelayMs(it) / 1000 })
        assertEquals(240_000L, AdPolicy.retryDelayMs(1000))
    }
}
