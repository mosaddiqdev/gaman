package com.mosaddiqdev.gaman.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodeTest {
    // "12345678901234567890" in hex, the key in the RFC's examples.
    private val secret = "3132333435363738393031323334353637383930"

    @Test fun matchesTheStandard() {
        assertEquals("287082", Code.at(secret, 1))
        assertEquals("081804", Code.at(secret, 37037036))
    }

    @Test fun acceptsThisCodeAndTheOneBefore() {
        val now = 5 * Code.STEP + 1
        assertTrue(Code.matches(secret, Code.at(secret, 5), now))
        assertTrue(Code.matches(secret, Code.at(secret, 4), now))
        assertFalse(Code.matches(secret, Code.at(secret, 3), now))
    }

    @Test fun saysWhichStepACodeBelongsTo() {
        val now = 5 * Code.STEP + 1
        assertEquals(5L, Code.matchedStep(secret, Code.at(secret, 5), now))
        assertEquals(4L, Code.matchedStep(secret, Code.at(secret, 4), now))
        assertNull(Code.matchedStep(secret, Code.at(secret, 3), now))
    }
}
