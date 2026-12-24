package com.fakeframes.game

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExtraGamesUiTest {

    @get:Rule(order = 0)
    val cleanStateRule = object : TestWatcher() {
        override fun starting(description: Description) {
            val ctx = ApplicationProvider.getApplicationContext<Context>()
            listOf("players", "filters", "theme", "movies", "party_prompts", "party_pack_custom", "ff_update_prefs")
                .forEach { ctx.getSharedPreferences(it, Context.MODE_PRIVATE).edit().clear().commit() }
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun partyPackHub_listsAll13Games_andCharadesEscalationAndForeheadTiltWork() {
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        listOf(
            "Movie Charades",
            "Forehead Guess",
            "Forbidden Words",
            "Most Likely To",
            "Categories Countdown",
            "Stopwatch Impostor",
            "Hot Bomb",
            "Prompt Impostor",
            "Fact or Fiction",
            "Wrong Answers Only",
            "Prove It!",
            "\$20 Draft",
            "Wink Murder"
        ).forEach { title ->
            rule.onNodeWithText(title).performScrollTo().assertIsDisplayed()
        }

        // Open Help dialog on Stopwatch Impostor
        rule.onNodeWithContentDescription("How to play Stopwatch Impostor").performScrollTo().performClick()
        rule.onNodeWithText("Got it").performClick()

        // Enable 3-Round Escalation in Movie Charades & confirm Round 1/3 stage banner
        rule.onNodeWithText("Movie Charades").performScrollTo().performClick()
        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("movies ready", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("3-Round Escalation").performScrollTo().performClick()
        rule.onNodeWithText("Start charades turn").performScrollTo().performClick()
        rule.onNodeWithText("Reveal movie title").performScrollTo().performClick()
        rule.onNodeWithText("ROUND 1/3", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("End round").performScrollTo().performClick()
        rule.onNodeWithText("Next stage · Round 2 (Mime)").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Go Home").performScrollTo().performClick()

        // Enable optional tilt toggle in Forehead Guess cleanly without breaking manual buttons
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Forehead Guess").performScrollTo().performClick()
        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("prompts ready", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText("Tilt gestures (optional)").performScrollTo().performClick()
        rule.onNodeWithText("Start Forehead Guess").performScrollTo().performClick()
        rule.onNodeWithText("Ready, start timer").performScrollTo().performClick()
        rule.onNodeWithText("Correct (+1)").performScrollTo().assertIsEnabled()
    }

    @Test
    fun stopwatchHotBombAndBudgetDraft_completePlayableFlows() {
        // 1. Stopwatch Impostor complete round -> Results
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Stopwatch Impostor").performScrollTo().performClick()
        rule.onNodeWithText("Start Stopwatch Impostor").performScrollTo().performClick()
        repeat(4) {
            rule.onNodeWithText("Reveal my target").performScrollTo().performClick()
            rule.onNodeWithText("Start blind clock").performScrollTo().performClick()
            rule.mainClock.advanceTimeBy(400)
            rule.onNodeWithText("Stop & lock time").performScrollTo().performClick()
        }
        rule.onNodeWithText("RECORDED TIMES").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Vote out the impostor").performScrollTo().performClick()
        listOf("Player 2", "Player 1", "Player 1", "Player 1").forEach { target ->
            rule.onNodeWithText("Show suspect choices").performScrollTo().performClick()
            rule.onNodeWithText(target).performScrollTo().performClick()
        }
        rule.onNodeWithText("SESSION SCOREBOARD").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Go Home").performScrollTo().performClick()

        // 2. $20 Draft complete round
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("\$20 Draft").performScrollTo().performClick()
        rule.onNodeWithText("Start \$20 Draft").performScrollTo().performClick()
        // Pick $3 options across all 5 categories ($15 total <= $20)
        listOf("Indie Darling", "Scene Stealer", "Synth Loop", "City Night", "Practical Puppets").forEach { pick ->
            rule.onNodeWithText("\$3 · $pick").performScrollTo().performClick()
        }
        rule.onNodeWithText("Lock lineup & pass", substring = true).assertIsDisplayed().performClick()
        rule.onNodeWithText("Draft my \$20 squad").performScrollTo().performClick()
        listOf("Rookie Cousin", "TikTok Cameo", "Kazoo Solo", "Backyard Shed", "Cardboard Props").forEach { pick ->
            rule.onNodeWithText("\$1 · $pick").performScrollTo().performClick()
        }
        rule.onNodeWithText("Compare lineups").assertIsDisplayed().performClick()
        rule.onNodeWithText("CROWN THE WINNER (+1 PT)").performScrollTo().assertIsDisplayed()
        rule.onAllNodesWithText("Player 1").onLast().performScrollTo().performClick()
        rule.onNodeWithText("Player 1 wins this draft (+1 pt)!").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Go Home").performScrollTo().performClick()

        // 3. Wrong Answers Only runs all 3 eliminations to Champion summary
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Wrong Answers Only").performScrollTo().performClick()
        rule.onNodeWithText("Start rapid round").performScrollTo().performClick()
        rule.onNodeWithText("Good wrong -> Next").performScrollTo().performClick()
        repeat(3) {
            rule.onNodeWithText("Out (True / Froze)").performScrollTo().performClick()
        }
        rule.onNodeWithText("LAST ONE STANDING").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Go Home").performScrollTo().performClick()

        // 4. Hot Bomb Split-Screen Duel -> verify abandon guard returns to Party Pack Hub cleanly
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Hot Bomb").performScrollTo().performClick()
        rule.onNodeWithText("Split-Screen Duel (2 Players)").performScrollTo().performClick()
        rule.onNodeWithText("Start 2P Bomb Duel").performScrollTo().performClick()
        rule.onNodeWithText("PASS", substring = true).performScrollTo().assertIsEnabled()
        rule.onNodeWithContentDescription("Go Home").performScrollTo().performClick()
        rule.onNodeWithText("Leave round").performClick()

        // Already back in Party Pack Hub after Leave round -> launch Prove It!
        rule.onNodeWithText("Prove It!").performScrollTo().performClick()
        rule.onNodeWithText("Prove 6 in 30s!").performScrollTo().performClick()
        rule.onNodeWithText("+1 Valid item named").performScrollTo().performClick()
        rule.onNodeWithText("1 / 6").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("End / Out of time").performScrollTo().performClick()
        rule.onNodeWithText("Fell short!").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Go Home").performScrollTo().performClick()

        // 5. Wink Murder + Fact or Fiction smoke checks
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Fact or Fiction").performScrollTo().performClick()
        rule.onNodeWithText("Deal trivia cards").performScrollTo().performClick()
        rule.onNodeWithText("Reveal trivia card").performScrollTo().performClick()
        rule.onNodeWithText("Hide & pass").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Go Home").performScrollTo().performClick()
        rule.onNodeWithText("Leave round").performClick()

        rule.onNodeWithText("Wink Murder").performScrollTo().performClick()
        rule.onNodeWithText("Deal secret roles").performScrollTo().performClick()
        repeat(4) {
            rule.onNodeWithText("Reveal my role").performScrollTo().performClick()
            rule.onNodeWithText("Hide & pass").performScrollTo().performClick()
        }
        rule.onNodeWithText("End round & reveal roles").performScrollTo().performClick()
        rule.onNodeWithText("SECRET ROLES REVEALED").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun spillOrThrill_chooserModesAndPromptImpostorWorkEndToEnd() {
        // Test Finger Hold & Bottle Spin chooser tabs inside Spill or Thrill
        rule.onNodeWithText("Truth or Dare").performScrollTo().performClick()
        rule.onNodeWithText("Start Spill or Thrill").performClick()
        rule.onNodeWithText("Finger Hold").performScrollTo().performClick()
        rule.onNodeWithText("Pick winner now").performScrollTo().performClick()
        rule.onNodeWithText("'s turn", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Bottle Spin").performScrollTo().performClick()
        rule.onNodeWithText("Spin the bottle").performScrollTo().performClick()
        rule.waitUntil(8_000) {
            rule.onAllNodesWithText("'s turn", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithContentDescription("Back to squad").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Back to Home").performScrollTo().performClick()

        // Test Prompt Impostor pass-and-answer + reveal discussion
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("Prompt Impostor").performScrollTo().performClick()
        rule.onNodeWithText("Start Prompt Impostor").performScrollTo().performClick()
        repeat(4) { i ->
            rule.onNodeWithText("View my prompt").performScrollTo().performClick()
            rule.onNode(hasSetTextAction()).performScrollTo().performTextInput("${i + 3}")
            rule.onNodeWithText(if (i < 3) "Lock answer & pass" else "Submit & reveal answers").performScrollTo().performClick()
        }
        rule.onNodeWithText("CREW PROMPT").performScrollTo().assertIsDisplayed()
    }
}
