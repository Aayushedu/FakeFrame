package com.fakeframes.game

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSystemContrastTest {

    private fun allTestPalettes(): List<FakeFramePalette> {
        val customHues = (0..330 step 30).flatMap { hue ->
            listOf(
                buildCustomPalette(hue.toFloat(), dark = false),
                buildCustomPalette(hue.toFloat(), dark = true)
            )
        }
        return BuiltInPalettes + customHues
    }

    @Test
    fun allBuiltInAndCustomPalettesMeetWcagAaForAllForegroundText() {
        for (p in allTestPalettes()) {
            val surfaces = listOf("bg" to p.bg, "surface" to p.surface, "surfaceHigh" to p.surfaceHigh)
            for ((sName, bg) in surfaces) {
                assertTrue("${p.id} text on $sName >= 4.5", contrastRatio(p.text, bg) >= 4.5f)
                assertTrue("${p.id} textMuted on $sName >= 4.5", contrastRatio(p.textMuted, bg) >= 4.5f)
                assertTrue("${p.id} accentText on $sName >= 4.5", contrastRatio(p.accentText, bg) >= 4.5f)
                assertTrue("${p.id} successText on $sName >= 4.5", contrastRatio(p.successText, bg) >= 4.5f)
                assertTrue("${p.id} dangerText on $sName >= 4.5", contrastRatio(p.dangerText, bg) >= 4.5f)
                assertTrue("${p.id} infoText on $sName >= 4.5", contrastRatio(p.infoText, bg) >= 4.5f)
            }

            assertTrue("${p.id} onCoral on coral >= 4.5", contrastRatio(p.onCoral, p.coral) >= 4.5f)
            assertTrue("${p.id} onLemon on lemon >= 4.5", contrastRatio(p.onLemon, p.lemon) >= 4.5f)
            assertTrue("${p.id} onMint on mint >= 4.5", contrastRatio(p.onMint, p.mint) >= 4.5f)
            assertTrue("${p.id} onSky on sky >= 4.5", contrastRatio(p.onSky, p.sky) >= 4.5f)
            assertTrue("${p.id} onPink on pink >= 4.5", contrastRatio(p.onPink, p.pink) >= 4.5f)

            for (spec in playerColorPalette(p)) {
                assertTrue(
                    "${p.id} player chip ${spec.name} contrast >= 4.5",
                    contrastRatio(spec.onFill, spec.fill) >= 4.5f
                )
            }
        }
    }

    @Test
    fun spacingAndSizeTokensMatchSpecScale() {
        assertEquals(4.dp, Spacing.xs)
        assertEquals(8.dp, Spacing.sm)
        assertEquals(12.dp, Spacing.md)
        assertEquals(16.dp, Spacing.lg)
        assertEquals(20.dp, Spacing.gutter)
        assertEquals(24.dp, Spacing.xl)
        assertEquals(32.dp, Spacing.xxl)

        assertEquals(48.dp, SizeTokens.minTouchTarget)
        assertEquals(56.dp, SizeTokens.timerRingSize)
        assertEquals(5.dp, SizeTokens.timerRingStroke)
        assertEquals(72.dp, SizeTokens.rosterRowMinHeight)
        assertEquals(680.dp, SizeTokens.maxTabletWidth)
    }

    @Test
    fun modeAwarePlayerRemovalAndUndoRestorePreserveOrderAndMinimums() {
        val state = GameState()
        state.setPlayersForTest(listOf("P1", "P2", "P3", "P4"))

        // Mode-aware minimum 3 for Movie/Word Impostor
        val removed3 = state.removePlayerAt(2, minPlayers = 3)
        assertNotNull(removed3)
        assertEquals("P3", removed3!!.name)
        assertEquals(listOf("P1", "P2", "P4"), state.playerSlots.map { it.name })

        // Blocked when at 3 if minPlayers = 3
        assertNull(state.removePlayerAt(1, minPlayers = 3))

        // Allowed down to 2 on general Players tab / Party Pack / Spill or Thrill
        val removed2 = state.removePlayerAt(1, minPlayers = 2)
        assertNotNull(removed2)
        assertEquals(listOf("P1", "P4"), state.playerSlots.map { it.name })

        // Blocked below 2
        assertNull(state.removePlayerAt(0, minPlayers = 2))

        // Undo restores at exact original index and ignores duplicate restores
        state.restorePlayerAt(1, removed2!!)
        assertEquals(listOf("P1", "P2", "P4"), state.playerSlots.map { it.name })
        state.restorePlayerAt(1, removed2)
        assertEquals(listOf("P1", "P2", "P4"), state.playerSlots.map { it.name })
    }
}
