package com.fakeframes.game

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PartyPackEngineTest {

    @Test
    fun movieRepository_loadsVerifiedCharadesAndForeheadDecksWithoutDuplicatesOrUnresolvedIds() = runTest {
        val emptyStore = object : CacheStore {
            override fun readText(): String? = null
            override fun writeText(text: String) = Unit
            override fun clear() = Unit
        }
        val fakeBundled = object : BundledMovieStore {
            override fun hasDatabase(): Boolean = true
            override fun queryFilteredTitles(
                language: String,
                releaseDecade: Int,
                inMemoryMovies: List<Movie>
            ): List<String> = listOf("Kumbalangi Nights", "", "Q9999", "Interstellar")

            override fun queryDistinctActors(
                language: String,
                releaseDecade: Int,
                inMemoryMovies: List<Movie>
            ): List<String> = listOf("Fahadh Faasil", "Q8888", "Mohanlal")

            override fun queryDistinctCharacters(
                language: String,
                releaseDecade: Int,
                inMemoryMovies: List<Movie>
            ): List<String> = listOf("Shammi", "", "Cooper")
        }
        val repo = MovieRepository(emptyStore, WikidataTransport { error("offline") }, bundledStore = fakeBundled)
        val cached = listOf(
            Movie(
                id = 5001,
                title = "Vikram",
                year = "2022",
                language = "ta",
                clues = listOf(
                    "Theme: Vigilante",
                    "Actor: Kamal Haasan",
                    "Actor: Q12345",
                    "Character: Agent Vikram",
                    "Character: "
                ),
                genres = listOf("Action"),
                directors = listOf("Lokesh Kanagaraj")
            )
        )
        val pool = cached + demoMovies

        val moviesDeck = repo.loadDeckPrompts(ForeheadDeckType.MOVIES, "all", 0, pool)
        assertTrue("Vikram" in moviesDeck)
        assertTrue("Kumbalangi Nights" in moviesDeck)
        assertFalse("Q9999" in moviesDeck)
        assertEquals(1, moviesDeck.count { it.equals("Interstellar", ignoreCase = true) })

        val actorsDeck = repo.loadDeckPrompts(ForeheadDeckType.ACTORS, "all", 0, pool)
        assertTrue("Kamal Haasan" in actorsDeck)
        assertTrue("Fahadh Faasil" in actorsDeck)
        assertFalse("Q12345" in actorsDeck)
        assertFalse("Q8888" in actorsDeck)
        assertFalse("Agent Vikram" in actorsDeck)
        assertEquals(1, actorsDeck.count { it.equals("Mohanlal", ignoreCase = true) })

        val charsDeck = repo.loadDeckPrompts(ForeheadDeckType.CHARACTERS, "all", 0, pool)
        assertTrue("Agent Vikram" in charsDeck)
        assertTrue("Shammi" in charsDeck)
        assertFalse("Kamal Haasan" in charsDeck)
        assertEquals(1, charsDeck.count { it.equals("Cooper", ignoreCase = true) })
    }

    @Test
    fun gameState_allowsTwoPlayersForPartyGamesWhileEnforcingThreeForImpostor() {
        val state = GameState()
        assertEquals(4, state.playerSlots.size)

        state.removePlayerAt(3)
        state.removePlayerAt(2)
        assertEquals(2, state.playerSlots.size)
        assertTrue(state.hasValidPlayers(2))
        assertFalse(state.hasValidPlayers(3))

        state.removePlayerAt(1)
        assertEquals(2, state.playerSlots.size)

        state.gameMode = "movie"
        state.screen = "setup"
        state.start()
        assertEquals("setup", state.screen)
        assertTrue(state.message.contains("3"))
    }

    @Test
    fun partyRoundTimer_pausesOnLifecycleAndExpiresCleanly() {
        val timer = PartyRoundTimer(defaultSeconds = 10)
        timer.start(5)
        assertTrue(timer.isRunning)
        assertEquals(5, timer.remainingSeconds)

        assertTrue(timer.tick())
        assertEquals(4, timer.remainingSeconds)

        // Simulating background ON_PAUSE freezes timer without advancing time
        timer.pause(fromLifecycle = true)
        assertFalse(timer.isRunning)
        assertTrue(timer.isPaused)
        assertTrue(timer.autoPausedByLifecycle)
        assertFalse(timer.tick())
        assertEquals(4, timer.remainingSeconds)

        timer.resume()
        assertTrue(timer.isRunning)
        assertFalse(timer.isPaused)
        assertFalse(timer.autoPausedByLifecycle)

        assertTrue(timer.tick()) // 3
        assertTrue(timer.tick()) // 2
        assertTrue(timer.tick()) // 1
        assertFalse(timer.tick()) // 0 -> expired
        assertEquals(0, timer.remainingSeconds)
        assertTrue(timer.isExpired)
        assertFalse(timer.isRunning)
    }

    @Test
    fun nonRepeatingDeck_drawsAllUniqueItemsWithoutImmediateRepeatAndSkipsBlanks() {
        val deck = NonRepeatingDeck(listOf("Alpha", "  ", "Beta", "alpha", "Gamma")) { it }
        assertEquals(3, deck.totalCount())
        val rng = Random(42)
        val firstPass = listOfNotNull(deck.drawNext(rng), deck.drawNext(rng), deck.drawNext(rng))
        assertEquals(3, firstPass.toSet().size)
        assertEquals(0, deck.remainingCount())

        // After exhausting, redraws avoid repeating the exact last card immediately when pool > 1
        val next = deck.drawNext(rng)
        assertNotNull(next)
        assertNotEquals(firstPass.last(), next)

        val emptyDeck = NonRepeatingDeck<String>(emptyList()) { it }
        assertNull(emptyDeck.drawNext(rng))
    }

    @Test
    fun charadesSession_handlesHandoffScoringSkipsAndTeamSwitching() {
        val session = CharadesSession()
        val deck = NonRepeatingDeck(listOf("Drishyam", "Interstellar", "Kumbalangi Nights")) { it }
        val rng = Random(7)

        session.useTeams = true
        session.prepareTurn(deck, rng)
        assertEquals(CharadesPhase.HANDOFF, session.phase)
        assertNotNull(session.currentPrompt)

        session.revealPrompt()
        assertEquals(CharadesPhase.PLAYING, session.phase)
        assertTrue(session.timer.isRunning)

        val firstTitle = session.currentPrompt!!
        session.markCorrect(deck, rng)
        assertEquals(1, session.correctTitles.size)
        assertEquals(listOf(firstTitle), session.correctTitles)

        val secondTitle = session.currentPrompt!!
        session.markSkip(deck, rng)
        assertEquals(1, session.skippedTitles.size)
        assertEquals(listOf(secondTitle), session.skippedTitles)

        session.finishRound(participantCount = 2)
        assertEquals(CharadesPhase.SUMMARY, session.phase)
        assertFalse(session.timer.isRunning)
        assertEquals(1, session.teamScores["Team A"])

        session.advanceNextActor(participantCount = 2)
        assertEquals(1, session.activeTurnIndex)
    }

    @Test
    fun foreheadSession_tracksCorrectSkipsAndReportsEmptyPoolGracefully() {
        val session = ForeheadSession()
        val empty = NonRepeatingDeck<String>(emptyList()) { it }
        assertFalse(session.startPromptPool(empty, Random(1)))

        val deck = NonRepeatingDeck(listOf("Mohanlal", "Mammootty", "Fahadh Faasil")) { it }
        assertTrue(session.startPromptPool(deck, Random(1)))
        assertEquals(ForeheadPhase.HOLD_READY, session.phase)
        session.beginTimer()
        assertEquals(ForeheadPhase.PLAYING, session.phase)
        assertTrue(session.timer.isRunning)

        session.markCorrect(deck, Random(1))
        session.markSkip(deck, Random(1))
        session.finishRound()

        assertEquals(ForeheadPhase.SUMMARY, session.phase)
        assertEquals(1, session.correctCount)
        assertEquals(1, session.skipCount)
        assertEquals(2, session.outcomes.size)
    }

    @Test
    fun forbiddenWords_starterDeckIsCuratedAndViolationOrSkipAwardZeroPoints() {
        assertTrue(forbiddenWordsStarterDeck.size >= 30)
        assertEquals(forbiddenWordsStarterDeck.size, forbiddenWordsStarterDeck.map { it.target.lowercase() }.distinct().size)
        assertTrue(forbiddenWordsStarterDeck.all { card ->
            card.target.isNotBlank() && card.forbidden.size >= 3 && card.forbidden.all(String::isNotBlank)
        })

        val session = ForbiddenSession()
        val deck = NonRepeatingDeck(forbiddenWordsStarterDeck.take(4)) { it.id }
        val rng = Random(9)
        session.prepareTurn(deck, rng)
        assertEquals(ForbiddenPhase.HANDOFF, session.phase)

        session.revealAndStart()
        assertEquals(ForbiddenPhase.PLAYING, session.phase)
        session.markCorrect(deck, rng)
        session.markSkip(deck, rng)
        session.markViolation(deck, rng)
        session.finishRound()

        assertEquals(ForbiddenPhase.SUMMARY, session.phase)
        assertEquals(1, session.score)
        assertEquals(1, session.correctCards.size)
        assertEquals(1, session.skippedCards.size)
        assertEquals(1, session.violationCards.size)
    }

    @Test
    fun mostLikelyTo_skipsPromptsVotesPrivatelyShowsTiesAndSupportsOptionalScoring() {
        assertTrue(mostLikelyToStarterDeck.size >= 30)
        val parsed = parseCompatibleCustomLikelyPrompts(
            """
            Who would forget their own birthday?
            Truth: Who tells the best movie stories?
            Dare: Do 10 jumping jacks
            Who would forget their own birthday?
            """.trimIndent()
        )
        assertEquals(2, parsed.size)
        assertFalse(parsed.any { it.contains("jumping jacks", ignoreCase = true) })

        val session = MostLikelySession()
        val deck = NonRepeatingDeck(listOf("Prompt A", "Prompt B")) { it }
        val rng = Random(3)
        session.preparePrompt(deck, rng)
        assertEquals(MostLikelyPhase.PROMPT_PREVIEW, session.phase)
        val firstPrompt = session.currentPrompt
        session.preparePrompt(deck, rng)
        assertNotEquals(firstPrompt, session.currentPrompt)

        // With 4 players: tie 2 vs 2 and keepScore = false
        session.keepScore = false
        session.startVoting()
        assertEquals(MostLikelyPhase.VOTE_HANDOFF, session.phase)
        var awarded = emptySet<Int>()
        listOf(0, 1, 0, 1).forEach { target ->
            session.revealBallot()
            session.castVote(target, playerCount = 4) { awarded = it }
        }
        assertEquals(MostLikelyPhase.RESULTS, session.phase)
        assertTrue(session.isTie)
        assertEquals(setOf(0, 1), session.winnerIndices)
        assertTrue(awarded.isEmpty())

        // With keepScore = true and clear winner -> callback receives winner index
        session.keepScore = true
        session.preparePrompt(deck, rng)
        session.startVoting()
        listOf(2, 2, 2, 1).forEach { target ->
            session.revealBallot()
            session.castVote(target, playerCount = 4) { awarded = it }
        }
        assertEquals(MostLikelyPhase.RESULTS, session.phase)
        assertFalse(session.isTie)
        assertEquals(setOf(2), awarded)
    }

    @Test
    fun categoriesCountdown_rotatesTurnsDetectsTimeoutAndFinishesWithLastSurvivor() {
        assertTrue(categoriesCountdownDeck.size >= 10)
        assertTrue(categoriesCountdownDeck.any { it.title.contains("Malayalam", ignoreCase = true) })

        val session = CategoriesSession()
        session.startRound(playerCount = 3, category = categoriesCountdownDeck.first(), turnSec = 10)
        assertEquals(CategoriesPhase.PLAYING, session.phase)
        assertEquals(listOf(0, 1, 2), session.activePlayerIndices)
        assertEquals(0, session.currentPlayerIndex)

        session.markValidAnswer()
        assertEquals(1, session.currentPlayerIndex)
        assertEquals(10, session.timer.remainingSeconds)

        var survivorAwarded: Int? = null
        session.markCurrentPlayerOut { survivorAwarded = it } // Player 1 out -> [0, 2], next is 2
        assertEquals(listOf(0, 2), session.activePlayerIndices)
        assertEquals(2, session.currentPlayerIndex)
        assertNull(survivorAwarded)

        session.markCurrentPlayerOut { survivorAwarded = it } // Player 2 out -> [0] remains!
        assertEquals(CategoriesPhase.SUMMARY, session.phase)
        assertEquals(0, session.winnerIndex)
        assertEquals(0, survivorAwarded)
        assertFalse(session.timer.isRunning)
    }
}
