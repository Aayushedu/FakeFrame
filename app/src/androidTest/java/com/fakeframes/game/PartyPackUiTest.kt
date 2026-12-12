package com.fakeframes.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PartyPackUiTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @get:Rule(order = 0)
    val cleanStateRule = object : TestWatcher() {
        override fun starting(description: Description) = clearAllFakeFrameState(ctx)
        override fun finished(description: Description) = clearAllFakeFrameState(ctx)
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun partyPackHub_opensFiveGameModesAndShowsHelp() {
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Movie Charades").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Forehead Guess").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Forbidden Words").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Most Likely To").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Categories Countdown").performScrollTo().assertIsDisplayed()

        rule.onNodeWithContentDescription("How to play Movie Charades").performScrollTo().performClick()
        rule.onNodeWithText("How to play · Movie Charades").assertIsDisplayed()
        rule.onNodeWithText("Got it").performClick()
    }

    @Test
    fun movieCharades_handoffPrivacyPauseResumeScoringAndSwitchWork() {
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Movie Charades").performScrollTo().performClick()

        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("movies ready", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Start charades turn").performScrollTo().performClick()

        // Neutral handoff keeps title hidden until reveal
        rule.onNodeWithText("Pass phone to Team A").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Reveal movie title").performScrollTo().performClick()

        rule.onNodeWithText("Pause").performScrollTo().performClick()
        rule.onNodeWithText("Paused", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Resume").performScrollTo().performClick()

        rule.onNodeWithText("Correct (+1)").performScrollTo().performClick()
        rule.onNodeWithText("Skip").performScrollTo().performClick()
        rule.onNodeWithText("End round").performScrollTo().performClick()

        rule.onNodeWithText("1 correct", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("1 skipped", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Switch to Team B", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun foreheadGuess_moviesDefaultSwitchesDecksAndHandlesEmptyFilter() {
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Forehead Guess").performScrollTo().performClick()

        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("prompts ready", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Empty filter gracefully disables start and shows clear guidance
        rule.onNodeWithText("All languages").performScrollTo().performClick()
        rule.onNodeWithText("Tamil").performScrollTo().performClick()
        rule.onNodeWithText("Classics").performScrollTo().performClick()
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("No prompts match", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Start Forehead Guess").performScrollTo().assertIsNotEnabled()

        // Reset filter & verify Actors / Characters decks load cleanly
        rule.onNodeWithText("Tamil").performScrollTo().performClick()
        rule.onNodeWithText("All languages").performScrollTo().performClick()
        rule.onNodeWithText("Classics").performScrollTo().performClick()
        rule.onNodeWithText("Actors").performScrollTo().performClick()
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("prompts ready", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        rule.onNodeWithText("Start Forehead Guess").performScrollTo().performClick()
        rule.onNodeWithText("Hold phone on your forehead", substring = true).performScrollTo().assertIsDisplayed()
        assertFalse(rule.onAllNodesWithText("Correct (+1)").fetchSemanticsNodes().isNotEmpty())

        rule.onNodeWithText("Ready, start timer").performScrollTo().performClick()
        rule.onNodeWithText("Correct (+1)").performScrollTo().performClick()
        rule.onNodeWithText("Skip").performScrollTo().performClick()
        rule.onNodeWithText("End round").performScrollTo().performClick()

        rule.onNodeWithText("1 guessed", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun forbiddenWords_showsRulesHandoffScoringViolationAndSummary() {
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Forbidden Words").performScrollTo().performClick()

        rule.onNodeWithText("Correct = +1 pt", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("curated cards offline", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Start Forbidden Words").performScrollTo().performClick()

        rule.onNodeWithText("Pass phone to Team A").performScrollTo().assertIsDisplayed()
        assertFalse(rule.onAllNodesWithText("DO NOT SAY").fetchSemanticsNodes().isNotEmpty())

        rule.onNodeWithText("Reveal card & start").performScrollTo().performClick()
        rule.onNodeWithText("DO NOT SAY").performScrollTo().assertIsDisplayed()

        rule.onNodeWithText("Correct (+1)").performScrollTo().performClick()
        rule.onNodeWithText("Skip (0)").performScrollTo().performClick()
        rule.onNodeWithText("Forbidden word used (0)").performScrollTo().performClick()
        rule.onNodeWithText("End round").performScrollTo().performClick()

        rule.onNodeWithText("1 correct · 1 skipped · 1 violations", substring = true).performScrollTo().assertIsDisplayed()
    }
}
