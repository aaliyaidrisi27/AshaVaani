package com.example.ashavaani.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class MicPermissionTest {

    @Test
    fun `granted wins over every other flag`() {
        assertEquals(
            MicPermissionState.GRANTED,
            micPermissionState(granted = true, askedBefore = false, showRationale = false)
        )
    }

    @Test
    fun `never asked is distinct from denied`() {
        assertEquals(
            MicPermissionState.NOT_ASKED,
            micPermissionState(granted = false, askedBefore = false, showRationale = false)
        )
    }

    @Test
    fun `asked with rationale can ask again`() {
        assertEquals(
            MicPermissionState.DENIED,
            micPermissionState(granted = false, askedBefore = true, showRationale = true)
        )
    }

    @Test
    fun `asked without rationale is permanently denied`() {
        assertEquals(
            MicPermissionState.PERMANENTLY_DENIED,
            micPermissionState(granted = false, askedBefore = true, showRationale = false)
        )
    }
}
