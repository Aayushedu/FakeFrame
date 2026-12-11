package com.fakeframes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameStateTest {

    @Test
    fun wordCategorySelectsOnlyJobsAndRandomModeRemainsPlayable() {
        val state = GameState()
        state.gameMode = "word"
        state.wordCategory = "Jobs"
        repeat(8) {
            state.start()
            assertEquals("Jobs", state.movie!!.language)
        }
        state.wordCategory = "Random"
        state.start()
        assertTrue(state.movie!!.title.isNotBlank())
    }

    @Test
    fun releaseDecadeAndClassicsExcludeUnknownYearsAndFilterCorrectly() {
        val state = GameState()
        state.cached = listOf(Movie(200, "Unknown Year Film", "", "en", listOf("Theme: Friendship", "Actor: Example")))

        state.releaseDecade = 1990
        assertTrue(state.availableMovies().any { it.title == "Jurassic Park" })
        assertFalse(state.availableMovies().any { it.title == "Unknown Year Film" })
        assertTrue(state.availableMovies().all { it.year.toInt() in 1990..1999 })

        state.releaseDecade = -1 // Classics (< 1980)
        assertTrue(state.availableMovies().any { it.title == "12 Angry Men" })
        assertTrue(state.availableMovies().all { it.year.toInt() < 1980 })
    }

    @Test
    fun wordModeWorksWithoutMovieLibraryAndCanHideHintAndAvoidsImmediateRepeat() {
        val state = GameState()
        state.gameMode = "word"
        state.language = "ta"
        state.wordCategory = "Animals"
        state.wordHint = false
        state.start()
        assertEquals("reveal", state.screen)
        assertTrue(state.movie!!.title.isNotBlank())
        assertTrue(state.hints.isEmpty())

        val first = state.movie!!.title
        state.wordHint = true
        state.start()
        assertTrue(state.hints.isNotEmpty())
        assertFalse("Should not immediately repeat the exact same word", first == state.movie!!.title)
    }

    @Test
    fun genreOnlyCachedMoviesAreExcludedAndCharacterToggleIsRespected() {
        val state = GameState()
        val old = Movie(123, "Old cached movie", "", "en", listOf("Drama", "Comedy"))
        val mixed = Movie(124, "Mixed movie", "", "en", listOf("Drama", "Theme: Friendship", "Character: Alex"))
        state.cached = listOf(old, mixed)
        assertFalse(state.availableMovies().contains(old))
        assertEquals(listOf("Theme: Friendship", "Character: Alex"), state.eligibleClues(mixed))
        state.allowCharacters = false
        assertEquals(listOf("Theme: Friendship"), state.eligibleClues(mixed))
    }

    @Test
    fun scoreboard_awardsWinningCrewOnceTieGivesZeroAndPreservesScoresAcrossRounds() {
        val state = GameState()
        state.start()
        state.impostors = setOf(1)
        while (state.screen == "reveal") state.next()
        state.beginVoting()
        state.vote(1); state.vote(0); state.vote(1); state.vote(1)
        assertEquals(1, state.roundsPlayed)
        assertEquals(listOf(1, 0, 1, 1), state.playerSlots.map { state.scores[it.id] ?: 0 })
        // Extra vote after round finishes is ignored
        state.vote(1)
        assertEquals(1, state.roundsPlayed)
        assertEquals(3, state.scores.values.sum())

        // Reset clears scores and round count
        state.resetScores()
        assertEquals(0, state.roundsPlayed)
        assertTrue(state.scores.isEmpty())
    }

    @Test
    fun start_filtersStarterMoviesByLanguageAndReportsEmptyFilter() {
        val state = GameState()

        state.language = "ml"
        state.clueCount = 3
        state.start()
        assertEquals("reveal", state.screen)
        assertEquals("ml", state.movie!!.language)
        assertTrue(state.hints.size in 3..4)
        assertTrue(state.hints.any { it.startsWith("Actor: ") })

        state.navigateTo("setup")
        state.language = "ta"
        state.start()
        assertEquals("setup", state.screen)
        assertTrue(state.message.contains("No movies", ignoreCase = true))
    }

    @Test
    fun start_trimsPlayerNamesAndAssignsMultipleImpostors() {
        val state = GameState()
        state.setPlayersForTest(listOf(" Alice ", " Bob", "Cara ", "Dan", "Eve"))
        state.impostorCount = 2
        state.clueCount = 2

        state.start()

        assertEquals("reveal", state.screen)
        assertEquals(listOf("Alice", "Bob", "Cara", "Dan", "Eve"), state.playerNames())
        assertEquals(2, state.impostors.size)
        assertTrue(state.impostors.all { it in 0..4 })
        assertTrue(state.hints.size in 2..3)
        assertNotNull(state.movie)
    }

    @Test
    fun vote_handlesMultipleImpostorsClearWinAndBoundaryTie() {
        val state = GameState()
        state.setPlayersForTest(listOf("P1", "P2", "P3", "P4", "P5"))
        state.impostorCount = 2
        state.start()
        while (state.screen == "reveal") state.next()
        state.beginVoting()

        // Votes: P0->1, P1->0, P2->0, P3->1, P4->2 => P0=2, P1=2, P2=1 => top 2 unique
        state.vote(1)
        state.vote(0)
        state.vote(0)
        state.vote(1)
        state.vote(2)

        assertEquals("result", state.screen)
        assertEquals(setOf(0, 1), state.eliminated)
        assertFalse(state.isTie())

        // Start another round and force a boundary tie: P0=3, P1=1, P2=1
        state.start()
        while (state.screen == "reveal") state.next()
        state.beginVoting()

        state.vote(1)
        state.vote(0)
        state.vote(0)
        state.vote(0)
        state.vote(2)

        assertEquals("result", state.screen)
        assertEquals(setOf(0, 1, 2), state.eliminated)
        assertTrue(state.isTie())
    }

    @Test
    fun vote_ignoresInvalidSelfVoteAndDuplicateVoteAfterRoundEnd() {
        val state = GameState()
        state.start()
        while (state.screen == "reveal") state.next()
        state.beginVoting()

        state.vote(0)
        assertEquals(0, state.index)
        assertTrue(state.votes.isEmpty())

        state.vote(1); state.vote(2); state.vote(3); state.vote(0)
        assertEquals("result", state.screen)
        assertEquals(4, state.votes.size)

        state.vote(1)
        assertEquals(4, state.votes.size)
    }

    @Test
    fun formatMovieTitleYear_omitsEmptyParenthesesWhenYearBlank() {
        assertEquals("Mystery Film", formatMovieTitleYear(Movie(1, "Mystery Film", "", "en", listOf("A", "B"))))
        assertEquals("Inception (2010)", formatMovieTitleYear(Movie(2, "Inception", "2010", "en", listOf("A", "B"))))
    }

    @Test
    fun builtInAndCustomPalettesMeetWcagContrastMinimums() {
        for (pal in BuiltInPalettes) {
            assertTrue("${pal.label} bg/text", contrastRatio(pal.bg, pal.text) >= 4.5f)
            assertTrue("${pal.label} surface/text", contrastRatio(pal.surface, pal.text) >= 4.5f)
            assertTrue("${pal.label} coral/onCoral", contrastRatio(pal.coral, pal.onCoral) >= 4.5f)
            assertTrue("${pal.label} lemon/onLemon", contrastRatio(pal.lemon, pal.onLemon) >= 4.5f)
            assertTrue("${pal.label} mint/onMint", contrastRatio(pal.mint, pal.onMint) >= 4.5f)
            assertTrue("${pal.label} sky/onSky", contrastRatio(pal.sky, pal.onSky) >= 4.5f)
            assertTrue("${pal.label} pink/onPink", contrastRatio(pal.pink, pal.onPink) >= 4.5f)
        }
        for (h in 0 until 360 step 15) {
            for (dark in listOf(false, true)) {
                val custom = buildCustomPalette(h.toFloat(), dark)
                assertTrue("custom coral hue=$h dark=$dark", contrastRatio(custom.coral, custom.onCoral) >= 4.5f)
                assertTrue("custom text hue=$h dark=$dark", contrastRatio(custom.bg, custom.text) >= 4.5f)
            }
        }
    }
}
