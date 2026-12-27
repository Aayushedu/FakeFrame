package com.fakeframes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileStoreTest {

    @Test
    fun parseBlankGeneratesFreshRandomIdAndUnconfiguredDefault() {
        var counter = 0
        val p1 = parseProfileJson(null) { "uuid-${++counter}" }
        val p2 = parseProfileJson("") { "uuid-${++counter}" }

        assertEquals("uuid-1", p1.profileId)
        assertEquals("uuid-2", p2.profileId)
        assertNotEquals(p1.profileId, p2.profileId)
        assertFalse(p1.configured)
        assertEquals("Player", p1.displayName)
        assertEquals(ProfileFrame.NONE, p1.frame)
    }

    @Test
    fun serializeAndParseRoundTripPreservesSanitizedFields() {
        val original = PlayerProfile(
            profileId = "abc-123",
            displayName = "  Aayush\tParty\nLegendExtraLongName  ",
            avatarIndex = 23,
            colorIndex = -2,
            frame = ProfileFrame.CINEMA,
            configured = true
        )
        val raw = serializeProfileJson(original)
        val restored = parseProfileJson(raw)

        assertEquals("abc-123", restored.profileId)
        assertEquals("Aayush Party Leg", restored.displayName)
        assertEquals(3, restored.avatarIndex)
        assertEquals(18, restored.colorIndex)
        assertEquals(ProfileFrame.CINEMA, restored.frame)
        assertTrue(restored.configured)
    }

    @Test
    fun corruptJsonFallsBackSafelyWithoutCrashing() {
        val fallback = parseProfileJson("{corrupt-json") { "safe-uuid" }
        assertEquals("safe-uuid", fallback.profileId)
        assertFalse(fallback.configured)
        assertEquals("Player", fallback.displayName)
    }

    @Test
    fun gameStateProfileActionsAndPassAndPlayIntegration() {
        val s = GameState()
        assertFalse(s.localProfile.configured)
        assertFalse(s.isLocalProfileInSquad())

        s.openProfileEditor(returnTo = "home", onboarding = true, continueToAfterSave = "players")
        assertEquals("profile", s.screen)

        s.saveLocalProfile(
            displayName = "Meera",
            avatarIndex = 1,
            colorIndex = 4,
            frame = ProfileFrame.MINT
        )
        assertTrue(s.localProfile.configured)
        assertEquals("Meera", s.localProfile.displayName)
        assertEquals(1, s.localProfile.avatarIndex)
        assertEquals(4, s.localProfile.colorIndex)
        assertEquals(ProfileFrame.MINT, s.localProfile.frame)
        assertEquals("players", s.screen)

        // Sunflower frame serializes cleanly
        val sunflowerJson = serializeProfileJson(s.localProfile.copy(frame = ProfileFrame.SUNFLOWER))
        assertEquals(ProfileFrame.SUNFLOWER, parseProfileJson(sunflowerJson).frame)

        // Replaces default "Player 1" slot seamlessly without growing squad unnecessarily
        s.addLocalProfileToSquad()
        assertTrue(s.isLocalProfileInSquad())
        assertEquals("Meera", s.playerSlots[0].name)
        assertEquals(4, s.playerSlots.size)

        val oldId = s.localProfile.profileId
        s.resetLocalProfile()
        assertFalse(s.localProfile.configured)
        assertNotEquals(oldId, s.localProfile.profileId)
    }
}
