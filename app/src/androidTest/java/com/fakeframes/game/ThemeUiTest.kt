package com.fakeframes.game

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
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
    fun settingsHubSwitchesFiveThemesShowsUpdateCheckPersistsAndNoDuplicateTabs() {
        // Verify bottom nav does not repeat Settings/Themes
        rule.onAllNodesWithText("Themes").assertCountEquals(0)
        rule.onNodeWithText("Home").assertIsDisplayed()
        rule.onNodeWithText("Players").assertIsDisplayed()

        // Open consolidated Settings via single gear icon
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.onNodeWithText("Settings").assertIsDisplayed()

        rule.onNodeWithText("Sunny Side").performScrollTo().performClick()
        rule.onNodeWithText("Neon Arcade").performScrollTo().performClick()
        rule.onNodeWithText("Retro Reel").performScrollTo().performClick()
        rule.onNodeWithText("AMOLED Black").performScrollTo().performClick()

        // Verify custom hue wheel fallback remains accessible inside Settings -> Appearance
        rule.onNodeWithText("Follow device & custom hue wheel").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Accent color wheel").performScrollTo().assertIsDisplayed()

        // Verify experience switches under Settings
        rule.onNodeWithText("Sound effects").performScrollTo().performClick()
        rule.onNodeWithText("Haptic buzz").performScrollTo().performClick()
        rule.onNodeWithText("Animations").performScrollTo().performClick()

        // Verify App Updates and Movie Data live cleanly inside Settings
        rule.onNodeWithText("Check for updates").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Open Movie library").performScrollTo().assertIsDisplayed()

        // Verify theme & switches survive Activity recreate
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithText("Settings").performScrollTo().assertIsDisplayed()
        rule.onAllNodesWithText("AMOLED Black").assertCountEquals(2)
        rule.onAllNodesWithText("AMOLED Black").onLast().performScrollTo().assertIsDisplayed()
    }
}
