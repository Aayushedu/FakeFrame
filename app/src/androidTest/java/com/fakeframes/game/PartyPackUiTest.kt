package com.fakeframes.game

import android.app.UiAutomation
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun mostLikelyTo_skipsPromptVotesPrivatelyShowsTieAndSupportsCustomPrompt() {
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Most Likely To").performScrollTo().performClick()

        rule.onNodeWithText("Add a 'Who is most likely to...' prompt").performScrollTo().performTextInput("Who brings the best popcorn?")
        rule.onNodeWithText("Add prompt").performScrollTo().performClick()
        rule.onNodeWithText("Custom prompts saved: 1", substring = true).performScrollTo().assertIsDisplayed()

        rule.onNodeWithText("Skip prompt").performScrollTo().performClick()
        rule.onNodeWithText("Start secret voting").performScrollTo().performClick()

        // Privacy check before reveal + tie votes (2 votes Player 1, 2 votes Player 2)
        listOf("Player 1", "Player 1", "Player 2", "Player 2").forEachIndexed { idx, target ->
            rule.onNodeWithText("Vote ${idx + 1} of 4", substring = true).performScrollTo().assertIsDisplayed()
            assertFalse(rule.onAllNodesWithText("Friendly tie", substring = true).fetchSemanticsNodes().isNotEmpty())
            rule.onNodeWithText("Reveal voting choices").performScrollTo().performClick()
            rule.onNodeWithText(target).performScrollTo().performClick()
        }

        rule.onNodeWithText("Friendly tie", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Casual mode", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun categoriesCountdown_rotatesTurnsAsksBackConfirmationAndFinishesAtWinner() {
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Categories Countdown").performScrollTo().performClick()

        rule.onNodeWithText("Malayalam Films").performScrollTo().performClick()
        rule.onNodeWithText("10s").performScrollTo().performClick()
        rule.onNodeWithText("Start Categories").performScrollTo().performClick()

        rule.onNodeWithText("4 of 4 players in", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Valid answer / Next player").performScrollTo().performClick()
        org.junit.Assert.assertTrue(
            rule.onAllNodesWithText("Player 2", substring = true).fetchSemanticsNodes().isNotEmpty()
        )

        // Leaving an active round asks confirmation and Keep playing preserves progress
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("Leave this round?").assertIsDisplayed()
        rule.onNodeWithText("Keep playing").performClick()
        rule.onNodeWithText("Valid answer / Next player").performScrollTo().assertIsDisplayed()

        // Eliminate 3 of 4 players -> final survivor wins cleanly
        repeat(3) {
            rule.onNodeWithText("Out").performScrollTo().performClick()
        }

        rule.onNodeWithText("wins Categories Countdown!", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Play again").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun lifecyclePauseTwoPlayersAndRotation_workCleanlyAcrossPartyPack() {
        // Reduce squad to 2 players and confirm Impostor requires 3 while Party Pack works with 2
        rule.onNodeWithText("Players").performClick()
        rule.onNodeWithContentDescription("Remove Player 4").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Remove Player 3").performScrollTo().performClick()
        rule.onNodeWithText("Home").performClick()

        rule.onNodeWithText("Movie Impostor").performScrollTo().performClick()
        rule.onNodeWithText("Add at least 3 players", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Roll the reel").assertIsNotEnabled()
        rule.onNodeWithContentDescription("Back to Home").performScrollTo().performClick()
        rule.waitUntil(5_000) {
            rule.onAllNodesWithText("Party Pack").fetchSemanticsNodes().isNotEmpty()
        }

        // Play Movie Charades with 2 players, background via ON_PAUSE, then rotate cleanly
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Movie Charades").performScrollTo().performClick()
        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("movies ready", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Start charades turn").performScrollTo().performClick()
        rule.onNodeWithText("Reveal movie title").performScrollTo().performClick()
        rule.onNodeWithText("Timer running").assertIsDisplayed()

        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        rule.onNodeWithText("Paused (app paused)").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Resume").performScrollTo().performClick()
        rule.onNodeWithText("Timer running").assertIsDisplayed()

        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        try {
            uiAutomation.setRotation(UiAutomation.ROTATION_FREEZE_90)
            rule.waitForIdle()
            assertTrue(rule.onAllNodesWithText("Correct (+1)").fetchSemanticsNodes().isNotEmpty())
        } finally {
            uiAutomation.setRotation(UiAutomation.ROTATION_UNFREEZE)
            rule.waitForIdle()
        }
    }
}
