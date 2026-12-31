package com.fakeframes.game

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.core.content.edit
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import com.fakeframes.game.gl.FakeFrame3DProps
import com.fakeframes.game.gl.FakeFrame3DScene
import com.fakeframes.game.gl.FakeFrame3DStage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.security.SecureRandom
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.asKotlinRandom

@Immutable
data class PartyPrompt(val dare: Boolean, val text: String)

@Immutable
data class PartyImportResult(
    val addedPrompts: List<PartyPrompt>,
    val addedCount: Int,
    val duplicateCount: Int,
    val invalidCount: Int
)

internal const val PARTY_MAX_IMPORT_BYTES = 262_144 // 256 KB
internal const val PARTY_MAX_PROMPT_CHARS = 250

@Immutable
internal data class PartyStarterPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val prompts: List<PartyPrompt>
)

internal val PARTY_STARTER_PACKS: List<PartyStarterPack> = listOf(
    PartyStarterPack(
        id = "icebreakers",
        title = "Icebreakers",
        subtitle = "Lighthearted all-ages warmups",
        prompts = listOf(
            PartyPrompt(false, "What is your favourite party snack that you refuse to share?"),
            PartyPrompt(true, "Speak in slow motion for your next full sentence like an instant replay."),
            PartyPrompt(false, "What harmless childhood habit do you still secretly do?"),
            PartyPrompt(true, "Give a dramatic ten-second acceptance speech thanking your shoes for supporting you."),
            PartyPrompt(false, "What song instantly puts you in a good mood no matter what?"),
            PartyPrompt(true, "Balance a lightweight everyday object on the back of your hand for ten seconds."),
            PartyPrompt(false, "What is the funniest typo or autocorrect fail you have sent?"),
            PartyPrompt(true, "Greet the person across from you like a theatrical butler welcoming royalty."),
            PartyPrompt(false, "Which useless trivia fact lives rent-free in your head?"),
            PartyPrompt(true, "Spell your first name backwards aloud without writing it down."),
            PartyPrompt(false, "What tiny everyday thing unreasonably annoys you?"),
            PartyPrompt(true, "Hold your most dramatic superhero landing pose until the next turn begins.")
        )
    ),
    PartyStarterPack(
        id = "friends",
        title = "Friends & Laughs",
        subtitle = "Group banter and goofy dares",
        prompts = listOf(
            PartyPrompt(false, "Who in this room would survive the longest in a zombie apocalypse, and why?"),
            PartyPrompt(true, "Deliver a passionate twenty-second weather report about tomorrow's snack forecast."),
            PartyPrompt(false, "What is the weirdest rabbit hole you fell into online at 2 a.m.?"),
            PartyPrompt(true, "Imitate another player's laugh or catchphrase until someone guesses who it is."),
            PartyPrompt(false, "Who here is most likely to forget why they walked into a room?"),
            PartyPrompt(true, "Sell an ordinary object near you like an overhyped late-night infomercial host."),
            PartyPrompt(false, "What haircut or outfit phase are you gladdest is finally over?"),
            PartyPrompt(true, "React to the next prompt chosen in the room using only silent facial expressions."),
            PartyPrompt(false, "Which contact name in your phone has the funniest backstory?"),
            PartyPrompt(true, "Invent a catchy three-word slogan for the person sitting on your left."),
            PartyPrompt(false, "What completely petty hill are you always willing to die on?"),
            PartyPrompt(true, "Talk without using the letter E for your next two full sentences.")
        )
    ),
    PartyStarterPack(
        id = "movie_night",
        title = "Movie Night",
        subtitle = "Cinema confessions and acting dares",
        prompts = listOf(
            PartyPrompt(false, "What movie can you quote almost from start to finish without trying?"),
            PartyPrompt(true, "Hum the soundtrack to a famous film until someone in the group guesses it."),
            PartyPrompt(false, "Which fictional character would make the absolute worst roommate?"),
            PartyPrompt(true, "Pitch an absurd sequel to the last movie you watched in fifteen seconds."),
            PartyPrompt(false, "What famous plot twist did you see coming twenty minutes early?"),
            PartyPrompt(true, "Act out a silent movie chase scene using only exaggerated expressions."),
            PartyPrompt(false, "Which movie made you laugh or cry way harder than you expected?"),
            PartyPrompt(true, "Dub another player's hand gestures right now like a translated action hero."),
            PartyPrompt(false, "What is the funniest misunderstanding you have ever had at a cinema?"),
            PartyPrompt(true, "Recite a dramatic movie villain monologue about misplacing the TV remote."),
            PartyPrompt(false, "Which hyped classic film did you secretly struggle to finish?"),
            PartyPrompt(true, "Direct two other players into a five-second freeze-frame movie poster pose.")
        )
    ),
    PartyStarterPack(
        id = "bold_party",
        title = "Bold & Chaotic",
        subtitle = "High-energy party curveballs",
        prompts = listOf(
            PartyPrompt(false, "What is the boldest white lie you have ever told to leave plans early?"),
            PartyPrompt(true, "Let the group invent a three-word persona you must stay in until your next turn."),
            PartyPrompt(false, "Which emoji in your recent row do you use with completely the wrong meaning?"),
            PartyPrompt(true, "Narrate the room right now like a sports commentator calling the final ten seconds."),
            PartyPrompt(false, "What unpopular food opinion do you defend even at dinner tables?"),
            PartyPrompt(true, "Walk across the room and back like you are on a high-fashion runway in slow motion."),
            PartyPrompt(false, "Who in this circle would accidentally start the funniest rumor without meaning to?"),
            PartyPrompt(true, "Give a heartfelt compliment to two players using your funniest fake accent."),
            PartyPrompt(false, "What is the most impulsive purchase you made that you actually do not regret?"),
            PartyPrompt(true, "Sing the chorus of any pop song using only animal sounds until someone joins in."),
            PartyPrompt(false, "What awkward social rule would you abolish tonight if everyone agreed?"),
            PartyPrompt(true, "Stand like a frozen wax museum statue while someone beside you poses one arm.")
        )
    )
)

internal fun mergePartyStarterPacks(
    existing: List<PartyPrompt>,
    packs: List<PartyStarterPack>
): PartyImportResult {
    val serialized = packs
        .asSequence()
        .flatMap { it.prompts.asSequence() }
        .joinToString("\n") { prompt ->
            val prefix = if (prompt.dare) "Dare: " else "Truth: "
            prefix + prompt.text
        }
    return parsePartyImport(serialized, existing)
}

internal fun parsePartyText(input: String): List<PartyPrompt> =
    parsePartyImport(input, emptyList()).addedPrompts

internal fun parsePartyImport(
    input: String,
    existing: List<PartyPrompt>
): PartyImportResult {
    val existingKeys = existing.map { it.dare to it.text.lowercase() }.toMutableSet()
    val added = mutableListOf<PartyPrompt>()
    var duplicates = 0
    var invalid = 0

    for (rawLine in input.lineSequence()) {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) continue
        val parts = trimmed.split(':', limit = 2)
        if (parts.size != 2) {
            invalid++
            continue
        }
        val dare = when (parts[0].trim().lowercase()) {
            "truth", "t" -> false
            "dare", "d" -> true
            else -> {
                invalid++
                continue
            }
        }
        val promptText = parts[1].trim().replace(Regex("\\s+"), " ").take(PARTY_MAX_PROMPT_CHARS)
        if (promptText.isEmpty()) {
            invalid++
            continue
        }
        val key = dare to promptText.lowercase()
        if (key in existingKeys) {
            duplicates++
            continue
        }
        existingKeys += key
        added += PartyPrompt(dare, promptText)
    }

    return PartyImportResult(
        addedPrompts = added,
        addedCount = added.size,
        duplicateCount = duplicates,
        invalidCount = invalid
    )
}

internal fun readPartyTextSafely(stream: InputStream, maxBytes: Int = PARTY_MAX_IMPORT_BYTES): String {
    val buffer = ByteArray(4096)
    val chunks = mutableListOf<ByteArray>()
    var total = 0
    while (true) {
        val read = stream.read(buffer)
        if (read < 0) break
        total += read
        if (total > maxBytes) {
            throw IOException("File is too large (maximum ${maxBytes / 1024} KB).")
        }
        chunks += buffer.copyOf(read)
    }
    val all = ByteArray(total)
    var pos = 0
    chunks.forEach { chunk ->
        System.arraycopy(chunk, 0, all, pos, chunk.size)
        pos += chunk.size
    }
    return String(all, Charsets.UTF_8)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartyMode(
    s: GameState,
    animationsOn: Boolean = true,
    onShowHelp: () -> Unit = {}
) {
    val context = LocalContext.current
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val partyRng = remember { SecureRandom().asKotlinRandom() }

    val appContext = remember(context) { context.applicationContext }
    var prompts by remember { mutableStateOf<List<PartyPrompt>>(emptyList()) }
    var promptsDirtyByUser by remember { mutableStateOf(false) }

    LaunchedEffect(appContext) {
        val loaded = withContext(Dispatchers.IO) {
            val prefs = appContext.getSharedPreferences("party_prompts", Context.MODE_PRIVATE)
            runCatching {
                val a = JSONArray(prefs.getString("items", "[]"))
                (0 until a.length()).mapNotNull { i ->
                    a.optJSONObject(i)?.let { o ->
                        o.optString("text").trim().takeIf { it.isNotBlank() }?.let {
                            PartyPrompt(o.optBoolean("dare"), it)
                        }
                    }
                }.distinctBy { it.dare to it.text.lowercase() }
            }.getOrDefault(emptyList())
        }
        if (!promptsDirtyByUser) {
            prompts = loaded
        }
    }

    val scope = rememberCoroutineScope()

    fun savePrompts(items: List<PartyPrompt>) {
        promptsDirtyByUser = true
        val deduped = items.distinctBy { it.dare to it.text.lowercase() }
        prompts = deduped
        scope.launch(Dispatchers.IO) {
            val prefs = appContext.getSharedPreferences("party_prompts", Context.MODE_PRIVATE)
            val json = JSONArray()
            deduped.forEach { json.put(JSONObject().put("dare", it.dare).put("text", it.text)) }
            prefs.edit { putString("items", json.toString()) }
        }
    }

    var notice by remember { mutableStateOf("") }
    var noticeError by remember { mutableStateOf(false) }

    fun loadStarterPacks(selectedPacks: List<PartyStarterPack>, packLabel: String) {
        val snapshot = prompts
        val result = mergePartyStarterPacks(snapshot, selectedPacks)
        if (result.addedCount == 0) {
            noticeError = false
            notice = "All $packLabel prompts are already in your deck."
            feedback?.trigger(HapticEvent.TAP)
            return
        }
        savePrompts(snapshot + result.addedPrompts)
        noticeError = false
        notice = "Added ${result.addedCount} $packLabel prompt(s) (${result.duplicateCount} duplicate skipped)."
        feedback?.trigger(HapticEvent.SUCCESS)
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val existingSnapshot = prompts
                val text = withContext(Dispatchers.IO) {
                    val stream = appContext.contentResolver.openInputStream(uri)
                        ?: throw IOException("Could not open this file.")
                    stream.use { readPartyTextSafely(it) }
                }
                val result = parsePartyImport(text, existingSnapshot)
                if (result.addedCount == 0 && result.duplicateCount == 0) {
                    throw IllegalArgumentException("No prompts found. Use lines starting with 'Truth:' or 'Dare:'.")
                }
                savePrompts(existingSnapshot + result.addedPrompts)
                noticeError = false
                notice = "Imported ${result.addedCount} prompt(s) (${result.duplicateCount} duplicate, ${result.invalidCount} invalid skipped)."
                feedback?.trigger(HapticEvent.SUCCESS)
            }.onFailure { err ->
                noticeError = true
                notice = err.message ?: "Could not import the selected file."
                feedback?.trigger(HapticEvent.ERROR)
            }
        }
    }

    var entry by remember { mutableStateOf("") }
    var addAsDare by remember { mutableStateOf(false) }
    var player by remember { mutableIntStateOf(-1) }
    var spinning by remember { mutableStateOf(false) }
    var activePrompt by remember { mutableStateOf<PartyPrompt?>(null) }
    var used by remember { mutableStateOf(setOf<PartyPrompt>()) }
    var skipsUsed by remember { mutableIntStateOf(0) }
    var completedCount by remember { mutableIntStateOf(0) }
    var optionalTimerEnabled by remember { mutableStateOf(true) }
    var secondsRemaining by remember { mutableIntStateOf(60) }
    var showDeckManager by remember { mutableStateOf(false) }
    var confirmClearDeck by remember { mutableStateOf(false) }
    var flipSide by remember { mutableStateOf(false) }

    val wheelAngle = remember { Animatable(0f) }

    val unusedTruths = prompts.count { !it.dare && it !in used }
    val unusedDares = prompts.count { it.dare && it !in used }
    val totalTruths = prompts.count { !it.dare }
    val totalDares = prompts.count { it.dare }

    fun drawPrompt(isDare: Boolean) {
        val candidates = prompts.filter { it.dare == isDare && it !in used }
        if (candidates.isEmpty()) {
            noticeError = true
            notice = "No unused ${if (isDare) "dares" else "truths"} remaining. Add or import more prompts!"
            feedback?.trigger(HapticEvent.ERROR)
            return
        }
        val picked = candidates.random(partyRng)
        used = used + picked
        activePrompt = picked
        secondsRemaining = 60
        flipSide = !flipSide
        noticeError = false
        notice = ""
        feedback?.trigger(HapticEvent.CARD_FLIP)
    }

    // Active Dare / Truth Prompt Card (matches 06-dare-card.png styling)
    val currentCard = activePrompt
    if (currentCard != null && player in s.playerSlots.indices) {
        val chosenPlayer = s.playerSlots[player]
        val isDare = currentCard.dare

        LaunchedEffect(currentCard, optionalTimerEnabled) {
            if (!optionalTimerEnabled) return@LaunchedEffect
            secondsRemaining = 60
            while (secondsRemaining > 0) {
                delay(1000L)
                secondsRemaining--
                if (secondsRemaining in 1..5) {
                    feedback?.trigger(HapticEvent.TICK)
                }
            }
        }

        val cardBg by animateColorAsState(
            targetValue = if (isDare) p.pink else p.sky,
            animationSpec = if (animationsOn) tween(MotionTokens.DURATION_SLOW) else tween(0),
            label = "partyCardBg"
        )
        val cardFg by animateColorAsState(
            targetValue = if (isDare) p.onPink else p.onSky,
            animationSpec = if (animationsOn) tween(MotionTokens.DURATION_SLOW) else tween(0),
            label = "partyCardFg"
        )
        val blobColor = if (isDare) p.softPink else p.surfaceHighest
        val flipAngleState: State<Float> = animateFloatAsState(
            targetValue = if (flipSide) 360f else 0f,
            animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FLIP, easing = MotionTokens.easeFlip) else tween(0),
            label = "cardFlip"
        )
        val density = LocalDensity.current.density

        PinnedScreenScaffold(
            bottomBar = {
                ExpressivePrimaryButton(
                    label = "Done, next player",
                    containerColor = p.mint,
                    contentColor = p.onMint,
                    animationsOn = animationsOn,
                    leadingIcon = { CheckmarkIcon(tint = p.onMint, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        feedback?.trigger(HapticEvent.SUCCESS)
                        completedCount++
                        activePrompt = null
                        noticeError = false
                        notice = "Completed! Spin for the next player."
                    }
                )
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = FakeFrameShapes.pill,
                    color = p.surface,
                    modifier = Modifier
                        .size(SizeTokens.iconControl)
                        .clip(FakeFrameShapes.pill)
                        .clickable {
                            feedback?.trigger(HapticEvent.TAP)
                            activePrompt = null
                        }
                        .semantics { contentDescription = "Back to wheel" }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ChevronBackIcon(tint = p.text, modifier = Modifier.size(22.dp))
                    }
                }
                Surface(
                    shape = FakeFrameShapes.pill,
                    color = if (isDare) p.pink else p.sky
                ) {
                    Text(
                        text = if (isDare) "Dare" else "Truth",
                        color = if (isDare) p.onPink else p.onSky,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                    )
                }
                Text(
                    text = "Passed: $skipsUsed",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = p.textMuted
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                PlayerAvatar(player = chosenPlayer, index = player, size = SizeTokens.avatarDefault)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Up next", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                    Text(
                        text = chosenPlayer.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            ExpressiveHeroCard(
                cornerIndex = if (isDare) 0 else 1,
                containerColor = cardBg,
                blobColor = blobColor,
                modifier = Modifier.graphicsLayer {
                    val rot = flipAngleState.value % 360f
                    rotationY = if (rot > 180f) rot - 360f else rot
                    cameraDistance = 12f * density
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                ) {
                    Surface(
                        shape = FakeFrameShapes.pill,
                        color = Color(0xFF1E0B24).copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = if (isDare) "DARE" else "TRUTH",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp)
                        )
                    }
                    Text(
                        text = currentCard.text,
                        color = cardFg,
                        style = MaterialTheme.typography.displaySmall
                    )
                    if (optionalTimerEnabled) {
                        Surface(
                            shape = FakeFrameShapes.card,
                            color = p.bg.copy(alpha = 0.22f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                            ) {
                                CountdownRing(
                                    secondsLeft = secondsRemaining,
                                    totalSeconds = 60,
                                    animationsOn = animationsOn
                                )
                                Text(
                                    text = if (secondsRemaining > 0) {
                                        "Optional 60s timer · Anyone may pass at no penalty."
                                    } else {
                                        "Time's up · Optional timer (pass anytime)"
                                    },
                                    color = cardFg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Optional prompt · Anyone may pass at no penalty",
                            color = cardFg.copy(alpha = 0.90f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (notice.isNotBlank()) {
                Text(
                    text = notice,
                    color = if (noticeError) p.dangerText else p.successText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                ExpressiveSecondaryButton(
                    label = if (isDare) "Truth instead" else "Dare instead",
                    animationsOn = animationsOn,
                    onClick = { drawPrompt(!isDare) },
                    modifier = Modifier.weight(1f)
                )
                ExpressiveSecondaryButton(
                    label = "Pass (0 pt)",
                    animationsOn = animationsOn,
                    onClick = {
                        skipsUsed++
                        activePrompt = null
                        noticeError = false
                        notice = "${chosenPlayer.name} passed cleanly with no penalty."
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        return
    }

    // Main Spill or Thrill Wheel + Participant Deck Screen
    PinnedScreenScaffold {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Surface(
                shape = FakeFrameShapes.pill,
                color = p.surface,
                modifier = Modifier
                    .size(SizeTokens.iconControl)
                    .clip(FakeFrameShapes.pill)
                    .clickable {
                        feedback?.trigger(HapticEvent.TAP)
                        s.navigateTo("setup")
                    }
                    .semantics { contentDescription = "Back to squad" }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ChevronBackIcon(tint = p.text, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text("Spill or Thrill", style = MaterialTheme.typography.headlineLarge, color = p.text)
                Text(
                    "Truths: $totalTruths ($unusedTruths unused) · Dares: $totalDares ($unusedDares unused)",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = p.textMuted
                )
            }
            Surface(
                shape = FakeFrameShapes.pill,
                color = p.surface,
                modifier = Modifier
                    .size(SizeTokens.iconControl)
                    .clip(FakeFrameShapes.pill)
                    .clickable {
                        feedback?.trigger(HapticEvent.TAP)
                        onShowHelp()
                    }
                    .semantics { contentDescription = "How to play Spill or Thrill" }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    HelpQuestionIcon(tint = p.text, modifier = Modifier.size(22.dp))
                }
            }
        }

        Text(
            "Prompts come only from your group—enter them below or import a text file. Anyone may decline.",
            style = MaterialTheme.typography.bodyMedium,
            color = p.textMuted
        )

        // Wheel & Spin Card
        val wheelPalette = remember(p) { playerColorPalette(p) }
        val pointerFlick = remember { Animatable(0f) }
        var spinStartAngle by remember { mutableFloatStateOf(0f) }
        var spinTargetAngle by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(spinning, s.playerSlots.size, animationsOn) {
            if (!spinning || !animationsOn) return@LaunchedEffect
            val count = s.playerSlots.size.coerceAtLeast(1)
            val sweep = 360f / count
            var lastSegment = -1
            snapshotFlow { wheelAngle.value }.collect { angle ->
                val norm = (((-angle % 360f) + 360f) % 360f)
                val seg = (norm / sweep).toInt().coerceIn(0, count - 1)
                if (lastSegment != -1 && seg != lastSegment) {
                    val span = (spinTargetAngle - spinStartAngle).coerceAtLeast(1f)
                    val remainingFrac = ((spinTargetAngle - angle) / span).coerceIn(0f, 1f)
                    val speedRate = 0.85f + 0.30f * remainingFrac
                    feedback?.tickSegment(speedRate)
                    launch {
                        pointerFlick.snapTo(-26f)
                        pointerFlick.animateTo(
                            0f,
                            spring(dampingRatio = 0.45f, stiffness = 900f)
                        )
                    }
                }
                lastSegment = seg
            }
        }
        Surface(
            shape = expressiveCardShape(2),
            color = p.surface,
            modifier = Modifier
                .fillMaxWidth()
                .expressiveOrbGlow(p.lemon, animationsOn)
        ) {
            var chooserStyle by rememberSaveable { mutableStateOf("wheel") }
            val activeFingers = remember { mutableStateMapOf<Long, Offset>() }
            var winningFingerId by remember { mutableStateOf<Long?>(null) }
            val bottleAngle = remember { Animatable(0f) }

            LaunchedEffect(activeFingers.size, chooserStyle) {
                if (chooserStyle != "fingers" || activeFingers.size < 2 || winningFingerId != null) return@LaunchedEffect
                delay(1200L)
                val ids = activeFingers.keys.toList()
                if (ids.size >= 2 && s.playerSlots.isNotEmpty()) {
                    val pickedFinger = ids[partyRng.nextInt(ids.size)]
                    winningFingerId = pickedFinger
                    player = partyRng.nextInt(s.playerSlots.size)
                    activePrompt = null
                    feedback?.trigger(HapticEvent.WHEEL_LAND)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Spacing.gutter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    listOf("wheel" to "Wheel", "fingers" to "Finger Hold", "bottle" to "Bottle Spin").forEach { (id, label) ->
                        ExpressiveChip(
                            label = label,
                            selected = chooserStyle == id,
                            selectedColor = p.lemon,
                            selectedContentColor = p.onLemon,
                            animationsOn = animationsOn,
                            onClick = {
                                if (!spinning) {
                                    chooserStyle = id
                                    winningFingerId = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val density = LocalDensity.current.density
                val wheelPaint = remember(density) {
                    android.graphics.Paint().apply {
                        textSize = 12f * density
                        isFakeBoldText = true
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                }
                val wheelPlayers = s.playerSlots.toList()
                when (chooserStyle) {
                    "fingers" -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(246.dp)
                                .clip(FakeFrameShapes.card)
                                .background(p.surfaceHigh)
                                .border(2.dp, p.outline.copy(alpha = 0.28f), FakeFrameShapes.card)
                                .pointerInput(s.playerSlots.size) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            event.changes.forEach { ch ->
                                                val idVal = ch.id.value
                                                if (ch.pressed) {
                                                    if (!activeFingers.containsKey(idVal)) {
                                                        winningFingerId = null
                                                        feedback?.trigger(HapticEvent.TICK)
                                                    }
                                                    activeFingers[idVal] = ch.position
                                                } else {
                                                    activeFingers.remove(idVal)
                                                    if (activeFingers.isEmpty()) winningFingerId = null
                                                }
                                            }
                                        }
                                    }
                                }
                        ) {
                            Canvas(Modifier.fillMaxWidth().height(246.dp)) {
                                val pal = wheelPalette
                                activeFingers.entries.forEachIndexed { i, (fid, pos) ->
                                    val c = pal[i.mod(pal.size)].fill
                                    val isWin = winningFingerId == fid
                                    drawCircle(
                                        color = c.copy(alpha = if (isWin) 0.42f else 0.22f),
                                        radius = if (isWin) 56.dp.toPx() else 40.dp.toPx(),
                                        center = pos
                                    )
                                    drawCircle(
                                        color = c,
                                        radius = if (isWin) 42.dp.toPx() else 28.dp.toPx(),
                                        center = pos,
                                        style = Stroke(width = if (isWin) 6.dp.toPx() else 3.5.dp.toPx())
                                    )
                                }
                            }
                            if (activeFingers.isEmpty()) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                                    modifier = Modifier.padding(Spacing.lg)
                                ) {
                                    Text(
                                        text = "Place 2+ fingers together",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = p.text
                                    )
                                    Text(
                                        text = "Hold for 1.2s to crown one spot — or tap Pick below.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.textMuted
                                    )
                                }
                            }
                        }
                        ExpressivePrimaryButton(
                            label = "Pick winner now",
                            containerColor = p.lemon,
                            contentColor = p.onLemon,
                            enabled = s.playerSlots.isNotEmpty(),
                            animationsOn = animationsOn,
                            onClick = {
                                if (s.playerSlots.isNotEmpty()) {
                                    player = partyRng.nextInt(s.playerSlots.size)
                                    activePrompt = null
                                    feedback?.trigger(HapticEvent.WHEEL_LAND)
                                }
                            }
                        )
                    }
                    "bottle" -> {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(246.dp)) {
                            Canvas(Modifier.size(246.dp)) {
                                val count = wheelPlayers.size.coerceAtLeast(1)
                                val sweep = 360f / count
                                val ringR = size.minDimension * 0.41f
                                drawCircle(
                                    color = p.outline.copy(alpha = 0.25f),
                                    radius = ringR,
                                    style = Stroke(width = 3.dp.toPx())
                                )
                                wheelPlayers.forEachIndexed { idx, slot ->
                                    val rad = Math.toRadians((-90f + idx * sweep).toDouble())
                                    val pos = Offset(
                                        center.x + cos(rad).toFloat() * ringR,
                                        center.y + sin(rad).toFloat() * ringR
                                    )
                                    val spec = wheelPalette[slot.colorIndex.mod(wheelPalette.size)]
                                    drawCircle(color = spec.fill, radius = 15.dp.toPx(), center = pos)
                                    drawCircle(color = p.bg, radius = 15.dp.toPx(), center = pos, style = Stroke(width = 2.dp.toPx()))
                                }
                            }
                            Canvas(
                                Modifier
                                    .size(144.dp)
                                    .graphicsLayer { rotationZ = bottleAngle.value }
                            ) {
                                val w = size.width; val h = size.height
                                val bottle = Path().apply {
                                    moveTo(w * 0.45f, h * 0.08f)
                                    lineTo(w * 0.55f, h * 0.08f)
                                    lineTo(w * 0.56f, h * 0.30f)
                                    quadraticTo(w * 0.66f, h * 0.38f, w * 0.65f, h * 0.88f)
                                    quadraticTo(w * 0.50f, h * 0.94f, w * 0.35f, h * 0.88f)
                                    quadraticTo(w * 0.34f, h * 0.38f, w * 0.44f, h * 0.30f)
                                    close()
                                }
                                drawPath(bottle, p.mint)
                                drawPath(bottle, p.bg, style = Stroke(width = 2.5.dp.toPx()))
                                drawCircle(p.lemon, radius = 6.dp.toPx(), center = Offset(w * 0.50f, h * 0.22f))
                            }
                        }
                        ExpressivePrimaryButton(
                            label = if (spinning) "Spinning…" else "Spin the bottle",
                            containerColor = p.lemon,
                            contentColor = p.onLemon,
                            enabled = !spinning && s.playerSlots.isNotEmpty(),
                            animationsOn = animationsOn,
                            onClick = {
                                val count = s.playerSlots.size.coerceAtLeast(1)
                                val chosenIndex = partyRng.nextInt(count)
                                val sweep = 360f / count
                                val targetMod = ((chosenIndex * sweep) % 360f + 360f) % 360f
                                val curMod = ((bottleAngle.value % 360f) + 360f) % 360f
                                val delta = ((targetMod - curMod) + 360f) % 360f
                                val target = bottleAngle.value + (if (animationsOn) 1440f else 0f) + delta
                                scope.launch {
                                    spinning = true
                                    activePrompt = null
                                    player = -1
                                    if (animationsOn) {
                                        bottleAngle.animateTo(
                                            targetValue = bottleAngle.value - 12f,
                                            animationSpec = tween(110, easing = MotionTokens.easeStandard)
                                        )
                                        bottleAngle.animateTo(
                                            targetValue = target,
                                            animationSpec = tween(
                                                durationMillis = MotionTokens.DURATION_WHEEL_SPIN,
                                                easing = MotionTokens.easeWheelDecel
                                            )
                                        )
                                    } else {
                                        bottleAngle.snapTo(target)
                                    }
                                    player = chosenIndex
                                    spinning = false
                                    feedback?.trigger(HapticEvent.WHEEL_LAND)
                                }
                            }
                        )
                    }
                    else -> {
                        FakeFrame3DStage(
                            props = FakeFrame3DProps(
                                scene = FakeFrame3DScene.WHEEL,
                                primaryFloat = wheelAngle.value,
                                countA = wheelPlayers.size.coerceAtLeast(1),
                                wheelSliceColors = wheelPlayers.map { slot ->
                                    wheelPalette[slot.colorIndex.mod(wheelPalette.size)].fill
                                },
                                wheelSliceLabels = wheelPlayers.map { slot ->
                                    slot.name.take(8)
                                },
                                wheelSliceTextColors = wheelPlayers.map { slot ->
                                    wheelPalette[slot.colorIndex.mod(wheelPalette.size)].onFill
                                }
                            ),
                            interactiveDrag = !spinning,
                            modifier = Modifier
                                .widthIn(max = 360.dp)
                                .fillMaxWidth(0.88f)
                                .aspectRatio(1f)
                                .clip(expressiveCardShape(1))
                        ) {
                        Box(contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(246.dp)
                            .graphicsLayer { rotationZ = wheelAngle.value }
                            .drawWithCache {
                                val count = wheelPlayers.size.coerceAtLeast(1)
                                val sweep = 360f / count
                                val rimWidth = 8.dp.toPx()
                                val arcInset = rimWidth * 0.55f
                                val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
                                val arcTopLeft = Offset(arcInset, arcInset)
                                val borderStroke = Stroke(width = 2.5.dp.toPx())
                                val rimStroke = Stroke(width = rimWidth)
                                val outerStroke = Stroke(width = 1.5.dp.toPx())
                                val textYOffset = 4.dp.toPx()
                                val textRadius = arcSize.width * 0.31f
                                val pegRadius = size.minDimension * 0.5f - rimWidth * 0.5f
                                val pegDotRadius = 3.2.dp.toPx()
                                val pegHaloRadius = 4.6.dp.toPx()
                                val cX = size.width / 2f
                                val cY = size.height / 2f
                                val cachedPegs = List(count) { i ->
                                    val rad = Math.toRadians((-90f + i * sweep).toDouble())
                                    Offset(
                                        cX + cos(rad).toFloat() * pegRadius,
                                        cY + sin(rad).toFloat() * pegRadius
                                    )
                                }
                                val cachedSlices = wheelPlayers.mapIndexed { i, slot ->
                                    val spec = wheelPalette[slot.colorIndex.mod(wheelPalette.size)]
                                    val ink = spec.onFill
                                    val midDeg = -90f + (i + 0.5f) * sweep
                                    val rad = Math.toRadians(midDeg.toDouble())
                                    Triple(
                                        -90f + i * sweep,
                                        spec.fill,
                                        Pair(
                                            Offset(
                                                cX + cos(rad).toFloat() * textRadius,
                                                cY + sin(rad).toFloat() * textRadius + textYOffset
                                            ),
                                            android.graphics.Color.argb(
                                                255,
                                                (ink.red * 255).toInt(),
                                                (ink.green * 255).toInt(),
                                                (ink.blue * 255).toInt()
                                            ) to slot.name.take(8)
                                        )
                                    )
                                }
                                onDrawBehind {
                                    cachedSlices.forEach { (startAngle, fill, labelMeta) ->
                                        drawArc(
                                            color = fill,
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = true,
                                            topLeft = arcTopLeft,
                                            size = arcSize
                                        )
                                        drawArc(
                                            color = p.bg,
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = true,
                                            topLeft = arcTopLeft,
                                            size = arcSize,
                                            style = borderStroke
                                        )
                                        drawIntoCanvas { canvas ->
                                            wheelPaint.color = labelMeta.second.first
                                            canvas.nativeCanvas.drawText(
                                                labelMeta.second.second,
                                                labelMeta.first.x,
                                                labelMeta.first.y,
                                                wheelPaint
                                            )
                                        }
                                    }
                                    drawCircle(
                                        color = p.surfaceHighest,
                                        radius = pegRadius,
                                        center = Offset(cX, cY),
                                        style = rimStroke
                                    )
                                    drawCircle(
                                        color = p.outline.copy(alpha = 0.65f),
                                        radius = size.minDimension * 0.5f - outerStroke.width * 0.5f,
                                        center = Offset(cX, cY),
                                        style = outerStroke
                                    )
                                    cachedPegs.forEach { peg ->
                                        drawCircle(color = p.bg, radius = pegHaloRadius, center = peg)
                                        drawCircle(color = p.lemon, radius = pegDotRadius, center = peg)
                                    }
                                }
                            }
                    )
                    Canvas(Modifier.size(54.dp)) {
                        drawCircle(color = p.surfaceHighest, radius = 25.dp.toPx(), center = center)
                        drawCircle(color = p.surface, radius = 20.dp.toPx(), center = center)
                        drawCircle(color = p.outline.copy(alpha = 0.8f), radius = 25.dp.toPx(), center = center, style = Stroke(width = 1.5.dp.toPx()))
                        drawCircle(color = p.coral, radius = 6.dp.toPx(), center = center)
                    }

                    // Pointer flapper at 12 o'clock (pivots mechanically on every peg crossing)
                    Spacer(
                        Modifier
                            .align(Alignment.TopCenter)
                            .size(width = 30.dp, height = 26.dp)
                            .graphicsLayer {
                                rotationZ = pointerFlick.value
                                transformOrigin = TransformOrigin(0.5f, 0.16f)
                            }
                            .drawWithCache {
                                val flapper = Path().apply {
                                    moveTo(size.width * 0.20f, size.height * 0.08f)
                                    lineTo(size.width * 0.80f, size.height * 0.08f)
                                    quadraticTo(size.width * 0.86f, size.height * 0.30f, size.width * 0.53f, size.height * 0.94f)
                                    quadraticTo(size.width * 0.50f, size.height * 1.00f, size.width * 0.47f, size.height * 0.94f)
                                    quadraticTo(size.width * 0.14f, size.height * 0.30f, size.width * 0.20f, size.height * 0.08f)
                                    close()
                                }
                                val strokeSpec = Stroke(width = 2.dp.toPx())
                                val pivotPos = Offset(size.width * 0.5f, size.height * 0.24f)
                                val pivotR = 3.2.dp.toPx()
                                onDrawBehind {
                                    drawPath(flapper, p.lemon)
                                    drawPath(flapper, p.bg, style = strokeSpec)
                                    drawCircle(
                                        color = p.surfaceHighest,
                                        radius = pivotR,
                                        center = pivotPos
                                    )
                                }
                            }
                    )
                        }
                        }

                ExpressivePrimaryButton(
                    label = if (spinning) "Spinning…" else "Spin for a player",
                    containerColor = p.lemon,
                    contentColor = p.onLemon,
                    enabled = !spinning && s.playerSlots.isNotEmpty(),
                    animationsOn = animationsOn,
                    onClick = {
                        val count = s.playerSlots.size.coerceAtLeast(1)
                        val chosenIndex = partyRng.nextInt(count)
                        val sweep = 360f / count
                        val desiredMod = ((-((chosenIndex + 0.5f) * sweep)) % 360f + 360f) % 360f
                        val curMod = ((wheelAngle.value % 360f) + 360f) % 360f
                        val delta = ((desiredMod - curMod) + 360f) % 360f
                        val extra = if (animationsOn) 1800f else 0f
                        val target = wheelAngle.value + extra + delta

                        scope.launch {
                            spinning = true
                            activePrompt = null
                            player = -1
                            notice = ""
                            if (animationsOn) {
                                // Brief anticipation pull-back before launching into smooth deceleration
                                wheelAngle.animateTo(
                                    targetValue = wheelAngle.value - 10f,
                                    animationSpec = tween(durationMillis = 110, easing = MotionTokens.easeStandard)
                                )
                            }
                            spinStartAngle = wheelAngle.value
                            spinTargetAngle = target
                            if (animationsOn) {
                                wheelAngle.animateTo(
                                    targetValue = target,
                                    animationSpec = tween(
                                        durationMillis = MotionTokens.DURATION_WHEEL_SPIN,
                                        easing = MotionTokens.easeWheelDecel
                                    )
                                )
                                wheelAngle.animateTo(
                                    targetValue = target + 2.5f,
                                    animationSpec = tween(durationMillis = 90, easing = MotionTokens.easeStandard)
                                )
                                wheelAngle.animateTo(
                                    targetValue = target,
                                    animationSpec = MotionTokens.bouncySpring()
                                )
                                pointerFlick.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 700f))
                            } else {
                                wheelAngle.snapTo(target)
                            }
                            player = chosenIndex
                            spinning = false
                            feedback?.trigger(HapticEvent.WHEEL_LAND)
                        }
                    }
                )
                    }
                }

                if (player in s.playerSlots.indices) {
                    val chosen = s.playerSlots[player]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlayerAvatar(player = chosen, index = player, size = 40.dp)
                        Text("${chosen.name}'s turn", style = MaterialTheme.typography.titleLarge, color = p.text)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExpressiveSecondaryButton(
                            label = "Truth ($unusedTruths)",
                            containerColor = p.sky,
                            contentColor = p.onSky,
                            animationsOn = animationsOn,
                            onClick = { drawPrompt(isDare = false) },
                            modifier = Modifier.weight(1f)
                        )
                        ExpressiveSecondaryButton(
                            label = "Dare ($unusedDares)",
                            containerColor = p.pink,
                            contentColor = p.onPink,
                            animationsOn = animationsOn,
                            onClick = { drawPrompt(isDare = true) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (prompts.isEmpty()) {
                        ExpressiveChip(
                            label = "Load starter party pack (48)",
                            selected = false,
                            selectedColor = p.coral,
                            selectedContentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = { loadStarterPacks(PARTY_STARTER_PACKS, "starter deck") }
                        )
                    }
                }
            }
        }

        if (notice.isNotBlank()) {
            Text(
                text = notice,
                color = if (noticeError) p.dangerText else p.successText,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        ExpressiveSwitchRow(
            title = "60-second card timer",
            subtitle = "Optional countdown (completed: $completedCount · passed: $skipsUsed)",
            checked = optionalTimerEnabled,
            animationsOn = animationsOn,
            onCheckedChange = { optionalTimerEnabled = it }
        )

        // Custom prompt deck builder + plain-text importer
        Surface(
            shape = expressiveCardShape(1),
            color = p.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(Spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Text("Build your deck", style = MaterialTheme.typography.titleLarge, color = p.text)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    ExpressiveChip(
                        label = "Truth",
                        selected = !addAsDare,
                        selectedColor = p.sky,
                        selectedContentColor = p.onSky,
                        animationsOn = animationsOn,
                        onClick = { addAsDare = false }
                    )
                    ExpressiveChip(
                        label = "Dare",
                        selected = addAsDare,
                        selectedColor = p.pink,
                        selectedContentColor = p.onPink,
                        animationsOn = animationsOn,
                        onClick = { addAsDare = true }
                    )
                }

                fun submitDraft() {
                    val clean = entry.trim().replace(Regex("\\s+"), " ").take(PARTY_MAX_PROMPT_CHARS)
                    if (clean.isEmpty()) {
                        noticeError = true
                        notice = "Enter a prompt first."
                        feedback?.trigger(HapticEvent.ERROR)
                        return
                    }
                    val duplicate = prompts.any { it.dare == addAsDare && it.text.equals(clean, ignoreCase = true) }
                    if (duplicate) {
                        noticeError = true
                        notice = "That exact prompt is already in the deck."
                        feedback?.trigger(HapticEvent.ERROR)
                        return
                    }
                    savePrompts(prompts + PartyPrompt(addAsDare, clean))
                    entry = ""
                    noticeError = false
                    notice = "Added ${if (addAsDare) "dare" else "truth"} to custom deck."
                    feedback?.trigger(HapticEvent.SUCCESS)
                }

                var entryFocused by remember { mutableStateOf(false) }
                TextField(
                    value = entry,
                    onValueChange = { entry = it.take(PARTY_MAX_PROMPT_CHARS) },
                    label = { Text("Write a prompt", color = p.textMuted) },
                    singleLine = true,
                    shape = FakeFrameShapes.medium,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = p.text,
                        unfocusedTextColor = p.text,
                        focusedContainerColor = p.surfaceHigh,
                        unfocusedContainerColor = p.surfaceHigh,
                        cursorColor = p.coral,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitDraft() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { entryFocused = it.isFocused }
                        .then(if (entryFocused) Modifier.border(1.5.dp, p.lemon, FakeFrameShapes.medium) else Modifier)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    ExpressiveSecondaryButton(
                        label = "Add to deck",
                        containerColor = p.coral,
                        contentColor = p.onCoral,
                        enabled = entry.isNotBlank(),
                        animationsOn = animationsOn,
                        onClick = { submitDraft() },
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveSecondaryButton(
                        label = "Import .txt file",
                        animationsOn = animationsOn,
                        onClick = { importer.launch(arrayOf("text/plain", "text/*")) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    "One prompt per line: 'Truth: ...' or 'Dare: ...' (max 256 KB).",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )

                val existingPromptKeys = remember(prompts) {
                    prompts.mapTo(HashSet()) { it.dare to it.text.lowercase() }
                }
                val totalStarterPrompts = PARTY_STARTER_PACKS.sumOf { it.prompts.size }
                val allStarterLoaded = remember(existingPromptKeys) {
                    PARTY_STARTER_PACKS.all { pack ->
                        pack.prompts.all { (it.dare to it.text.lowercase()) in existingPromptKeys }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        "Quick starter packs",
                        style = MaterialTheme.typography.titleMedium,
                        color = p.text
                    )
                    Text(
                        "Original party, movie night and bold prompts you can customize anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        PARTY_STARTER_PACKS.forEach { pack ->
                            val loaded = pack.prompts.all {
                                (it.dare to it.text.lowercase()) in existingPromptKeys
                            }
                            ExpressiveChip(
                                label = if (loaded) "${pack.title} (Added)" else "${pack.title} (+${pack.prompts.size})",
                                selected = loaded,
                                selectedColor = p.sky,
                                selectedContentColor = p.onSky,
                                animationsOn = animationsOn,
                                onClick = { loadStarterPacks(listOf(pack), pack.title) }
                            )
                        }
                        ExpressiveChip(
                            label = if (allStarterLoaded) "All packs (Added)" else "All 4 packs (+$totalStarterPrompts)",
                            selected = allStarterLoaded,
                            selectedColor = p.coral,
                            selectedContentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = { loadStarterPacks(PARTY_STARTER_PACKS, "starter pack") }
                        )
                    }
                }

                if (prompts.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveTextAction(
                            label = if (showDeckManager) "Hide custom deck" else "View deck (${prompts.size})",
                            color = p.accentText,
                            onClick = { showDeckManager = !showDeckManager }
                        )
                        ExpressiveTextAction(
                            label = "Clear deck",
                            color = p.dangerText,
                            onClick = { confirmClearDeck = true }
                        )
                    }
                }

                if (showDeckManager && prompts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        prompts.take(30).forEach { prompt ->
                            androidx.compose.runtime.key(prompt.dare, prompt.text) {
                                Surface(
                                    shape = FakeFrameShapes.medium,
                                    color = p.surfaceHigh,
                                    border = BorderStroke(1.dp, p.outline.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                    ) {
                                        Text(
                                            text = if (prompt.dare) "DARE" else "TRUTH",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (prompt.dare) p.dangerText else p.infoText
                                        )
                                        Text(
                                            text = prompt.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.text,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            onClick = {
                                                savePrompts(prompts.filterNot { it == prompt })
                                                feedback?.trigger(HapticEvent.TAP)
                                            },
                                            shape = FakeFrameShapes.pill,
                                            color = p.surface,
                                            modifier = Modifier
                                                .size(SizeTokens.minTouchTarget)
                                                .semantics { contentDescription = "Remove prompt ${prompt.text}" }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                TrashRemoveIcon(tint = p.dangerText, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClearDeck) {
        AlertDialog(
            onDismissRequest = { confirmClearDeck = false },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text("Clear custom prompt deck?") },
            text = { Text("All ${prompts.size} custom truths and dares will be removed from this device.") },
            confirmButton = {
                ExpressiveTextAction(
                    label = "Clear",
                    color = p.dangerText,
                    onClick = {
                        confirmClearDeck = false
                        savePrompts(emptyList())
                        used = emptySet()
                        activePrompt = null
                        noticeError = false
                        notice = "Cleared custom deck."
                    }
                )
            },
            dismissButton = {
                ExpressiveTextAction(
                    label = "Cancel",
                    color = p.text,
                    onClick = { confirmClearDeck = false }
                )
            }
        )
    }
}
