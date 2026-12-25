package com.fakeframes.game

import com.fakeframes.game.games.GameCategory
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

            for (cat in GameCategory.entries) {
                val (bg, fg) = cat.badgeColors(p)
                assertTrue("${p.id} category ${cat.label} badge contrast >= 4.5", contrastRatio(fg, bg) >= 4.5f)
            }

            for (spec in playerColorPalette(p)) {
                assertTrue(
                    "${p.id} player chip ${spec.name} contrast >= 4.5",
                    contrastRatio(spec.onFill, spec.fill) >= 4.5f
                )
            }
        }
    }
}
