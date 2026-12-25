package com.fakeframes.game.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.fakeframes.game.ConfettiOverlay
import com.fakeframes.game.EqualScoreboardGrid
import com.fakeframes.game.ExpressiveChip
import com.fakeframes.game.ExpressiveHeroCard
import com.fakeframes.game.ExpressivePrimaryButton
import com.fakeframes.game.ExpressiveSecondaryButton
import com.fakeframes.game.ExpressiveSwitchRow
import com.fakeframes.game.FakeFrameShapes
import com.fakeframes.game.GameState
import com.fakeframes.game.HandoffPrivacyCard
import com.fakeframes.game.HapticEvent
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalFeedback
import com.fakeframes.game.ModeHeaderActions
import com.fakeframes.game.PinnedScreenScaffold
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.ScreenHeader
import com.fakeframes.game.SectionLabel
import com.fakeframes.game.Spacing
import kotlin.random.Random

object IntruderBanks {
    // 32 curated secret words paired with close decoys for #33 Word Intruder
    val secretWordsWithDecoys: List<Triple<String, String, String>> = listOf(
        Triple("Cinema", "Theater", "Places"),
        Triple("Volcano", "Geyser", "Nature"),
        Triple("Penguin", "Puffin", "Animals"),
        Triple("Telescope", "Binoculars", "Objects"),
        Triple("Pizza", "Flatbread", "Food"),
        Triple("Subway", "Tram", "Places"),
        Triple("Guitar", "Ukulele", "Objects"),
        Triple("Detective", "Journalist", "Jobs"),
        Triple("Glacier", "Iceberg", "Nature"),
        Triple("Croissant", "Brioche", "Food"),
        Triple("Astronaut", "Pilot", "Jobs"),
        Triple("Octopus", "Squid", "Animals"),
        Triple("Lighthouse", "Watchtower", "Places"),
        Triple("Compass", "Astrolabe", "Objects"),
        Triple("Rainbow", "Aurora", "Nature"),
        Triple("Sushi", "Onigiri", "Food"),
        Triple("Architect", "Carpenter", "Jobs"),
        Triple("Chameleon", "Iguana", "Animals"),
        Triple("Museum", "Gallery", "Places"),
        Triple("Backpack", "Suitcase", "Objects"),
        Triple("Thunder", "Lightning", "Nature"),
        Triple("Taco", "Quesadilla", "Food"),
        Triple("Chef", "Baker", "Jobs"),
        Triple("Dolphin", "Porpoise", "Animals"),
        Triple("Castle", "Fortress", "Places"),
        Triple("Lantern", "Flashlight", "Objects"),
        Triple("Waterfall", "Rapids", "Nature"),
        Triple("Popcorn", "Chips", "Food"),
        Triple("Firefighter", "Paramedic", "Jobs"),
        Triple("Flamingo", "Crane", "Animals"),
        Triple("Harbor", "Marina", "Places"),
        Triple("Chessboard", "Checkerboard", "Objects")
    )

    // 30 paired numeric questions with aligned plausible ranges for #44 Number Question Intruder
    val numberPairs: List<Triple<String, String, String>> = listOf(
        Triple("How many hours could you survive in a mall unlocked overnight comfortably?", "How many hours have you ever binge-watched one show in a row?", "Hours"),
        Triple("What is the ideal temperature in Celsius for outdoor evenings?", "How many minutes does your favorite dinner take to cook from scratch?", "Everyday"),
        Triple("How many songs are in your main car or commute playlist?", "How many movies have you seen in cinema theaters in the last 3 years?", "Media"),
        Triple("How many browser tabs or apps are open on your phone right now?", "How many unread group messages do you have right now?", "Tech"),
        Triple("How many minutes early do you usually reach an airport?", "How many minutes does it take you to pick what movie to stream?", "Habits"),
        Triple("Rate Monday morning energy from 1 to 10.", "Rate your spice tolerance on food from 1 to 10.", "Scale"),
        Triple("How many times do you hit snooze before standing up?", "How many pairs of comfy shoes do you actually wear?", "Daily"),
        Triple("How many cups of tea or coffee can one person drink before feeling jittery?", "How many alarms do you keep turned on in your clock app?", "Daily"),
        Triple("How many pillows feel mandatory on a proper bed?", "How many side dishes belong at a great feast?", "Home"),
        Triple("How many seconds can you hold your breath comfortably?", "How many jumping jacks can you finish before getting bored?", "Body"),
        Triple("How many screenshots exist right now on your phone?", "How many books sit unread on your shelf or waitlist?", "Random"),
        Triple("What percentage of cinema trailers give away too much?", "What percentage of people sing loudly when driving solo?", "Percent"),
        Triple("How many scoops belong on the ultimate sundae bowl?", "How many close friends could fit into one compact hatchback comfortably?", "Squad"),
        Triple("How many tries did you need to learn riding a bike cleanly?", "How many countries would you visit first with zero flight costs?", "Life"),
        Triple("How many minutes does your ideal hot shower take?", "How many minutes do you stare into the fridge before closing it?", "Habits"),
        Triple("On a 1-20 scale, how brave are you during horror movies?", "On a 1-20 scale, how clumsy are you carrying overflowing soup?", "Scale"),
        Triple("How many photos do you snap on a 3-day trip?", "How many photos do you keep on an ordinary month?", "Memories"),
        Triple("How many cookies is 'just having a quick bite'?", "How many fries are allowed as 'tax' when carrying someone else's bag?", "Food"),
        Triple("How many different movies have you rewatched more than 3 times?", "How many board games are in your home?", "Fun"),
        Triple("How many hours should a classic Sunday nap last?", "How many hours would a 10-movie marathon run?", "Sleep"),
        Triple("What percentage of your playlists is 10+ years old?", "What percentage of your grocery cart is snacks?", "Honest"),
        Triple("How many minutes could you survive without touching your phone at lunch?", "How many minutes does popcorn survive before credits even start?", "Habits"),
        Triple("On 1-100, how good is your poker face under interrogation?", "On 1-100, how likely are you to remember random actors' names?", "Bluff"),
        Triple("How many siblings or cousins feel like built-in childhood chaos?", "How many pets would make an imaginary cozy farm?", "Life"),
        Triple("How many languages would you snap-learn in 5 seconds if offered?", "How many instruments do you wish you played smoothly?", "Skills"),
        Triple("How many toppings are 'the right number' on a pizza?", "How many slices vanish when you aren't paying attention?", "Food"),
        Triple("How many minutes long is the ideal scenic evening walk?", "How many minutes can you wait patiently in an unmoving food line?", "Outdoor"),
        Triple("How many backpacks/bags do you switch between in a year?", "How many pairs of sunglasses have you lost or sat on?", "Daily"),
        Triple("Rate pineapple on pizza from 1 to 10.", "Rate rainy-day traffic music vibes from 1 to 10.", "Taste"),
        Triple("How many kilometers would you happily walk just for incredible gelato?", "How many kilometers away is your favorite quick getaway spot?", "Travel")
    )
}

enum class IntruderPhase { SETUP, PASS_REVEAL, CLUE_DISCUSSION, VOTE, WORD_LAST_GUESS, RESULT }

/**
 * Shared engine for #33 Word Intruder and #44 Number Question Intruder.
 * Implements uniform random intruder selection, hidden question reveal until voting ends,
 * intruder final word guess (+2), and tie-breaks-to-intruder rule on #44.
 */
class IntruderGamesSession {
    var activeGameId by mutableStateOf("word_intruder")
    var phase by mutableStateOf(IntruderPhase.SETUP)
    var impostorCount by mutableIntStateOf(1)
    var decoyWordMode by mutableStateOf(false) // #33 optional similar-word decoy

    var crewWord by mutableStateOf("Cinema")
    var intruderHintWord by mutableStateOf("")
    var crewQuestion by mutableStateOf("")
    var intruderQuestion by mutableStateOf("")
    var questionLabel by mutableStateOf("")

    var impostors by mutableStateOf<Set<Int>>(emptySet())
    var passIndex by mutableIntStateOf(0)
    var revealed by mutableStateOf(false)
    val submittedNumbers = mutableStateMapOf<Int, String>()
    val votes = mutableStateListOf<Int>()
    var eliminated by mutableStateOf<Set<Int>>(emptySet())
    var crewWon by mutableStateOf(false)
    var tieBrokenForIntruder by mutableStateOf(false)
    var intruderLastGuessText by mutableStateOf("")
    var intruderGuessedWordCorrectly by mutableStateOf<Boolean?>(null)

    private val recentIdx = mutableListOf<Int>()

    fun configureFor(gameId: String) {
        if (activeGameId != gameId || phase == IntruderPhase.SETUP) {
            activeGameId = gameId
            resetMatch()
        }
    }

    fun resetMatch() {
        phase = IntruderPhase.SETUP
        impostors = emptySet()
        passIndex = 0
        revealed = false
        submittedNumbers.clear()
        votes.clear()
        eliminated = emptySet()
        crewWon = false
        tieBrokenForIntruder = false
        intruderLastGuessText = ""
        intruderGuessedWordCorrectly = null
    }

    fun startRound(
        gameId: String,
        playerCount: Int,
        rng: Random = partySecureRng
    ): Boolean {
        if (playerCount < 3) return false
        configureFor(gameId)
        val clampedImp = impostorCount.coerceIn(1, ((playerCount - 1) / 2).coerceAtLeast(1))
        impostorCount = clampedImp
        impostors = (0 until playerCount).shuffled(rng).take(clampedImp).toSet()

        if (gameId == "word_intruder") {
            val pool = IntruderBanks.secretWordsWithDecoys
            val avail = pool.indices.filter { it !in recentIdx }.ifEmpty {
                recentIdx.clear()
                pool.indices.toList()
            }
            val pick = avail[rng.nextInt(avail.size)]
            recentIdx.add(pick)
            val (word, decoy, cat) = pool[pick]
            crewWord = word
            intruderHintWord = if (decoyWordMode) decoy else ""
            questionLabel = cat
        } else {
            val pool = IntruderBanks.numberPairs
            val avail = pool.indices.filter { it !in recentIdx }.ifEmpty {
                recentIdx.clear()
                pool.indices.toList()
            }
            val pick = avail[rng.nextInt(avail.size)]
            recentIdx.add(pick)
            val (qA, qB, tag) = pool[pick]
            val flip = rng.nextBoolean()
            crewQuestion = if (flip) qA else qB
            intruderQuestion = if (flip) qB else qA
            questionLabel = tag
        }

        passIndex = 0
        revealed = false
        submittedNumbers.clear()
        votes.clear()
        eliminated = emptySet()
        intruderGuessedWordCorrectly = null
        phase = IntruderPhase.PASS_REVEAL
        return true
    }

    fun submitNumberAndAdvance(numText: String, playerCount: Int) {
        if (activeGameId == "number_intruder") {
            submittedNumbers[passIndex] = numText.trim().ifEmpty { "0" }
        }
        revealed = false
        if (passIndex + 1 >= playerCount) {
            phase = IntruderPhase.CLUE_DISCUSSION
        } else {
            passIndex++
        }
    }

    fun advanceWordPass(playerCount: Int) {
        revealed = false
        if (passIndex + 1 >= playerCount) {
            phase = IntruderPhase.CLUE_DISCUSSION
        } else {
            passIndex++
        }
    }

    fun beginVoting() {
        passIndex = 0
        revealed = false
        votes.clear()
        phase = IntruderPhase.VOTE
    }

    fun castVote(
        targetIdx: Int,
        playerCount: Int,
        onScore: (Set<Int>, Int) -> Unit
    ) {
        if (targetIdx == passIndex || targetIdx !in 0 until playerCount) return
        votes.add(targetIdx)
        revealed = false
        if (votes.size >= playerCount) {
            val counts = votes.groupingBy { it }.eachCount()
            val ranked = (0 until playerCount).sortedByDescending { counts[it] ?: 0 }
            val cutoff = counts[ranked[(impostorCount - 1).coerceIn(0, ranked.lastIndex)]] ?: 0
            val tiedOrTop = ranked.filter { (counts[it] ?: 0) >= cutoff }.toSet()
            eliminated = tiedOrTop

            val isTie = tiedOrTop.size != impostorCount
            if (activeGameId == "number_intruder") {
                // Rule #44: Ties give Intruder the win!
                tieBrokenForIntruder = isTie
                crewWon = !isTie && tiedOrTop == impostors
                if (crewWon) {
                    val crewIndices = (0 until playerCount).filter { it !in impostors }.toSet()
                    onScore(crewIndices, 1)
                } else {
                    onScore(impostors, 2)
                }
                phase = IntruderPhase.RESULT
            } else {
                // #33 Word Intruder: if caught unambiguously, Intruder gets 1 last chance to guess the word (+2)!
                tieBrokenForIntruder = false
                crewWon = !isTie && tiedOrTop == impostors
                if (crewWon) {
                    val crewIndices = (0 until playerCount).filter { it !in impostors }.toSet()
                    onScore(crewIndices, 2)
                    phase = IntruderPhase.WORD_LAST_GUESS
                } else {
                    onScore(impostors, 3)
                    phase = IntruderPhase.RESULT
                }
            }
        } else {
            passIndex++
        }
    }

    fun submitIntruderLastGuess(guess: String, onAwardIntruder: (Set<Int>, Int) -> Unit) {
        intruderLastGuessText = guess.trim()
        val hit = intruderLastGuessText.equals(crewWord, ignoreCase = true)
        intruderGuessedWordCorrectly = hit
        if (hit) {
            onAwardIntruder(impostors, 2)
        }
        phase = IntruderPhase.RESULT
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntruderGameScreen(
    gameId: String,
    s: GameState,
    session: IntruderGamesSession,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val def = remember(gameId) { findGameDefinition(gameId) ?: allPartyGames.first() }
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val validPlayers = s.hasValidPlayers(def.minPlayers)

    PinnedScreenScaffold(fillMaxViewport = session.phase in setOf(IntruderPhase.CLUE_DISCUSSION, IntruderPhase.RESULT)) {
        ScreenHeader(
            title = def.title,
            backDescription = "Back",
            isClose = session.phase != IntruderPhase.SETUP && session.phase != IntruderPhase.RESULT,
            onBack = {
                if (session.phase != IntruderPhase.SETUP && session.phase != IntruderPhase.RESULT) onRequestLeave()
                else s.navigateTo("party_hub")
            },
            trailing = {
                ModeHeaderActions(onShowHelp = onShowHelp) {
                    if (s.isActiveRound()) onRequestLeave() else s.navigateTo("home")
                }
            }
        )

        when (session.phase) {
            IntruderPhase.SETUP -> {
                ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.coral, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel(def.category.label.uppercase(), color = p.dangerText)
                        Text(def.oneLiner, style = MaterialTheme.typography.bodyMedium, color = p.text)
                    }
                }
                if (gameId == "word_intruder") {
                    ExpressiveSwitchRow(
                        title = "Decoy similar word mode",
                        subtitle = if (session.decoyWordMode) "Intruder gets a closely related decoy word" else "Intruder sees blank (No word)",
                        checked = session.decoyWordMode,
                        animationsOn = animationsOn,
                        onCheckedChange = { session.decoyWordMode = it }
                    )
                }
                SectionLabel("INTRUDERS")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    val maxI = ((s.playerSlots.size - 1) / 2).coerceAtLeast(1)
                    (1..maxI).forEach { cnt ->
                        ExpressiveChip(
                            label = "$cnt",
                            selected = session.impostorCount == cnt,
                            selectedColor = p.coral,
                            selectedContentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = { session.impostorCount = cnt }
                        )
                    }
                }
                ExpressivePrimaryButton(
                    label = "Deal ${def.title}",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    enabled = validPlayers,
                    animationsOn = animationsOn,
                    onClick = { session.startRound(gameId, s.playerSlots.size, partySecureRng) }
                )
            }

            IntruderPhase.PASS_REVEAL -> {
                val player = s.playerSlots.getOrElse(session.passIndex) { PlayerSlot(1, "Player 1") }
                val isImp = session.passIndex in session.impostors
                if (!session.revealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "PLAYER ${session.passIndex + 1} OF ${s.playerSlots.size}",
                        recipientName = player.name,
                        subtitle = "Make sure nobody can peek at your screen.",
                        ctaLabel = "Reveal my card",
                        accentColor = p.coral,
                        onAccentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onReveal = {
                            feedback?.trigger(HapticEvent.CARD_FLIP)
                            session.revealed = true
                        }
                    )
                } else if (gameId == "word_intruder") {
                    ExpressiveHeroCard(
                        cornerIndex = if (isImp) 1 else 0,
                        containerColor = if (isImp) p.coral else p.mint,
                        blobColor = p.lemon,
                        animationsOn = animationsOn
                    ) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            SectionLabel(
                                text = if (isImp) "YOU ARE THE INTRUDER" else "SECRET WORD · ${session.questionLabel.uppercase()}",
                                color = if (isImp) p.onCoral else p.onMint
                            )
                            Text(
                                text = when {
                                    !isImp -> session.crewWord
                                    session.intruderHintWord.isNotBlank() -> session.intruderHintWord
                                    else -> "No secret word! Listen and blend in."
                                },
                                style = MaterialTheme.typography.displaySmall,
                                color = if (isImp) p.onCoral else p.onMint,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    ExpressivePrimaryButton(
                        label = "Hide & pass",
                        containerColor = p.surfaceHigh,
                        contentColor = p.text,
                        animationsOn = animationsOn,
                        onClick = { session.advanceWordPass(s.playerSlots.size) }
                    )
                } else {
                    var numAns by remember(session.passIndex) { mutableStateOf("") }
                    val q = if (isImp) session.intruderQuestion else session.crewQuestion
                    ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHighest, blobColor = p.sky, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            SectionLabel("${player.name.uppercase()}'S QUESTION (${session.questionLabel})", color = p.infoText)
                            Text(q, style = MaterialTheme.typography.headlineMedium, color = p.text)
                            TextField(
                                value = numAns,
                                onValueChange = { sIn -> if (sIn.length <= 10) numAns = sIn.filter { it.isDigit() || it == '.' || it == '-' } },
                                placeholder = { Text("Enter number...") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = p.surface,
                                    unfocusedContainerColor = p.surface,
                                    focusedTextColor = p.text,
                                    unfocusedTextColor = p.text
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    ExpressivePrimaryButton(
                        label = "Lock number & pass",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        enabled = numAns.isNotBlank(),
                        animationsOn = animationsOn,
                        onClick = { session.submitNumberAndAdvance(numAns, s.playerSlots.size) }
                    )
                }
            }

            IntruderPhase.CLUE_DISCUSSION -> {
                ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHigh, blobColor = p.sky, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        SectionLabel(if (gameId == "word_intruder") "TWO CLUE CIRCLES" else "NUMBERS ARE IN (QUESTIONS HIDDEN)", color = p.accentText)
                        Text(
                            text = if (gameId == "word_intruder") {
                                "Go around twice saying ONE clue word each—never say exact synonyms!"
                            } else {
                                "Defend why your number fits before voting who answered the different question!"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = p.text
                        )
                    }
                }
                if (gameId == "number_intruder") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.weight(1f, fill = true)) {
                        s.playerSlots.forEachIndexed { idx, slot ->
                            StaggerIn(index = idx, animationsOn = animationsOn) {
                                Surface(shape = FakeFrameShapes.pill, color = p.surface, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "${slot.name}: ${session.submittedNumbers[idx] ?: "-"}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                        color = p.text,
                                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f, fill = true))
                }
                ExpressivePrimaryButton(
                    label = "Start secret voting",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { session.beginVoting() }
                )
            }

            IntruderPhase.VOTE -> {
                val voter = s.playerSlots.getOrElse(session.passIndex) { PlayerSlot(1, "Player 1") }
                if (!session.revealed) {
                    HandoffPrivacyCard(
                        badgeLabel = "VOTE ${session.votes.size + 1} OF ${s.playerSlots.size}",
                        recipientName = voter.name,
                        subtitle = "Pass secretly so nobody sees your suspect.",
                        ctaLabel = "Show voting choices",
                        accentColor = p.coral,
                        onAccentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onReveal = { session.revealed = true }
                    )
                } else {
                    SectionLabel("${voter.name.uppercase()} VOTES TO SUSPECT:")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        s.playerSlots.forEachIndexed { idx, slot ->
                            if (idx != session.passIndex) {
                                ExpressiveChip(
                                    label = slot.name,
                                    selected = false,
                                    selectedColor = p.coral,
                                    selectedContentColor = p.onCoral,
                                    animationsOn = animationsOn,
                                    onClick = {
                                        feedback?.trigger(HapticEvent.CONFIRM)
                                        session.castVote(idx, s.playerSlots.size) { winners, pts ->
                                            s.awardIndices(winners, pts)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            IntruderPhase.WORD_LAST_GUESS -> {
                var guessText by remember { mutableStateOf("") }
                val impNames = session.impostors.mapNotNull { s.playerSlots.getOrNull(it)?.name }.joinToString(" & ")
                ExpressiveHeroCard(cornerIndex = 2, containerColor = p.coral, blobColor = p.lemon, animationsOn = animationsOn) {
                    Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SectionLabel("CAUGHT! LAST-CHANCE STEAL", color = p.onCoral)
                        Text(
                            "$impNames can still steal +2 pts by guessing the secret word!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.onCoral
                        )
                        TextField(
                            value = guessText,
                            onValueChange = { if (it.length <= 32) guessText = it },
                            singleLine = true,
                            placeholder = { Text("Guess the secret word...") },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = p.surface,
                                unfocusedContainerColor = p.surface,
                                focusedTextColor = p.text,
                                unfocusedTextColor = p.text
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                ExpressivePrimaryButton(
                    label = "Submit final guess",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    enabled = guessText.trim().isNotEmpty(),
                    animationsOn = animationsOn,
                    onClick = {
                        session.submitIntruderLastGuess(guessText) { winners, pts ->
                            s.awardIndices(winners, pts)
                        }
                    }
                )
            }

            IntruderPhase.RESULT -> {
                ConfettiOverlay(animationsOn = animationsOn)
                val impNames = session.impostors.mapNotNull { s.playerSlots.getOrNull(it)?.name }.joinToString(", ")
                RevealWipe(revealKey = "${session.crewWord}_${session.crewQuestion}", flashColor = p.coral, animationsOn = animationsOn) {
                    ExpressiveHeroCard(cornerIndex = 3, containerColor = p.surfaceHigh, blobColor = if (session.crewWon) p.mint else p.coral, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            SectionLabel(if (session.tieBrokenForIntruder) "VOTE TIE · INTRUDER WINS" else if (session.crewWon) "CREW CAUGHT THE INTRUDER!" else "INTRUDER SLIPPED AWAY!", color = p.accentText)
                            Text("Intruder(s): $impNames", style = MaterialTheme.typography.headlineMedium, color = p.text)
                            if (gameId == "word_intruder") {
                                Text("Crew word: ${session.crewWord}", style = MaterialTheme.typography.titleMedium, color = p.successText)
                                if (session.intruderGuessedWordCorrectly == true) {
                                    Text("Wait—$impNames NAILED the last-chance guess (+2 pts)!", style = MaterialTheme.typography.bodyMedium, color = p.accentText)
                                }
                            } else {
                                Text("Crew Q: ${session.crewQuestion}", style = MaterialTheme.typography.bodyMedium, color = p.successText)
                                Text("Intruder Q: ${session.intruderQuestion}", style = MaterialTheme.typography.bodyMedium, color = p.dangerText)
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f, fill = true))
                EqualScoreboardGrid(playerSlots = s.playerSlots, scores = s.scores, highlightedIndices = s.lastWinnerIndices, animationsOn = animationsOn)
                ExpressivePrimaryButton(
                    label = "Play again",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    onClick = { session.startRound(gameId, s.playerSlots.size, partySecureRng) }
                )
            }
        }
    }
}
