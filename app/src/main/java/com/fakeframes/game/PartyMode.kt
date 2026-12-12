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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
            prefs.edit().putString("items", json.toString()).apply()
        }
    }

    var notice by remember { mutableStateOf("") }
    var noticeError by remember { mutableStateOf(false) }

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
        val flipAngle by animateFloatAsState(
            targetValue = if (flipSide) 360f else 0f,
            animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FLIP, easing = MotionTokens.easeFlip) else tween(0),
            label = "cardFlip"
        )
        val density = LocalDensity.current.density

        val lifecycleOwner = LocalLifecycleOwner.current
        var lifecycleStarted by remember(lifecycleOwner) {
            mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        }
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, _ ->
                lifecycleStarted = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
        val timerScale = if (optionalTimerEnabled && secondsRemaining in 1..10 && animationsOn && lifecycleStarted) {
            val inf = rememberInfiniteTransition(label = "timerPulse")
            val scale by inf.animateFloat(
                initialValue = 1f,
                targetValue = 1.06f,
                animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
                label = "timerScale"
            )
            scale
        } else {
            1f
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = p.surface,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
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
                    shape = CircleShape,
                    color = if (isDare) p.pink else p.sky
                ) {
                    Text(
                        text = if (isDare) "Dare" else "Truth",
                        color = if (isDare) p.onPink else p.onSky,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                Text(
                    text = "Passed: $skipsUsed",
                    style = MaterialTheme.typography.labelLarge,
                    color = p.textMuted
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PlayerAvatar(player = chosenPlayer, index = player, size = 50.dp)
                Column {
                    Text("Up next", style = MaterialTheme.typography.labelMedium, color = p.textMuted)
                    Text(chosenPlayer.name, style = MaterialTheme.typography.headlineMedium, color = p.text)
                }
            }

            ExpressiveHeroCard(
                cornerIndex = if (isDare) 0 else 1,
                containerColor = cardBg,
                blobColor = blobColor,
                modifier = Modifier.graphicsLayer {
                    val rot = flipAngle % 360f
                    rotationY = if (rot > 180f) rot - 360f else rot
                    cameraDistance = 12f * density
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1E0B24).copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = if (isDare) "DARE" else "TRUTH",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Text(
                        text = currentCard.text,
                        color = cardFg,
                        style = MaterialTheme.typography.displaySmall
                    )
                    Text(
                        text = if (optionalTimerEnabled) {
                            if (secondsRemaining > 0) "Optional timer: ${secondsRemaining}s left · Anyone can pass"
                            else "Time's up · Optional timer (pass anytime)"
                        } else {
                            "Optional prompt · Anyone may pass at no penalty"
                        },
                        color = cardFg.copy(alpha = 0.88f),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.graphicsLayer {
                            scaleX = timerScale
                            scaleY = timerScale
                        }
                    )
                }
            }

            if (notice.isNotBlank()) {
                Text(
                    text = notice,
                    color = if (noticeError) p.pink else p.mint,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
        return
    }

    // Main Spotlight Shuffle Wheel + Participant Deck Screen (matches 05-spill-or-thrill-setup.png styling)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = p.surface,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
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
                Text("Spotlight Shuffle", style = MaterialTheme.typography.headlineLarge, color = p.text)
                Text(
                    "Truths: $totalTruths ($unusedTruths unused) · Dares: $totalDares ($unusedDares unused)",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.textMuted
                )
            }
            Surface(
                shape = CircleShape,
                color = p.surface,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        feedback?.trigger(HapticEvent.TAP)
                        onShowHelp()
                    }
                    .semantics { contentDescription = "How to play Spotlight Shuffle" }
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
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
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
                    Canvas(
                        Modifier
                            .align(Alignment.TopCenter)
                            .size(width = 30.dp, height = 26.dp)
                            .graphicsLayer {
                                rotationZ = pointerFlick.value
                                transformOrigin = TransformOrigin(0.5f, 0.16f)
                            }
                    ) {
                        val flapper = Path().apply {
                            moveTo(size.width * 0.20f, size.height * 0.08f)
                            lineTo(size.width * 0.80f, size.height * 0.08f)
                            quadraticTo(size.width * 0.86f, size.height * 0.30f, size.width * 0.53f, size.height * 0.94f)
                            quadraticTo(size.width * 0.50f, size.height * 1.00f, size.width * 0.47f, size.height * 0.94f)
                            quadraticTo(size.width * 0.14f, size.height * 0.30f, size.width * 0.20f, size.height * 0.08f)
                            close()
                        }
                        drawPath(flapper, p.lemon)
                        drawPath(flapper, p.bg, style = Stroke(width = 2.dp.toPx()))
                        drawCircle(
                            color = p.surfaceHighest,
                            radius = 3.2.dp.toPx(),
                            center = Offset(size.width * 0.5f, size.height * 0.24f)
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
                }
            }
        }

        if (notice.isNotBlank()) {
            Text(
                text = notice,
                color = if (noticeError) p.pink else p.mint,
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
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Build your deck", style = MaterialTheme.typography.titleLarge, color = p.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

                OutlinedTextField(
                    value = entry,
                    onValueChange = { entry = it.take(PARTY_MAX_PROMPT_CHARS) },
                    label = { Text("Write a prompt") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = p.text,
                        unfocusedTextColor = p.text,
                        focusedBorderColor = p.lemon,
                        unfocusedBorderColor = p.outline,
                        focusedLabelColor = p.lemon,
                        unfocusedLabelColor = p.textMuted
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitDraft() }),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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

                if (prompts.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { showDeckManager = !showDeckManager }) {
                            Text(if (showDeckManager) "Hide custom deck" else "View deck (${prompts.size})", color = p.lemon)
                        }
                        TextButton(onClick = { confirmClearDeck = true }) {
                            Text("Clear deck", color = p.pink)
                        }
                    }
                }

                if (showDeckManager && prompts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        prompts.take(30).forEach { prompt ->
                            androidx.compose.runtime.key(prompt.dare, prompt.text) {
                                Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = p.surfaceHigh,
                                border = BorderStroke(1.dp, p.outline.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (prompt.dare) "DARE" else "TRUTH",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (prompt.dare) p.pink else p.sky
                                    )
                                    Text(
                                        text = prompt.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = p.text,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            savePrompts(prompts.filterNot { it == prompt })
                                            feedback?.trigger(HapticEvent.TAP)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text("Remove", color = p.textMuted)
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
                TextButton(onClick = {
                    confirmClearDeck = false
                    savePrompts(emptyList())
                    used = emptySet()
                    activePrompt = null
                    noticeError = false
                    notice = "Cleared custom deck."
                }) { Text("Clear", color = p.pink) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDeck = false }) { Text("Cancel", color = p.text) }
            }
        )
    }
}
