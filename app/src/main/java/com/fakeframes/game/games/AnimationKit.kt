package com.fakeframes.game.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fakeframes.game.CrownIcon
import com.fakeframes.game.FakeFrameShapes
import com.fakeframes.game.HapticEvent
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalFeedback
import com.fakeframes.game.MotionTokens
import com.fakeframes.game.PlayerAvatar
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.SizeTokens
import com.fakeframes.game.Spacing
import kotlinx.coroutines.delay

/**
 * Shared 49-game Motion & Animation Kit.
 * Every motion primitive adheres to GPU-only `graphicsLayer` transforms,
 * pauses on background, and collapses cleanly when `animationsOn == false`.
 */

@Composable
fun StaggerIn(
    index: Int,
    animationsOn: Boolean,
    content: @Composable () -> Unit
) {
    if (!animationsOn) {
        content()
        return
    }
    var shown by remember { mutableStateOf(false) }
    val alphaAnim = remember { Animatable(0f) }
    val offsetPx = with(LocalDensity.current) { 12.dp.toPx() }
    val transY = remember { Animatable(offsetPx) }

    LaunchedEffect(Unit) {
        if (!shown) {
            delay((index.coerceAtMost(MotionTokens.MAX_STAGGER_ITEMS) * MotionTokens.STAGGER_STEP_MS).toLong())
            alphaAnim.animateTo(1f, tween(MotionTokens.DURATION_BASE, easing = MotionTokens.easeStandard))
            shown = true
        }
    }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(MotionTokens.MAX_STAGGER_ITEMS) * MotionTokens.STAGGER_STEP_MS).toLong())
        transY.animateTo(0f, tween(MotionTokens.DURATION_BASE, easing = MotionTokens.easeStandard))
    }

    Box(
        modifier = Modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = transY.value
        }
    ) {
        content()
    }
}

@Composable
fun DealCard(
    cardKey: Any?,
    animationsOn: Boolean,
    modifier: Modifier = Modifier,
    index: Int = 0,
    content: @Composable () -> Unit
) {
    if (!animationsOn) {
        Box(modifier) { content() }
        return
    }
    val offsetPx = with(LocalDensity.current) { 48.dp.toPx() }
    val tx = remember { Animatable(offsetPx) }
    val rot = remember { Animatable(4f) }
    val alphaA = remember { Animatable(0f) }

    LaunchedEffect(cardKey) {
        tx.snapTo(offsetPx)
        rot.snapTo(4f)
        alphaA.snapTo(0f)
        delay((index.coerceAtMost(6) * MotionTokens.STAGGER_STEP_MS).toLong())
        alphaA.animateTo(1f, tween(MotionTokens.DURATION_FAST, easing = MotionTokens.easeStandard))
    }
    LaunchedEffect(cardKey) {
        delay((index.coerceAtMost(6) * MotionTokens.STAGGER_STEP_MS).toLong())
        tx.animateTo(0f, MotionTokens.bouncySpring())
    }
    LaunchedEffect(cardKey) {
        delay((index.coerceAtMost(6) * MotionTokens.STAGGER_STEP_MS).toLong())
        rot.animateTo(0f, MotionTokens.bouncySpring())
    }

    Box(
        modifier = modifier.graphicsLayer {
            translationX = tx.value
            rotationZ = rot.value
            alpha = alphaA.value
        }
    ) {
        content()
    }
}

@Composable
fun ResultPop(
    popKey: Any?,
    animationsOn: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!animationsOn) {
        Box(modifier) { content() }
        return
    }
    val scale = remember { Animatable(0.72f) }
    val alphaA = remember { Animatable(0f) }
    LaunchedEffect(popKey) {
        scale.snapTo(0.72f)
        alphaA.snapTo(0f)
        alphaA.animateTo(1f, tween(MotionTokens.DURATION_FAST))
    }
    LaunchedEffect(popKey) {
        scale.animateTo(1f, MotionTokens.bouncySpring())
    }
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
            alpha = alphaA.value
        }
    ) {
        content()
    }
}

@Composable
fun RevealWipe(
    revealKey: Any?,
    flashColor: Color,
    animationsOn: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!animationsOn) {
        Box(modifier) { content() }
        return
    }
    val scale = remember { Animatable(0.84f) }
    val flashAlpha = remember { Animatable(0.45f) }
    LaunchedEffect(revealKey) {
        scale.snapTo(0.84f)
        flashAlpha.snapTo(0.45f)
        scale.animateTo(1f, MotionTokens.bouncySpring())
    }
    LaunchedEffect(revealKey) {
        flashAlpha.animateTo(0f, tween(MotionTokens.DURATION_SLOW, easing = MotionTokens.easeStandard))
    }
    Box(
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
    ) {
        content()
        if (flashAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = flashAlpha.value }
                    .clip(FakeFrameShapes.card)
                    .background(flashColor)
            )
        }
    }
}

/** Uniformly pre-picks [targetIndex], then sweeps highlights with haptics (tap to skip). */
@Composable
fun ShuffleHighlight(
    players: List<PlayerSlot>,
    targetIndex: Int,
    animationsOn: Boolean,
    onDone: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    var highlighted by remember(targetIndex, players.size) { mutableIntStateOf(0) }
    var settled by remember(targetIndex, players.size) { mutableStateOf(!animationsOn) }

    LaunchedEffect(targetIndex, players.size, animationsOn) {
        if (players.isEmpty() || !animationsOn) {
            highlighted = targetIndex.coerceIn(0, (players.size - 1).coerceAtLeast(0))
            settled = true
            onDone()
            return@LaunchedEffect
        }
        val n = players.size
        val hops = n * 2 + ((targetIndex - 0 + n) % n)
        for (step in 0..hops) {
            if (settled) break
            highlighted = step % n
            feedback?.trigger(HapticEvent.TICK)
            val delayMs = (65 + (step.toFloat() / hops.coerceAtLeast(1) * 145)).toLong()
            delay(delayMs)
        }
        highlighted = targetIndex.coerceIn(0, (n - 1).coerceAtLeast(0))
        settled = true
        feedback?.trigger(HapticEvent.CONFIRM)
        onDone()
    }

    Surface(
        shape = FakeFrameShapes.card,
        color = p.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !settled) {
                highlighted = targetIndex.coerceIn(0, (players.size - 1).coerceAtLeast(0))
                settled = true
                onDone()
            }
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (settled) "Picked: ${players.getOrNull(highlighted)?.name ?: "Player"}" else "Picking... (tap to skip)",
                style = MaterialTheme.typography.titleSmall,
                color = p.accentText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally)
            ) {
                players.take(8).forEachIndexed { idx, slot ->
                    val active = idx == highlighted
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                val s = if (active) 1.14f else 0.92f
                                scaleX = s
                                scaleY = s
                            }
                            .border(
                                width = if (active) 2.5.dp else 0.dp,
                                color = if (active) p.coral else Color.Transparent,
                                shape = FakeFrameShapes.pill
                            )
                            .padding(2.dp)
                    ) {
                        PlayerAvatar(player = slot, index = idx, size = 38.dp, animationsOn = animationsOn)
                    }
                }
            }
        }
    }
}

@Composable
fun BarGrowVoteRow(
    player: PlayerSlot,
    playerIndex: Int,
    votes: Int,
    maxVotes: Int,
    isWinner: Boolean,
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val ratio = if (maxVotes > 0) (votes.toFloat() / maxVotes.toFloat()).coerceIn(0f, 1f) else 0f
    val progress = remember(votes, maxVotes) { Animatable(if (animationsOn) 0f else ratio) }

    LaunchedEffect(votes, maxVotes, animationsOn) {
        if (!animationsOn) {
            progress.snapTo(ratio)
        } else {
            progress.snapTo(0f)
            delay((playerIndex.coerceAtMost(8) * 120L))
            progress.animateTo(ratio, tween(520, easing = MotionTokens.easeStandard))
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Box {
            PlayerAvatar(player = player, index = playerIndex, size = SizeTokens.avatarDefault, animationsOn = animationsOn)
            if (isWinner && votes > 0) {
                CrownIcon(
                    tint = p.lemon,
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.TopEnd)
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = player.name,
                color = p.text,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(FakeFrameShapes.pill)
                    .background(p.surfaceHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = progress.value
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .clip(FakeFrameShapes.pill)
                        .background(if (isWinner) p.coral else p.sky)
                )
            }
        }
        Text(
            text = "$votes",
            color = if (votes > 0) p.text else p.textMuted,
            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun pressScaleModifier(animationsOn: Boolean): Pair<MutableInteractionSource, Modifier> {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && animationsOn) 0.96f else 1f,
        animationSpec = if (animationsOn) MotionTokens.bouncySpring() else tween(0),
        label = "pressScale"
    )
    return src to Modifier.graphicsLayer {
        val sc = scaleState.value
        scaleX = sc
        scaleY = sc
    }
}

/**
 * Interactive semicircle Spectrum Dial with animated sweep needle and optional revealed target zone.
 */
@Composable
fun SpectrumDialCanvas(
    guessValue: Int,
    targetValue: Int?,
    revealTarget: Boolean,
    leftLabel: String,
    rightLabel: String,
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val needleAnim = remember { Animatable(-80f) }
    val targetAngle = ((guessValue.coerceIn(0, 100) / 100f) * 160f) - 80f

    LaunchedEffect(targetAngle, animationsOn) {
        if (!animationsOn) {
            needleAnim.snapTo(targetAngle)
        } else {
            needleAnim.animateTo(targetAngle, MotionTokens.bouncySpring())
        }
    }

    val revealExpandState = animateFloatAsState(
        targetValue = if (revealTarget) 1f else 0f,
        animationSpec = if (animationsOn) tween(450, easing = MotionTokens.easeStandard) else tween(0),
        label = "bandSweep"
    )

    Surface(
        shape = FakeFrameShapes.hero,
        color = p.surface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                val diameter = size.width.coerceAtMost(size.height * 1.9f) * 0.88f
                val stroke = 32f
                val left = (size.width - diameter) / 2f
                val top = size.height - diameter / 2f - 12f
                val arcSize = Size(diameter, diameter)

                // Base left + right soft spectrum arcs
                drawArc(
                    color = p.sky.copy(alpha = 0.30f),
                    startAngle = 180f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(left, top),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = p.lemon.copy(alpha = 0.30f),
                    startAngle = 270f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(left, top),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                // Revealed scoring zones around secret target
                val revealExpand = revealExpandState.value
                if (revealExpand > 0.01f && targetValue != null) {
                    val centerDeg = 180f + (targetValue.coerceIn(0, 100) / 100f) * 180f
                    val drawBand: (Float, Color) -> Unit = { widthDeg, col ->
                        val w = widthDeg * revealExpand
                        val start = (centerDeg - w / 2f).coerceIn(180f, 360f)
                        val end = (centerDeg + w / 2f).coerceIn(180f, 360f)
                        drawArc(
                            color = col,
                            startAngle = start,
                            sweepAngle = (end - start).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = Offset(left, top),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Butt)
                        )
                    }
                    drawBand(46f, p.coral.copy(alpha = 0.65f))
                    drawBand(28f, p.lemon.copy(alpha = 0.80f))
                    drawBand(12f, p.mint)
                }

                // Pivot and Needle
                val cx = size.width / 2f
                val cy = top + diameter / 2f
                val rad = Math.toRadians((needleAnim.value - 90f).toDouble())
                val len = diameter / 2f - stroke * 0.55f
                val tipX = cx + (Math.cos(rad) * len).toFloat()
                val tipY = cy + (Math.sin(rad) * len).toFloat()

                drawLine(
                    color = p.pink,
                    start = Offset(cx, cy),
                    end = Offset(tipX, tipY),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = p.pink, radius = 14f, center = Offset(tipX, tipY))
                drawCircle(color = p.text, radius = 16f, center = Offset(cx, cy))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = leftLabel,
                    color = p.infoText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = rightLabel,
                    color = p.accentText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

/** Smooth twinkling night backdrop for Hidden Role Night Phases; automatically pauses off-screen. */
@Composable
fun NightMoonHeader(
    title: String,
    subtitle: String,
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var activeLifecycle by remember { mutableStateOf(true) }
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, event ->
            activeLifecycle = when (event) {
                Lifecycle.Event.ON_RESUME, Lifecycle.Event.ON_START -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> activeLifecycle
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    val scalePulseState: State<Float>? = if (animationsOn && activeLifecycle) {
        val inf = rememberInfiniteTransition(label = "moonPulse")
        inf.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
            label = "moonScale"
        )
    } else null

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.lg)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer {
                    val sc = scalePulseState?.value ?: 1f
                    scaleX = sc
                    scaleY = sc
                }
                .clip(FakeFrameShapes.pill)
                .background(p.lemon)
        ) {
            Canvas(Modifier.size(38.dp)) {
                val w = size.width; val h = size.height
                val path = Path().apply {
                    moveTo(w * 0.62f, h * 0.14f)
                    cubicTo(w * 0.28f, h * 0.18f, w * 0.16f, h * 0.56f, w * 0.42f, h * 0.80f)
                    cubicTo(w * 0.56f, h * 0.92f, w * 0.80f, h * 0.84f, w * 0.86f, h * 0.68f)
                    cubicTo(w * 0.58f, h * 0.72f, w * 0.44f, h * 0.44f, w * 0.62f, h * 0.14f)
                    close()
                }
                drawPath(path, color = p.onLemon)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = p.text, fontWeight = FontWeight.ExtraBold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
        }
    }
}

/** Animated 16-bar waveform visual for Reverse Voice recording and playback. */
@Composable
fun LiveWaveformBars(
    active: Boolean,
    color: Color,
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var isForeground by remember { mutableStateOf(true) }
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, event ->
            isForeground = event.targetState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    val phaseState: State<Float>? = if (active && animationsOn && isForeground) {
        val inf = rememberInfiniteTransition(label = "wave")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 6.283f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
            label = "wavePhase"
        )
    } else null

    val baseHeights = remember { listOf(0.32f, 0.65f, 0.95f, 0.50f, 0.78f, 0.98f, 0.40f, 0.70f, 0.88f, 0.36f, 0.60f, 0.82f, 0.44f, 0.74f, 0.28f, 0.54f) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        baseHeights.forEachIndexed { i, hFrac ->
            val phaseOffset = i * 0.55f
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight(hFrac)
                    .graphicsLayer {
                        val modScale = if (active && animationsOn) {
                            val ph = phaseState?.value ?: 0f
                            0.55f + 0.45f * kotlin.math.abs(kotlin.math.sin((ph + phaseOffset).toDouble())).toFloat()
                        } else {
                            0.65f
                        }
                        scaleY = modScale
                    }
                    .clip(FakeFrameShapes.pill)
                    .background(color)
            )
        }
    }
}
