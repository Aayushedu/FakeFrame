package com.fakeframes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException

class PartyModeTest {

    @Test
    fun importAcceptsTaggedNonemptyPromptsDeduplicatesAndReportsInvalidCounts() {
        val existing = listOf(PartyPrompt(false, "Already here"))
        val raw = """
            Truth: Best snack?
            Dare: Tell a joke
            T: Best snack?
            unknown: ignored
            Dare:
            Truth: Already here
        """.trimIndent()

        val result = parsePartyImport(raw, existing)
        assertEquals(listOf(PartyPrompt(false, "Best snack?"), PartyPrompt(true, "Tell a joke")), result.addedPrompts)
        assertEquals(2, result.addedCount)
        assertEquals(2, result.duplicateCount)
        assertEquals(2, result.invalidCount)
    }

    @Test
    fun readPartyTextSafely_rejectsOversizedFiles() {
        val huge = ByteArray(PARTY_MAX_IMPORT_BYTES + 32) { 'a'.code.toByte() }
        val res = runCatching { readPartyTextSafely(ByteArrayInputStream(huge)) }
        assertTrue(res.exceptionOrNull() is IOException)
    }
}
