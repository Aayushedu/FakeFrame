package com.fakeframes.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalShowSnackbar = staticCompositionLocalOf<((String, String?, (() -> Unit)?) -> Unit)?> { null }

// ---------------------------- Inline Vector Icons ----------------------------

@Composable
fun FramePlayLogoIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val stroke = w * 0.085f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.22f),
            size = Size(w * 0.72f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = stroke)
        )
        val tri = Path().apply {
            moveTo(w * 0.43f, h * 0.36f)
            lineTo(w * 0.64f, h * 0.50f)
            lineTo(w * 0.43f, h * 0.64f)
            close()
        }
        drawPath(tri, tint)
    }
}

@Composable
fun SolidPlayTriangleIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val tri = Path().apply {
            moveTo(w * 0.34f, h * 0.24f)
            lineTo(w * 0.76f, h * 0.50f)
            lineTo(w * 0.34f, h * 0.76f)
            close()
        }
        drawPath(tri, tint)
    }
}

@Composable
fun FlameIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val outer = Path().apply {
            moveTo(w * 0.52f, h * 0.12f)
            cubicTo(w * 0.78f, h * 0.34f, w * 0.84f, h * 0.60f, w * 0.70f, h * 0.78f)
            cubicTo(w * 0.60f, h * 0.90f, w * 0.40f, h * 0.90f, w * 0.30f, h * 0.78f)
            cubicTo(w * 0.17f, h * 0.62f, w * 0.24f, h * 0.38f, w * 0.40f, h * 0.28f)
            lineTo(w * 0.42f, h * 0.44f)
            close()
        }
        drawPath(outer, tint, style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun WordSparkleIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val star = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.60f, h * 0.40f)
            lineTo(w * 0.88f, h * 0.50f)
            lineTo(w * 0.60f, h * 0.60f)
            lineTo(w * 0.50f, h * 0.88f)
            lineTo(w * 0.40f, h * 0.60f)
            lineTo(w * 0.12f, h * 0.50f)
            lineTo(w * 0.40f, h * 0.40f)
            close()
        }
        drawPath(star, tint)
    }
}

@Composable
fun ThemeContrastIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension * 0.36f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(tint, radius = r, center = c, style = Stroke(width = size.minDimension * 0.085f))
        drawArc(
            color = tint,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(c.x - r, c.y - r),
            size = Size(r * 2f, r * 2f)
        )
    }
}

@Composable
fun SettingsGearIcon(tint: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val minD = size.minDimension
            val outerRing = minD * 0.29f
            val strokeW = minD * 0.11f
            val innerHole = minD * 0.12f
            val teeth = List(8) { idx ->
                val rad = Math.toRadians((idx * 45.0))
                val r1 = minD * 0.33f
                val r2 = minD * 0.43f
                Offset(cx + cos(rad).toFloat() * r1, cy + sin(rad).toFloat() * r1) to
                    Offset(cx + cos(rad).toFloat() * r2, cy + sin(rad).toFloat() * r2)
            }
            onDrawBehind {
                teeth.forEach { (start, end) ->
                    drawLine(
                        color = tint,
                        start = start,
                        end = end,
                        strokeWidth = strokeW * 1.05f,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    color = tint,
                    radius = outerRing,
                    center = Offset(cx, cy),
                    style = Stroke(width = strokeW)
                )
                drawCircle(
                    color = tint,
                    radius = innerHole,
                    center = Offset(cx, cy),
                    style = Stroke(width = minD * 0.07f)
                )
            }
        }
    )
}

@Composable
fun UpdateArrowIcon(tint: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val sw = size.minDimension * 0.095f
            val arrow = Path().apply {
                moveTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.50f, h * 0.62f)
                moveTo(w * 0.32f, h * 0.46f)
                lineTo(w * 0.50f, h * 0.64f)
                lineTo(w * 0.68f, h * 0.46f)
            }
            val tray = Path().apply {
                moveTo(w * 0.22f, h * 0.68f)
                lineTo(w * 0.22f, h * 0.80f)
                lineTo(w * 0.78f, h * 0.80f)
                lineTo(w * 0.78f, h * 0.68f)
            }
            onDrawBehind {
                drawPath(arrow, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(tray, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    )
}

@Composable
fun ChevronBackIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val path = Path().apply {
            moveTo(w * 0.62f, h * 0.24f)
            lineTo(w * 0.36f, h * 0.50f)
            lineTo(w * 0.62f, h * 0.76f)
        }
        drawPath(path, tint, style = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun CloseCrossIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = w * 0.095f
        drawLine(tint, Offset(w * 0.28f, h * 0.28f), Offset(w * 0.72f, h * 0.72f), strokeWidth = s, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.72f, h * 0.28f), Offset(w * 0.28f, h * 0.72f), strokeWidth = s, cap = StrokeCap.Round)
    }
}

@Composable
fun TrashRemoveIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.085f
        // Lid bar + handle
        drawLine(tint, Offset(w * 0.22f, h * 0.28f), Offset(w * 0.78f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.40f, h * 0.18f), Offset(w * 0.60f, h * 0.18f), strokeWidth = sw, cap = StrokeCap.Round)
        // Can body
        val body = Path().apply {
            moveTo(w * 0.30f, h * 0.28f)
            lineTo(w * 0.35f, h * 0.80f)
            lineTo(w * 0.65f, h * 0.80f)
            lineTo(w * 0.70f, h * 0.28f)
        }
        drawPath(body, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Inner vertical ribs
        drawLine(tint, Offset(w * 0.44f, h * 0.42f), Offset(w * 0.45f, h * 0.66f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.56f, h * 0.42f), Offset(w * 0.55f, h * 0.66f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
    }
}

@Composable
fun CheckmarkIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.72f)
            lineTo(w * 0.78f, h * 0.30f)
        }
        drawPath(path, tint, style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun CrownIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.18f, h * 0.74f)
            lineTo(w * 0.22f, h * 0.34f)
            lineTo(w * 0.39f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.61f, h * 0.52f)
            lineTo(w * 0.78f, h * 0.34f)
            lineTo(w * 0.82f, h * 0.74f)
            close()
        }
        drawPath(p, tint)
    }
}

@Composable
fun HomeIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.16f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.48f)
            lineTo(w * 0.76f, h * 0.48f)
            lineTo(w * 0.76f, h * 0.82f)
            lineTo(w * 0.24f, h * 0.82f)
            lineTo(w * 0.24f, h * 0.48f)
            close()
        }
        drawPath(p, tint)
    }
}

@Composable
fun HelpQuestionIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        drawCircle(tint, radius = w * 0.40f, style = Stroke(width = w * 0.085f))
        val q = Path().apply {
            moveTo(w * 0.40f, h * 0.38f)
            cubicTo(w * 0.40f, h * 0.28f, w * 0.61f, h * 0.28f, w * 0.61f, h * 0.40f)
            cubicTo(w * 0.61f, h * 0.48f, w * 0.50f, h * 0.49f, w * 0.50f, h * 0.58f)
        }
        drawPath(q, tint, style = Stroke(width = w * 0.085f, cap = StrokeCap.Round))
        drawCircle(tint, radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.70f))
    }
}

@Composable
fun DevilMascotMark(accent: Color, ink: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(72.dp)) {
        val w = size.width; val h = size.height
        drawPath(
            Path().apply {
                moveTo(w * 0.16f, h * 0.36f)
                lineTo(w * 0.14f, h * 0.06f)
                lineTo(w * 0.38f, h * 0.24f)
                close()
            },
            accent
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.84f, h * 0.36f)
                lineTo(w * 0.86f, h * 0.06f)
                lineTo(w * 0.62f, h * 0.24f)
                close()
            },
            accent
        )
        drawCircle(accent, radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.54f))
        // Brow lines & smirk
        drawLine(ink, Offset(w * 0.31f, h * 0.40f), Offset(w * 0.43f, h * 0.45f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        drawLine(ink, Offset(w * 0.69f, h * 0.40f), Offset(w * 0.57f, h * 0.45f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
        drawCircle(ink, radius = w * 0.045f, center = Offset(w * 0.37f, h * 0.51f))
        drawCircle(ink, radius = w * 0.045f, center = Offset(w * 0.63f, h * 0.51f))
        drawArc(
            color = ink,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.32f, h * 0.56f),
            size = Size(w * 0.36f, h * 0.20f),
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun ArcadeGridIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val pad = w * 0.16f
        val cell = w * 0.28f
        val gap = w * 0.12f
        val cr = CornerRadius(w * 0.09f, w * 0.09f)
        drawRoundRect(tint, topLeft = Offset(pad, pad), size = Size(cell, cell), cornerRadius = cr)
        drawRoundRect(tint, topLeft = Offset(pad + cell + gap, pad), size = Size(cell, cell), cornerRadius = cr)
        drawRoundRect(tint, topLeft = Offset(pad, pad + cell + gap), size = Size(cell, cell), cornerRadius = cr)
        drawRoundRect(
            tint,
            topLeft = Offset(pad + cell + gap, pad + cell + gap),
            size = Size(cell, cell),
            cornerRadius = cr,
            style = Stroke(width = w * 0.08f)
        )
    }
}

@Composable
fun ClapperIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.085f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.36f),
            size = Size(w * 0.68f, h * 0.46f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = sw)
        )
        drawLine(tint, Offset(w * 0.16f, h * 0.30f), Offset(w * 0.80f, h * 0.16f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.26f), Offset(w * 0.42f, h * 0.36f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.56f, h * 0.21f), Offset(w * 0.64f, h * 0.36f), strokeWidth = sw * 0.85f, cap = StrokeCap.Round)
    }
}

@Composable
fun ForeheadCardIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.085f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.20f),
            size = Size(w * 0.64f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = sw)
        )
        drawLine(tint, Offset(w * 0.32f, h * 0.38f), Offset(w * 0.68f, h * 0.38f), strokeWidth = sw, cap = StrokeCap.Round)
        drawArc(
            color = tint,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, h * 0.62f),
            size = Size(w * 0.44f, h * 0.22f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun BanSlashIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.09f
        drawCircle(tint, radius = w * 0.36f, style = Stroke(width = sw))
        drawLine(tint, Offset(w * 0.26f, h * 0.74f), Offset(w * 0.74f, h * 0.26f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun PauseBarsIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val cr = CornerRadius(w * 0.08f, w * 0.08f)
        drawRoundRect(tint, topLeft = Offset(w * 0.26f, h * 0.22f), size = Size(w * 0.17f, h * 0.56f), cornerRadius = cr)
        drawRoundRect(tint, topLeft = Offset(w * 0.57f, h * 0.22f), size = Size(w * 0.17f, h * 0.56f), cornerRadius = cr)
    }
}

// ---------------------------- Reusable Expressive Primitives ----------------------------

@Composable
internal fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    animationsOn: Boolean
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && animationsOn) 0.96f else 1f,
        animationSpec = if (pressed) tween(MotionTokens.DURATION_FAST) else MotionTokens.bouncySpring(),
        label = "btnPressScale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun StaggeredEntry(
    index: Int,
    animationsOn: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!animationsOn) {
        Box(modifier) { content() }
        return
    }
    val anim = remember { Animatable(0f) }
    val delayMs = (index.coerceIn(0, MotionTokens.MAX_STAGGER_ITEMS) * MotionTokens.STAGGER_STEP_MS)
    LaunchedEffect(Unit) {
        if (delayMs > 0) delay(delayMs.toLong())
        anim.animateTo(1f, tween(MotionTokens.DURATION_BASE, easing = MotionTokens.easeStandard))
    }
    val offsetPx = with(LocalDensity.current) { 12.dp.toPx() }
    Box(
        modifier = modifier.graphicsLayer {
            val p = anim.value
            alpha = p
            translationY = (1f - p) * offsetPx
        }
    ) {
        content()
    }
}

@Composable
fun PinnedScreenScaffold(
    modifier: Modifier = Modifier,
    hasOuterBottomNav: Boolean = false,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalFakeFramePalette.current
    val scrollState = rememberScrollState()
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = Spacing.gutter, vertical = Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            content()
            if (bottomBar == null && !hasOuterBottomNav) {
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                )
            }
        }
        if (bottomBar != null) {
            Surface(
                color = p.bg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                        .padding(
                            start = Spacing.gutter,
                            end = Spacing.gutter,
                            top = Spacing.sm,
                            bottom = Spacing.lg
                        ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    bottomBar()
                }
            }
        }
    }
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalFakeFramePalette.current.textMuted
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier
    )
}

@Composable
fun ExpressivePrimaryButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean = true,
    animationsOn: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = {
            feedback?.trigger(HapticEvent.CONFIRM)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = ExpressivePrimaryButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = LocalFakeFramePalette.current.surfaceHigh,
            disabledContentColor = LocalFakeFramePalette.current.textMuted
        ),
        contentPadding = PaddingValues(horizontal = Spacing.gutter, vertical = Spacing.md),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SizeTokens.buttonPrimaryHeight)
            .pressScale(interactionSource, animationsOn)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(Spacing.sm))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ExpressiveSecondaryButton(
    label: String,
    containerColor: Color = LocalFakeFramePalette.current.surfaceHigh,
    contentColor: Color = LocalFakeFramePalette.current.text,
    enabled: Boolean = true,
    animationsOn: Boolean = true,
    borderColor: Color? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = {
            feedback?.trigger(HapticEvent.TAP)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = FakeFrameShapes.pill,
        border = borderColor?.let { BorderStroke(1.5.dp, it) },
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = LocalFakeFramePalette.current.surfaceHigh.copy(alpha = 0.72f),
            disabledContentColor = LocalFakeFramePalette.current.textMuted.copy(alpha = 0.75f)
        ),
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.md),
        modifier = modifier
            .heightIn(min = SizeTokens.buttonSecondaryHeight)
            .pressScale(interactionSource, animationsOn)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ExpressiveTextAction(
    label: String,
    color: Color = LocalFakeFramePalette.current.accentText,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalFeedback.current
    TextButton(
        onClick = {
            feedback?.trigger(HapticEvent.TAP)
            onClick()
        },
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm),
        modifier = modifier.heightIn(min = SizeTokens.minTouchTarget)
    ) {
        Text(
            text = label,
            color = if (enabled) color else LocalFakeFramePalette.current.textMuted.copy(alpha = 0.6f),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ExpressiveChip(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    selectedContentColor: Color,
    animationsOn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val bg by animateColorAsState(
        targetValue = if (selected) selectedColor else p.surface,
        animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST, easing = MotionTokens.easeStandard) else tween(0),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) selectedContentColor else p.text,
        animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST, easing = MotionTokens.easeStandard) else tween(0),
        label = "chipFg"
    )
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = {
            feedback?.trigger(HapticEvent.SELECT)
            onClick()
        },
        interactionSource = interactionSource,
        shape = CircleShape,
        color = bg,
        border = if (!selected) BorderStroke(1.dp, p.outline.copy(alpha = 0.35f)) else null,
        modifier = modifier
            .heightIn(min = 48.dp)
            .pressScale(interactionSource, animationsOn)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ExpressiveHeroCard(
    cornerIndex: Int,
    containerColor: Color,
    blobColor: Color,
    animationsOn: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = expressiveCardShape(cornerIndex)
    val feedback = LocalFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val inner: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .clip(shape)
                .drawWithCache {
                    val r = size.minDimension * 0.62f
                    val cx = if (cornerIndex % 2 == 0) size.width * 0.92f else size.width * 0.10f
                    val cy = if (cornerIndex % 2 == 0) size.height * 0.25f else size.height * 0.84f
                    val tint = blobColor.copy(alpha = 0.28f)
                    onDrawBehind {
                        drawCircle(color = tint, radius = r, center = Offset(cx, cy))
                    }
                }
        ) {
            content()
        }
    }
    if (onClick != null) {
        Surface(
            onClick = {
                feedback?.trigger(HapticEvent.TAP)
                onClick()
            },
            interactionSource = interactionSource,
            shape = shape,
            color = containerColor,
            modifier = modifier
                .fillMaxWidth()
                .pressScale(interactionSource, animationsOn)
        ) {
            inner()
        }
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            modifier = modifier.fillMaxWidth()
        ) {
            inner()
        }
    }
}

@Composable
fun PlayerAvatar(
    player: PlayerSlot,
    index: Int,
    size: Dp = SizeTokens.avatarDefault,
    animationsOn: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentDescription: String? = null,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val palette = playerColorPalette(p)
    val spec = palette[player.colorIndex.mod(palette.size)]
    val initial = player.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    val shape = avatarShapeForIndex(index)
    val interactionSource = remember { MutableInteractionSource() }
    val boxModifier = if (onClick != null) {
        modifier
            .defaultMinSize(minWidth = SizeTokens.minTouchTarget, minHeight = SizeTokens.minTouchTarget)
            .size(size.coerceAtLeast(SizeTokens.minTouchTarget))
            .pressScale(interactionSource, animationsOn)
            .clip(shape)
            .background(spec.fill)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier
            )
    } else {
        modifier
            .size(size)
            .clip(shape)
            .background(spec.fill)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = boxModifier
    ) {
        Text(
            text = initial,
            color = spec.onFill,
            style = if (size >= 56.dp) MaterialTheme.typography.displayLarge else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun ScoreTile(
    player: PlayerSlot,
    index: Int,
    score: Int,
    pulse: Boolean,
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val spec = playerColorPalette(p)[player.colorIndex.mod(20)]
    var previousScore by remember(player.id) { mutableIntStateOf(score) }
    val scoreBump = remember(player.id) { Animatable(1f) }
    LaunchedEffect(score) {
        if (score != previousScore) {
            previousScore = score
            if (animationsOn) {
                scoreBump.snapTo(1.16f)
                scoreBump.animateTo(1f, MotionTokens.bouncySpring())
            }
        }
    }
    val animatedScore by animateIntAsState(
        targetValue = score,
        animationSpec = if (animationsOn) tween(MotionTokens.DURATION_BASE) else tween(0),
        label = "scoreVal"
    )
    val scale by animateFloatAsState(
        targetValue = if (pulse && animationsOn) 1.05f else 1f,
        animationSpec = MotionTokens.bouncySpring(),
        label = "tilePulse"
    )
    Surface(
        shape = FakeFrameShapes.medium,
        color = spec.fill,
        modifier = modifier
            .defaultMinSize(minWidth = 64.dp)
            .graphicsLayer {
                val sc = scale * scoreBump.value
                scaleX = sc
                scaleY = sc
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = player.name,
                color = spec.onFill,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = animatedScore.toString(),
                color = spec.onFill,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun EqualScoreboardGrid(
    playerSlots: List<PlayerSlot>,
    scores: Map<Int, Int>,
    highlightedIndices: Set<Int>,
    animationsOn: Boolean,
    columns: Int = 4,
    modifier: Modifier = Modifier
) {
    val rows = playerSlots.mapIndexed { idx, slot -> idx to slot }.chunked(columns)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                rowItems.forEach { (idx, slot) ->
                    androidx.compose.runtime.key(slot.id) {
                        ScoreTile(
                            player = slot,
                            index = idx,
                            score = scores[slot.id] ?: 0,
                            pulse = idx in highlightedIndices,
                            animationsOn = animationsOn,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                repeat((columns - rowItems.size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun ExpressiveSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    animationsOn: Boolean,
    containerColor: Color = LocalFakeFramePalette.current.surface,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val trackColor = if (checked) p.mint else p.toggleOffTrack
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = if (animationsOn) MotionTokens.bouncySpring() else tween(0),
        label = "toggleThumb"
    )
    val thumbColor = if (checked) p.onMint else Color.White

    Surface(
        shape = FakeFrameShapes.card,
        color = containerColor,
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Switch,
                onClickLabel = title
            ) {
                feedback?.trigger(HapticEvent.SELECT)
                onCheckedChange(!checked)
            }
            .semantics {
                contentDescription = title
                stateDescription = if (checked) "On" else "Off"
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = p.text)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.textMuted)
                }
            }
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = 30.dp)
                    .clip(CircleShape)
                    .background(trackColor),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(thumbColor)
                )
            }
        }
    }
}

@Composable
fun ThemePreviewCard(
    palette: FakeFramePalette,
    selected: Boolean,
    animationsOn: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val borderColor = if (selected) active.lemon else active.outline.copy(alpha = 0.25f)
    val borderWidth = if (selected) 2.5.dp else 1.dp
    Surface(
        onClick = {
            feedback?.trigger(HapticEvent.SELECT)
            onClick()
        },
        shape = RoundedCornerShape(24.dp),
        color = palette.surface,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier.heightIn(min = 104.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                palette.dotColors.forEach { dot ->
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(dot)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = palette.label,
                    color = palette.text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    CheckmarkIcon(
                        tint = palette.text,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CountdownRing(
    secondsLeft: Int,
    totalSeconds: Int,
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val targetFraction = (secondsLeft.toFloat() / totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val smoothFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (animationsOn) tween(300, easing = LinearEasing) else tween(0),
        label = "ringSweep"
    )
    val inWarning = secondsLeft <= 10
    val ringColor = if (inWarning) p.coral else p.mint
    val trackColor = p.outline.copy(alpha = 0.30f)

    var prevSeconds by remember { mutableIntStateOf(secondsLeft) }
    val zeroShake = remember { Animatable(0f) }
    LaunchedEffect(secondsLeft) {
        if (prevSeconds > 0 && secondsLeft == 0 && animationsOn) {
            val offsets = listOf(-6f, 6f, -4f, 4f, 0f)
            offsets.forEach { target ->
                zeroShake.animateTo(target, tween(45, easing = LinearEasing))
            }
        }
        prevSeconds = secondsLeft
    }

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
    val pulseScale = if (secondsLeft in 1..10 && animationsOn && lifecycleStarted) {
        val inf = rememberInfiniteTransition(label = "ringPulse")
        val value by inf.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse),
            label = "ringPulseVal"
        )
        value
    } else {
        1f
    }
    val density = LocalDensity.current.density
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .requiredSize(SizeTokens.timerRingSize)
            .testTag("countdown_ring")
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
                translationX = zeroShake.value * density
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = SizeTokens.timerRingStroke.toPx()
            val inset = sw * 0.5f
            val arcSize = Size(size.width - sw, size.height - sw)
            val topLeft = Offset(inset, inset)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
            if (smoothFraction > 0.001f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * smoothFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = secondsLeft.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = if (inWarning && secondsLeft == 0) p.dangerText else p.text,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

private data class ConfettiPiece(
    val xFrac: Float,
    val yStart: Float,
    val speed: Float,
    val spinSpeed: Float,
    val sizeDp: Float,
    val colorIdx: Int,
    val isCircle: Boolean
)

@Composable
fun ConfettiOverlay(
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    if (!animationsOn) return
    val p = LocalFakeFramePalette.current
    val palette = remember(p) { listOf(p.coral, p.lemon, p.mint, p.sky, p.pink) }
    val pieces = remember {
        List(40) { i ->
            ConfettiPiece(
                xFrac = ((i * 37 + 13) % 97) / 97f,
                yStart = -((i * 19) % 40) / 100f,
                speed = 0.7f + ((i * 23) % 10) / 14f,
                spinSpeed = ((i % 5) + 1) * 90f,
                sizeDp = 5f + (i % 5) * 2f,
                colorIdx = i % 5,
                isCircle = i % 3 == 0
            )
        }
    }
    val progress = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(1800, easing = LinearEasing))
        visible = false
    }
    if (!visible) return

    Canvas(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                val t = progress.value
                alpha = (1f - ((t - 0.7f).coerceAtLeast(0f) / 0.3f)).coerceIn(0f, 1f)
            }
    ) {
        val t = progress.value
        val wobbleAmp = 14.dp.toPx()
        val rectCorner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        pieces.forEach { piece ->
            val x = piece.xFrac * size.width + sin(t * 2f * PI + piece.xFrac * 10f).toFloat() * wobbleAmp
            val y = (piece.yStart + t * piece.speed * 1.25f) * size.height
            val color = palette[piece.colorIdx]
            val s = piece.sizeDp.dp.toPx()
            if (piece.isCircle) {
                drawCircle(color = color, radius = s * 0.55f, center = Offset(x, y))
            } else {
                rotate(degrees = t * piece.spinSpeed, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x - s * 0.5f, y - s * 0.3f),
                        size = Size(s, s * 0.6f),
                        cornerRadius = rectCorner
                    )
                }
            }
        }
    }
}

@Composable
fun WinnerBlobHero(
    initial: String,
    accentColor: Color,
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    var popped by remember { mutableStateOf(!animationsOn) }
    LaunchedEffect(Unit) {
        if (animationsOn) {
            feedback?.trigger(HapticEvent.WIN)
            popped = true
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (popped) 1f else 0.72f,
        animationSpec = MotionTokens.bouncySpring(),
        label = "blobPop"
    )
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
    val ringRot = if (animationsOn && lifecycleStarted) {
        val inf = rememberInfiniteTransition(label = "ringRot")
        val angle by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
            label = "ringAngle"
        )
        angle
    } else {
        0f
    }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f) }
    val ringTint = remember(accentColor) { accentColor.copy(alpha = 0.85f) }
    val ink = bestInkFor(accentColor)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(210.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Canvas(
            Modifier
                .size(204.dp)
                .graphicsLayer { rotationZ = ringRot }
        ) {
            drawCircle(
                color = ringTint,
                radius = size.minDimension * 0.45f,
                style = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = dashEffect,
                    cap = StrokeCap.Round
                )
            )
        }
        Box(
            Modifier
                .size(204.dp)
                .drawWithCache {
                    // Soft organic blob matching 04-winner.png
                    val w = size.width; val h = size.height
                    val blob = Path().apply {
                        moveTo(w * 0.50f, h * 0.14f)
                        cubicTo(w * 0.78f, h * 0.12f, w * 0.89f, h * 0.34f, w * 0.84f, h * 0.58f)
                        cubicTo(w * 0.80f, h * 0.81f, w * 0.58f, h * 0.89f, w * 0.36f, h * 0.84f)
                        cubicTo(w * 0.15f, h * 0.78f, w * 0.12f, h * 0.50f, w * 0.20f, h * 0.30f)
                        cubicTo(w * 0.27f, h * 0.15f, w * 0.36f, h * 0.15f, w * 0.50f, h * 0.14f)
                        close()
                    }
                    onDrawBehind { drawPath(blob, accentColor) }
                }
        )
        Text(
            text = initial,
            color = ink,
            fontFamily = BricolageFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 64.sp
        )
        val crownDrop = remember { Animatable(if (animationsOn) -18f else 0f) }
        val crownScale = remember { Animatable(if (animationsOn) 0.5f else 1f) }
        LaunchedEffect(Unit) {
            if (animationsOn) {
                delay(120L)
                crownScale.animateTo(1f, MotionTokens.bouncySpring())
            }
        }
        LaunchedEffect(Unit) {
            if (animationsOn) {
                delay(120L)
                crownDrop.animateTo(0f, MotionTokens.bouncySpring())
            }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-16).dp, y = 12.dp)
                .graphicsLayer {
                    translationY = crownDrop.value
                    scaleX = crownScale.value
                    scaleY = crownScale.value
                }
                .size(44.dp)
                .clip(CircleShape)
                .background(p.lemon)
        ) {
            CrownIcon(tint = p.onLemon, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun RankedScoreRow(
    rank: Int,
    player: PlayerSlot,
    playerIndex: Int,
    score: Int,
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val spec = playerColorPalette(p)[player.colorIndex.mod(20)]
    val animatedScore by animateIntAsState(
        targetValue = score,
        animationSpec = if (animationsOn) tween(600) else tween(0),
        label = "rankedScore"
    )
    Surface(
        shape = CircleShape,
        color = spec.fill,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(avatarShapeForIndex(playerIndex))
                    .background(spec.onFill.copy(alpha = 0.18f))
            ) {
                Text(
                    text = rank.toString(),
                    color = spec.onFill,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = player.name,
                color = spec.onFill,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (animatedScore == 1) "1 pt" else "$animatedScore pts",
                color = spec.onFill,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
fun FloatingPillBottomNav(
    activeTab: String,
    animationsOn: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val tabs = remember {
        listOf(
            "home" to "Home",
            "players" to "Players"
        )
    }
    Surface(
        shape = FakeFrameShapes.pill,
        color = p.surface,
        border = BorderStroke(1.dp, p.outline.copy(alpha = 0.25f)),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { (id, label) ->
                val selected = activeTab == id
                val interactionSource = remember { MutableInteractionSource() }
                val pillBg by animateColorAsState(
                    targetValue = if (selected) p.lemon else Color.Transparent,
                    animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST) else tween(0),
                    label = "navPillBg"
                )
                val pillFg by animateColorAsState(
                    targetValue = if (selected) p.onLemon else p.textMuted,
                    animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST) else tween(0),
                    label = "navPillFg"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = SizeTokens.minTouchTarget)
                        .pressScale(interactionSource, animationsOn)
                        .clip(FakeFrameShapes.pill)
                        .background(pillBg)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = androidx.compose.foundation.LocalIndication.current,
                            role = Role.Tab
                        ) {
                            feedback?.trigger(HapticEvent.TAP)
                            onSelect(id)
                        }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                    ) {
                        if (id == "home" && selected) {
                            HomeIcon(tint = pillFg, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = label,
                            color = pillFg,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
