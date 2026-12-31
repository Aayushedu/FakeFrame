package com.fakeframes.game.games

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import com.fakeframes.game.ConfettiOverlay
import com.fakeframes.game.CountdownRing
import com.fakeframes.game.EqualScoreboardGrid
import com.fakeframes.game.ExpressiveChip
import com.fakeframes.game.ExpressiveHeroCard
import com.fakeframes.game.ExpressivePrimaryButton
import com.fakeframes.game.ExpressiveSecondaryButton
import com.fakeframes.game.ExpressiveSwitchRow
import com.fakeframes.game.FakeFrameShapes
import com.fakeframes.game.GameState
import com.fakeframes.game.HapticEvent
import com.fakeframes.game.LifecycleTimerTicker
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalFeedback
import com.fakeframes.game.ModeHeaderActions
import com.fakeframes.game.PartyRoundTimer
import com.fakeframes.game.PinnedScreenScaffold
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.ScreenHeader
import com.fakeframes.game.SectionLabel
import com.fakeframes.game.SizeTokens
import com.fakeframes.game.Spacing
import com.fakeframes.game.playerColorPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * Pure Kotlin helper reversing 16-bit PCM samples strictly in memory.
 * Tested directly without Android AudioRecord/AudioTrack dependencies.
 */
fun reversePcmSamples(samples: ShortArray): ShortArray {
    if (samples.size <= 1) return samples.copyOf()
    val out = ShortArray(samples.size)
    val last = samples.lastIndex
    for (i in samples.indices) {
        out[i] = samples[last - i]
    }
    return out
}

object SpecialGamesBanks {
    // Safe default trios ("Keep, Trade, Ditch") + Fictional characters for optional 18+ Kiss/Marry/Kill
    val safeThreeWayTrios: List<List<String>> = listOf(
        listOf("Fresh Buttered Popcorn", "Loaded Cheese Nachos", "Caramel Crunch Donuts"),
        listOf("Instant Teleportation Watch", "Pause-Time Button", "Speak Any Animal Language"),
        listOf("Cozy Mountain Cabin", "Harbor Houseboat", "Downtown Penthouse"),
        listOf("Wood-Fired Pizza", "Creamy Pasta", "Crispy Masala Dosa"),
        listOf("Batman", "Spider-Man", "Iron Man"),
        listOf("Totoro", "WALL-E", "Stitch"),
        listOf("Rainy Monsoon Chai", "Iced Matcha Latte", "Espresso Shot"),
        listOf("Guitar", "Grand Piano", "Drum Kit"),
        listOf("Vintage Film Camera", "No-Latency Noise Headphones", "Handheld Retro Console"),
        listOf("Scooby-Doo", "SpongeBob", "Pikachu"),
        listOf("Midnight Road Trip", "Quiet Library Hideout", "Front-Row Live Concert"),
        listOf("Harry Potter", "Hermione Granger", "Ron Weasley"),
        listOf("Mango Gelato", "Tiramisu", "Warm Chocolate Brownie"),
        listOf("Swiss Army Knife", "Infinite Flashlight", "Waterproof Backpack"),
        listOf("Jack Sparrow", "Indiana Jones", "Sherlock Holmes"),
        listOf("Golden Retriever", "Orange Tabby Cat", "Chattering Parrot")
    )

    val adultsFictionalTrios: List<List<String>> = listOf(
        listOf("Bruce Wayne", "Tony Stark", "Clark Kent"),
        listOf("Hermione Granger", "Black Widow", "Wonder Woman"),
        listOf("Aragorn", "Legolas", "Geralt of Rivia"),
        listOf("Loki", "Jack Sparrow", "Deadpool"),
        listOf("Princess Leia", "Katniss Everdeen", "Rey"),
        listOf("Darth Vader", "Thanos", "Sauron"),
        listOf("James Bond", "Ethan Hunt", "John Wick"),
        listOf("Yoda", "Groot", "Rocket Raccoon"),
        listOf("Sherlock Holmes", "Doctor Strange", "Gandalf"),
        listOf("Elsa", "Moana", "Mulan"),
        listOf("Catwoman", "Harley Quinn", "Scarlet Witch"),
        listOf("Simba", "Shrek", "Buzz Lightyear"),
        listOf("Sonic", "Mario", "Link"),
        listOf("Luke Skywalker", "Han Solo", "Obi-Wan Kenobi"),
        listOf("Frodo Baggins", "Samwise Gamgee", "Bilbo Baggins")
    )
}

enum class PickerMode { SHUFFLE_DRAW, FINGER_HOLD }

enum class ReverseVoiceStage { EXPLAIN_OR_START, RECORD_ORIGINAL, HEAR_REVERSED_IMITATE, COMPARE_AND_VOTE, RESULT }

class SpecialGamesSession {
    // #46 Reverse Voice
    var rvStage by mutableStateOf(ReverseVoiceStage.EXPLAIN_OR_START)
    var speakerIdx by mutableIntStateOf(0)
    var imitatorIdx by mutableIntStateOf(1)
    var isRecording by mutableStateOf(false)
    var isPlaying by mutableStateOf(false)
    var playingTrack by mutableIntStateOf(0) // 1 = original, 2 = original reversed, 3 = B forward
    var ratingChoice by mutableIntStateOf(4)
    var originalReversedListenLeft by mutableIntStateOf(2)
    var micStatusError by mutableStateOf("")
    var originalPcm: ShortArray? = null
    var imitationPcm: ShortArray? = null

    fun clearAllAudioBuffers() {
        originalPcm?.fill(0)
        imitationPcm?.fill(0)
        originalPcm = null
        imitationPcm = null
        isRecording = false
        isPlaying = false
        playingTrack = 0
    }

    // #47 Random Picker
    var pickerMode by mutableStateOf(PickerMode.SHUFFLE_DRAW)
    var excludeRecent by mutableStateOf(true)
    val recentPickedIndices = mutableStateListOf<Int>()
    var targetPickedIdx by mutableIntStateOf(0)
    var pickerRunning by mutableStateOf(false)

    // #48 Three-Way Choice
    var threeWayActivePlayerIdx by mutableIntStateOf(0)
    var useAdultsMode by mutableStateOf(false)
    var activeTrio by mutableStateOf<List<String>>(emptyList())
    val slotAssignments = mutableStateMapOf<Int, Int>() // itemIdx (0..2) -> rankSlot (0..2)
    val defendTimer = PartyRoundTimer(20)

    fun pickRandomPlayer(playerCount: Int, rng: Random = partySecureRng): Int {
        if (playerCount <= 0) return 0
        val avail = (0 until playerCount).filter { !excludeRecent || it !in recentPickedIndices }
            .ifEmpty {
                recentPickedIndices.clear()
                (0 until playerCount).toList()
            }
        val picked = avail[rng.nextInt(avail.size)]
        recentPickedIndices.add(picked)
        targetPickedIdx = picked
        pickerRunning = true
        return picked
    }

    fun drawThreeWayTrio(useAdults: Boolean, playerCount: Int, rng: Random = partySecureRng) {
        useAdultsMode = useAdults
        val bank = if (useAdults) SpecialGamesBanks.adultsFictionalTrios else SpecialGamesBanks.safeThreeWayTrios
        activeTrio = bank[rng.nextInt(bank.size)].shuffled(rng)
        slotAssignments.clear()
        threeWayActivePlayerIdx = (threeWayActivePlayerIdx + 1) % playerCount.coerceAtLeast(1)
        defendTimer.start(20)
    }

    fun assignTrioSlot(itemIdx: Int, slotRank: Int) {
        val prevHolder = slotAssignments.entries.firstOrNull { it.value == slotRank }?.key
        if (prevHolder != null && prevHolder != itemIdx) {
            slotAssignments.remove(prevHolder)
        }
        slotAssignments[itemIdx] = slotRank
    }
}

@SuppressLint("MissingPermission")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpecialGameScreen(
    gameId: String,
    s: GameState,
    session: SpecialGamesSession,
    animationsOn: Boolean,
    onRequestLeave: () -> Unit,
    onShowHelp: () -> Unit
) {
    val def = remember(gameId) { findGameDefinition(gameId) ?: allPartyGames.first() }
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = remember(p) { playerColorPalette(p) }

    // Ensure RAM-only Reverse Voice audio clears automatically on exit/pause!
    DisposableEffect(gameId) {
        onDispose {
            session.clearAllAudioBuffers()
            session.defendTimer.stop()
        }
    }

    if (gameId == "three_way_choice" && session.activeTrio.isNotEmpty()) {
        LifecycleTimerTicker(timer = session.defendTimer, feedback = feedback) {}
    }

    if (gameId == "reverse_voice") {
        val sampleRate = 22050
        var hasMicPermission by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            )
        }
        val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasMicPermission = granted
            session.micStatusError = if (granted) "" else "Microphone denied — Reverse Voice needs mic access strictly inside this game."
            if (granted) {
                session.speakerIdx = 0
                session.imitatorIdx = 1.coerceAtMost(s.playerSlots.lastIndex)
                session.rvStage = ReverseVoiceStage.RECORD_ORIGINAL
            }
        }

        fun playSamples(samples: ShortArray?, trackNum: Int) {
            if (samples == null || samples.isEmpty() || session.isPlaying) return
            session.isPlaying = true
            session.playingTrack = trackNum
            scope.launch(Dispatchers.IO) {
                try {
                    val bufBytes = samples.size * 2
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(bufBytes.coerceAtLeast(4096))
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(samples, 0, samples.size)
                    track.play()
                    val ms = ((samples.size.toFloat() / sampleRate) * 1000L).toLong().coerceIn(200L, 4200L)
                    delay(ms)
                    track.stop()
                    track.release()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    withContext(Dispatchers.Main) {
                        session.micStatusError = "Audio playback unavailable on this device."
                    }
                } finally {
                    withContext(Dispatchers.Main) {
                        session.isPlaying = false
                        session.playingTrack = 0
                    }
                }
            }
        }

        fun recordShortClip(onCaptured: (ShortArray) -> Unit) {
            if (session.isRecording || !hasMicPermission) return
            session.isRecording = true
            session.micStatusError = ""
            scope.launch(Dispatchers.IO) {
                val maxSamples = sampleRate * 4
                val collected = mutableListOf<Short>()
                val minBuf = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(2048)
                var rec: AudioRecord? = null
                try {
                    rec = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2)
                    if (rec.state != AudioRecord.STATE_INITIALIZED) {
                        withContext(Dispatchers.Main) {
                            session.micStatusError = "Microphone hardware could not initialize cleanly."
                            session.isRecording = false
                        }
                        return@launch
                    }
                    rec.startRecording()
                    val tmp = ShortArray(minBuf / 2)
                    val endAt = System.currentTimeMillis() + 3400L
                    while (System.currentTimeMillis() < endAt && collected.size < maxSamples && session.isRecording) {
                        val read = rec.read(tmp, 0, tmp.size)
                        for (i in 0 until read.coerceAtLeast(0)) collected.add(tmp[i])
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    withContext(Dispatchers.Main) {
                        session.micStatusError = "Microphone capture failed—check audio permission."
                    }
                } finally {
                    try { rec?.stop(); rec?.release() } catch (_: Exception) {}
                    val arr = collected.toShortArray()
                    withContext(Dispatchers.Main) {
                        session.isRecording = false
                        if (arr.isNotEmpty()) onCaptured(arr)
                    }
                }
            }
        }

        val spk = s.playerSlots.getOrElse(session.speakerIdx) { PlayerSlot(1, "Speaker") }
        val imt = s.playerSlots.getOrElse(session.imitatorIdx) { PlayerSlot(2, "Imitator") }

        PinnedScreenScaffold(fillMaxViewport = true) {
            ScreenHeader(
                title = "Reverse Voice",
                backDescription = "Back",
                isClose = session.rvStage != ReverseVoiceStage.EXPLAIN_OR_START,
                onBack = {
                    session.clearAllAudioBuffers()
                    if (session.rvStage != ReverseVoiceStage.EXPLAIN_OR_START) {
                        session.rvStage = ReverseVoiceStage.EXPLAIN_OR_START
                    } else s.navigateTo("party_hub")
                },
                trailing = {
                    ModeHeaderActions(onShowHelp = onShowHelp) {
                        session.clearAllAudioBuffers()
                        s.navigateTo("home")
                    }
                }
            )

            Surface(shape = FakeFrameShapes.card, color = p.surface, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Why we need the microphone: Audio records strictly into RAM (<=4s), reverses on this phone, and clears permanently when the round ends.",
                    color = p.textMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(Spacing.md)
                )
            }

            if (session.micStatusError.isNotBlank()) {
                Surface(shape = FakeFrameShapes.medium, color = p.coral) {
                    Text(session.micStatusError, color = p.onCoral, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(Spacing.md))
                }
            }

            when (session.rvStage) {
                ReverseVoiceStage.EXPLAIN_OR_START -> {
                    Spacer(Modifier.weight(1f, fill = true))
                    ExpressivePrimaryButton(
                        label = if (hasMicPermission) "Start Reverse Voice" else "Allow Mic & Start",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = {
                            if (hasMicPermission) {
                                session.clearAllAudioBuffers()
                                session.speakerIdx = 0
                                session.imitatorIdx = 1.coerceAtMost(s.playerSlots.lastIndex)
                                session.rvStage = ReverseVoiceStage.RECORD_ORIGINAL
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    )
                }

                ReverseVoiceStage.RECORD_ORIGINAL -> {
                    ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHighest, blobColor = p.mint, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            SectionLabel("STEP 1 · SPEAKER: ${spk.name.uppercase()}", color = p.successText)
                            Text("Tap Record and speak one short 3-second phrase clearly.", color = p.text, style = MaterialTheme.typography.titleLarge)
                            LiveWaveformBars(active = session.isRecording, color = p.mint, animationsOn = animationsOn)
                        }
                    }
                    Spacer(Modifier.weight(1f, fill = true))
                    ExpressivePrimaryButton(
                        label = if (session.isRecording) "Recording (~3.4s)..." else "Record ${spk.name}'s phrase",
                        containerColor = p.mint,
                        contentColor = p.onMint,
                        enabled = !session.isRecording,
                        animationsOn = animationsOn,
                        onClick = {
                            recordShortClip { pcm ->
                                session.originalPcm = pcm
                                session.originalReversedListenLeft = 2
                                session.rvStage = ReverseVoiceStage.HEAR_REVERSED_IMITATE
                            }
                        }
                    )
                }

                ReverseVoiceStage.HEAR_REVERSED_IMITATE -> {
                    ExpressiveHeroCard(cornerIndex = 1, containerColor = p.surfaceHighest, blobColor = p.pink, animationsOn = animationsOn) {
                        Column(Modifier.fillMaxWidth().padding(Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            SectionLabel("STEP 2 · IMITATOR: ${imt.name.uppercase()}", color = p.dangerText)
                            Text("Play the reversed sound (max 2 listens), then imitate it!", color = p.text, style = MaterialTheme.typography.titleMedium)
                            LiveWaveformBars(active = session.isRecording || session.playingTrack == 2, color = p.pink, animationsOn = animationsOn)
                        }
                    }
                    ExpressiveSecondaryButton(
                        label = "Play reversed clue (${session.originalReversedListenLeft} left)",
                        enabled = session.originalReversedListenLeft > 0 && !session.isPlaying,
                        animationsOn = animationsOn,
                        onClick = {
                            session.originalReversedListenLeft--
                            playSamples(session.originalPcm?.let { reversePcmSamples(it) }, 2)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.weight(1f, fill = true))
                    ExpressivePrimaryButton(
                        label = if (session.isRecording) "Recording imitation..." else "Record ${imt.name}'s imitation",
                        containerColor = p.pink,
                        contentColor = p.onPink,
                        enabled = !session.isRecording,
                        animationsOn = animationsOn,
                        onClick = {
                            recordShortClip { pcm ->
                                session.imitationPcm = pcm
                                session.rvStage = ReverseVoiceStage.COMPARE_AND_VOTE
                            }
                        }
                    )
                }

                ReverseVoiceStage.COMPARE_AND_VOTE -> {
                    Surface(shape = FakeFrameShapes.card, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Text("Original: ${spk.name}", color = p.successText, fontWeight = FontWeight.ExtraBold)
                            LiveWaveformBars(active = session.playingTrack == 1, color = p.mint, animationsOn = animationsOn)
                            ExpressiveSecondaryButton("Play original", enabled = !session.isPlaying, animationsOn = animationsOn, onClick = { playSamples(session.originalPcm, 1) })
                        }
                    }
                    Surface(shape = FakeFrameShapes.card, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Text("${imt.name}'s imitation (REVERSED BACK!)", color = p.dangerText, fontWeight = FontWeight.ExtraBold)
                            LiveWaveformBars(active = session.playingTrack == 3, color = p.pink, animationsOn = animationsOn)
                            ExpressiveSecondaryButton("Play flipped imitation!", enabled = !session.isPlaying, animationsOn = animationsOn, onClick = { playSamples(session.imitationPcm?.let { reversePcmSamples(it) }, 3) })
                        }
                    }
                    SectionLabel("HOW CLOSE WAS IT? (ROOM VOTE 1–5)")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        (1..5).forEach { stars ->
                            ExpressiveChip("$stars", selected = session.ratingChoice == stars, selectedColor = p.lemon, selectedContentColor = p.onLemon, animationsOn = animationsOn, onClick = { session.ratingChoice = stars }, modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.weight(1f, fill = true))
                    ExpressivePrimaryButton(
                        label = "Award ${session.ratingChoice} pts & wipe RAM audio",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = {
                            s.adjustPlayerScore(session.imitatorIdx, session.ratingChoice)
                            s.adjustPlayerScore(session.speakerIdx, 1)
                            session.clearAllAudioBuffers()
                            session.speakerIdx = (session.speakerIdx + 1) % s.playerSlots.size
                            session.imitatorIdx = (session.speakerIdx + 1) % s.playerSlots.size
                            session.rvStage = ReverseVoiceStage.RESULT
                        }
                    )
                }

                ReverseVoiceStage.RESULT -> {
                    ConfettiOverlay(animationsOn = animationsOn)
                    EqualScoreboardGrid(playerSlots = s.playerSlots, scores = s.scores, highlightedIndices = s.lastWinnerIndices, animationsOn = animationsOn)
                    Spacer(Modifier.weight(1f, fill = true))
                    ExpressivePrimaryButton(
                        label = "Next pair round",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        animationsOn = animationsOn,
                        onClick = { session.rvStage = ReverseVoiceStage.RECORD_ORIGINAL }
                    )
                }
            }
        }
        return
    }

    if (gameId == "random_picker") {
        // #47 Random Picker using full screen for ShuffleHighlight OR Multi-touch Finger Hold
        var winnerNotice by remember { mutableStateOf("") }
        val activeTouches = remember { mutableStateMapOf<Long, Offset>() }

        PinnedScreenScaffold(fillMaxViewport = true) {
            ScreenHeader(
                title = "Random Picker",
                backDescription = "Back",
                onBack = { s.navigateTo("party_hub") },
                trailing = { ModeHeaderActions(onShowHelp = onShowHelp) { s.navigateTo("home") } }
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                ExpressiveChip("Name Draw", selected = session.pickerMode == PickerMode.SHUFFLE_DRAW, selectedColor = p.lemon, selectedContentColor = p.onLemon, animationsOn = animationsOn, onClick = { session.pickerMode = PickerMode.SHUFFLE_DRAW }, modifier = Modifier.weight(1f))
                ExpressiveChip("Finger Hold", selected = session.pickerMode == PickerMode.FINGER_HOLD, selectedColor = p.lemon, selectedContentColor = p.onLemon, animationsOn = animationsOn, onClick = { session.pickerMode = PickerMode.FINGER_HOLD }, modifier = Modifier.weight(1f))
            }

            ExpressiveSwitchRow(
                title = "Avoid repeats until everyone picked",
                checked = session.excludeRecent,
                animationsOn = animationsOn,
                onCheckedChange = { session.excludeRecent = it }
            )

            if (session.pickerMode == PickerMode.SHUFFLE_DRAW) {
                if (session.pickerRunning) {
                    ShuffleHighlight(
                        players = s.playerSlots,
                        targetIndex = session.targetPickedIdx,
                        animationsOn = animationsOn,
                        onDone = {
                            winnerNotice = s.playerSlots.getOrNull(session.targetPickedIdx)?.name ?: "Picked"
                        }
                    )
                } else {
                    ExpressiveHeroCard(cornerIndex = 0, containerColor = p.surfaceHigh, blobColor = p.lemon, animationsOn = animationsOn, modifier = Modifier.weight(1f, fill = true)) {
                        Box(Modifier.fillMaxSize().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (winnerNotice.isNotBlank()) "$winnerNotice takes the spotlight!" else "Tap Pick Fairly to jump smoothly across your squad.",
                                style = MaterialTheme.typography.headlineMedium,
                                color = p.text,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f, fill = true))
                ExpressivePrimaryButton(
                    label = "Pick a player fairly",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    animationsOn = animationsOn,
                    onClick = {
                        session.pickerRunning = false
                        session.pickRandomPlayer(s.playerSlots.size, partySecureRng)
                    }
                )
            } else {
                // Full-screen touch Finger Hold pad maximizing the viewport!
                LaunchedEffect(activeTouches.size) {
                    if (activeTouches.size >= 2) {
                        delay(1300L)
                        if (activeTouches.size >= 2) {
                            val chosenId = activeTouches.keys.random(partySecureRng)
                            val slotGuess = ((chosenId.toInt()).mod(s.playerSlots.size)).coerceIn(0, s.playerSlots.lastIndex)
                            feedback?.trigger(HapticEvent.CONFIRM)
                            winnerNotice = "Finger #${(activeTouches.keys.indexOf(chosenId) + 1)} chosen!"
                            activeTouches.clear()
                        }
                    }
                }
                Surface(
                    shape = FakeFrameShapes.hero,
                    color = p.surfaceHighest,
                    border = BorderStroke(2.dp, p.lemon),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                        .heightIn(min = 240.dp)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    ev.changes.forEach { c ->
                                        if (c.pressed) activeTouches[c.id.value] = c.position
                                        else activeTouches.remove(c.id.value)
                                    }
                                    if (activeTouches.isEmpty() && ev.changes.all { !it.pressed }) break
                                }
                            }
                        }
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            activeTouches.values.forEachIndexed { idx, pos ->
                                val col = palette[idx % palette.size].fill
                                drawCircle(color = col.copy(alpha = 0.25f), radius = 64.dp.toPx(), center = pos)
                                drawCircle(color = col, radius = 32.dp.toPx(), center = pos)
                            }
                        }
                        Text(
                            text = if (winnerNotice.isNotBlank() && activeTouches.isEmpty()) winnerNotice
                            else if (activeTouches.isEmpty()) "Place 2+ fingers anywhere here for 1.3s"
                            else "${activeTouches.size} finger(s) holding steady...",
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.text,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(Spacing.xl)
                        )
                    }
                }
                ExpressiveSecondaryButton(
                    label = "Quick accessible pick (no multi-touch)",
                    animationsOn = animationsOn,
                    onClick = {
                        val idx = session.pickRandomPlayer(s.playerSlots.size, partySecureRng)
                        winnerNotice = "${s.playerSlots.getOrNull(idx)?.name ?: "Player"} picked!"
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    // #48 Three-Way Choice ("Keep, Trade, Ditch" or strictly gated 18+ "Kiss, Marry, Kill" fictional only)
    val isAdultsUnlocked = s.hubState.contentLevel == ContentLevel.ADULTS
    LaunchedEffect(gameId, isAdultsUnlocked) {
        if (session.activeTrio.isEmpty()) {
            session.drawThreeWayTrio(isAdultsUnlocked, s.playerSlots.size, partySecureRng)
        }
    }
    val curPlayer = s.playerSlots.getOrElse(session.threeWayActivePlayerIdx) { PlayerSlot(1, "Player") }
    val slotLabels = if (isAdultsUnlocked) listOf("Kiss", "Marry", "Kill") else listOf("Keep", "Trade", "Ditch")

    PinnedScreenScaffold(fillMaxViewport = true) {
        ScreenHeader(
            title = "Three-Way Choice",
            backDescription = "Back",
            onBack = { s.navigateTo("party_hub") },
            trailing = { ModeHeaderActions(onShowHelp = onShowHelp) { s.navigateTo("home") } }
        )

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Column(Modifier.weight(1f)) {
                SectionLabel(if (isAdultsUnlocked) "18+ FICTIONAL EDITION" else "SAFE DEFAULT MODE", color = p.accentText)
                Text("${curPlayer.name}'s 20s Defense", style = MaterialTheme.typography.headlineSmall, color = p.text)
            }
            CountdownRing(
                secondsLeft = session.defendTimer.remainingSeconds,
                totalSeconds = session.defendTimer.totalSeconds,
                animationsOn = animationsOn
            )
        }

        Column(Modifier.fillMaxWidth().weight(1f, fill = true), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            session.activeTrio.forEachIndexed { itemIdx, itemTitle ->
                val chosenRank = session.slotAssignments[itemIdx]
                Surface(shape = FakeFrameShapes.card, color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        Text(itemTitle, style = MaterialTheme.typography.titleLarge, color = p.text, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            slotLabels.forEachIndexed { rankIdx, rankLabel ->
                                val col = when (rankIdx) {
                                    0 -> p.mint to p.onMint
                                    1 -> p.lemon to p.onLemon
                                    else -> p.coral to p.onCoral
                                }
                                ExpressiveChip(
                                    label = rankLabel,
                                    selected = chosenRank == rankIdx,
                                    selectedColor = col.first,
                                    selectedContentColor = col.second,
                                    animationsOn = animationsOn,
                                    onClick = { session.assignTrioSlot(itemIdx, rankIdx) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        ExpressivePrimaryButton(
            label = "Next trio & next player",
            containerColor = p.coral,
            contentColor = p.onCoral,
            animationsOn = animationsOn,
            onClick = {
                feedback?.trigger(HapticEvent.CONFIRM)
                session.drawThreeWayTrio(isAdultsUnlocked, s.playerSlots.size, partySecureRng)
            }
        )
    }
}
