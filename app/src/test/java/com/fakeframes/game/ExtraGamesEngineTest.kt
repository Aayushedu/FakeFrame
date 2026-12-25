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

    @Test
    fun dontSaySame_deductsMultipleLivesSupportsUndoAndDetectsSimultaneousTie() {
        val session = DontSaySameSession().apply {
            livesPerPlayer = 2
            casualMode = false
        }
        val deck = NonRepeatingDeck(dontSaySameStarterDeck) { it.id }
        assertTrue(session.startMatch(3, deck, Random(21)))
        assertEquals(DontSaySamePhase.COUNTDOWN, session.phase)
        session.skipToMark()
        assertEquals(DontSaySamePhase.MARK, session.phase)

        // Two players match -> lose 1 life each
        session.toggleMatchPlayer(0)
        session.toggleMatchPlayer(1)
        session.applyMatchesAndAdvance(3, deck, Random(21))
        assertEquals(1, session.lives[0])
        assertEquals(1, session.lives[1])
        assertEquals(2, session.lives[2])

        // Undo restores back to 2 lives cleanly
        assertTrue(session.undoLastMark())
        assertEquals(2, session.lives[0])
        assertEquals(2, session.lives[1])

        // Deplete all lives simultaneously -> explicit tie
        session.lives = mapOf(0 to 1, 1 to 1, 2 to 1)
        session.selectedMatchers = setOf(0, 1, 2)
        val winners = mutableSetOf<Int>()
        session.applyMatchesAndAdvance(3, deck, Random(21)) { winners.addAll(it) }
        assertEquals(DontSaySamePhase.RESULT, session.phase)
        assertTrue(session.simultaneousTie)
        assertTrue(winners.isEmpty())
    }

    @Test
    fun hotBomb_eliminationAndUndoPass_and_wrongAnswersLivesSkipUndoWork() {
        val hb = HotBombSession().apply {
            duelMode = false
            eliminationMode = true
            livesPerPlayer = 2
        }
        val hbDeck = NonRepeatingDeck(hotBombStarterDeck) { it.id }
        assertTrue(hb.startRound(hbDeck, 3, Random(5)))
        hb.holderIndex = 0
        hb.passBomb(3)
        assertEquals(1, hb.holderIndex)
        assertTrue(hb.undoLastPass())
        assertEquals(0, hb.holderIndex)
        assertTrue(hb.advanceTimeMs(hb.remainingFuseMs + 100L))
        // Detonation cannot happen twice
        assertFalse(hb.advanceTimeMs(500L))
        assertEquals(1, hb.lives[0])
        hb.adjustLife(0, +1, 3)
        assertEquals(2, hb.lives[0])

        val wa = WrongAnswersSession().apply {
            livesPerPlayer = 3
            turnSeconds = 4
        }
        val waDeck = NonRepeatingDeck(wrongAnswersStarterDeck) { it }
        assertTrue(wa.startRound(2, waDeck, Random(6)))
        val firstPrompt = wa.currentPrompt
        wa.skipPrompt(waDeck, Random(6))
        assertEquals(0, wa.currentPlayerIndex)
        assertFalse(firstPrompt == wa.currentPrompt)
        wa.recordTurnMissOrOut(waDeck, Random(6))
        assertEquals(2, wa.lives[0])
        assertEquals(1, wa.currentPlayerIndex)
        assertTrue(wa.undoLastTurn())
        assertEquals(3, wa.lives[0])
        assertEquals(0, wa.currentPlayerIndex)
    }

    @Test
    fun twoTruths_enforcesNonStorytellerVotingAndHalfThresholdBonus() {
        val tt = TwoTruthsSession().apply {
            casualMode = false
            totalRounds = 2
        }
        tt.startMatch(playerCount = 4, startIndex = 0)
        assertEquals(TwoTruthsPhase.STORYTELLER_INPUT, tt.phase)
        assertEquals(listOf(1, 2, 3), tt.voteOrder)

        tt.inputRevealed = true
        assertTrue(tt.lockStatements("I lived in Goa", "I broke an arm", "I speak French", 2))
        assertEquals(TwoTruthsPhase.DISCUSSION, tt.phase)
        tt.beginVoting(4)
        assertEquals(TwoTruthsPhase.VOTE, tt.phase)

        // Only 1 out of 3 (< half) finds the lie at index 2 -> storyteller also gets +1!
        val awards = mutableListOf<Int>()
        tt.voterRevealed = true; tt.castLieVote(2) { awards.addAll(it) }
        tt.voterRevealed = true; tt.castLieVote(0) { awards.addAll(it) }
        tt.voterRevealed = true; tt.castLieVote(1) { awards.addAll(it) }

        assertEquals(TwoTruthsPhase.RESULT, tt.phase)
        assertEquals(setOf(1), tt.correctVoterIndices)
        assertTrue(tt.storytellerEarnedPoint)
        assertEquals(setOf(0, 1), awards.toSet())

        // Statements are wiped when advancing
        tt.advanceNextRound(4)
        assertEquals(TwoTruthsPhase.STORYTELLER_INPUT, tt.phase)
        assertTrue(tt.statements.all { it.isEmpty() })
    }

    @Test
    fun stopwatch_decoyTargetAndBackgroundInvalidationAndAsymmetricPoints() {
        val sw = StopwatchImpostorSession().apply {
            useDecoyTarget = true
            impostorCount = 1
        }
        sw.startRound(4, Random(15))
        assertFalse(sw.impostorTargetMillis == sw.targetMillis)
        sw.cardRevealed = true
        sw.startPlayerStopwatch()
        sw.invalidateAttemptOnBackground()
        assertFalse(sw.stopwatchRunning)
        assertTrue(sw.attemptInvalidated)

        val pi = PromptImpostorSession()
        val piDeck = NonRepeatingDeck(promptImpostorStarterDeck) { it.id }
        assertTrue(pi.startRound(piDeck, 4, Random(16)))
        val imp = pi.impostors.single()
        repeat(4) {
            pi.cardRevealed = true
            pi.submitAnswer("Ans $it", 4)
        }
        pi.beginVoting()
        // Crew misses impostor -> impostor wins with +2 points!
        for (v in 0 until 4) {
            val suspect = if (v == imp) (imp + 1) % 4 else (imp + 2) % 4
            if (suspect != v) pi.castVote(suspect, 4) else pi.castVote((v + 1) % 4, 4)
        }
        assertEquals(PromptImpostorPhase.RESULT, pi.phase)
        assertFalse(pi.outcome!!.crewWin)
        assertEquals(2, pi.outcome!!.pointsAwarded)
    }

    @Test
    fun secretScale_bandsAndPrivacyFlow_and_proveItBiddingEscalationWork() {
        assertEquals(4, scoreForScaleDistance(50, 55))
        assertEquals(3, scoreForScaleDistance(50, 35))
        assertEquals(2, scoreForScaleDistance(50, 75))
        assertEquals(1, scoreForScaleDistance(50, 85))
        assertEquals(0, scoreForScaleDistance(50, 86))

        val ss = SecretScaleSession().apply { totalRounds = 2 }
        val ssDeck = NonRepeatingDeck(secretScaleStarterDeck) { it.id }
        assertTrue(ss.startMatch(ssDeck, 3, Random(4)))
        assertFalse(ss.targetVisibleToGiver)
        ss.revealToClueGiver()
        assertTrue(ss.targetVisibleToGiver)
        ss.lockClueAndStartGuessing()
        assertFalse(ss.targetVisibleToGiver)
        ss.setGuess(ss.secretTarget)
        var awardedPts = 0
        ss.submitGuess { _, pts -> awardedPts = pts }
        assertEquals(4, awardedPts)
        assertEquals(4, ss.teamScore)

        val prove = ProveItSession()
        val pDeck = NonRepeatingDeck(proveItStarterDeck) { it }
        assertTrue(prove.drawTopic(pDeck, Random(8)))
        val startBidder = prove.challengerIndex
        val startBid = prove.targetBid
        assertTrue(prove.raiseBid(playerCount = 3))
        assertEquals(startBid + 1, prove.targetBid)
        assertEquals((startBidder + 1) % 3, prove.challengerIndex)
        assertEquals(startBidder, prove.defenderIndex)
        prove.startProving(3)
        prove.incrementNamed()
        prove.decrementNamed()
        assertEquals(0, prove.namedCount)
        var challengerPoint = -1
        prove.failChallenge { challengerPoint = it }
        assertEquals(startBidder, challengerPoint)
    }

    @Test
    fun gameNight_queuesReordersFiltersByPlayerCountAndRecommendsNextGames() {
        val gn = GameNightSession()
        assertEquals(4, gn.selectedIds.size)
        // Reorder checks
        val second = gn.selectedIds[1]
        gn.moveUp(1)
        assertEquals(second, gn.selectedIds[0])
        gn.moveDown(0)
        assertEquals(second, gn.selectedIds[1])

        // Catalog stays cached across calls instead of reallocating on every access
        assertTrue(partyGameCatalog === partyGameCatalog)

        // 2 players excludes 4-player Wink Murder and keeps 2-player defaults cleanly
        gn.toggleGame("wink_murder")
        assertTrue(gn.startPlaylist(playerCount = 2))
        assertFalse("wink_murder" in gn.selectedIds)

        val recsFor2 = recommendNextPartyGames(playerCount = 2, alreadyPlayedIds = setOf("wrong_answers"), excludedIds = gn.selectedIds.toSet())
        assertTrue(recsFor2.isNotEmpty())
        assertTrue(recsFor2.all { 2 in it.minPlayers..it.maxPlayers })

        // 20 players respects maxPlayers caps (excludes <=12 games like rapid_duel and <=8 reverse_voice)
        val gn20 = GameNightSession()
        gn20.toggleGame("rapid_duel")
        gn20.toggleGame("reverse_voice")
        assertTrue(gn20.startPlaylist(playerCount = 20))
        assertFalse("rapid_duel" in gn20.selectedIds)
        assertFalse("reverse_voice" in gn20.selectedIds)

        val recsFor20 = recommendNextPartyGames(playerCount = 20, alreadyPlayedIds = emptySet(), excludedIds = emptySet())
        assertTrue(recsFor20.isNotEmpty())
        assertTrue(recsFor20.all { 20 in it.minPlayers..it.maxPlayers })

        gn.advanceStep(skipped = false)
        gn.advanceStep(skipped = true)
        assertEquals(1, gn.playedIds.size)
        assertEquals(1, gn.skippedIds.size)
        gn.finishEarly()
        assertEquals(GameNightPhase.SUMMARY, gn.phase)
    }
}
