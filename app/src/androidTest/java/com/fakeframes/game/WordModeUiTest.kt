package com.fakeframes.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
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
class WordModeUiTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @get:Rule(order = 0)
    val cleanStateRule = object : TestWatcher() {
        override fun starting(description: Description) = clearAllFakeFrameState(ctx)
        override fun finished(description: Description) = clearAllFakeFrameState(ctx)
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun wordRoundReachesResultsAndScoreboard() {
        rule.onNodeWithText("Word Impostor").performScrollTo().performClick()
        rule.onNodeWithText("Jobs").performScrollTo().performClick()
        rule.onNodeWithText("Roll the reel").performScrollTo().performClick()
        repeat(4) {
            rule.onNodeWithText("Reveal my card").performScrollTo().performClick()
            rule.onNodeWithText("Hide & pass").performScrollTo().performClick()
        }
        rule.onNodeWithText("FIRST TO SPEAK").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("starts first", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Start secret voting").performScrollTo().performClick()
        listOf("Player 2", "Player 1", "Player 2", "Player 2").forEach { target ->
            rule.onNodeWithText("Show voting choices").performScrollTo().performClick()
            rule.onNodeWithText(target).performScrollTo().performClick()
        }
        rule.onNodeWithText("THE SECRET WORD").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Scoreboard", substring = true).performScrollTo().assertIsDisplayed()
    }
}
