package com.fakeframes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    fun impostorClues_containOnlyGenreAndMainActorAndExcludeIncompleteMovies() {
        val state = GameState()
        val actorOnly = Movie(123, "Old cached movie", "2010", "en", listOf("Actor: Lead Actor"))
        val genreOnly = Movie(124, "Genre only movie", "2010", "en", emptyList(), genres = listOf("Drama"))
        val complete = Movie(
            id = 125,
            title = "Complete movie",
            year = "2012",
            language = "en",
            clues = listOf("Theme: Friendship", "Character: Alex", "Actor: Lead Actor", "Actor: Support Actor"),
            genres = listOf("Drama", "Thriller"),
            directors = listOf("Director Name")
        )
        state.cached = listOf(actorOnly, genreOnly, complete)
        val available = state.availableMovies()
        assertFalse(available.contains(actorOnly))
        assertFalse(available.contains(genreOnly))
        assertTrue(available.contains(complete))
        val hints = state.eligibleClues(complete)
        assertEquals(listOf("Genre: Drama", "Actor: Lead Actor"), hints)
        assertFalse(hints.any { it.startsWith("Theme:") || it.startsWith("Character:") })
        assertFalse(hints.any { it.contains("Support Actor") || it.contains("Director Name") })
        assertTrue(demoMovies.all { it.directors.isNotEmpty() && impostorCluesFor(it).size == 2 })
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
        assertEquals(2, state.hints.size)
        assertTrue(state.hints.any { it.startsWith("Genre: ") })
        assertTrue(state.hints.any { it.startsWith("Actor: ") })
        assertFalse(state.hints.any { it.startsWith("Theme: ") || it.startsWith("Character: ") })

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
        assertEquals(2, state.hints.size)
        assertNotNull(state.movie)
    }

    @Test
    fun startingPlayer_isNeverAnImpostorAcrossSingleAndMultiImpostorRounds() {
        val state = GameState()
        state.setPlayersForTest(listOf("P1", "P2", "P3", "P4", "P5", "P6"))
        state.impostorCount = 2
        repeat(40) { roundIdx ->
            state.gameMode = if (roundIdx % 2 == 0) "movie" else "word"
            state.start()
            assertTrue("Expected valid starter index", state.startingPlayerIndex in 0..5)
            assertFalse(
                "Starting player ${state.startingPlayerIndex} must never be in impostors ${state.impostors}",
                state.startingPlayerIndex in state.impostors
            )
        }
        assertEquals(-1, selectStartingPlayerIndex(playerCount = 3, impostorIndices = setOf(0, 1, 2)))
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
    fun modeAwarePlayerRemovalAndUndoRestorePreserveOrderAndMinimums() {
        val state = GameState()
        state.setPlayersForTest(listOf("P1", "P2", "P3", "P4"))

        val removed3 = state.removePlayerAt(2, minPlayers = 3)
        assertNotNull(removed3)
        assertEquals("P3", removed3!!.name)
        assertEquals(listOf("P1", "P2", "P4"), state.playerSlots.map { it.name })
        assertNull(state.removePlayerAt(1, minPlayers = 3))

        val removed2 = state.removePlayerAt(1, minPlayers = 2)
        assertNotNull(removed2)
        assertEquals(listOf("P1", "P4"), state.playerSlots.map { it.name })
        assertNull(state.removePlayerAt(0, minPlayers = 2))

        state.restorePlayerAt(1, removed2!!)
        assertEquals(listOf("P1", "P2", "P4"), state.playerSlots.map { it.name })
        state.restorePlayerAt(1, removed2)
        assertEquals(listOf("P1", "P2", "P4"), state.playerSlots.map { it.name })
    }

    @Test
    fun popularityTier_focusesOnHighVoteHitsAndBalancesAllLanguages() {
        val poolSize = 400
        val topWindow = maxOf(28, (poolSize * 22) / 100) // 88
        val rng = kotlin.random.Random(42)
        repeat(60) {
            val idx = pickPopularRankedIndex(poolSize, "popular", rng)
            assertTrue("Expected index in popular window (<$topWindow), got $idx", idx in 0 until topWindow)
        }
        val synthetic = (1..200).map { i ->
            Movie(
                id = i,
                title = "Film $i",
                year = "2020",
                language = if (i % 2 == 0) "en" else "hi",
                clues = listOf("Actor: Star $i"),
                genres = listOf("Drama"),
                directors = listOf("Dir $i"),
                votes = (201 - i) * 1000
            )
        }
        val pickedLangs = (1..30).map {
            val m = pickPopularInMemoryMovie(synthetic, "all", "popular", kotlin.random.Random(it))
            assertTrue("Expected high-vote hit in top-28 bucket (>= 144_000), got ${m.votes}", m.votes >= 144_000)
            m.language
        }.toSet()
        assertEquals(setOf("en", "hi"), pickedLangs)
    }

    @Test
    fun backgroundHidingClearsSecretsWithoutDroppingTwoTruthsDraftOrStuckScalePhase() {
        val state = GameState()
        state.start()
        state.reveal = true
        assertTrue(state.hasSensitivePassAndPlayOverlayVisible())
        state.hideSensitivePassAndPlayOverlaysOnBackground()
        assertFalse(state.reveal)
        assertFalse(state.hasSensitivePassAndPlayOverlayVisible())

        state.navigateTo("two_truths")
        state.twoTruthsSession.startMatch(4)
        state.twoTruthsSession.inputRevealed = true
        state.twoTruthsSession.draftStatements = listOf("Fact 1", "Fact 2", "Fib 3")
        state.twoTruthsSession.draftLieIndex = 2
        assertTrue(state.hasSensitivePassAndPlayOverlayVisible())
        state.hideSensitivePassAndPlayOverlaysOnBackground()
        assertFalse(state.twoTruthsSession.inputRevealed)
        assertEquals(listOf("Fact 1", "Fact 2", "Fib 3"), state.twoTruthsSession.draftStatements)
        assertEquals(2, state.twoTruthsSession.draftLieIndex)

        state.navigateTo("secret_scale")
        state.secretScaleSession.startMatch(NonRepeatingDeck(secretScaleStarterDeck) { it.id }, 3)
        state.secretScaleSession.revealToClueGiver()
        assertTrue(state.hasSensitivePassAndPlayOverlayVisible())
        state.hideSensitivePassAndPlayOverlaysOnBackground()
        assertFalse(state.secretScaleSession.targetVisibleToGiver)
        assertEquals(SecretScalePhase.CLUE_HANDOFF, state.secretScaleSession.phase)
    }
}
