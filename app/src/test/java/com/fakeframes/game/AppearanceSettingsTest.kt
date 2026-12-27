package com.fakeframes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceSettingsTest {

    @Test
    fun batterySaverDisablesAnimationsSoundHapticsTogetherAndRestoresWhenDisabled() {
        val normal120 = AppearanceState(
            themeMode = "midnight",
            animationsPref = true,
            soundEffectsPref = true,
            hapticsPref = true,
            batterySaverPref = false,
            preferredFps = 120
        )
        val effOn = resolveEffectivePrefs(normal120, systemAnimationsAllowed = true)
        assertTrue(effOn.animationsOn)
        assertTrue(effOn.soundEffectsOn)
        assertTrue(effOn.hapticsOn)
        assertEquals(120, effOn.targetFps)

        val withSaver = normal120.copy(batterySaverPref = true)
        val effSaver = resolveEffectivePrefs(withSaver, systemAnimationsAllowed = true)
        assertFalse(effSaver.animationsOn)
        assertFalse(effSaver.soundEffectsOn)
        assertFalse(effSaver.hapticsOn)
        assertEquals(60, effSaver.targetFps)

        // Turning battery saver off restores the user's prior 120 Hz + feedback settings
        val restored = resolveEffectivePrefs(withSaver.copy(batterySaverPref = false), systemAnimationsAllowed = true)
        assertEquals(effOn, restored)
    }

    @Test
    fun chooseTargetRefreshRateMatches60_90_120OnCapableAndFallsBackGracefully() {
        val panel120 = listOf(60f, 90f, 120f)
        assertEquals(60f, chooseTargetRefreshRate(panel120, 60)!!, 0.01f)
        assertEquals(90f, chooseTargetRefreshRate(panel120, 90)!!, 0.01f)
        assertEquals(120f, chooseTargetRefreshRate(panel120, 120)!!, 0.01f)
        assertEquals(null, chooseTargetRefreshRate(panel120, 0))

        // Panel with only 60 Hz & 120 Hz picks closest lower/within tolerance cleanly
        val panel60_120 = listOf(60f, 120f)
        assertEquals(60f, chooseTargetRefreshRate(panel60_120, 90)!!, 0.01f)
        assertEquals(120f, chooseTargetRefreshRate(panel60_120, 120)!!, 0.01f)

        // Standard 60 Hz panel gracefully resolves 60 Hz when 120 Hz is requested
        assertEquals(60f, chooseTargetRefreshRate(listOf(60f), 120)!!, 0.01f)
    }

    @Test
    fun paletteColorsAreCachedWithoutPerCallAllocations() {
        val p = MidnightPartyPalette
        val list1 = playerColorPalette(p)
        val list2 = playerColorPalette(p)
        assertSame(list1, list2)
        assertEquals(20, list1.size)
    }
}
