package com.fakeframes.game

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExtraGamesUiTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @get:Rule(order = 0)
    val cleanStateRule = object : TestWatcher() {
        override fun starting(description: Description) = clearAllFakeFrameState(ctx)
        override fun finished(description: Description) = clearAllFakeFrameState(ctx)
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    private fun clearSearchIfVisible() {
        if (rule.onAllNodesWithContentDescription("Clear search").fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithContentDescription("Clear search").performClick()
        }
    }

    private fun openHubGameBySearch(searchTerm: String, gameId: String, unlockSpicy: Boolean = false) {
        if (rule.onAllNodesWithText("Party Pack").fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        }
        if (unlockSpicy) {
            rule.onNodeWithText("Spicy").performClick()
        }
        clearSearchIfVisible()
        rule.onNodeWithContentDescription("Search games").performTextInput(searchTerm)
        rule.onNodeWithTag("hub_game_$gameId").performClick()
    }

    @Test
    fun gameHub_filtersByCategoryPlayerCountSearchAnd18PlusGate() {
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithText("All games").assertIsDisplayed()
        rule.onNodeWithTag("hub_count_pill").assertIsDisplayed()

        // Step players from 4 down to 2 -> Codeword Teams (min 4) hides cleanly, Letter Sprint stays!
        repeat(2) {
            rule.onNodeWithContentDescription("Fewer players").performClick()
        }
        rule.onNodeWithTag("hub_players_count").assertTextEquals("2")
        rule.onAllNodesWithText("Codeword Teams").assertCountEquals(0)
        rule.onNodeWithTag("hub_games_list").performScrollToNode(hasTestTag("hub_game_letter_sprint"))
        rule.onNodeWithTag("hub_game_letter_sprint").assertIsDisplayed()

        // Restore players to 4 and test search + category filter
        repeat(2) {
            rule.onNodeWithContentDescription("More players").performClick()
        }
        rule.onNodeWithContentDescription("Search games").performTextInput("Codeword")
        rule.onNodeWithTag("hub_game_codeword_teams").assertIsDisplayed()
        rule.onAllNodesWithText("Rapid Duel").assertCountEquals(0)
        rule.onNodeWithContentDescription("Clear search").performClick()

        // Category pill filter
        rule.onNodeWithText("Quick-fire").performClick()
        rule.onNodeWithTag("hub_games_list").performScrollToNode(hasTestTag("hub_game_rapid_duel"))
        rule.onNodeWithTag("hub_game_rapid_duel").assertIsDisplayed()
        rule.onAllNodesWithText("Two Truths and a Lie").assertCountEquals(0)
        rule.onNodeWithText("All").performClick()

        // Three-Way Choice hidden until 18+ host confirmation
        rule.onNodeWithContentDescription("Search games").performTextInput("Three-Way")
        rule.onNodeWithText("No games fit these filters", substring = true).assertIsDisplayed()
        rule.onNodeWithText("18+").performClick()
        rule.onNodeWithText("Enable 18+ mode?").assertIsDisplayed()
        rule.onNodeWithText("Confirm 18+").performClick()
        rule.onNodeWithTag("hub_game_three_way_choice").assertIsDisplayed()
    }

    @Test
    fun howToPlaySheet_opensExplainsAndPersistsSkipRulesNextTime() {
        rule.onNodeWithText("Party Pack").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Search games").performTextInput("Wrong Answers")
        rule.onNodeWithTag("hub_game_wrong_answers").performClick()

        // Bottom sheet displays dedicated GOAL banner above 30s guide, scoring & twist
        rule.onNodeWithText("GOAL").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("HOW TO PLAY IN 30 SECONDS").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("SCORING").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("TWIST").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Skip the rules next time").assertIsDisplayed().performClick()

        // Lands directly inside Wrong Answers Setup
        rule.onNodeWithText("Start rapid round").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Back").performClick()

        // Tapping the same game again skips intro sheet cleanly!
        rule.onNodeWithTag("hub_game_wrong_answers").performClick()
        rule.onNodeWithText("Start rapid round").performScrollTo().assertIsDisplayed()
        rule.onAllNodesWithText("HOW TO PLAY IN 30 SECONDS").assertCountEquals(0)
    }

    @Test
    fun splitTabletop2PGames_fillFullViewportHeightCleanly() {
        // 1. Rapid Duel (#23) 50/50 rotated tabletop
        openHubGameBySearch("Rapid Duel", "rapid_duel")
        rule.onNodeWithText("Start game").assertIsDisplayed().performClick()
        rule.onNodeWithText("Start Rapid Duel").performScrollTo().performClick()

        val rapidBounds = rule.onNodeWithTag("split_tabletop_arena").getBoundsInRoot()
        assertTrue(
            "Expected Rapid Duel split arena to occupy full vertical canvas (>420dp), got ${rapidBounds.bottom - rapidBounds.top}",
            (rapidBounds.bottom - rapidBounds.top) >= 420.dp
        )
        rule.onAllNodesWithText("Toss orb", substring = true).assertCountEquals(2)
        rule.onAllNodesWithText("Toss orb", substring = true).onFirst().assertIsDisplayed()
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("Leave round").performClick()

        // 2. Hot Bomb Split-Screen Duel (#4) 50/50 rotated tabletop
        openHubGameBySearch("Category Fuse", "hot_bomb")
        rule.onNodeWithText("Start game").assertIsDisplayed().performClick()
        rule.onNodeWithText("Split-Screen Duel (2 Players)").performScrollTo().performClick()
        rule.onNodeWithText("Start 2P Bomb Duel").performScrollTo().performClick()

        val bombBounds = rule.onNodeWithTag("split_tabletop_arena").getBoundsInRoot()
        assertTrue(
            "Expected Hot Bomb 2P split arena to occupy full canvas (>420dp), got ${bombBounds.bottom - bombBounds.top}",
            (bombBounds.bottom - bombBounds.top) >= 420.dp
        )
        val p1Starts = rule.onAllNodesWithText("Player 1: Shout & PASS").fetchSemanticsNodes().isNotEmpty()
        val firstBtn = if (p1Starts) "Player 1: Shout & PASS" else "Player 2: Shout & PASS"
        val nextBtn = if (p1Starts) "Player 2: Shout & PASS" else "Player 1: Shout & PASS"
        rule.onNodeWithText(firstBtn).assertIsDisplayed()
        rule.onNodeWithText("Wait for ", substring = true).assertIsDisplayed()
        rule.onNodeWithText(firstBtn).performClick()
        try {
            rule.onNodeWithText(nextBtn).assertIsDisplayed()
        } catch (err: AssertionError) {
            throw AssertionError("${err.message}\nTREE:\n${rule.onNodeWithTag("split_tabletop_arena").printToString()}", err)
        }
    }

    @Test
    fun allNewEngineBatches_completePlayableRoundsStartToResult() {
        // Batch 1 (CardDeck): Party Card Mix (#35, Spicy tier) start -> deal -> complete -> back
        openHubGameBySearch("Party Card Mix", "party_card_mix", unlockSpicy = true)
        rule.onNodeWithText("Start game").assertIsDisplayed().performClick()
        rule.onNodeWithText("Deal Party Card Mix").performScrollTo().performClick()
        rule.onNodeWithText("Done · Next card").performScrollTo().performClick()
        rule.onNodeWithText("Player 2").assertIsDisplayed()
        rule.onNodeWithContentDescription("Go Home").performScrollTo().performClick()
        rule.onNodeWithText("Leave round").performClick()

        // Batch 1 (Voting): Anonymous Vote (#49) aggregate-only totals
        openHubGameBySearch("Anonymous Vote", "anonymous_vote")
        rule.onNodeWithText("Start game").assertIsDisplayed().performClick()
        rule.onNodeWithText("Start Anonymous Vote").performScrollTo().performClick()
        repeat(4) {
            rule.onNodeWithText("Vote privately").performScrollTo().performClick()
            val hasBinary = rule.onAllNodesWithText("Option A:", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
            if (hasBinary) {
                rule.onAllNodesWithText("Option A:", substring = true).onFirst().performScrollTo().performClick()
            } else {
                rule.onAllNodesWithText("Player 1").onFirst().performScrollTo().performClick()
            }
        }
        rule.onNodeWithText("AGGREGATE TOTALS ONLY").performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Back").performScrollTo().performClick()

        // Batch 3 (BluffPick): Hidden Rating (#16) hold-to-peek + score reveal
        openHubGameBySearch("Hidden Rating", "hidden_rating")
        rule.onNodeWithText("Start game").assertIsDisplayed().performClick()
        rule.onNodeWithText("Start Hidden Rating").performScrollTo().performClick()
        rule.onNodeWithText("GROUP 1-10 GUESSES").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Reveal rating", substring = true).performScrollTo().performClick()
        rule.onNodeWithText("True rating:", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Go Home").performScrollTo().performClick()

        // Batch 5 (Teams): Codeword Teams (#40) 5x5 grid + Spymaster confirm lock
        openHubGameBySearch("Codeword", "codeword_teams")
        rule.onNodeWithText("Start game").assertIsDisplayed().performClick()
        rule.onNodeWithText("Start Codeword Teams").performScrollTo().performClick()
        rule.onNodeWithText("Spymaster View").performScrollTo().performClick()
        rule.onNodeWithText("Unlock Key").performClick()
        rule.onNodeWithText("Hide Spymaster Key").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("End turn").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Back").performClick()
        rule.onNodeWithText("Leave round").performClick()

        // Batch 6 (Special): Random Picker (#47) Name Draw
        openHubGameBySearch("Random Picker", "random_picker")
        rule.onNodeWithText("Start game").assertIsDisplayed().performClick()
        rule.onNodeWithText("Pick a player fairly").performScrollTo().performClick()
        try {
            rule.waitUntil(30_000) {
                rule.onAllNodesWithText("Picked:", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (err: Throwable) {
            throw AssertionError("${err.message}\nRANDOM PICKER TREE:\n${rule.onRoot().printToString()}", err)
        }
        rule.onNodeWithText("Picked:", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithContentDescription("Back").performScrollTo().performClick()

        // Legacy preserved game launched seamlessly through All Games Hub: Spectrum Clue (#2 Dial)
        openHubGameBySearch("Spectrum Clue", "secret_scale")
        rule.onNodeWithText("Start game").assertIsDisplayed().performClick()
        rule.onNodeWithText("Start Secret Scale").performScrollTo().performClick()
        rule.onNodeWithText("Reveal my target point").performScrollTo().performClick()
        rule.onNodeWithText("Hide target & let group guess").performScrollTo().performClick()
        rule.onNodeWithText("+5").performScrollTo().performClick()
        rule.onNodeWithText("Lock guess (55) & reveal").performScrollTo().performClick()
        rule.onNodeWithText("Target:", substring = true).performScrollTo().assertIsDisplayed()
    }
}
