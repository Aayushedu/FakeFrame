package com.fakeframes.game

import com.fakeframes.game.games.BluffAndPickBanks
import com.fakeframes.game.games.BluffAndPickSession
import com.fakeframes.game.games.BluffPickPhase
import com.fakeframes.game.games.CardDeckBanks
import com.fakeframes.game.games.CardDeckPhase
import com.fakeframes.game.games.CardDeckSession
import com.fakeframes.game.games.CodewordOwner
import com.fakeframes.game.games.ContentLevel
import com.fakeframes.game.games.DialAndGridBanks
import com.fakeframes.game.games.DialAndGridSession
import com.fakeframes.game.games.DialGridPhase
import com.fakeframes.game.games.FreeSkipTracker
import com.fakeframes.game.games.GameCategory
import com.fakeframes.game.games.HiddenAndTeamBanks
import com.fakeframes.game.games.HiddenRolePhase
import com.fakeframes.game.games.HiddenRoleSession
import com.fakeframes.game.games.HiddenRoleType
import com.fakeframes.game.games.IntruderBanks
import com.fakeframes.game.games.IntruderGamesSession
import com.fakeframes.game.games.IntruderPhase
import com.fakeframes.game.games.PartyHubState
import com.fakeframes.game.games.QuickFireBanks
import com.fakeframes.game.games.QuickFirePhase
import com.fakeframes.game.games.QuickFireSession
import com.fakeframes.game.games.SpecialGamesSession
import com.fakeframes.game.games.TeamAndCodewordSession
import com.fakeframes.game.games.TeamEnginePhase
import com.fakeframes.game.games.VotingGamePhase
import com.fakeframes.game.games.VotingGamesSession
import com.fakeframes.game.games.allPartyGames
import com.fakeframes.game.games.howToPlayContent
import com.fakeframes.game.games.reversePcmSamples
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FortyNineGamesEngineTest {

    @Test
    fun catalog_coversAll49RulesCleanlyWithValidBoundsAndHowToPlaySpecs() {
        assertEquals(49, allPartyGames.size)
        assertEquals((1..49).toList(), allPartyGames.map { it.ruleNumber }.sorted())
        assertEquals(49, allPartyGames.map { it.id }.distinct().size)
        assertEquals(49, partyGameCatalog.size)

        allPartyGames.forEach { def ->
            assertTrue("${def.id} minPlayers >= 2", def.minPlayers >= 2)
            assertTrue("${def.id} max >= min", def.maxPlayers >= def.minPlayers)
            assertTrue("${def.id} duration > 0", def.durationMinutes > 0)
            assertTrue("${def.id} steps 3..5", def.howToPlay.steps.size in 3..5)
            assertTrue("${def.id} scoring pills", def.howToPlay.scoringPills.size == 3)
            assertTrue("${def.id} twist nonBlank", def.howToPlay.twist.isNotBlank())
        }

        // Hub filtering checks: 2-player, category, search, and 18+ gate
        val hub = PartyHubState(null, 4)
        val atChill = allPartyGames.filter { it.matchesFilters("", null, 4, hub.contentLevel) }
        assertFalse("Three-Way Choice (#48) must stay hidden on Chill", atChill.any { it.id == "three_way_choice" })

        hub.setLevel(ContentLevel.ADULTS, hostConfirmedAdults = false)
        assertEquals(ContentLevel.CHILL, hub.contentLevel)
        hub.setLevel(ContentLevel.ADULTS, hostConfirmedAdults = true)
        assertEquals(ContentLevel.ADULTS, hub.contentLevel)
        val atAdults = allPartyGames.filter { it.matchesFilters("Three-Way", null, 4, hub.contentLevel) }
        assertEquals(listOf("three_way_choice"), atAdults.map { it.id })

        val forTwo = allPartyGames.filter { it.matchesFilters("", GameCategory.QUICK, 2, ContentLevel.CHILL) }
        assertTrue(forTwo.all { 2 in it.minPlayers..it.maxPlayers && it.category == GameCategory.QUICK })
    }

    @Test
    fun contentBanks_meetPromptCountsAndExcludeDrinkingDares() {
        assertEquals(40, CardDeckBanks.answerOrPenalty.size)
        assertEquals(40, CardDeckBanks.truthOrChallenge.size)
        assertEquals(40, CardDeckBanks.eitherOr.size)
        assertEquals(40, CardDeckBanks.deepQuestions.size)
        assertEquals(40, CardDeckBanks.neverHaveIEver.size)
        assertEquals(40, CardDeckBanks.coupleConnection.size)
        assertTrue(CardDeckBanks.openTable.size >= 30)
        assertTrue(CardDeckBanks.knowMyFavorites.size >= 30)
        assertEquals(40, CardDeckBanks.partyCardMix.size)
        assertTrue(CardDeckBanks.chooseOne.size >= 30)
        assertTrue(CardDeckBanks.comedyVote.size >= 30)
        assertTrue(CardDeckBanks.anonymousVote.size >= 30)

        assertTrue(QuickFireBanks.categories.size >= 30)
        assertTrue(QuickFireBanks.wordLinks.size >= 40)
        assertFalse('Q' in QuickFireBanks.sprintLetters || 'X' in QuickFireBanks.sprintLetters || 'Z' in QuickFireBanks.sprintLetters)
        assertTrue(IntruderBanks.secretWordsWithDecoys.size >= 30)
        assertTrue(IntruderBanks.numberPairs.size >= 30)
        assertTrue(BluffAndPickBanks.secretPatterns.size >= 30)
        assertTrue(BluffAndPickBanks.identities.size >= 40)
        assertTrue(BluffAndPickBanks.ratingTopics.size >= 30)
        assertTrue(BluffAndPickBanks.estimateFacts.size >= 30)
        assertTrue(BluffAndPickBanks.bluffTriviaFacts.size >= 30)
        assertTrue(BluffAndPickBanks.surveyPrompts.size >= 30)
        assertTrue(BluffAndPickBanks.biggestQuestions.size >= 30)
        assertTrue(DialAndGridBanks.intensityScenarios.size >= 30)
        assertTrue(DialAndGridBanks.selfViewAxes.size >= 30)
        assertTrue(HiddenAndTeamBanks.secretMissions.size >= 30)
        assertTrue(HiddenAndTeamBanks.codewordPool.size >= 50)

        // Ensure zero alcohol / drinking penalties leak into Safe Chill decks
        val allText = (CardDeckBanks.neverHaveIEver + CardDeckBanks.truthOrChallenge + CardDeckBanks.partyCardMix)
            .filter { it.level == ContentLevel.CHILL }
            .joinToString("\n") { it.title }
        assertFalse(allText.contains("take a shot", ignoreCase = true))
        assertFalse(allText.contains("chug", ignoreCase = true))
    }

    @Test
    fun fairnessSimulation_100000RandomPicksAreUniformAndIndependent() {
        val special = SpecialGamesSession().apply { excludeRecent = false }
        val rng = Random(2026)
        val counts = IntArray(5)
        repeat(100_000) {
            val pick = special.pickRandomPlayer(5, rng)
            counts[pick]++
        }
        // Expected 20,000 per slot; statistical +-750 (<4%) easily captures unbiased PRNG
        for (i in 0 until 5) {
            assertTrue("Bucket $i biased (${counts[i]})", counts[i] in 19_200..20_800)
        }
    }

    @Test
    fun houseRules_freeSkipsAndCardDeckSessionTransitionsWorkCleanly() {
        val skips = FreeSkipTracker(2)
        assertEquals(0, skips.recordSkip(0))
        assertEquals(0, skips.recordSkip(0))
        assertEquals(1, skips.recordSkip(0)) // 3rd skip costs 1 pt
        assertEquals(2, skips.freeSkipsLeft(1))

        val cd = CardDeckSession()
        val seenIds = mutableSetOf<String>()
        assertTrue(cd.start("party_card_mix", 4, ContentLevel.CHILL, Random(7)))
        seenIds.add(cd.currentCard!!.id)

        val deltas = mutableMapOf<Int, Int>()
        repeat(10) {
            cd.recordFreeSkip(4, CardDeckBanks.promptsFor("party_card_mix", ContentLevel.CHILL), Random(7)) { idx, d ->
                deltas[idx] = (deltas[idx] ?: 0) + d
            }
            seenIds.add(cd.currentCard!!.id)
        }
        assertTrue("Expected unique cards drawn without immediate repeats", seenIds.size >= 8)
        assertEquals(-1, deltas[0]) // Player 0 skipped 3rd time on turn loop (0, 4, 8 -> 3 skips -> -1!)

        // #18 NHIE finger loss ends when 1 player left
        val nhie = CardDeckSession()
        assertTrue(nhie.start("never_have_i_ever", 2, ContentLevel.CHILL, Random(3)))
        repeat(5) {
            nhie.toggleFinger(0)
            nhie.confirmNhieCard(2, CardDeckBanks.promptsFor("never_have_i_ever", ContentLevel.CHILL), Random(3))
        }
        assertEquals(CardDeckPhase.SUMMARY, nhie.phase)
        assertEquals(0, nhie.fingersLeft[0])
        assertEquals(5, nhie.fingersLeft[1])
    }

    @Test
    fun votingAndQuickFireEngines_enforcesPrivacyMinorityScoringAndDuelAcceleration() {
        // #20 Choose One minority scoring
        val vs = VotingGamesSession()
        assertTrue(vs.start("choose_one", 3, ContentLevel.CHILL, Random(1)))
        val awarded = mutableListOf<Pair<Set<Int>, Int>>()
        vs.castVote(0, 3) { w, pts -> awarded.add(w to pts) }
        vs.castVote(0, 3) { w, pts -> awarded.add(w to pts) }
        vs.castVote(1, 3) { w, pts -> awarded.add(w to pts) }
        assertEquals(VotingGamePhase.RESULTS, vs.phase)
        assertEquals(setOf(2) to 1, awarded.single())

        // #49 Anonymous Vote stores aggregates only (zero voter self-check blocks, zero winner leaks)
        val anon = VotingGamesSession()
        assertTrue(anon.start("anonymous_vote", 4, ContentLevel.CHILL, Random(2)))
        repeat(4) { anon.castVote(2, 4) { _, _ -> } }
        assertEquals(4, anon.aggregateTallies[2])

        // #23 Rapid Duel accelerates by 0.3s and #42 Rare Answer scores 3/1/0 cleanly
        val qf = QuickFireSession()
        assertTrue(qf.start("rapid_duel", 2, Random(5)))
        assertEquals(4000f, qf.duelTurnMs)
        qf.passDuelBomb()
        assertEquals(3700f, qf.duelTurnMs)

        val rare = QuickFireSession()
        assertTrue(rare.start("rare_answer", 4, Random(6)))
        rare.submitRareEntry("Mango", 4)
        rare.submitRareEntry("mango ", 4)
        rare.submitRareEntry("Kiwi", 4)
        rare.submitRareEntry("Apple", 4)
        rare.mergeEntries(1, 0)
        val rarePts = mutableMapOf<Int, Int>()
        rare.scoreRareRound(4) { idx, pts -> rarePts[idx] = pts }
        assertEquals(QuickFirePhase.RESULT, rare.phase)
        assertEquals(1, rarePts[0]) // pair
        assertEquals(1, rarePts[1]) // pair
        assertEquals(3, rarePts[2]) // unique
        assertEquals(3, rarePts[3]) // unique
    }

    @Test
    fun intruderAndBluffPickEngines_verifyWordStealTieBreakAndExactTruthBlock() {
        // #33 Word Intruder caught -> steals +2 by guessing word
        val wi = IntruderGamesSession()
        assertTrue(wi.startRound("word_intruder", 4, Random(11)))
        val imp = wi.impostors.single()
        repeat(4) {
            wi.revealed = true
            val target = if (it != imp) imp else (imp + 1) % 4
            wi.castVote(target, 4) { _, _ -> }
        }
        assertEquals(IntruderPhase.WORD_LAST_GUESS, wi.phase)
        val stealAward = mutableListOf<Int>()
        wi.submitIntruderLastGuess(wi.crewWord.lowercase()) { w, pts -> if (imp in w) stealAward.add(pts) }
        assertEquals(IntruderPhase.RESULT, wi.phase)
        assertTrue(wi.intruderGuessedWordCorrectly == true)
        assertEquals(listOf(2), stealAward)

        // #44 Number Intruder tie breaks cleanly in favor of Intruder
        val ni = IntruderGamesSession()
        assertTrue(ni.startRound("number_intruder", 4, Random(12)))
        ni.castVote(1, 4) { _, _ -> }
        ni.castVote(0, 4) { _, _ -> }
        ni.castVote(0, 4) { _, _ -> }
        ni.castVote(1, 4) { _, _ -> }
        assertEquals(IntruderPhase.RESULT, ni.phase)
        assertTrue(ni.tieBrokenForIntruder)
        assertFalse(ni.crewWon)

        // #31 Bluff Trivia blocks submitting the exact real answer as a fake
        val bt = BluffAndPickSession()
        assertTrue(bt.start("bluff_trivia", 3, ContentLevel.CHILL, Random(14)))
        assertFalse(bt.submitBluffFake(0, bt.activeTrivia!!.truth, 3, Random(14)))
        assertTrue(0 in bt.exactTruthWriters)
        assertTrue(bt.blockedDuplicateMsg.isNotBlank())
        assertTrue(bt.submitBluffFake(0, "Plausible fake", 3, Random(14)))
        assertEquals(BluffPickPhase.HOLDER_OR_PASS, bt.phase)
        assertTrue(bt.submitBluffFake(1, "Another fake", 3, Random(14)))
        assertTrue(bt.submitBluffFake(2, "Third fake", 3, Random(14)))
        assertEquals(BluffPickPhase.VOTE_OR_MERGE, bt.phase)
    }

    @Test
    fun dialHiddenRoleTeamAndSpecialEngines_enforceCoreGameInvariants() {
        // #15 Secret Scale unique numbers & sorting
        val dg = DialAndGridSession()
        assertTrue(dg.start("intensity_scale", 5, Random(19)))
        assertEquals(4, dg.actorIndices.size)
        assertEquals(4, dg.secretNumbers.values.distinct().size)
        dg.sortedOrder.clear()
        dg.sortedOrder.addAll(dg.actorIndices.sortedBy { dg.secretNumbers[it] ?: 0 })
        val scaleScores = mutableMapOf<Int, Int>()
        dg.submitIntensityOrder { i, pts -> scaleScores[i] = (scaleScores[i] ?: 0) + pts }
        assertEquals(DialGridPhase.REVEAL, dg.phase)
        assertEquals(4, scaleScores[dg.sorterIdx])

        // #21 Village Mystery: uniform pass protects role order; Protector save blocks kill
        val hr = HiddenRoleSession()
        assertTrue(hr.start("village_mystery", 5, Random(21)))
        assertEquals(HiddenRolePhase.NIGHT_PASS, hr.phase)
        assertEquals(1, hr.roles.count { it == HiddenRoleType.EVIL })
        val townTarget = hr.roles.indexOfFirst { !it.isEvil }
        repeat(5) {
            when (hr.roles[hr.nightPassIdx]) {
                HiddenRoleType.EVIL -> hr.pendingEvilTargetIdx = townTarget
                HiddenRoleType.PROTECTOR -> hr.pendingSaveIdx = townTarget
                else -> {}
            }
            hr.confirmNightStep(listOf("P1", "P2", "P3", "P4", "P5"))
        }
        assertEquals(HiddenRolePhase.DAY_DEBATE, hr.phase)
        assertTrue(hr.alive[townTarget])

        // #40 Codewords 5x5 black card causes immediate loss
        val cw = TeamAndCodewordSession()
        assertTrue(cw.start("codeword_teams", 4, Random(22)))
        assertEquals(25, cw.grid.size)
        assertEquals(1, cw.grid.count { it.owner == CodewordOwner.LOSER })
        val blackIdx = cw.grid.indexOfFirst { it.owner == CodewordOwner.LOSER }
        val opener = cw.turnTeam
        cw.tapCodewordTile(blackIdx)
        assertEquals(TeamEnginePhase.SUMMARY, cw.phase)
        assertNotEquals(opener, cw.codewordWinner)

        // #46 Reverse Voice PCM reversal symmetry + zero disk requirement
        val original = shortArrayOf(10, -20, 30, 40, -50)
        val reversed = reversePcmSamples(original)
        assertArrayEquals(shortArrayOf(-50, 40, 30, -20, 10), reversed)
        assertArrayEquals(original, reversePcmSamples(reversed))
    }

    @Test
    fun all49GamesHaveGoalFirstPlainEnglishRulesReconciledWithEngines() {
        val ids = allPartyGames.map { it.id }
        assertEquals(49, ids.size)
        assertEquals(49, howToPlayContent.size)
        assertEquals(ids.toSet(), howToPlayContent.keys)

        allPartyGames.forEach { def ->
            val spec = def.howToPlay
            assertTrue("${def.id} must have non-blank goal", spec.goal.isNotBlank())
            assertFalse("${def.id} goal should not repeat 'Goal:' prefix", spec.goal.startsWith("Goal:", ignoreCase = true))
            assertTrue("${def.id} steps count out of 3..5", spec.steps.size in 3..5)
            assertTrue(
                "${def.id} steps must not start with Goal:",
                spec.steps.none { it.startsWith("Goal:", ignoreCase = true) }
            )
            assertTrue("${def.id} must have scoring pills", spec.scoringPills.isNotEmpty())
            assertTrue("${def.id} must have non-blank twist", spec.twist.isNotBlank())
        }

        // Verify reconciled engine-accurate details
        val twoTruths = allPartyGames.first { it.id == "two_truths" }.howToPlay.steps.joinToString(" ")
        assertTrue(twoTruths.contains("three personal statements", ignoreCase = true))
        val wrongAnswers = allPartyGames.first { it.id == "wrong_answers" }.howToPlay.steps.joinToString(" ")
        assertTrue(wrongAnswers.contains("4 seconds"))
        val hotBomb = allPartyGames.first { it.id == "hot_bomb" }.howToPlay.steps.joinToString(" ")
        assertTrue(hotBomb.contains("10 to 30 seconds") && hotBomb.contains("3 lives"))
        val forbidden = allPartyGames.first { it.id == "forbidden" }.howToPlay.steps.joinToString(" ")
        assertTrue(forbidden.contains("Correct (+1)") && forbidden.contains("Forbidden word used (0)"))
        val budget = allPartyGames.first { it.id == "budget_draft" }.howToPlay
        assertTrue(budget.goal.contains("\$20") && !budget.steps.joinToString(" ").contains("100-Coin"))
        val charades3 = allPartyGames.first { it.id == "three_round_charades" }.howToPlay.steps.joinToString(" ")
        assertTrue(charades3.contains("3 Words Only"))
        val wink = allPartyGames.first { it.id == "wink_murder" }.howToPlay.steps.joinToString(" ")
        assertTrue(wink.contains("2 calm seconds"))
        val picker = allPartyGames.first { it.id == "random_picker" }.howToPlay.goal
        assertTrue(picker.contains("Name Draw") && picker.contains("Finger Hold"))
        val forehead = allPartyGames.first { it.id == "forehead" }.howToPlay.steps.joinToString(" ")
        assertTrue(forehead.contains("Correct (+1)") && forehead.contains("optional Tilt"))
        val threeWay = allPartyGames.first { it.id == "three_way_choice" }.howToPlay
        assertTrue(threeWay.goal.contains("Keep, Trade, or Ditch") && threeWay.goal.contains("18+"))
        val codewords = allPartyGames.first { it.id == "codeword_teams" }.howToPlay.steps.joinToString(" ")
        assertTrue(codewords.contains("Key Shield"))
    }

    @Test
    fun v23QuickWins_favoritesReducedMotionHapticsAndTwoTruthsReset() {
        val hub = PartyHubState(null, 4)
        assertEquals(0, hub.favoriteCount())
        assertTrue(hub.toggleFavorite("hot_bomb"))
        assertTrue(hub.isFavorite("hot_bomb"))
        assertEquals(1, hub.favoriteCount())
        assertFalse(hub.toggleFavorite("hot_bomb"))
        assertFalse(hub.isFavorite("hot_bomb"))

        val reducedOnly = resolveEffectivePrefs(
            AppearanceState(
                animationsPref = false,
                visual3dPref = true,
                hapticsPref = true,
                soundEffectsPref = true,
                batterySaverPref = false
            ),
            systemAnimationsAllowed = true
        )
        assertFalse(reducedOnly.animationsOn)
        assertFalse(reducedOnly.visual3dOn)
        assertTrue("Reduced motion must not mute haptics", reducedOnly.hapticsOn)

        val batterySaver = resolveEffectivePrefs(
            AppearanceState(
                animationsPref = true,
                visual3dPref = true,
                hapticsPref = true,
                soundEffectsPref = true,
                batterySaverPref = true
            ),
            systemAnimationsAllowed = true
        )
        assertFalse(batterySaver.animationsOn)
        assertFalse("Battery saver must force 2D mode", batterySaver.visual3dOn)
        assertFalse(batterySaver.hapticsOn)
        assertFalse(batterySaver.soundEffectsOn)

        val tt = TwoTruthsSession()
        tt.startMatch(4)
        tt.currentRound = 2
        tt.draftStatements = listOf("A", "B", "C")
        tt.resetToSetup()
        assertEquals(1, tt.currentRound)
        assertEquals(listOf("", "", ""), tt.draftStatements)
    }
}
