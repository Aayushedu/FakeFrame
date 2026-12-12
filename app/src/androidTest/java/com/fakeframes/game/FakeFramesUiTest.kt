package com.fakeframes.game

import android.app.UiAutomation
import android.content.Context
import android.content.res.Configuration
import android.view.Surface
import android.view.WindowManager
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

internal fun clearAllFakeFrameState(context: Context) {
    listOf("wikidata-genres.json", "wikidata-genres.json.bak").forEach {
        File(context.filesDir, it).delete()
    }
    listOf("players", "appearance", "movie_filters", "party_prompts", "most_likely_custom", "app_updates").forEach { name ->
        context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
    }
}

@RunWith(AndroidJUnit4::class)
class FakeFramesUiTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @get:Rule(order = 0)
    val cleanStateRule = object : TestWatcher() {
        override fun starting(description: Description) = clearAllFakeFrameState(ctx)
        override fun finished(description: Description) = clearAllFakeFrameState(ctx)
    }

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun screenshotsAreAllowed() {
        var flags = 0
        composeRule.activityRule.scenario.onActivity { activity ->
            flags = activity.window.attributes.flags
        }
        assertTrue(
            "Screenshots should be allowed",
            (flags and WindowManager.LayoutParams.FLAG_SECURE) == 0
        )
    }

    @Test
    fun homeDisplaysAllThreePreservedModesAndAbandonGuardWorks() {
        composeRule.onNodeWithText("Fake Frame").assertIsDisplayed()
        composeRule.onNodeWithText("Movie Impostor").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Word Impostor").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Truth or Dare").performScrollTo().assertIsDisplayed()

        // How to play dialog
        composeRule.onNodeWithContentDescription("How to play Movie Impostor").performScrollTo().performClick()
        composeRule.onNodeWithText("How to play · Movie Impostor").assertIsDisplayed()
        composeRule.onAllNodesWithText("Non-impostor", substring = true, ignoreCase = true).assertCountEquals(0)
        composeRule.onNodeWithText("Got it").performClick()

        // Enter active round and verify leave-round guard on back
        composeRule.onNodeWithText("Movie Impostor").performScrollTo().performClick()
        composeRule.onNodeWithText("Roll the reel").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Leave round").performClick()
        composeRule.onNodeWithText("Leave this round?").assertIsDisplayed()
        composeRule.onNodeWithText("Keep playing").performClick()
        composeRule.onNodeWithText("Player 1 of 4").assertIsDisplayed()
    }

    @Test
    fun completeGameFlow_multipleImpostors_ties_playAgain_andRotation() {
        composeRule.onNodeWithText("Movie Impostor").performScrollTo().performClick()
        composeRule.onNodeWithText("Set the stage").assertIsDisplayed()

        // Add 5th player so max impostors becomes 2
        composeRule.onNodeWithText("+ Add player").performScrollTo().performClick()
        composeRule.onNodeWithText("Player 5").performScrollTo().assertExists()

        // Increase Impostors from 1 to 2
        composeRule.onNodeWithText("+").performScrollTo().performClick()

        // Start round
        composeRule.onNodeWithText("Roll the reel").performScrollTo().performClick()

        // Reveal for all 5 players, testing activity recreation mid-reveal on Player 1
        // and direct card-tap 3D flip on Player 2
        for (p in 1..5) {
            composeRule.onNodeWithText("Player $p of 5").assertIsDisplayed()
            if (p == 2) {
                composeRule.onNodeWithText("Pass phone cleanly").performScrollTo().performClick()
            } else {
                composeRule.onNodeWithText("Reveal my card").performScrollTo().performClick()
            }
            if (p == 1) {
                composeRule.activityRule.scenario.recreate()
                composeRule.waitForIdle()
                composeRule.onNodeWithText("Player 1 of 5").assertIsDisplayed()
                composeRule.onNodeWithText("Hide & pass").performScrollTo().assertExists()
            }
            composeRule.onNodeWithText("Hide & pass").performScrollTo().performClick()
        }

        // Discussion -> verify neutral starter card (no "non-impostor" leak), then Secret voting
        composeRule.onNodeWithText("FIRST TO SPEAK").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("starts first", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Non-impostor", substring = true, ignoreCase = true).assertCountEquals(0)
        composeRule.onNodeWithText("Let the bluff begin.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Start secret voting").performScrollTo().performClick()

        // Force a cutoff tie across 5 players with 2 impostors
        val tieVotes = listOf("Player 2", "Player 1", "Player 1", "Player 3", "Player 4")
        tieVotes.forEachIndexed { idx, target ->
            composeRule.onNodeWithText("Vote ${idx + 1} of 5").assertIsDisplayed()
            composeRule.onNodeWithText("Show voting choices").performScrollTo().performClick()
            composeRule.onAllNodesWithText("Player ${idx + 1}").assertCountEquals(1)
            composeRule.onNodeWithText(target).performScrollTo().performClick()
        }

        composeRule.onNodeWithText("It's a tie!").assertIsDisplayed()
        composeRule.onNodeWithText("Vote tally:", substring = true).performScrollTo().assertExists()

        // Play another round with decisive top-2 votes -> winner -> scoreboard
        composeRule.onNodeWithText("Play again").performScrollTo().performClick()
        for (p in 1..5) {
            composeRule.onNodeWithText("Player $p of 5").assertIsDisplayed()
            composeRule.onNodeWithText("Reveal my card").performScrollTo().performClick()
            composeRule.onNodeWithText("Hide & pass").performScrollTo().performClick()
        }
        composeRule.onNodeWithText("Start secret voting").performScrollTo().performClick()

        val decisiveVotes = listOf("Player 2", "Player 1", "Player 1", "Player 2", "Player 3")
        decisiveVotes.forEachIndexed { idx, target ->
            composeRule.onNodeWithText("Vote ${idx + 1} of 5").assertIsDisplayed()
            composeRule.onNodeWithText("Show voting choices").performScrollTo().performClick()
            composeRule.onNodeWithText(target).performScrollTo().performClick()
        }

        val crewWins = composeRule.onAllNodesWithText("Crew wins!").fetchSemanticsNodes().isNotEmpty()
        val impostorsWin = composeRule.onAllNodesWithText("Impostors win!").fetchSemanticsNodes().isNotEmpty()
        assertTrue("Expected Crew wins! or Impostors win!", crewWins || impostorsWin)

        composeRule.onNodeWithText("Change setup").performScrollTo().performClick()
        composeRule.onNodeWithText("Set the stage").assertIsDisplayed()
    }

    @Test
    fun starterMoviesAndLanguageAndDecadeFilters_workAndReportEmptyFilter() {
        composeRule.onNodeWithText("Movie Impostor").performScrollTo().performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("681 movies match", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("681 movies match", substring = true).performScrollTo().assertExists()

        // Classics (< 1980 -> 12 Angry Men)
        composeRule.onNodeWithText("Classics").performScrollTo().performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("1 movies match", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("1 movies match", substring = true).performScrollTo().assertExists()
        composeRule.onNodeWithText("Classics").performScrollTo().performClick() // toggles back to Any year
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("681 movies match", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("681 movies match", substring = true).performScrollTo().assertExists()

        // Select Tamil (0 starter/bundled movies)
        composeRule.onNodeWithText("All languages (681)").performScrollTo().performClick()
        composeRule.onNodeWithText("Tamil (0)").performScrollTo().performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("0 movies match", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("0 movies match", substring = true).performScrollTo().assertExists()
        composeRule.onNodeWithText("No playable movies match", substring = true).performScrollTo().assertExists()
        composeRule.onNodeWithText("Roll the reel").performScrollTo().assertIsNotEnabled()

        // Switch to Malayalam (2 starter + 669 unique bundled = 671) -> starts cleanly
        composeRule.onNodeWithText("Tamil (0)").performScrollTo().performClick()
        composeRule.onNodeWithText("Malayalam (671)").performScrollTo().performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("671 movies match", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Roll the reel").performScrollTo().performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("Player 1 of 4").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Player 1 of 4").assertIsDisplayed()
    }

    @Test
    fun landscapeOrientation_keepsScreensUsableThroughRotation() {
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        composeRule.waitForIdle()
        var currentOrient = Configuration.ORIENTATION_PORTRAIT
        var currentRot = Surface.ROTATION_0
        composeRule.activityRule.scenario.onActivity { activity ->
            currentOrient = activity.resources.configuration.orientation
            currentRot = activity.display?.rotation ?: Surface.ROTATION_0
        }
        val isNaturalRot = currentRot == Surface.ROTATION_0 || currentRot == Surface.ROTATION_180
        val isNaturalLandscape = if (isNaturalRot) {
            currentOrient == Configuration.ORIENTATION_LANDSCAPE
        } else {
            currentOrient == Configuration.ORIENTATION_PORTRAIT
        }
        val landscapeFreeze = if (isNaturalLandscape) UiAutomation.ROTATION_FREEZE_0 else UiAutomation.ROTATION_FREEZE_90
        val portraitFreeze = if (isNaturalLandscape) UiAutomation.ROTATION_FREEZE_90 else UiAutomation.ROTATION_FREEZE_0

        try {
            uiAutomation.setRotation(landscapeFreeze)
            composeRule.waitUntil(8_000) {
                runCatching {
                    composeRule.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                }.getOrDefault(false)
            }
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Movie Impostor").performScrollTo().assertIsDisplayed().performClick()
            composeRule.onNodeWithText("Set the stage").assertIsDisplayed()
            composeRule.onNodeWithText("Roll the reel").performScrollTo().assertIsDisplayed().performClick()

            composeRule.onNodeWithText("Player 1 of 4").assertIsDisplayed()
            composeRule.onNodeWithText("Reveal my card").performScrollTo().performClick()
            uiAutomation.setRotation(portraitFreeze)
            composeRule.waitUntil(8_000) {
                runCatching {
                    composeRule.activity.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
                }.getOrDefault(false)
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Player 1 of 4").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Hide & pass").performScrollTo().assertIsDisplayed()

            uiAutomation.setRotation(landscapeFreeze)
            composeRule.waitUntil(8_000) {
                runCatching {
                    composeRule.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                }.getOrDefault(false)
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Player 1 of 4").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Hide & pass").performScrollTo().assertIsDisplayed()
        } finally {
            uiAutomation.setRotation(UiAutomation.ROTATION_UNFREEZE)
        }
    }
}

@RunWith(AndroidJUnit4::class)
class FakeFramesControlledSyncOfflineTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun cleanBefore() = clearAllFakeFrameState(ctx)

    @After
    fun cleanAfter() = clearAllFakeFrameState(ctx)

    @Test
    fun controlledWikidataSync_refreshFailurePreservesCache_andSurvivesOfflineRestart() {
        var failNetwork = false
        val transport = WikidataTransport { url ->
            if (failNetwork) throw IOException("Offline")
            when {
                url.contains("list=search") -> JSONObject("""{"query":{"search":[{"title":"Q44578"}]}}""")
                url.contains("ids=Q44578") -> JSONObject(
                    """
                    {
                      "entities": {
                        "Q44578": {
                          "labels": {"en": {"value": "Titanic"}},
                          "claims": {
                            "P577": [{"mainsnak":{"datavalue":{"value":{"time":"+1997-12-19T00:00:00Z"}}}}],
                            "P364": [{"mainsnak":{"datavalue":{"value":{"id":"Q1860"}}}}],
                            "P136": [{"mainsnak":{"datavalue":{"value":{"id":"Q203"}}}}],
                            "P921": [{"mainsnak":{"datavalue":{"value":{"id":"Q201"}}}}],
                            "P161": [{"mainsnak":{"datavalue":{"value":{"id":"Q202"}}}}],
                            "P57": [{"mainsnak":{"datavalue":{"value":{"id":"Q204"}}}}]
                          }
                        }
                      }
                    }
                    """.trimIndent()
                )
                else -> JSONObject(
                    """
                    {
                      "entities": {
                        "Q201": {"labels": {"en": {"value": "Ocean liner disaster"}}},
                        "Q202": {"labels": {"en": {"value": "Kate Winslet"}}},
                        "Q203": {"labels": {"en": {"value": "Romance film"}}},
                        "Q204": {"labels": {"en": {"value": "James Cameron"}}}
                      }
                    }
                    """.trimIndent()
                )
            }
        }

        val repo1 = MovieRepository(AtomicFileCacheStore(ctx), transport)
        val state1 = GameState(repo1)

        composeRule.setContent {
            FakeFrameTheme(themeMode = "midnight", customHue = 184f, animationsOn = false) {
                Game(s = state1, animationsOn = false)
            }
        }

        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Open Movie library").performScrollTo().performClick()
        composeRule.onNodeWithText("Sync movies from Wikidata").performScrollTo().performClick()

        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("1 downloaded ·", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(File(ctx.filesDir, "wikidata-genres.json").exists())

        failNetwork = true
        composeRule.onNodeWithText("Refresh cached movies").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Offline", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("1 downloaded ·", substring = true).performScrollTo().assertExists()

        // Simulate cold offline restart reading persisted wikidata-genres.json
        val state2 = GameState(
            MovieRepository(AtomicFileCacheStore(ctx), WikidataTransport { throw IOException("Offline") })
        )
        composeRule.waitUntil(5_000) { state2.cacheLoaded }
        assertFalse(state2.cacheError)
        assertEquals("Titanic", state2.cached.single().title)
    }

    @Test
    fun corruptCacheFile_isPreservedUntilExplicitlyCleared() {
        val file = File(ctx.filesDir, "wikidata-genres.json")
        file.writeText("{not valid json")

        val state = GameState(
            MovieRepository(AtomicFileCacheStore(ctx), WikidataTransport { throw IOException("Unused") })
        )
        composeRule.setContent {
            FakeFrameTheme(themeMode = "midnight", customHue = 184f, animationsOn = false) {
                Game(s = state, animationsOn = false)
            }
        }

        composeRule.waitUntil(5_000) { state.cacheLoaded }
        assertTrue(state.cacheError)
        assertEquals("{not valid json", file.readText())

        composeRule.onNodeWithContentDescription("Settings").performClick()
        composeRule.onNodeWithText("Open Movie library").performScrollTo().performClick()
        composeRule.onNodeWithText("Clear unreadable cache").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Sync movies from Wikidata").performScrollTo().assertIsNotEnabled()
        assertEquals("{not valid json", file.readText())

        composeRule.onNodeWithText("Clear unreadable cache").performScrollTo().performClick()
        composeRule.onNodeWithText("Clear cache").performClick()
        composeRule.waitForIdle()
        assertFalse(state.cacheError)
        assertFalse(file.exists())
    }
}
