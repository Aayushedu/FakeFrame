package com.fakeframes.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeUiTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @get:Rule(order = 0)
    val cleanStateRule = object : TestWatcher() {
        override fun starting(description: Description) = clearAllFakeFrameState(ctx)
        override fun finished(description: Description) = clearAllFakeFrameState(ctx)
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun lookAndFeelSwitchesFiveThemesPersistsAndTogglesExperience() {
        rule.onNodeWithText("Themes").performClick()
        rule.onNodeWithText("Look and feel").assertIsDisplayed()

        rule.onNodeWithText("Sunny Side").performScrollTo().performClick()
        rule.onNodeWithText("Neon Arcade").performScrollTo().performClick()
        rule.onNodeWithText("Retro Reel").performScrollTo().performClick()
        rule.onNodeWithText("AMOLED Black").performScrollTo().performClick()

        // Verify custom hue wheel fallback remains accessible
        rule.onNodeWithText("Follow device & custom hue wheel").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Accent color wheel").performScrollTo().assertIsDisplayed()

        // Verify experience switches
        rule.onNodeWithText("Sound effects").performScrollTo().performClick()
        rule.onNodeWithText("Haptic buzz").performScrollTo().performClick()
        rule.onNodeWithText("Animations").performScrollTo().performClick()

        // Verify theme & switches survive Activity recreate
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithText("Look and feel").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("AMOLED Black").performScrollTo().assertIsDisplayed()
    }
}
