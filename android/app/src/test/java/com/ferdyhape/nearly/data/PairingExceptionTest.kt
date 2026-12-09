package com.ferdyhape.nearly.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingExceptionTest {
    @Test
    fun `maps known HTTP statuses to specific errors`() {
        assertEquals(PairingException.InvalidOrUsedCode, PairingException.from(400))
        assertEquals(PairingException.Unauthorized, PairingException.from(401))
        assertEquals(PairingException.AlreadyPaired, PairingException.from(409))
    }

    @Test
    fun `falls back to Unknown for any other status`() {
        val result = PairingException.from(500)
        assertTrue(result is PairingException.Unknown)
        assertEquals(500, (result as PairingException.Unknown).httpStatus)
    }
}
