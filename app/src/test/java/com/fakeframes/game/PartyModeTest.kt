package com.fakeframes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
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

    @Test
    fun starterPacksAreBalancedUniqueAndCompatibleWithImporter() {
        assertEquals(4, PARTY_STARTER_PACKS.size)
        PARTY_STARTER_PACKS.forEach { pack ->
            val truths = pack.prompts.count { !it.dare }
            val dares = pack.prompts.count { it.dare }
            assertEquals("Pack ${pack.id} should stay balanced", truths, dares)
            assertTrue("Pack ${pack.id} should have at least 10 prompts", pack.prompts.size >= 10)
            assertTrue(pack.prompts.all { it.text.isNotBlank() && it.text.length <= PARTY_MAX_PROMPT_CHARS })
        }

        val firstLoad = mergePartyStarterPacks(emptyList(), PARTY_STARTER_PACKS)
        assertEquals(48, firstLoad.addedCount)
        assertEquals(0, firstLoad.duplicateCount)
        assertEquals(0, firstLoad.invalidCount)

        val secondLoad = mergePartyStarterPacks(firstLoad.addedPrompts, PARTY_STARTER_PACKS)
        assertEquals(0, secondLoad.addedCount)
        assertEquals(48, secondLoad.duplicateCount)
        assertEquals(0, secondLoad.invalidCount)
    }

    @Test
    fun sampleTruthOrDareFileParsesCleanlyAndMatchesStarterPacks() {
        val sampleFile = listOf(
            File("../sample_truth_or_dare.txt"),
            File("sample_truth_or_dare.txt")
        ).firstOrNull { it.exists() }
        assertTrue("sample_truth_or_dare.txt must exist in repo root", sampleFile != null)

        val parsed = sampleFile!!.inputStream().use { stream ->
            val raw = readPartyTextSafely(stream)
            parsePartyImport(raw, emptyList())
        }
        assertEquals(48, parsed.addedCount)
        assertEquals(0, parsed.duplicateCount)
        assertEquals(0, parsed.invalidCount)

        val fromPacks = mergePartyStarterPacks(emptyList(), PARTY_STARTER_PACKS).addedPrompts
        assertEquals(fromPacks.toSet(), parsed.addedPrompts.toSet())
    }
}
