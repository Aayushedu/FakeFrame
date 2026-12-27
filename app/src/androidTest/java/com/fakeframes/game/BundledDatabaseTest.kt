package com.fakeframes.game

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BundledDatabaseTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @get:Rule(order = 0)
    val stateGuard = object : TestWatcher() {
        override fun starting(description: Description) = clearAllFakeFrameState(ctx)
        override fun finished(description: Description) = clearAllFakeFrameState(ctx)
    }

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun sqliteDatabase_unpacksPassesIntegritySupportsDecadesDeduplicationAndCacheClear() {
        runBlocking {
            val testDbName = "test-bundled-unpack.db"
            File(ctx.filesDir, testDbName).delete()
            File(ctx.filesDir, "$testDbName.meta").delete()

            val testStore = SqliteBundledMovieStore(ctx, assetName = "movies.db", localDbName = testDbName)
            val repo = MovieRepository(
                store = AtomicFileCacheStore(ctx),
                bundledStore = testStore
            )
            assertTrue("Bundled SQLite database should exist in assets", repo.isBundledDatabaseAvailable())

            val dbFile = File(ctx.filesDir, testDbName)
            assertTrue(dbFile.exists())

            SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val check = db.rawQuery("PRAGMA integrity_check", emptyArray()).use { c ->
                    c.moveToFirst(); c.getString(0)
                }
                assertEquals("ok", check)
                val totalRows = db.rawQuery("SELECT COUNT(*) FROM movies", emptyArray()).use { c ->
                    c.moveToFirst(); c.getInt(0)
                }
                assertEquals(671, totalRows)
            }

            // Deduplicates Drishyam (2013) & Manjummel Boys (2024) from demoMovies cleanly
            assertEquals(669, repo.bundledTotalCount(demoMovies))

            // Decade breakdown (excluding Drishyam 2013 & Manjummel Boys 2024)
            val c2000 = repo.bundledCountsByLanguage(supportedLanguages.keys, 2000, true, 1, demoMovies)
            val c2010 = repo.bundledCountsByLanguage(supportedLanguages.keys, 2010, true, 1, demoMovies)
            val c2020 = repo.bundledCountsByLanguage(supportedLanguages.keys, 2020, true, 1, demoMovies)
            assertEquals(91, c2000["ml"])
            assertEquals(295, c2010["ml"])
            assertEquals(283, c2020["ml"])
            assertEquals(0, repo.bundledCountsByLanguage(supportedLanguages.keys, -1, true, 1, demoMovies)["all"])

            // Disabling characters keeps bundled films playable via actors/themes
            val noChar = repo.bundledCountsByLanguage(supportedLanguages.keys, 0, false, 1, demoMovies)
            assertEquals(669, noChar["ml"])

            // Wikidata cache deduplication + cache clear preserves bundled DB
            val syncedDup = Movie(125824052, "The Goat Life", "2024", "ml", listOf("Actor: Prithviraj Sukumaran"))
            repo.save(listOf(syncedDup))
            assertEquals(668, repo.bundledTotalCount(demoMovies + repo.load()))

            repo.clearCache()
            assertTrue(repo.load().isEmpty())
            assertEquals(669, repo.bundledTotalCount(demoMovies))

            // Verify sampled records have valid IMDb metadata, safe clues, and zero genre clues
            val topRows = repo.previewBundled("ml", 0, true, 1, demoMovies, limit = 15)
            assertEquals(15, topRows.size)
            assertEquals("The Goat Life", topRows.first().title)
            topRows.forEach { m ->
                assertTrue(m.imdbId.startsWith("tt"))
                assertTrue(m.clues.isNotEmpty())
                val titleTokens = m.title.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 }.toSet()
                m.clues.forEach { clue ->
                    assertTrue(
                        "Unexpected clue prefix: $clue",
                        clue.startsWith("Theme: ") || clue.startsWith("Actor: ") || clue.startsWith("Character: ")
                    )
                    val body = clue.substringAfter(": ").lowercase()
                    assertFalse("Genre leaked as clue in ${m.title}: $clue", m.genres.any { it.equals(body, ignoreCase = true) })
                    val bodyTokens = body.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 }
                    assertFalse("Title leaked in clue '$clue' for '${m.title}'", bodyTokens.any { it in titleTokens })
                }
            }

            repo.close()
            File(ctx.filesDir, testDbName).delete()
            File(ctx.filesDir, "$testDbName.meta").delete()
        }
    }

    @Test
    fun libraryScreen_displaysBundledOfflineDatabaseAndMalayalamRoundPlaysOffline() {
        composeRule.onNodeWithText("Movie Impostor").performScrollTo().performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("Set the stage").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Wikidata movie library", substring = true).performScrollTo().performClick()
        composeRule.onNodeWithText("669 offline Malayalam DB", substring = true).assertIsDisplayed()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("The Goat Life"))
        composeRule.onNodeWithText("The Goat Life").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Offline DB").fetchSemanticsNodes().isNotEmpty())

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        composeRule.onNodeWithContentDescription("Back to setup").performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("Set the stage").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Set the stage").performScrollTo().assertIsDisplayed()

        // Filter specifically to Malayalam 2020s (impostor gets genre + main actor only; crew gets director too)
        composeRule.onNodeWithText("All languages (720)").performScrollTo().performClick()
        composeRule.onNodeWithText("Malayalam (671)").performScrollTo().performClick()
        composeRule.onNodeWithText("2020s").performScrollTo().performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("284 movies match", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Roll the reel").performClick()
        composeRule.waitUntil(8_000) {
            composeRule.onAllNodesWithText("Player 1 of 4").fetchSemanticsNodes().isNotEmpty()
        }

        var sawImpostor = false
        var sawDirectorForCrew = false
        for (p in 1..4) {
            composeRule.onNodeWithText("Player $p of 4").assertIsDisplayed()
            composeRule.onNodeWithText("Reveal my card").performClick()
            val sawCharacter = composeRule.onAllNodesWithText("Character: ", substring = true).fetchSemanticsNodes().isNotEmpty()
            val sawTheme = composeRule.onAllNodesWithText("Theme: ", substring = true).fetchSemanticsNodes().isNotEmpty()
            assertFalse("Character clue should not appear", sawCharacter)
            assertFalse("Theme clue should not appear", sawTheme)
            val isImpostorCard = composeRule.onAllNodesWithText("YOUR CLUES").fetchSemanticsNodes().isNotEmpty()
            val hasDirector = composeRule.onAllNodesWithText("DIRECTOR").fetchSemanticsNodes().isNotEmpty()
            if (isImpostorCard) {
                sawImpostor = true
                assertFalse("Director must not appear on impostor card", hasDirector)
                assertTrue(composeRule.onAllNodesWithText("Genre: ", substring = true).fetchSemanticsNodes().isNotEmpty())
                assertTrue(composeRule.onAllNodesWithText("Actor: ", substring = true).fetchSemanticsNodes().isNotEmpty())
            } else {
                assertTrue("Director should appear for crew participant", hasDirector)
                sawDirectorForCrew = true
            }
            composeRule.onNodeWithText("Hide & pass").performClick()
        }
        assertTrue(sawImpostor)
        assertTrue(sawDirectorForCrew)

        composeRule.onNodeWithText("Start secret voting").performClick()
        listOf("Player 2", "Player 1", "Player 1", "Player 1").forEachIndexed { idx, target ->
            composeRule.onNodeWithText("Vote ${idx + 1} of 4").assertIsDisplayed()
            composeRule.onNodeWithText("Show voting choices").performClick()
            composeRule.onNodeWithText(target).performScrollTo().performClick()
        }

        composeRule.onNodeWithText("Scoreboard", substring = true).performScrollTo().assertExists()
    }
}
