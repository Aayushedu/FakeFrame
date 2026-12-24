package com.fakeframes.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExtraGamesEngineTest {

    @Test
    fun charades_fishbowlModeReusesSameTitlePoolAcrossThreeEscalationRounds() {
        val session = CharadesSession().apply {
            fishbowlMode = true
            useTeams = true
        }
        val deck = NonRepeatingDeck((1..12).map { "Film $it" }) { it }
        assertTrue(session.prepareTurn(deck, Random(1)))
        assertTrue(session.fishbowlStageLabel().contains("ROUND 1/3"))
        session.revealPrompt()
        val r1Titles = buildSet {
            add(session.currentPrompt!!)
            repeat(7) {
                session.markCorrect(deck, Random(1))
                add(session.currentPrompt!!)
            }
        }
        session.finishRound(4)
        session.advanceFishbowlRound()
        assertEquals(2, session.fishbowlRound)
        assertTrue(session.prepareTurn(deck, Random(2)))
        assertTrue(session.fishbowlStageLabel().contains("ROUND 2/3"))
        assertTrue(session.currentPrompt in r1Titles)
    }

    @Test
    fun stopwatchImpostor_tracksBlindClocksAndScoresCrewOrImpostorAndTies() {
        val session = StopwatchImpostorSession()
        val rng = Random(7)
        session.startRound(playerCount = 4, rng = rng)
        assertEquals(StopwatchPhase.PLAY, session.phase)
        assertEquals(1, session.impostors.size)
        val imp = session.impostors.first()

        repeat(4) { i ->
            session.cardRevealed = true
            session.startPlayerStopwatch()
            session.advanceStopwatchMs(if (i == imp) 9_100L else session.targetMillis)
            session.stopAndRecord(4)
        }
        assertEquals(StopwatchPhase.DISCUSSION, session.phase)
        assertNotNull(session.deltaMillisFor(imp))

        session.beginVoting()
        val awarded = mutableSetOf<Int>()
        for (voter in 0 until 4) {
            val target = if (voter == imp) (imp + 1) % 4 else imp
            session.castVote(target, 4) { awarded.addAll(it) }
        }
        assertEquals(StopwatchPhase.RESULT, session.phase)
        assertTrue(session.outcome!!.crewWin)
        assertEquals((0 until 4).filter { it != imp }.toSet(), awarded)
    }

    @Test
    fun hotBomb_pausesOnLifecycleAndAwardsSplitDuelBestOfThree() {
        val session = HotBombSession().apply { duelMode = true }
        val deck = NonRepeatingDeck(hotBombStarterDeck) { it.id }
        val winners = mutableListOf<Int>()

        repeat(3) {
            assertTrue(session.startRound(deck, 2, Random(3)))
            session.holderIndex = 0 // Player A holding when detonated -> Player B scores
            session.pause(fromLifecycle = true)
            assertFalse(session.isRunning)
            assertFalse(session.advanceTimeMs(500L))
            session.resume()
            assertTrue(session.advanceTimeMs(session.remainingFuseMs + 100L) { winners += it })
            assertEquals(HotBombPhase.DETONATED, session.phase)
        }

        assertEquals(3, session.duelScoreB)
        assertEquals(listOf(1), winners)
    }

    @Test
    fun promptImpostor_and_factFiction_deliverDistinctPromptsAndEvaluateVotes() {
        val pi = PromptImpostorSession()
        val deck = NonRepeatingDeck(promptImpostorStarterDeck) { it.id }
        assertTrue(pi.startRound(deck, 3, Random(4)))
        assertEquals(PromptImpostorPhase.PASS_ANSWER, pi.phase)
        repeat(3) {
            pi.cardRevealed = true
            pi.submitAnswer("Answer $it", 3)
        }
        assertEquals(PromptImpostorPhase.DISCUSSION, pi.phase)
        pi.beginVoting()
        pi.castVote(1, 3)
        pi.castVote(0, 3)
        pi.castVote(1, 3)
        assertEquals(PromptImpostorPhase.RESULT, pi.phase)
        assertNotNull(pi.outcome)

        val ff = FactFictionSession()
        val ffDeck = NonRepeatingDeck(factFictionStarterDeck) { it.id }
        assertTrue(ff.startRound(ffDeck, 4, Random(5)))
        repeat(4) { ff.nextReveal(4) }
        assertEquals(FactFictionPhase.DISCUSSION, ff.phase)
        ff.beginVoting()
        // Forced 2-2 tie awards zero points
        var tieAwarded = false
        ff.castVote(1, 4) { tieAwarded = true }
        ff.castVote(0, 4) { tieAwarded = true }
        ff.castVote(1, 4) { tieAwarded = true }
        ff.castVote(0, 4) { tieAwarded = true }
        assertEquals(FactFictionPhase.RESULT, ff.phase)
        assertTrue(ff.outcome!!.tie)
        assertFalse(tieAwarded)
    }

    @Test
    fun wrongAnswers_and_proveIt_eliminateAndScoreCorrectly() {
        val wa = WrongAnswersSession()
        val deck = NonRepeatingDeck(wrongAnswersStarterDeck) { it }
        assertTrue(wa.startRound(3, deck, Random(9)))
        wa.markWrongAccepted(deck, Random(9))
        assertEquals(1, wa.currentPlayerIndex)
        var champ = -1
        wa.markCurrentPlayerOut(deck, Random(9)) { champ = it }
        assertEquals(WrongAnswersPhase.PLAYING, wa.phase)
        wa.markCurrentPlayerOut(deck, Random(9)) { champ = it }
        assertEquals(WrongAnswersPhase.SUMMARY, wa.phase)
        assertEquals(0, champ)

        val prove = ProveItSession()
        val pDeck = NonRepeatingDeck(proveItStarterDeck) { it }
        assertTrue(prove.drawTopic(pDeck, Random(2)))
        prove.targetBid = 3
        prove.challengerIndex = 1
        prove.startProving()
        var rewarded = -1
        prove.incrementNamed { rewarded = it }
        prove.incrementNamed { rewarded = it }
        prove.incrementNamed { rewarded = it }
        assertEquals(ProveItPhase.RESULT, prove.phase)
        assertTrue(prove.challengeWon)
        assertEquals(1, rewarded)
    }

    @Test
    fun budgetDraft_enforcesStrict20DollarCapAndMinimumReservePerRemainingSlot() {
        val draft = BudgetDraftSession()
        draft.startDraft(0, 1)
        val cats = draft.currentBoard.categories
        assertEquals(5, cats.size)

        // Pick four $5 options -> $20 spent with 1 unpicked category remaining! Must reject 4th $5!
        assertTrue(draft.selectOption(true, 0, cats[0].options[0])) // $5
        assertTrue(draft.selectOption(true, 1, cats[1].options[0])) // $10
        assertTrue(draft.selectOption(true, 2, cats[2].options[0])) // $15
        // Picking a 4th $5 leaves $0 for category 4 (min cost $1), so canSelectOption MUST block it!
        assertFalse(draft.canSelectOption(true, 3, cats[3].options[0]))
        // Picking $3 leaves $2 for category 4 -> valid!
        assertTrue(draft.selectOption(true, 3, cats[3].options[1]))
        assertTrue(draft.selectOption(true, 4, cats[4].options[2])) // $1 -> $19 total
        assertEquals(19, draft.spentFor(true))
        assertTrue(draft.isLineupComplete(true))

        draft.advanceFromA()
        draft.beginB()
        cats.forEachIndexed { idx, cat -> assertTrue(draft.selectOption(false, idx, cat.options[1])) } // 5 * $3 = $15
        draft.advanceToCompare()
        assertEquals(BudgetDraftPhase.COMPARE, draft.phase)
        var winIdx = -1
        draft.awardWinner(0) { winIdx = it }
        assertEquals(0, winIdx)
    }

    @Test
    fun winkMurder_dealsExpectedRolesFor4PlayersAndScoresSide() {
        val wm = WinkMurderSession().apply {
            murdererCount = 1
            includeDetective = true
        }
        wm.startDeal(4, Random(11))
        assertEquals(1, wm.roles.count { it == WinkRole.MURDERER })
        assertEquals(1, wm.roles.count { it == WinkRole.DETECTIVE })
        assertEquals(2, wm.roles.count { it == WinkRole.CIVILIAN })

        repeat(4) { wm.advanceDeal(4) }
        assertEquals(WinkMurderPhase.LIVE_ROOM, wm.phase)
        wm.revealAllRoles()
        assertEquals(WinkMurderPhase.REVEAL, wm.phase)
        var winners = emptySet<Int>()
        wm.awardWinningSide(civiliansWon = true, playerCount = 4) { winners = it }
        assertEquals(3, winners.size)
    }
}
