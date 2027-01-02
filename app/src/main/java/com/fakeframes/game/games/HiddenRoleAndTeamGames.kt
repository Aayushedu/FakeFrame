package com.fakeframes.game.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fakeframes.game.CheckmarkIcon
import com.fakeframes.game.ConfettiOverlay
import com.fakeframes.game.EqualScoreboardGrid
import com.fakeframes.game.ExpressiveChip
import com.fakeframes.game.ExpressiveHeroCard
import com.fakeframes.game.ExpressivePrimaryButton
import com.fakeframes.game.ExpressiveSecondaryButton
import com.fakeframes.game.ExpressiveSwitchRow
import com.fakeframes.game.ExpressiveTextAction
import com.fakeframes.game.FakeFrameShapes
import com.fakeframes.game.GameState
import com.fakeframes.game.gl.FakeFrame3DProps
import com.fakeframes.game.gl.FakeFrame3DScene
import com.fakeframes.game.gl.FakeFrame3DStage
import com.fakeframes.game.HandoffPrivacyCard
import com.fakeframes.game.HapticEvent
import com.fakeframes.game.LifecycleTimerTicker
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalFeedback
import com.fakeframes.game.ModeHeaderActions
import com.fakeframes.game.PartyRoundTimer
import com.fakeframes.game.PinnedScreenScaffold
import com.fakeframes.game.PlayerAvatar
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.RoundTimerBar
import com.fakeframes.game.ScreenHeader
import com.fakeframes.game.SectionLabel
import com.fakeframes.game.Spacing
import kotlin.random.Random

object HiddenAndTeamBanks {
    // Harmless Citizen stealth tasks for #22 City Undercover (30 missions)
    val secretMissions: List<String> = listOf(
        "Casually say the word 'banana' naturally during Day discussion.",
        "Ask someone what snacks are left without grinning.",
        "Agree enthusiastically with whoever speaks third.",
        "Mention the weather casually once during your defense.",
        "Start one sentence with 'Honestly speaking...' calmly.",
        "Stretch both arms slowly while saying 'Hmm interesting...'",
        "Say the word 'cinema' naturally before voting begins.",
        "Give someone across the circle a quick polite thumbs-up.",
        "Repeat the last word of someone else's question calmly.",
        "Ask 'Wait—what did Night 1 prove?' politely once.",
        "Say 'plot twist!' at any point during Day debate.",
        "Look thoughtfully at the ceiling for 2 seconds when accused.",
        "Casually reference your favorite childhood cartoon once.",
        "Name any fruit naturally while defending yourself.",
        "Check an imaginary watch once cleanly.",
        "Compliment another player's poker face before votes.",
        "Say 'that tracks' after someone gives their alibi.",
        "Ask someone 'Did anyone hear the phone pass fast?'",
        "Mention popcorn or coffee casually.",
        "Tap your knee rhythmically twice when speaking.",
        "Use a fictional detective's name (e.g. 'Sherlock') calmly.",
        "End your defense by saying 'And that's my story.'",
        "Use the phrase 'purely hypothetical' once.",
        "Ask the room for everyone's favorite season calmly.",
        "Say 'unbelievable!' playfully once.",
        "Point toward the door while guessing loudly.",
        "Count three fingers while making your case.",
        "Ask 'Are we confident?' before the final vote.",
        "Say 'zero evidence' with calm lawyer energy.",
        "Refer to this room once as 'the council'."
    )

    // 40 words for #11 Team Performance fallback pool
    val performanceWords: List<String> = listOf(
        "Popcorn", "Volcano", "Airplane", "Telescope", "Rainbow", "Rollercoaster",
        "Espresso", "Detective", "Penguin", "Traffic Jam", "Karaoke", "Moonwalk",
        "Submarine", "Fireworks", "Ice Cream", "Umbrella", "Pillow Fight", "Campfire",
        "Lighthouse", "Basketball", "Chameleon", "Alarm Clock", "Skateboard", "Pancakes",
        "Headphones", "Spaceship", "Snowman", "Pizza Delivery", "Treasure Map", "Haircut",
        "Waterfall", "Supermarket", "Toothbrush", "Magic Trick", "Backpack", "Origami",
        "Orchestra", "Trampoline", "Sunscreen", "Birthday Cake"
    )

    // 60 crisp short words (4-8 chars) for #40 Codeword Teams 5x5 grid
    val codewordPool: List<String> = listOf(
        "Ocean", "Piano", "Tiger", "Laser", "Castle", "Pirate", "Rocket", "Robot", "Moon", "Clock",
        "Bridge", "Ghost", "Spy", "Pizza", "Cloud", "Mirror", "Dragon", "Queen", "Anchor", "Sword",
        "Candle", "Whale", "Planet", "Camera", "Jungle", "Lemon", "Falcon", "Train", "Shadow", "Coral",
        "Compass", "Marble", "Frost", "Phoenix", "Harbor", "Magnet", "Crown", "Spark", "Velvet", "Island",
        "Lantern", "Canyon", "Comet", "Tunnel", "Feather", "Diamond", "Thunder", "Canvas", "Breeze", "Orbit",
        "Signal", "Guitar", "Desert", "Hammer", "Trophy", "Citrus", "Pearl", "Summit", "Beacon", "Forest"
    )
}

// =====================================================================
// 1. HIDDEN ROLE ENGINE (#21 Village Mystery, #22 City Undercover)
// =====================================================================

enum class HiddenRoleType(val villageTitle: String, val cityTitle: String, val isEvil: Boolean) {
    EVIL("Wolf", "Spy", true),
    INVESTIGATOR("Seer", "Detective", false),
    PROTECTOR("Healer", "Bodyguard", false),
    TOWN("Villager", "Citizen", false)
}

enum class HiddenRolePhase { SETUP, NIGHT_PASS, DAY_DEBATE, DAY_VOTE, WIN_RESULT }

class HiddenRoleSession {
    var activeGameId by mutableStateOf("village_mystery")
    var phase by mutableStateOf(HiddenRolePhase.SETUP)
    var nightNumber by mutableIntStateOf(1)
    var fogNightTwist by mutableStateOf(false) // hides Seer inspection until dawn
    var secretMissionsEnabled by mutableStateOf(true) // #22 Citizen +1 bonus

    val roles = mutableStateListOf<HiddenRoleType>()
    val alive = mutableStateListOf<Boolean>()
    val citizenMissions = mutableStateMapOf<Int, String>()
    val completedMissionPlayers = mutableStateListOf<Int>()

    var nightPassIdx by mutableIntStateOf(0)
    var nightCardOpen by mutableStateOf(false)
    var pendingEvilTargetIdx by mutableIntStateOf(-1)
    var pendingSaveIdx by mutableIntStateOf(-1)
    var pendingCheckTargetIdx by mutableIntStateOf(-1)
    var deferredSeerLog by mutableStateOf("")
    var morningAnnouncement by mutableStateOf("")

    var voteIdx by mutableIntStateOf(0)
    val dayVotes = mutableStateMapOf<Int, Int>()
    var dayRevoteActive by mutableStateOf(false)
    var winnerSide by mutableStateOf("") // "Good" | "Evil"
    val dayTimer = PartyRoundTimer(180)

    fun configureFor(gameId: String) {
        if (activeGameId != gameId || phase == HiddenRolePhase.SETUP) {
            activeGameId = gameId
            secretMissionsEnabled = gameId == "city_undercover"
            resetMatch()
        }
    }

    fun resetMatch() {
        phase = HiddenRolePhase.SETUP
        nightNumber = 1
        roles.clear()
        alive.clear()
        citizenMissions.clear()
        completedMissionPlayers.clear()
        nightPassIdx = 0
        nightCardOpen = false
        pendingEvilTargetIdx = -1
        pendingSaveIdx = -1
        pendingCheckTargetIdx = -1
        deferredSeerLog = ""
        morningAnnouncement = ""
        voteIdx = 0
        dayVotes.clear()
        dayRevoteActive = false
        winnerSide = ""
        dayTimer.stop()
    }

    fun start(gameId: String, playerCount: Int, rng: Random = partySecureRng): Boolean {
        val minP = if (gameId == "city_undercover") 6 else 5
        if (playerCount < minP) return false
        configureFor(gameId)

        val evilCount = (playerCount / 4).coerceAtLeast(1)
        val hasInv = playerCount >= 5
        val hasProt = playerCount >= 5
        val townCount = (playerCount - evilCount - (if (hasInv) 1 else 0) - (if (hasProt) 1 else 0)).coerceAtLeast(1)
        val dealt = buildList {
            repeat(evilCount) { add(HiddenRoleType.EVIL) }
            if (hasInv) add(HiddenRoleType.INVESTIGATOR)
            if (hasProt) add(HiddenRoleType.PROTECTOR)
            repeat(townCount) { add(HiddenRoleType.TOWN) }
        }.shuffled(rng)

        roles.clear()
        roles.addAll(dealt)
        alive.clear()
        repeat(playerCount) { alive.add(true) }

        if (gameId == "city_undercover" && secretMissionsEnabled) {
            val shuffledMissions = HiddenAndTeamBanks.secretMissions.shuffled(rng)
            roles.forEachIndexed { idx, r ->
                if (r == HiddenRoleType.TOWN) {
                    citizenMissions[idx] = shuffledMissions[idx % shuffledMissions.size]
                }
            }
        }
        beginNight()
        return true
    }

    private fun beginNight() {
        nightPassIdx = alive.indexOfFirst { it }.coerceAtLeast(0)
        nightCardOpen = false
        pendingEvilTargetIdx = -1
        pendingSaveIdx = -1
        pendingCheckTargetIdx = -1
        deferredSeerLog = ""
        phase = HiddenRolePhase.NIGHT_PASS
    }

    fun roleTitle(r: HiddenRoleType): String =
        if (activeGameId == "village_mystery") r.villageTitle else r.cityTitle

    fun confirmNightStep(playerNames: List<String>) {
        nightCardOpen = false
        val nextAlive = (nightPassIdx + 1 until alive.size).firstOrNull { alive[it] }
        if (nextAlive != null) {
            nightPassIdx = nextAlive
        } else {
            // Resolve Night cleanly!
            val target = pendingEvilTargetIdx
            val saved = target >= 0 && target == pendingSaveIdx
            morningAnnouncement = when {
                target < 0 -> "Night $nightNumber ended calmly — nobody fell."
                saved -> "Someone was targeted, but the ${roleTitle(HiddenRoleType.PROTECTOR)} saved them! Zero losses."
                else -> {
                    alive[target] = false
                    "${playerNames.getOrNull(target) ?: "Someone"} was removed overnight!"
                }
            }
            if (deferredSeerLog.isNotBlank()) {
                morningAnnouncement += "\n$deferredSeerLog"
            }
            if (!checkWinCondition()) {
                dayVotes.clear()
                dayRevoteActive = false
                dayTimer.start(180)
                phase = HiddenRolePhase.DAY_DEBATE
            }
        }
    }

    fun startDayVote() {
        dayTimer.pause(false)
        dayVotes.clear()
        voteIdx = alive.indexOfFirst { it }.coerceAtLeast(0)
        phase = HiddenRolePhase.DAY_VOTE
    }

    fun castDayVote(targetIdx: Int, playerNames: List<String>) {
        if (targetIdx !in alive.indices || !alive[targetIdx]) return
        dayVotes[voteIdx] = targetIdx
        val nextAlive = (voteIdx + 1 until alive.size).firstOrNull { alive[it] }
        if (nextAlive != null) {
            voteIdx = nextAlive
        } else {
            val counts = dayVotes.values.groupingBy { it }.eachCount()
            val top = counts.values.maxOrNull() ?: 0
            val tied = counts.filterValues { it == top }.keys
            if (tied.size > 1 && !dayRevoteActive && activeGameId == "city_undercover") {
                // Rule #22: City Undercover revotes once on tie
                dayRevoteActive = true
                dayVotes.clear()
                voteIdx = alive.indexOfFirst { it }.coerceAtLeast(0)
                morningAnnouncement = "Vote tied! One quick tie-breaker revote."
                return
            }
            if (tied.size == 1) {
                val removed = tied.first()
                alive[removed] = false
                morningAnnouncement = "${playerNames.getOrNull(removed) ?: "Suspect"} was voted out (${roleTitle(roles[removed])})."
            } else {
                morningAnnouncement = "Tie held — nobody was removed today."
            }
            if (!checkWinCondition()) {
                nightNumber++
                beginNight()
            }
        }
    }

    fun toggleMissionCompleted(idx: Int) {
        if (idx in completedMissionPlayers) completedMissionPlayers.remove(idx)
        else completedMissionPlayers.add(idx)
    }

    fun awardEndGameScores(onScore: (Set<Int>, Int) -> Unit) {
        val goodWon = winnerSide == "Good"
        val sideWinners = roles.indices.filter { roles[it].isEvil != goodWon }.toSet()
        onScore(sideWinners, 1)
        if (completedMissionPlayers.isNotEmpty()) {
            onScore(completedMissionPlayers.toSet(), 1)
        }
    }

    private fun checkWinCondition(): Boolean {
        val evilAlive = roles.indices.count { alive[it] && roles[it].isEvil }
        val goodAlive = roles.indices.count { alive[it] && !roles[it].isEvil }
        return when {
            evilAlive == 0 -> {
                winnerSide = "Good"
                dayTimer.stop()
                phase = HiddenRolePhase.WIN_RESULT
                true
            }
            evilAlive >= goodAlive -> {
                winnerSide = "Evil"
                dayTimer.stop()
                phase = HiddenRolePhase.WIN_RESULT
                true
            }
            else -> false
        }
    }
}

// =====================================================================
// 2. TEAM & CODEWORD ENGINE (#11 Team Performance, #25 Three-Round, #40 Codewords)
// =====================================================================

enum class PerfMethod(val label: String) {
    SPEAK("Speak (no word)"),
    DRAW("Draw on pad"),
    MIME("Silent Mime"),
    HUM("Hum / Sound"),
    THREE_WORDS("3 Words Only")
}

enum class TeamEnginePhase { SETUP, PREP_POOL, PLAY, CODEWORD_BOARD, SUMMARY }

enum class CodewordOwner { SKY, CORAL, NEUTRAL, LOSER }

data class CodewordCell(val word: String, val owner: CodewordOwner, var revealed: Boolean = false)

class TeamAndCodewordSession {
    var activeGameId by mutableStateOf("team_performance")
    var phase by mutableStateOf(TeamEnginePhase.SETUP)

    // #11 Team Performance & #25 Three-Round Charades
    var teamCount by mutableIntStateOf(2)
    val teamScores = mutableStateMapOf<Int, Int>()
    var activeTeamIdx by mutableIntStateOf(0)
    var mixUpEnabled by mutableStateOf(false) // #11 swaps method halfway through 45s
    var currentMethod by mutableStateOf(PerfMethod.SPEAK)
    var currentWord by mutableStateOf("Popcorn")
    var turnPassesUsed by mutableIntStateOf(0)
    val timer = PartyRoundTimer(45)

    // Draw pad strokes for Draw method
    val drawPaths = mutableStateListOf<List<Pair<Float, Float>>>()

    // #25 Custom word pool (player-entered 3 words each)
    var customEntryPlayerIdx by mutableIntStateOf(0)
    val poolWords = mutableStateListOf<String>()
    val remainingPool = mutableStateListOf<String>()
    var escalationStage by mutableIntStateOf(1) // 1=Speak, 2=Mime, 3=One Word

    // #40 Codewords 5x5
    val grid = mutableStateListOf<CodewordCell>()
    var turnTeam by mutableStateOf(CodewordOwner.SKY)
    var spymasterKeyOpen by mutableStateOf(false)
    var currentClueWord by mutableStateOf("")
    var currentClueCount by mutableIntStateOf(1)
    var guessesMadeThisTurn by mutableIntStateOf(0)
    var codewordWinner by mutableStateOf<CodewordOwner?>(null)

    fun configureFor(gameId: String) {
        if (activeGameId != gameId || phase == TeamEnginePhase.SETUP) {
            activeGameId = gameId
            resetMatch()
        }
    }

    fun resetMatch() {
        phase = TeamEnginePhase.SETUP
        teamScores.clear()
        activeTeamIdx = 0
        turnPassesUsed = 0
        drawPaths.clear()
        poolWords.clear()
        remainingPool.clear()
        customEntryPlayerIdx = 0
        escalationStage = 1
        grid.clear()
        spymasterKeyOpen = false
        currentClueWord = ""
        currentClueCount = 1
        guessesMadeThisTurn = 0
        codewordWinner = null
        timer.stop()
    }

    fun start(gameId: String, playerCount: Int, rng: Random = partySecureRng): Boolean {
        if (playerCount < 4) return false
        configureFor(gameId)
        teamScores.clear()
        repeat(teamCount) { teamScores[it] = 0 }
        activeTeamIdx = 0

        return when (gameId) {
            "three_round_charades" -> {
                poolWords.clear()
                remainingPool.clear()
                customEntryPlayerIdx = 0
                escalationStage = 1
                phase = TeamEnginePhase.PREP_POOL
                true
            }
            "codeword_teams" -> {
                setupCodewordBoard(rng)
                true
            }
            else -> {
                remainingPool.clear()
                remainingPool.addAll(HiddenAndTeamBanks.performanceWords.shuffled(rng))
                beginPerfTurn(rng)
                true
            }
        }
    }

    fun submitPlayerThreeWords(words: List<String>, playerCount: Int, rng: Random = partySecureRng) {
        words.map { it.trim() }.filter { it.isNotEmpty() }.forEach { poolWords.add(it) }
        if (customEntryPlayerIdx + 1 >= playerCount) {
            if (poolWords.isEmpty()) poolWords.addAll(HiddenAndTeamBanks.performanceWords.take(12))
            remainingPool.clear()
            remainingPool.addAll(poolWords.shuffled(rng))
            escalationStage = 1
            beginPerfTurn(rng)
        } else {
            customEntryPlayerIdx++
        }
    }

    fun beginPerfTurn(rng: Random = partySecureRng) {
        drawPaths.clear()
        turnPassesUsed = 0
        currentMethod = if (activeGameId == "three_round_charades") {
            when (escalationStage) {
                1 -> PerfMethod.SPEAK
                2 -> PerfMethod.MIME
                else -> PerfMethod.THREE_WORDS
            }
        } else {
            PerfMethod.entries[rng.nextInt(PerfMethod.entries.size)]
        }
        drawNextWord(rng)
        timer.start(45)
        phase = TeamEnginePhase.PLAY
    }

    fun drawNextWord(rng: Random = partySecureRng) {
        drawPaths.clear()
        if (remainingPool.isEmpty()) {
            if (activeGameId == "three_round_charades" && escalationStage < 3) {
                escalationStage++
                remainingPool.addAll(poolWords.shuffled(rng))
            } else if (activeGameId == "team_performance") {
                remainingPool.addAll(HiddenAndTeamBanks.performanceWords.shuffled(rng))
            } else {
                timer.stop()
                phase = TeamEnginePhase.SUMMARY
                return
            }
        }
        currentWord = remainingPool.removeAt(0)
    }

    fun markTeamGuess(rng: Random = partySecureRng) {
        teamScores[activeTeamIdx] = (teamScores[activeTeamIdx] ?: 0) + 1
        drawNextWord(rng)
    }

    fun markOnePass(rng: Random = partySecureRng): Boolean {
        if (turnPassesUsed >= 1) return false
        turnPassesUsed++
        drawNextWord(rng)
        return true
    }

    fun setupCodewordBoard(rng: Random = partySecureRng) {
        val chosenWords = HiddenAndTeamBanks.codewordPool.shuffled(rng).take(25)
        val firstIsSky = rng.nextBoolean()
        turnTeam = if (firstIsSky) CodewordOwner.SKY else CodewordOwner.CORAL
        val owners = buildList {
            repeat(if (firstIsSky) 9 else 8) { add(CodewordOwner.SKY) }
            repeat(if (firstIsSky) 8 else 9) { add(CodewordOwner.CORAL) }
            repeat(7) { add(CodewordOwner.NEUTRAL) }
            add(CodewordOwner.LOSER)
        }.shuffled(rng)
        grid.clear()
        chosenWords.forEachIndexed { idx, w -> grid.add(CodewordCell(w, owners[idx], false)) }
        spymasterKeyOpen = false
        currentClueWord = ""
        currentClueCount = 1
        guessesMadeThisTurn = 0
        codewordWinner = null
        phase = TeamEnginePhase.CODEWORD_BOARD
    }

    fun tapCodewordTile(idx: Int) {
        val cell = grid.getOrNull(idx) ?: return
        if (cell.revealed || codewordWinner != null) return
        grid[idx] = cell.copy(revealed = true)
        guessesMadeThisTurn++

        val skyRem = grid.count { it.owner == CodewordOwner.SKY && !it.revealed }
        val coralRem = grid.count { it.owner == CodewordOwner.CORAL && !it.revealed }
        when {
            cell.owner == CodewordOwner.LOSER -> {
                codewordWinner = if (turnTeam == CodewordOwner.SKY) CodewordOwner.CORAL else CodewordOwner.SKY
                phase = TeamEnginePhase.SUMMARY
            }
            skyRem == 0 -> {
                codewordWinner = CodewordOwner.SKY
                phase = TeamEnginePhase.SUMMARY
            }
            coralRem == 0 -> {
                codewordWinner = CodewordOwner.CORAL
                phase = TeamEnginePhase.SUMMARY
            }
            cell.owner != turnTeam || guessesMadeThisTurn > currentClueCount -> {
                endCodewordTurn()
            }
        }
    }

    fun endCodewordTurn() {
        turnTeam = if (turnTeam == CodewordOwner.SKY) CodewordOwner.CORAL else CodewordOwner.SKY
        guessesMadeThisTurn = 0
        currentClueWord = ""
    }
}

// =====================================================================
// COMPOSE SCREENS FOR BATCH 5 (#21, #22, #11, #25, #40)
// =====================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HiddenRoleGameScreen(
    gameId: String,
    s: GameState,
    session: HiddenRoleSession,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val def = remember(gameId) { findGameDefinition(gameId) ?: allPartyGames.first() }
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val validPlayers = s.hasValidPlayers(def.minPlayers)

    if (session.phase == HiddenRolePhase.DAY_DEBATE) {
        LifecycleTimerTicker(timer = session.dayTimer, feedback = feedback) {}
    }

    PinnedScreenScaffold(fillMaxViewport = session.phase in setOf(HiddenRolePhase.DAY_DEBATE, HiddenRolePhase.WIN_RESULT)) {
        ScreenHeader(
            title = def.title,
            backDescription = "Back",
            isClose = session.phase !in setOf(HiddenRolePhase.SETUP, HiddenRolePhase.WIN_RESULT),
            onBack = {
                if (session.phase !in setOf(HiddenRolePhase.SETUP, HiddenRolePhase.WIN_RESULT)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            HiddenRolePhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.pink, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("HIDDEN ROLES · MINIMUM ${def.minPlayers} PLAYERS", color = p.dangerText)
                        Text(def.oneLiner, style = MaterialTheme.typography.bodyMedium, color = p.text)
                    }
                }
                ExpressiveSwitchRow(
                    title = "Fog Night (Delayed Investigator clue)",
                    subtitle = "Results wait cleanly until dawn",
                    checked = session.fogNightTwist,
                    animationsOn = animationsOn,
                    onCheckedChange = { session.fogNightTwist = it }
                )
                if (gameId == "city_undercover") {
                    ExpressiveSwitchRow(
                        title = "Secret Citizen Missions (+1 pt)",
                        subtitle = "Citizens get harmless funny tasks to sneak in",
                        checked = session.secretMissionsEnabled,
                        animationsOn = animationsOn,
                        onCheckedChange = { session.secretMissionsEnabled = it }
                    )
                }
                ExpressivePrimaryButton(
                    label = "Deal ${def.title}",
                    containerColor = p.pink,
                    contentColor = p.onPink,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.start(gameId, s.playerSlots.size, partySecureRng) }
                )
            }

            HiddenRolePhase.NIGHT_PASS -> {
                val active = s.playerSlots.getOrElse(session.nightPassIdx) { PlayerSlot(1, "Player") }
                val role = session.roles.getOrElse(session.nightPassIdx) { HiddenRoleType.TOWN }

                NightMoonHeader(
                    title = "Night ${session.nightNumber}",
                    subtitle = "Everyone passes cleanly so active powers stay completely private.",
                    animationsOn = animationsOn
                )

                if (!session.nightCardOpen) {
                    HandoffPrivacyCard(
                        badgeLabel = "NIGHT ${session.nightNumber} ACTION",
                        recipientName = active.name,
                        subtitle = "Shield screen before tapping Ready.",
                        ctaLabel = "View my Night screen",
                        accentColor = p.pink,
                        onAccentColor = p.onPink,
                        animationsOn = animationsOn,
                        onReveal = {
                            feedback?.trigger(HapticEvent.CARD_FLIP)
                            session.nightCardOpen = true
                        }
                    )
                } else {
                    Surface(shape = FakeFrameShapes.card, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            Surface(shape = FakeFrameShapes.pill, color = if (role.isEvil) p.coral else p.mint) {
                                Text(
                                    text = "${active.name} · ${session.roleTitle(role)}",
                                    color = if (role.isEvil) p.onCoral else p.onMint,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = 4.dp)
                                )
                            }
                            when (role) {
                                HiddenRoleType.EVIL -> {
                                    Text("Choose tonight's target silently:", color = p.text, style = MaterialTheme.typography.titleMedium)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        s.playerSlots.forEachIndexed { idx, slot ->
                                            if (session.alive[idx] && !session.roles[idx].isEvil) {
                                                ExpressiveChip(
                                                    label = slot.name,
                                                    selected = session.pendingEvilTargetIdx == idx,
                                                    selectedColor = p.coral,
                                                    selectedContentColor = p.onCoral,
                                                    animationsOn = animationsOn,
                                                    onClick = { session.pendingEvilTargetIdx = idx }
                                                )
                                            }
                                        }
                                    }
                                }
                                HiddenRoleType.PROTECTOR -> {
                                    Text("Pick one player to protect tonight:", color = p.text, style = MaterialTheme.typography.titleMedium)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        s.playerSlots.forEachIndexed { idx, slot ->
                                            if (session.alive[idx]) {
                                                ExpressiveChip(
                                                    label = slot.name,
                                                    selected = session.pendingSaveIdx == idx,
                                                    selectedColor = p.mint,
                                                    selectedContentColor = p.onMint,
                                                    animationsOn = animationsOn,
                                                    onClick = { session.pendingSaveIdx = idx }
                                                )
                                            }
                                        }
                                    }
                                }
                                HiddenRoleType.INVESTIGATOR -> {
                                    Text("Inspect one player's allegiance:", color = p.text, style = MaterialTheme.typography.titleMedium)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                        s.playerSlots.forEachIndexed { idx, slot ->
                                            if (session.alive[idx] && idx != session.nightPassIdx) {
                                                ExpressiveChip(
                                                    label = slot.name,
                                                    selected = session.pendingCheckTargetIdx == idx,
                                                    selectedColor = p.lemon,
                                                    selectedContentColor = p.onLemon,
                                                    animationsOn = animationsOn,
                                                    onClick = {
                                                        session.pendingCheckTargetIdx = idx
                                                        val suspectEvil = session.roles[idx].isEvil
                                                        if (session.fogNightTwist) {
                                                            session.deferredSeerLog = "${session.roleTitle(HiddenRoleType.INVESTIGATOR)} checked ${slot.name}: ${if (suspectEvil) "Suspicious!" else "Clear."}"
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    val checked = session.pendingCheckTargetIdx
                                    if (checked >= 0 && !session.fogNightTwist) {
                                        val isBad = session.roles[checked].isEvil
                                        Text(
                                            text = "${s.playerSlots[checked].name} reads: ${if (isBad) "Suspicious (${session.roleTitle(HiddenRoleType.EVIL)})!" else "Innocent"}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isBad) p.dangerText else p.successText
                                        )
                                    } else if (checked >= 0) {
                                        Text("Fog Night: Inspection locked — result announces at dawn!", style = MaterialTheme.typography.bodySmall, color = p.accentText)
                                    }
                                }
                                HiddenRoleType.TOWN -> {
                                    Text("Keep a calm poker face while pretending to tap thoughtfully.", color = p.text, style = MaterialTheme.typography.bodyLarge)
                                    val mission = session.citizenMissions[session.nightPassIdx]
                                    if (!mission.isNullOrBlank()) {
                                        Surface(shape = FakeFrameShapes.medium, color = p.lemon) {
                                            Text("Secret Mission (+1 bonus): $mission", color = p.onLemon, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(Spacing.md))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    ExpressivePrimaryButton(
                        label = "Confirm & pass phone",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = { session.confirmNightStep(s.playerNames()) }
                    )
                }
            }

            HiddenRolePhase.DAY_DEBATE -> {
                RoundTimerBar(timer = session.dayTimer, animationsOn = animationsOn, feedback = feedback)
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.surfaceHighest, blobColor = p.lemon, animationsOn = animationsOn) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.xl),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        FakeFrame3DStage(
                            props = FakeFrame3DProps(
                                scene = FakeFrame3DScene.COIN,
                                primaryBool = true,
                                actionTick = session.nightNumber
                            ),
                            interactiveDrag = false,
                            showToggle = false,
                            modifier = Modifier.size(72.dp),
                            fallback2D = {}
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SectionLabel("DAY ${session.nightNumber} · TOWN SQUARE", color = p.accentText)
                            Text(session.morningAnnouncement, style = MaterialTheme.typography.headlineSmall, color = p.text)
                        }
                    }
                }
                SectionLabel("ALIVE SQUAD")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    s.playerSlots.forEachIndexed { idx, slot ->
                        val isAlive = session.alive[idx]
                        Surface(shape = FakeFrameShapes.pill, color = if (isAlive) p.mint else p.surface.copy(alpha = 0.45f)) {
                            Text(
                                text = if (isAlive) slot.name else "${slot.name} (Ghost)",
                                color = if (isAlive) p.onMint else p.textMuted,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f, fill = true))
                ExpressivePrimaryButton(
                    label = "Start Day Vote",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { session.startDayVote() }
                )
            }

            HiddenRolePhase.DAY_VOTE -> {
                val voter = s.playerSlots.getOrElse(session.voteIdx) { PlayerSlot(1, "Voter") }
                if (session.morningAnnouncement.contains("tie-breaker")) {
                    Text(session.morningAnnouncement, style = MaterialTheme.typography.bodyMedium, color = p.accentText)
                }
                SectionLabel("${voter.name.uppercase()} VOTES TO REMOVE:")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    s.playerSlots.forEachIndexed { idx, slot ->
                        if (session.alive[idx]) {
                            ExpressiveChip(
                                label = slot.name,
                                selected = false,
                                selectedColor = p.coral,
                                selectedContentColor = p.onCoral,
                                animationsOn = animationsOn,
                                onClick = {
                                    feedback?.trigger(HapticEvent.CONFIRM)
                                    session.castDayVote(idx, s.playerNames())
                                }
                            )
                        }
                    }
                }
            }

            HiddenRolePhase.WIN_RESULT -> {
                ConfettiOverlay(animationsOn = animationsOn)
                RevealWipe(revealKey = session.winnerSide, flashColor = p.pink, animationsOn = animationsOn) {
                    ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = if (session.winnerSide == "Good") p.mint else p.coral, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SectionLabel("FINAL REVEAL", color = p.successText)
                            Text(
                                text = if (session.winnerSide == "Good") "All ${session.roleTitle(HiddenRoleType.EVIL)}s removed — Innocents win!" else "${session.roleTitle(HiddenRoleType.EVIL)}s took over!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = p.text
                            )
                            s.playerSlots.forEachIndexed { idx, slot ->
                                Text("${slot.name}: ${session.roleTitle(session.roles[idx])}", style = MaterialTheme.typography.bodyLarge, color = if (session.roles[idx].isEvil) p.dangerText else p.textMuted)
                            }
                        }
                    }
                }
                if (gameId == "city_undercover" && session.secretMissionsEnabled) {
                    SectionLabel("TAP CITIZENS WHO COMPLETED THEIR MISSION (+1 BONUS):")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        s.playerSlots.forEachIndexed { idx, slot ->
                            if (session.roles[idx] == HiddenRoleType.TOWN) {
                                ExpressiveChip(
                                    label = "${slot.name} Mission",
                                    selected = idx in session.completedMissionPlayers,
                                    selectedColor = p.lemon,
                                    selectedContentColor = p.onLemon,
                                    animationsOn = animationsOn,
                                    onClick = { session.toggleMissionCompleted(idx) }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f, fill = true))
                ExpressivePrimaryButton(
                    label = "Award points & Play again",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = {
                        session.awardEndGameScores { w, pts -> s.awardIndices(w, pts) }
                        session.start(gameId, s.playerSlots.size, partySecureRng)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamAndCodewordGameScreen(
    gameId: String,
    s: GameState,
    session: TeamAndCodewordSession,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val def = remember(gameId) { findGameDefinition(gameId) ?: allPartyGames.first() }
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val validPlayers = s.hasValidPlayers(def.minPlayers)
    var showSpymasterConfirm by remember { mutableStateOf(false) }

    if (session.phase == TeamEnginePhase.PLAY) {
        LifecycleTimerTicker(timer = session.timer, feedback = feedback) {
            if (gameId == "team_performance" && session.mixUpEnabled && session.timer.remainingSeconds == 22) {
                session.currentMethod = PerfMethod.entries.filter { it != session.currentMethod }.random(partySecureRng)
            }
            if (session.timer.isExpired) {
                session.activeTeamIdx = (session.activeTeamIdx + 1) % session.teamCount.coerceAtLeast(2)
                session.phase = TeamEnginePhase.SUMMARY
            }
        }
    }

    PinnedScreenScaffold(fillMaxViewport = session.phase in setOf(TeamEnginePhase.PLAY, TeamEnginePhase.CODEWORD_BOARD)) {
        ScreenHeader(
            title = def.title,
            backDescription = "Back",
            isClose = session.phase !in setOf(TeamEnginePhase.SETUP, TeamEnginePhase.SUMMARY),
            onBack = {
                if (session.phase !in setOf(TeamEnginePhase.SETUP, TeamEnginePhase.SUMMARY)) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            TeamEnginePhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel(def.category.label.uppercase(), color = p.successText)
                        Text(def.oneLiner, style = MaterialTheme.typography.bodyMedium, color = p.text)
                    }
                }
                if (gameId == "team_performance") {
                    ExpressiveSwitchRow(
                        title = "Halfway Mix-Up Twist",
                        subtitle = "Switches acting method mid-turn at 22s",
                        checked = session.mixUpEnabled,
                        animationsOn = animationsOn,
                        onCheckedChange = { session.mixUpEnabled = it }
                    )
                    SectionLabel("TEAMS")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        listOf(2, 3).forEach { cnt ->
                            ExpressiveChip("$cnt teams", selected = session.teamCount == cnt, selectedColor = p.mint, selectedContentColor = p.onMint, animationsOn = animationsOn, onClick = { session.teamCount = cnt })
                        }
                    }
                }
                ExpressivePrimaryButton(
                    label = "Start ${def.title}",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.start(gameId, s.playerSlots.size, partySecureRng) }
                )
            }

            TeamEnginePhase.PREP_POOL -> {
                val player = s.playerSlots.getOrElse(session.customEntryPlayerIdx) { PlayerSlot(1, "Player") }
                var w1 by remember(session.customEntryPlayerIdx) { mutableStateOf("") }
                var w2 by remember(session.customEntryPlayerIdx) { mutableStateOf("") }
                var w3 by remember(session.customEntryPlayerIdx) { mutableStateOf("") }
                SectionLabel("${player.name.uppercase()}'S 3 POOL WORDS (NO PEEKING!)")
                listOf(w1 to { v: String -> w1 = v }, w2 to { v: String -> w2 = v }, w3 to { v: String -> w3 = v }).forEachIndexed { i, (valTxt, setter) ->
                    TextField(
                        value = valTxt,
                        onValueChange = { if (it.length <= 24) setter(it) },
                        placeholder = { Text("Word / inside joke #${i + 1}...") },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(focusedContainerColor = p.surface, unfocusedContainerColor = p.surface, focusedTextColor = p.text, unfocusedTextColor = p.text),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ExpressivePrimaryButton(
                    label = "Add 3 words & continue",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    enabled = w1.isNotBlank() || w2.isNotBlank() || w3.isNotBlank(),
                    animationsOn = animationsOn,
                    onClick = { session.submitPlayerThreeWords(listOf(w1, w2, w3), s.playerSlots.size, partySecureRng) }
                )
            }

            TeamEnginePhase.PLAY -> {
                RoundTimerBar(timer = session.timer, animationsOn = animationsOn, feedback = feedback)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    (0 until session.teamCount).forEach { t ->
                        Surface(shape = FakeFrameShapes.pill, color = if (t == session.activeTeamIdx) p.mint else p.surface, modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Team ${t + 1}: ${session.teamScores[t] ?: 0}",
                                color = if (t == session.activeTeamIdx) p.onMint else p.text,
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = Spacing.sm)
                            )
                        }
                    }
                }
                Surface(shape = FakeFrameShapes.pill, color = p.lemon) {
                    val badge = if (gameId == "three_round_charades") "ROUND ${session.escalationStage}/3 · ${session.currentMethod.label}" else session.currentMethod.label
                    Text(badge, color = p.onLemon, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = Spacing.md, vertical = 4.dp))
                }
                DealCard(cardKey = session.currentWord, animationsOn = animationsOn) {
                    Surface(shape = FakeFrameShapes.card, color = p.surfaceHighest, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = session.currentWord,
                            style = MaterialTheme.typography.displaySmall,
                            color = p.text,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(Spacing.xl)
                        )
                    }
                }

                if (session.currentMethod == PerfMethod.DRAW) {
                    // Built-in Canvas doodle pad utilizing remaining screen cleanly!
                    Surface(shape = FakeFrameShapes.card, color = p.surface, border = BorderStroke(1.dp, p.outline), modifier = Modifier.fillMaxWidth().weight(1f, fill = true).heightIn(min = 160.dp)) {
                        var currentStroke by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { off -> currentStroke = listOf(off.x to off.y) },
                                        onDrag = { ch, _ ->
                                            ch.consume()
                                            currentStroke = currentStroke + (ch.position.x to ch.position.y)
                                        },
                                        onDragEnd = {
                                            session.drawPaths.add(currentStroke)
                                            currentStroke = emptyList()
                                        }
                                    )
                                }
                        ) {
                            fun drawPoly(pts: List<Pair<Float, Float>>) {
                                if (pts.size < 2) return
                                val path = Path().apply {
                                    moveTo(pts.first().first, pts.first().second)
                                    pts.drop(1).forEach { (x, y) -> lineTo(x, y) }
                                }
                                drawPath(path, p.coral, style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            session.drawPaths.forEach { drawPoly(it) }
                            drawPoly(currentStroke)
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f, fill = true))
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ExpressiveSecondaryButton(
                        label = "Skip (${(1 - session.turnPassesUsed).coerceAtLeast(0)} left)",
                        enabled = session.turnPassesUsed < 1,
                        animationsOn = animationsOn,
                        onClick = { session.markOnePass(partySecureRng) },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressivePrimaryButton(
                        label = "Got it +1",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SUCCESS)
                            session.markTeamGuess(partySecureRng)
                        },
                        modifier = Modifier.weight(1.4f)
                    )
                }
            }

            TeamEnginePhase.CODEWORD_BOARD -> {
                val skyLeft = session.grid.count { it.owner == CodewordOwner.SKY && !it.revealed }
                val coralLeft = session.grid.count { it.owner == CodewordOwner.CORAL && !it.revealed }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Surface(shape = FakeFrameShapes.pill, color = if (session.turnTeam == CodewordOwner.SKY) p.sky else p.surface, modifier = Modifier.weight(1f)) {
                        Text("Sky left: $skyLeft", color = if (session.turnTeam == CodewordOwner.SKY) p.onSky else p.infoText, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    Surface(shape = FakeFrameShapes.pill, color = if (session.turnTeam == CodewordOwner.CORAL) p.coral else p.surface, modifier = Modifier.weight(1f)) {
                        Text("Coral left: $coralLeft", color = if (session.turnTeam == CodewordOwner.CORAL) p.onCoral else p.dangerText, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                    }
                }

                // Spymaster clue bar
                Surface(shape = FakeFrameShapes.card, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.md, vertical = Spacing.sm), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        TextField(
                            value = session.currentClueWord,
                            onValueChange = { if (it.length <= 18) session.currentClueWord = it },
                            placeholder = { Text("Spymaster 1-word clue...") },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedTextColor = p.text, unfocusedTextColor = p.text),
                            modifier = Modifier.weight(1f)
                        )
                        ExpressiveSecondaryButton("${session.currentClueCount}", animationsOn = animationsOn, onClick = {
                            session.currentClueCount = (session.currentClueCount % 4) + 1
                        })
                    }
                }

                // Full-width responsive 5x5 grid maximizing available vertical height!
                Column(Modifier.fillMaxWidth().weight(1f, fill = true), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until 5) {
                        Row(Modifier.fillMaxWidth().weight(1f, fill = true), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (c in 0 until 5) {
                                val idx = r * 5 + c
                                val cell = session.grid.getOrNull(idx)
                                if (cell != null) {
                                    val cellBg = when {
                                        cell.revealed && cell.owner == CodewordOwner.SKY -> p.sky
                                        cell.revealed && cell.owner == CodewordOwner.CORAL -> p.coral
                                        cell.revealed && cell.owner == CodewordOwner.LOSER -> Color.Black
                                        cell.revealed -> p.surfaceHighest
                                        session.spymasterKeyOpen && cell.owner == CodewordOwner.LOSER -> Color.Black
                                        else -> p.surfaceHigh
                                    }
                                    val cellFg = when {
                                        cell.revealed && cell.owner == CodewordOwner.SKY -> p.onSky
                                        cell.revealed && cell.owner == CodewordOwner.CORAL -> p.onCoral
                                        cell.revealed && cell.owner == CodewordOwner.LOSER -> Color.White
                                        session.spymasterKeyOpen && cell.owner == CodewordOwner.LOSER -> Color.White
                                        cell.revealed -> p.textMuted
                                        else -> p.text
                                    }
                                    val keyBorder = if (session.spymasterKeyOpen && !cell.revealed) {
                                        when (cell.owner) {
                                            CodewordOwner.SKY -> BorderStroke(2.5.dp, p.sky)
                                            CodewordOwner.CORAL -> BorderStroke(2.5.dp, p.coral)
                                            CodewordOwner.LOSER -> BorderStroke(2.5.dp, Color.White)
                                            CodewordOwner.NEUTRAL -> BorderStroke(1.5.dp, p.outline)
                                        }
                                    } else null
                                    Surface(
                                        onClick = {
                                            feedback?.trigger(HapticEvent.CARD_FLIP)
                                            session.tapCodewordTile(idx)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = cellBg,
                                        border = keyBorder,
                                        modifier = Modifier.weight(1f).fillMaxSize()
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(2.dp)) {
                                            Text(
                                                text = cell.word,
                                                color = cellFg,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ExpressiveSecondaryButton(
                        label = if (session.spymasterKeyOpen) "Hide Spymaster Key" else "Spymaster View",
                        animationsOn = animationsOn,
                        onClick = {
                            if (session.spymasterKeyOpen) session.spymasterKeyOpen = false
                            else showSpymasterConfirm = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressivePrimaryButton(
                        label = "End turn",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = { session.endCodewordTurn() },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (showSpymasterConfirm) {
                    AlertDialog(
                        onDismissRequest = { showSpymasterConfirm = false },
                        containerColor = p.surface,
                        titleContentColor = p.text,
                        textContentColor = p.textMuted,
                        title = { Text("Spymasters only?") },
                        text = { Text("Confirm guessers cannot see the phone screen before unlocking Spymaster colors.") },
                        confirmButton = {
                            ExpressiveTextAction("Unlock Key", color = p.dangerText, onClick = {
                                showSpymasterConfirm = false
                                session.spymasterKeyOpen = true
                            })
                        },
                        dismissButton = { ExpressiveTextAction("Cancel", color = p.textMuted, onClick = { showSpymasterConfirm = false }) }
                    )
                }
            }

            TeamEnginePhase.SUMMARY -> {
                ConfettiOverlay(animationsOn = animationsOn)
                ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = p.mint, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel("${def.title.uppercase()} RESULTS", color = p.successText)
                        if (gameId == "codeword_teams") {
                            Text("${session.codewordWinner?.name ?: "TEAM"} WINS CODEWORDS!", style = MaterialTheme.typography.headlineMedium, color = p.text)
                        } else {
                            (0 until session.teamCount).forEach { t ->
                                Text("Team ${t + 1}: ${session.teamScores[t] ?: 0} pts", style = MaterialTheme.typography.titleLarge, color = p.text)
                            }
                        }
                    }
                }
                if (gameId != "codeword_teams") {
                    ExpressivePrimaryButton(
                        label = "Next team turn",
                        containerColor = p.lemon,
                        contentColor = p.onLemon,
                        animationsOn = animationsOn,
                        onClick = { session.beginPerfTurn(partySecureRng) }
                    )
                }
                ExpressivePrimaryButton(
                    label = "New match",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { session.start(gameId, s.playerSlots.size, partySecureRng) }
                )
            }
        }
    }
}
