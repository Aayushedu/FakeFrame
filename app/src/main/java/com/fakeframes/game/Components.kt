package com.fakeframes.game

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.RuntimeShader
import android.os.Build
import android.view.Window
import android.view.WindowManager
import androidx.annotation.RequiresApi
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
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
fun CheckmarkIcon(
    tint: Color,
    modifier: Modifier = Modifier,
    progress: Float = 1f
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val fullPath = Path().apply {
            moveTo(w * 0.22f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.72f)
            lineTo(w * 0.78f, h * 0.30f)
        }
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (clamped >= 0.995f) {
            drawPath(fullPath, tint, style = stroke)
        } else if (clamped > 0.01f) {
            val measure = PathMeasure()
            measure.setPath(fullPath, false)
            val partial = Path()
            measure.getSegment(0f, measure.length * clamped, partial, true)
            drawPath(partial, tint, style = stroke)
        }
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

@Composable
fun StopwatchIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.38f, h * 0.14f), Offset(w * 0.62f, h * 0.14f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.25f), strokeWidth = sw, cap = StrokeCap.Round)
        drawCircle(tint, radius = w * 0.32f, center = Offset(w * 0.50f, h * 0.57f), style = Stroke(width = sw))
        drawLine(tint, Offset(w * 0.50f, h * 0.57f), Offset(w * 0.67f, h * 0.43f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun BombIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.085f
        drawCircle(tint, radius = w * 0.29f, center = Offset(w * 0.44f, h * 0.62f))
        drawLine(tint, Offset(w * 0.58f, h * 0.38f), Offset(w * 0.72f, h * 0.24f), strokeWidth = sw, cap = StrokeCap.Round)
        drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.78f, h * 0.19f))
    }
}

@Composable
fun QuestionBadgeIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.09f
        drawRoundRect(
            tint,
            topLeft = Offset(w * 0.16f, h * 0.20f),
            size = Size(w * 0.68f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = Stroke(width = sw)
        )
        drawCircle(tint, radius = w * 0.055f, center = Offset(w * 0.36f, h * 0.49f))
        drawCircle(tint, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.49f))
        drawCircle(tint, radius = w * 0.055f, center = Offset(w * 0.64f, h * 0.49f))
    }
}

@Composable
fun FactCheckIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.09f
        drawCircle(tint, radius = w * 0.36f, style = Stroke(width = sw))
        val path = Path().apply {
            moveTo(w * 0.32f, h * 0.52f)
            lineTo(w * 0.46f, h * 0.65f)
            lineTo(w * 0.69f, h * 0.36f)
        }
        drawPath(path, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun WrongBoltIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val bolt = Path().apply {
            moveTo(w * 0.56f, h * 0.16f)
            lineTo(w * 0.26f, h * 0.54f)
            lineTo(w * 0.48f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.84f)
            lineTo(w * 0.74f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(bolt, tint)
    }
}

@Composable
fun DraftTicketIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.09f
        drawRoundRect(
            tint,
            topLeft = Offset(w * 0.16f, h * 0.26f),
            size = Size(w * 0.68f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = sw)
        )
        drawCircle(tint, radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(width = sw * 0.85f))
    }
}

@Composable
fun MaskEyeIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.09f
        val eye = Path().apply {
            moveTo(w * 0.14f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.20f, w * 0.86f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.80f, w * 0.14f, h * 0.50f)
            close()
        }
        drawPath(eye, tint, style = Stroke(width = sw, join = StrokeJoin.Round))
        drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.50f, h * 0.50f))
    }
}

@Composable
fun SameWaveIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.095f
        val left = Path().apply {
            moveTo(w * 0.18f, h * 0.64f)
            lineTo(w * 0.18f, h * 0.36f)
            moveTo(w * 0.36f, h * 0.78f)
            lineTo(w * 0.36f, h * 0.22f)
            moveTo(w * 0.64f, h * 0.78f)
            lineTo(w * 0.64f, h * 0.22f)
            moveTo(w * 0.82f, h * 0.64f)
            lineTo(w * 0.82f, h * 0.36f)
        }
        drawPath(left, tint, style = Stroke(width = sw, cap = StrokeCap.Round))
        drawCircle(tint, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.50f))
    }
}

@Composable
fun ScaleBalanceIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.16f, h * 0.62f), Offset(w * 0.84f, h * 0.62f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.62f), Offset(w * 0.50f, h * 0.82f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.32f, h * 0.82f), Offset(w * 0.68f, h * 0.82f), strokeWidth = sw, cap = StrokeCap.Round)
        val ptr = Path().apply {
            moveTo(w * 0.68f, h * 0.24f)
            lineTo(w * 0.56f, h * 0.44f)
            lineTo(w * 0.80f, h * 0.44f)
            close()
        }
        drawPath(ptr, tint)
        drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.68f, h * 0.62f))
    }
}

@Composable
fun TwoTruthsIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.095f
        listOf(0.28f, 0.50f, 0.72f).forEachIndexed { idx, yFrac ->
            drawLine(tint, Offset(w * 0.36f, h * yFrac), Offset(w * 0.84f, h * yFrac), strokeWidth = sw, cap = StrokeCap.Round)
            if (idx == 2) {
                drawCircle(tint, radius = w * 0.075f, center = Offset(w * 0.20f, h * yFrac), style = Stroke(width = sw * 0.8f))
            } else {
                drawCircle(tint, radius = w * 0.075f, center = Offset(w * 0.20f, h * yFrac))
            }
        }
    }
}

@Composable
fun PlaylistIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.18f, h * 0.28f), Offset(w * 0.82f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.72f), Offset(w * 0.52f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
        val play = Path().apply {
            moveTo(w * 0.66f, h * 0.52f)
            lineTo(w * 0.88f, h * 0.66f)
            lineTo(w * 0.66f, h * 0.80f)
            close()
        }
        drawPath(play, tint)
    }
}

// ---------------------------- AGSL Shaders & Motion Effects ----------------------------

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object AgslShaders {
    const val SPARKLE_SRC = """
        uniform float2 uResolution;
        uniform float uProgress;
        uniform float4 uColor;
        float hash21(float2 p) {
            p = fract(p * float2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }
        half4 main(float2 fragCoord) {
            float2 uv = fragCoord / max(uResolution, float2(1.0));
            float env = sin(clamp(uProgress, 0.0, 1.0) * 3.14159);
            float2 grid = uv * 11.0;
            float2 gv = fract(grid) - 0.5;
            float2 id = floor(grid);
            float rnd = hash21(id);
            float star = smoothstep(0.28, 0.0, length(gv)) * step(0.68, rnd);
            float twinkle = 0.5 + 0.5 * sin(uProgress * 12.0 + rnd * 6.28);
            float sweep = smoothstep(0.22, 0.0, abs((uv.x * 0.7 + uv.y * 0.3) - uProgress * 1.15));
            float a = uColor.a * env * (star * twinkle * 0.55 + sweep * 0.16);
            return half4(uColor.rgb * a, a);
        }
    """
}

fun Modifier.expressiveOrbGlow(
    color: Color,
    animationsOn: Boolean
): Modifier = composed {
    val lifecycleOwner = LocalLifecycleOwner.current
    var started by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, _ ->
            started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    val phaseState: State<Float>? = if (animationsOn && started) {
        val inf = rememberInfiniteTransition(label = "orbPhase")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing)),
            label = "orbVal"
        )
    } else {
        null
    }
    drawWithCache {
        val radius = (size.maxDimension * 0.62f).coerceAtLeast(1f)
        val cx = size.width * 0.76f
        val cy = size.height * 0.28f
        val glowBrush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0.06f), Color.Transparent),
            center = Offset(cx, cy),
            radius = radius
        )
        val driftX = size.width * 0.06f
        val driftY = size.height * 0.05f
        onDrawBehind {
            val ph = phaseState?.value ?: 0f
            val ox = if (ph != 0f) cos(ph.toDouble()).toFloat() * driftX else 0f
            val oy = if (ph != 0f) sin((ph * 0.8f).toDouble()).toFloat() * driftY else 0f
            translate(left = ox, top = oy) {
                drawCircle(brush = glowBrush, radius = radius, center = Offset(cx, cy))
            }
        }
    }
}

fun Modifier.inkSparkleOverlay(
    color: Color,
    triggerKey: Any?,
    animationsOn: Boolean
): Modifier = composed {
    val anim = remember { Animatable(1f) }
    LaunchedEffect(triggerKey, animationsOn) {
        if (animationsOn && triggerKey != null && triggerKey != false) {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(520, easing = MotionTokens.easeStandard))
        } else {
            anim.snapTo(1f)
        }
    }
    val shader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(AgslShaders.SPARKLE_SRC) }.getOrNull()
        } else {
            null
        }
    }
    drawWithCache {
        onDrawWithContent {
            drawContent()
            val t = anim.value
            if (t in 0.01f..0.99f && animationsOn) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
                    shader.setFloatUniform("uResolution", size.width, size.height)
                    shader.setFloatUniform("uProgress", t)
                    shader.setFloatUniform("uColor", color.red, color.green, color.blue, 0.36f)
                    drawRect(ShaderBrush(shader))
                } else {
                    val alpha = sin(t * PI).toFloat() * 0.28f
                    listOf(0.24f to 0.28f, 0.72f to 0.22f, 0.42f to 0.68f, 0.78f to 0.74f).forEach { (fx, fy) ->
                        val c = Offset(size.width * fx, size.height * fy)
                        val r = (8.dp.toPx()) * (0.5f + sin(t * PI).toFloat())
                        drawLine(color.copy(alpha = alpha), Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(color.copy(alpha = alpha), Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
            }
        }
    }
}

fun Modifier.elasticSwipeGesture(
    enabled: Boolean,
    animationsOn: Boolean,
    onSwipeLeft: () -> Unit = {},
    onSwipeRight: () -> Unit = {}
): Modifier = composed {
    val dragX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val thresholdPx = with(LocalDensity.current) { 96.dp.toPx() }
    this
        .pointerInput(enabled, animationsOn) {
            if (!enabled) return@pointerInput
            detectHorizontalDragGestures(
                onDragEnd = {
                    val offset = dragX.value
                    scope.launch {
                        if (offset > thresholdPx) {
                            onSwipeRight()
                        } else if (offset < -thresholdPx) {
                            onSwipeLeft()
                        }
                        if (animationsOn) {
                            dragX.animateTo(0f, MotionTokens.bouncySpring())
                        } else {
                            dragX.snapTo(0f)
                        }
                    }
                },
                onDragCancel = {
                    scope.launch {
                        if (animationsOn) dragX.animateTo(0f, MotionTokens.bouncySpring())
                        else dragX.snapTo(0f)
                    }
                },
                onHorizontalDrag = { _, amount ->
                    scope.launch {
                        val next = (dragX.value + amount).coerceIn(-thresholdPx * 1.45f, thresholdPx * 1.45f)
                        dragX.snapTo(next)
                    }
                }
            )
        }
        .graphicsLayer {
            val d = dragX.value
            translationX = d
            rotationZ = (d / thresholdPx).coerceIn(-1.2f, 1.2f) * 5.5f
            alpha = (1f - (abs(d) / (thresholdPx * 3.5f))).coerceIn(0.84f, 1f)
        }
}

@Composable
fun BombFuseVisual(
    fractionRemaining: Float,
    exploded: Boolean,
    bodyColor: Color,
    sparkColor: Color,
    inkColor: Color,
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var started by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, _ ->
            started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    val jitterState: State<Float>? = if (animationsOn && started && !exploded) {
        val inf = rememberInfiniteTransition(label = "bombPulse")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(240, easing = LinearEasing), RepeatMode.Reverse),
            label = "bombFlicker"
        )
    } else {
        null
    }
    val fusePath = remember { Path() }

    Canvas(
        modifier
            .requiredSize(128.dp)
            .graphicsLayer {
                val j = jitterState?.value ?: 0.5f
                val sc = if (exploded && animationsOn) 1.12f else 1f + (1f - fractionRemaining.coerceIn(0f, 1f)) * 0.05f * j
                scaleX = sc
                scaleY = sc
                rotationZ = if (!exploded && animationsOn && fractionRemaining < 0.35f) (j - 0.5f) * 6f else 0f
            }
    ) {
        val jitter = jitterState?.value ?: 0.5f
        val w = size.width; val h = size.height
        val bodyCenter = Offset(w * 0.44f, h * 0.62f)
        val bodyRadius = w * 0.27f

        if (exploded) {
            for (i in 0 until 10) {
                val angle = Math.toRadians((i * 36).toDouble())
                val inner = w * 0.20f
                val outer = w * 0.46f
                drawLine(
                    color = sparkColor,
                    start = Offset(bodyCenter.x + cos(angle).toFloat() * inner, bodyCenter.y + sin(angle).toFloat() * inner),
                    end = Offset(bodyCenter.x + cos(angle).toFloat() * outer, bodyCenter.y + sin(angle).toFloat() * outer),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(color = sparkColor.copy(alpha = 0.28f), radius = w * 0.38f, center = bodyCenter)
            drawCircle(color = sparkColor, radius = bodyRadius, center = bodyCenter)
            return@Canvas
        }

        // Matte bomb sphere + highlight + fuse collar
        drawCircle(color = bodyColor, radius = bodyRadius, center = bodyCenter)
        drawCircle(color = Color.White.copy(alpha = 0.22f), radius = bodyRadius * 0.28f, center = Offset(bodyCenter.x - bodyRadius * 0.34f, bodyCenter.y - bodyRadius * 0.30f))
        drawRoundRect(
            color = inkColor.copy(alpha = 0.6f),
            topLeft = Offset(bodyCenter.x + bodyRadius * 0.25f, bodyCenter.y - bodyRadius * 1.12f),
            size = Size(w * 0.14f, h * 0.11f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Shrinking fuse arc & animated spark tip
        val frac = fractionRemaining.coerceIn(0.05f, 1f)
        val fuseStart = Offset(bodyCenter.x + bodyRadius * 0.56f, bodyCenter.y - bodyRadius * 1.08f)
        val fuseCtrl = Offset(w * 0.72f, h * 0.10f)
        val fuseEnd = Offset(
            fuseStart.x + (w * 0.86f - fuseStart.x) * frac,
            fuseStart.y + (h * 0.24f - fuseStart.y) * frac
        )
        fusePath.reset()
        fusePath.moveTo(fuseStart.x, fuseStart.y)
        fusePath.quadraticTo(fuseCtrl.x, fuseCtrl.y, fuseEnd.x, fuseEnd.y)
        drawPath(fusePath, inkColor.copy(alpha = 0.75f), style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))

        val sparkR = (7.dp.toPx()) + (5.dp.toPx()) * jitter
        drawCircle(color = sparkColor.copy(alpha = 0.34f), radius = sparkR * 1.7f, center = fuseEnd)
        drawCircle(color = sparkColor, radius = sparkR * 0.85f, center = fuseEnd)
    }
}

// ---------------------------- Reusable Expressive Primitives ----------------------------

@Composable
internal fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    animationsOn: Boolean
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed && animationsOn) 0.96f else 1f,
        animationSpec = if (pressed) tween(MotionTokens.DURATION_FAST) else MotionTokens.bouncySpring(),
        label = "btnPressScale"
    )
    return graphicsLayer {
        val sc = scaleState.value
        scaleX = sc
        scaleY = sc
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
    fillMaxViewport: Boolean = false,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalFakeFramePalette.current
    val scrollState = rememberScrollState()
    Column(modifier = modifier.fillMaxSize()) {
        if (fillMaxViewport) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .heightIn(min = maxHeight)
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
            }
        } else {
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
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    animationsOn: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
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
    modifier: Modifier = Modifier,
    containerColor: Color = LocalFakeFramePalette.current.surfaceHigh,
    contentColor: Color = LocalFakeFramePalette.current.text,
    enabled: Boolean = true,
    animationsOn: Boolean = true,
    borderColor: Color? = null,
    onClick: () -> Unit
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
    modifier: Modifier = Modifier,
    color: Color = LocalFakeFramePalette.current.accentText,
    enabled: Boolean = true,
    onClick: () -> Unit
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
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ExpressiveHeroCard(
    cornerIndex: Int,
    containerColor: Color,
    blobColor: Color,
    modifier: Modifier = Modifier,
    animationsOn: Boolean = true,
    onClick: (() -> Unit)? = null,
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
    modifier: Modifier = Modifier,
    size: Dp = SizeTokens.avatarDefault,
    animationsOn: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentDescription: String? = null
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
    modifier: Modifier = Modifier,
    columns: Int = 4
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
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    checked: Boolean,
    animationsOn: Boolean,
    enabled: Boolean = true,
    containerColor: Color = LocalFakeFramePalette.current.surface,
    onCheckedChange: (Boolean) -> Unit
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val trackColor = if (checked) p.mint else p.toggleOffTrack
    val thumbOffsetState = animateDpAsState(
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
            .graphicsLayer { alpha = if (enabled) 1f else 0.56f }
            .clickable(
                enabled = enabled,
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
                        .offset { IntOffset(thumbOffsetState.value.roundToPx(), 0) }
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
    val smoothFractionState = animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (animationsOn) tween(260, easing = LinearEasing) else tween(0),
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
    val pulseScaleState: State<Float>? = if (secondsLeft in 1..10 && animationsOn && lifecycleStarted) {
        val inf = rememberInfiniteTransition(label = "ringPulse")
        inf.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse),
            label = "ringPulseVal"
        )
    } else {
        null
    }
    val density = LocalDensity.current.density
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .requiredSize(SizeTokens.timerRingSize)
            .testTag("countdown_ring")
            .graphicsLayer {
                val ps = pulseScaleState?.value ?: 1f
                scaleX = ps
                scaleY = ps
                translationX = zeroShake.value * density
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val frac = smoothFractionState.value
            val sw = SizeTokens.timerRingStroke.toPx()
            val inset = sw * 0.5f
            val arcSize = Size(size.width - sw, size.height - sw)
            val topLeft = Offset(inset, inset)
            val ringStroke = Stroke(width = sw, cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = ringStroke
            )
            if (frac > 0.001f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * frac,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = ringStroke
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

private enum class ConfettiShape { RECT, CIRCLE, STAR, RING, DIAMOND }

private data class ConfettiPiece(
    val xFrac: Float,
    val yStart: Float,
    val speed: Float,
    val spinSpeed: Float,
    val sizeDp: Float,
    val colorIdx: Int,
    val shape: ConfettiShape
)

@Composable
fun ConfettiOverlay(
    animationsOn: Boolean,
    modifier: Modifier = Modifier
) {
    if (!animationsOn) return
    val p = LocalFakeFramePalette.current
    val palette = remember(p) { listOf(p.coral, p.lemon, p.mint, p.sky, p.pink) }
    val shapes = ConfettiShape.entries
    val pieces = remember {
        List(45) { i ->
            ConfettiPiece(
                xFrac = ((i * 37 + 13) % 97) / 97f,
                yStart = -((i * 19) % 40) / 100f,
                speed = 0.7f + ((i * 23) % 10) / 14f,
                spinSpeed = ((i % 5) + 1) * 90f,
                sizeDp = 6f + (i % 5) * 2f,
                colorIdx = i % 5,
                shape = shapes[i % shapes.size]
            )
        }
    }
    val progress = remember { Animatable(0f) }
    var visible by remember { mutableStateOf(true) }
    val sharedPath = remember { Path() }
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
        val ringStroke = Stroke(width = 2.dp.toPx())
        pieces.forEach { piece ->
            val x = piece.xFrac * size.width + sin(t * 2f * PI + piece.xFrac * 10f).toFloat() * wobbleAmp
            val y = (piece.yStart + t * piece.speed * 1.25f) * size.height
            val color = palette[piece.colorIdx]
            val s = piece.sizeDp.dp.toPx()
            when (piece.shape) {
                ConfettiShape.CIRCLE -> drawCircle(color = color, radius = s * 0.48f, center = Offset(x, y))
                ConfettiShape.RING -> drawCircle(color = color, radius = s * 0.50f, center = Offset(x, y), style = ringStroke)
                ConfettiShape.DIAMOND -> {
                    rotate(degrees = t * piece.spinSpeed, pivot = Offset(x, y)) {
                        val r = s * 0.55f
                        sharedPath.reset()
                        sharedPath.moveTo(x, y - r)
                        sharedPath.lineTo(x + r * 0.75f, y)
                        sharedPath.lineTo(x, y + r)
                        sharedPath.lineTo(x - r * 0.75f, y)
                        sharedPath.close()
                        drawPath(sharedPath, color)
                    }
                }
                ConfettiShape.STAR -> {
                    rotate(degrees = t * piece.spinSpeed, pivot = Offset(x, y)) {
                        val outer = s * 0.65f
                        val inner = s * 0.25f
                        sharedPath.reset()
                        sharedPath.moveTo(x, y - outer)
                        sharedPath.lineTo(x + inner, y - inner)
                        sharedPath.lineTo(x + outer, y)
                        sharedPath.lineTo(x + inner, y + inner)
                        sharedPath.lineTo(x, y + outer)
                        sharedPath.lineTo(x - inner, y + inner)
                        sharedPath.lineTo(x - outer, y)
                        sharedPath.lineTo(x - inner, y - inner)
                        sharedPath.close()
                        drawPath(sharedPath, color)
                    }
                }
                ConfettiShape.RECT -> {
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
    val ringRotState: State<Float>? = if (animationsOn && lifecycleStarted) {
        val inf = rememberInfiniteTransition(label = "ringRot")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
            label = "ringAngle"
        )
    } else {
        null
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
                .graphicsLayer { rotationZ = ringRotState?.value ?: 0f }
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
fun PlayersGroupIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = size.minDimension * 0.095f
        drawCircle(tint, radius = w * 0.145f, center = Offset(w * 0.37f, h * 0.34f), style = Stroke(width = sw))
        val body1 = Path().apply {
            moveTo(w * 0.16f, h * 0.78f)
            quadraticTo(w * 0.19f, h * 0.56f, w * 0.37f, h * 0.56f)
            quadraticTo(w * 0.55f, h * 0.56f, w * 0.58f, h * 0.78f)
        }
        drawPath(body1, tint, style = Stroke(width = sw, cap = StrokeCap.Round))
        drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.70f, h * 0.38f), style = Stroke(width = sw * 0.9f))
        val body2 = Path().apply {
            moveTo(w * 0.64f, h * 0.57f)
            quadraticTo(w * 0.80f, h * 0.59f, w * 0.84f, h * 0.76f)
        }
        drawPath(body2, tint, style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round))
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
    val activeIdx = if (activeTab == "players") 1 else 0
    val thumbProgress by animateFloatAsState(
        targetValue = activeIdx.toFloat(),
        animationSpec = if (animationsOn) MotionTokens.bouncySpring() else tween(0),
        label = "navThumbSlide"
    )
    Surface(
        shape = FakeFrameShapes.pill,
        color = p.surface,
        border = BorderStroke(1.dp, p.outline.copy(alpha = 0.25f)),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.xs)
        ) {
            val slotW = (maxWidth - Spacing.xs) / 2f
            Box(
                modifier = Modifier
                    .width(slotW)
                    .height(SizeTokens.minTouchTarget)
                    .graphicsLayer {
                        translationX = ((slotW + Spacing.xs) * thumbProgress).toPx()
                    }
                    .clip(FakeFrameShapes.pill)
                    .background(p.lemon)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { (id, label) ->
                    val selected = activeTab == id
                    val interactionSource = remember { MutableInteractionSource() }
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
                            if (id == "home") {
                                HomeIcon(tint = pillFg, modifier = Modifier.size(16.dp))
                            } else {
                                PlayersGroupIcon(tint = pillFg, modifier = Modifier.size(18.dp))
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
}

@Composable
fun WifiLanIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = size.minDimension * 0.095f
        val cx = w * 0.50f
        val cy = h * 0.78f
        listOf(0.54f, 0.36f, 0.19f).forEach { radiusFrac ->
            val r = size.minDimension * radiusFrac
            drawArc(
                color = tint,
                startAngle = -135f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
        }
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.068f,
            center = Offset(cx, cy)
        )
    }
}

@Composable
fun QrCodeIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val m = size.minDimension
        val sw = m * 0.085f
        val box = m * 0.28f
        val pad = m * 0.15f
        // Top-left, top-right, bottom-left finder squares
        listOf(
            Offset(pad, pad),
            Offset(m - pad - box, pad),
            Offset(pad, m - pad - box)
        ).forEach { tl ->
            drawRoundRect(
                color = tint,
                topLeft = tl,
                size = Size(box, box),
                cornerRadius = CornerRadius(m * 0.04f, m * 0.04f),
                style = Stroke(width = sw)
            )
            drawRect(
                color = tint,
                topLeft = Offset(tl.x + box * 0.33f, tl.y + box * 0.33f),
                size = Size(box * 0.34f, box * 0.34f)
            )
        }
        // Bottom-right data modules
        val dot = m * 0.10f
        val brBase = m - pad - box
        drawRect(tint, topLeft = Offset(brBase, brBase), size = Size(dot, dot))
        drawRect(tint, topLeft = Offset(brBase + dot * 1.8f, brBase), size = Size(dot, dot))
        drawRect(tint, topLeft = Offset(brBase, brBase + dot * 1.8f), size = Size(dot, dot))
        drawRect(tint, topLeft = Offset(brBase + dot * 1.8f, brBase + dot * 1.8f), size = Size(dot, dot))
    }
}

@Composable
fun LockRoomIcon(tint: Color, modifier: Modifier = Modifier, locked: Boolean = true) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = size.minDimension * 0.095f
        // Body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.24f, h * 0.45f),
            size = Size(w * 0.52f, h * 0.38f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
            style = Stroke(width = sw)
        )
        // Shackle
        val shackleTop = if (locked) h * 0.18f else h * 0.12f
        val sweep = if (locked) 180f else 135f
        val start = if (locked) 180f else 160f
        drawArc(
            color = tint,
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(w * 0.33f, shackleTop),
            size = Size(w * 0.34f, h * 0.36f),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.055f,
            center = Offset(w * 0.50f, h * 0.64f)
        )
    }
}

@Composable
fun EyePeekIcon(tint: Color, modifier: Modifier = Modifier, hidden: Boolean = false) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = size.minDimension * 0.09f
        val path = Path().apply {
            moveTo(w * 0.12f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.14f, w * 0.88f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.86f, w * 0.12f, h * 0.50f)
        }
        drawPath(path, color = tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.13f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = sw)
        )
        if (hidden) {
            drawLine(
                color = tint,
                start = Offset(w * 0.18f, h * 0.82f),
                end = Offset(w * 0.82f, h * 0.18f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun SpeakerOrderIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val m = size.minDimension
        val sw = m * 0.095f
        val pad = m * 0.18f
        val arcSize = m - pad * 2f
        // Clockwise open loop from 12 o'clock sweeping 290 deg clockwise
        drawArc(
            color = tint,
            startAngle = -65f,
            sweepAngle = 285f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(arcSize, arcSize),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )
        // Arrowhead near upper-right end pointing clockwise
        val arrowPath = Path().apply {
            moveTo(m * 0.58f, m * 0.12f)
            lineTo(m * 0.72f, m * 0.25f)
            lineTo(m * 0.54f, m * 0.31f)
        }
        drawPath(
            path = arrowPath,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Center dot
        drawCircle(tint, radius = m * 0.08f, center = Offset(m * 0.50f, m * 0.50f))
    }
}

@Composable
fun SunflowerIcon(
    modifier: Modifier = Modifier,
    petalColor: Color = Color(0xFFFFCA3A),
    innerPetalColor: Color = Color(0xFFF59E0B),
    seedColor: Color = Color(0xFF4A2511),
    seedHighlight: Color = Color(0xFF7A4422)
) {
    Canvas(modifier) {
        val m = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f
        val petalLen = m * 0.25f
        val petalWidth = m * 0.145f
        val outerRingDist = m * 0.29f

        // 10 outer golden petals
        for (i in 0 until 10) {
            val angleDeg = i * 36f
            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                drawOval(
                    color = innerPetalColor,
                    topLeft = Offset(cx - petalWidth * 0.55f, cy - outerRingDist - petalLen * 0.52f),
                    size = Size(petalWidth * 1.1f, petalLen)
                )
            }
        }
        // 10 offset bright front petals
        for (i in 0 until 10) {
            val angleDeg = i * 36f + 18f
            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                drawOval(
                    color = petalColor,
                    topLeft = Offset(cx - petalWidth * 0.5f, cy - outerRingDist - petalLen * 0.45f),
                    size = Size(petalWidth, petalLen * 0.92f)
                )
            }
        }
        // Dark brown seed center & subtle stipple ring
        drawCircle(color = seedColor, radius = m * 0.22f, center = Offset(cx, cy))
        drawCircle(
            color = seedHighlight,
            radius = m * 0.145f,
            center = Offset(cx, cy),
            style = Stroke(width = m * 0.032f)
        )
        drawCircle(color = seedHighlight, radius = m * 0.045f, center = Offset(cx, cy))
    }
}

@Composable
fun WhatsNewSparkIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val m = size.minDimension
        val spark = Path().apply {
            moveTo(m * 0.46f, m * 0.10f)
            lineTo(m * 0.54f, m * 0.38f)
            lineTo(m * 0.82f, m * 0.46f)
            lineTo(m * 0.54f, m * 0.54f)
            lineTo(m * 0.46f, m * 0.82f)
            lineTo(m * 0.38f, m * 0.54f)
            lineTo(m * 0.10f, m * 0.46f)
            lineTo(m * 0.38f, m * 0.38f)
            close()
        }
        drawPath(
            path = spark,
            color = tint,
            style = Stroke(width = m * 0.085f, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
        drawCircle(color = tint, radius = m * 0.075f, center = Offset(m * 0.79f, m * 0.20f))
        drawCircle(color = tint, radius = m * 0.055f, center = Offset(m * 0.77f, m * 0.78f))
    }
}

@Composable
fun FeedbackBubbleIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val m = size.minDimension
        val sw = m * 0.09f
        drawRoundRect(
            color = tint,
            topLeft = Offset(m * 0.14f, m * 0.18f),
            size = Size(m * 0.72f, m * 0.54f),
            cornerRadius = CornerRadius(m * 0.16f, m * 0.16f),
            style = Stroke(width = sw, join = StrokeJoin.Round)
        )
        val tail = Path().apply {
            moveTo(m * 0.28f, m * 0.72f)
            lineTo(m * 0.22f, m * 0.88f)
            lineTo(m * 0.44f, m * 0.72f)
        }
        drawPath(
            path = tail,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = tint,
            start = Offset(m * 0.30f, m * 0.38f),
            end = Offset(m * 0.70f, m * 0.38f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(m * 0.30f, m * 0.52f),
            end = Offset(m * 0.56f, m * 0.52f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

private tailrec fun Context.findActivityWindow(): Window? = when (this) {
    is Activity -> window
    is ContextWrapper -> baseContext.findActivityWindow()
    else -> null
}

/** Keeps the screen awake while [enabled] is true and clears the flag cleanly on pause/dispose. */
@Composable
fun VisualModeTogglePill(
    modifier: Modifier = Modifier
) {
    val visual3dOn = LocalVisual3dEnabled.current
    val batterySaver = LocalBatterySaverActive.current
    val onToggle = LocalOnToggleVisual3d.current ?: return
    val p = LocalFakeFramePalette.current
    val pillColor = if (visual3dOn && !batterySaver) p.mint.copy(alpha = 0.22f) else p.surfaceHigh
    val contentColor = if (visual3dOn && !batterySaver) p.successText else p.textMuted
    val borderColor = if (visual3dOn && !batterySaver) p.mint.copy(alpha = 0.6f) else p.outline.copy(alpha = 0.4f)

    Surface(
        onClick = { if (!batterySaver) onToggle() },
        enabled = !batterySaver,
        shape = FakeFrameShapes.pill,
        color = pillColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .defaultMinSize(minWidth = SizeTokens.minTouchTarget, minHeight = SizeTokens.minTouchTarget)
            .semantics {
                contentDescription = when {
                    batterySaver -> "2D visuals active due to Battery Saver"
                    visual3dOn -> "3D visuals on. Tap to switch to 2D"
                    else -> "2D visuals on. Tap to switch to 3D"
                }
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp)
        ) {
            Text(
                text = when {
                    batterySaver -> "2D ⚡"
                    visual3dOn -> "3D"
                    else -> "2D"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

fun Modifier.validationShake(
    trigger: Int,
    animationsOn: Boolean
): Modifier = composed {
    val offsetX = remember { Animatable(0f) }
    val density = LocalDensity.current
    LaunchedEffect(trigger, animationsOn) {
        if (trigger > 0 && animationsOn) {
            val steps = listOf(-8f, 7f, -5f, 3f, 0f)
            for (dpVal in steps) {
                val px = with(density) { dpVal.dp.toPx() }
                offsetX.animateTo(px, tween(durationMillis = 62, easing = LinearEasing))
            }
        } else {
            offsetX.snapTo(0f)
        }
    }
    graphicsLayer { translationX = offsetX.value }
}

@Composable
fun ExpressiveConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancel",
    animationsOn: Boolean = true,
    confirmContainerColor: Color = LocalFakeFramePalette.current.coral,
    confirmContentColor: Color = LocalFakeFramePalette.current.onCoral,
    badgeText: String? = null,
    badgeBackgroundColor: Color = LocalFakeFramePalette.current.mint.copy(alpha = 0.22f),
    badgeTextColor: Color = LocalFakeFramePalette.current.successText
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val enterAnim = remember { Animatable(if (animationsOn) 0f else 1f) }
    LaunchedEffect(animationsOn) {
        if (animationsOn) enterAnim.animateTo(1f, MotionTokens.bouncySpring())
        else enterAnim.snapTo(1f)
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = {
            feedback?.trigger(HapticEvent.TAP)
            onDismiss()
        },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.gutter)
        ) {
            Surface(
                shape = expressiveCardShape(0),
                color = p.surface,
                border = BorderStroke(1.5.dp, p.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .widthIn(max = SizeTokens.maxTabletWidth)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val t = enterAnim.value
                        alpha = t.coerceIn(0f, 1f)
                        val sc = 0.92f + 0.08f * t
                        scaleX = sc
                        scaleY = sc
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Spacing.xl),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        if (!badgeText.isNullOrBlank()) {
                            Surface(shape = FakeFrameShapes.badge, color = badgeBackgroundColor) {
                                Text(
                                    text = badgeText,
                                    color = badgeTextColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.text,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textMuted
                    )
                    ExpressivePrimaryButton(
                        label = confirmLabel,
                        containerColor = confirmContainerColor,
                        contentColor = confirmContentColor,
                        animationsOn = animationsOn,
                        onClick = onConfirm
                    )
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        ExpressiveTextAction(
                            label = dismissLabel,
                            color = p.textMuted,
                            onClick = onDismiss
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResponsiveCardStage(
    modifier: Modifier = Modifier,
    aspectRatio: Float = 0.713f,
    maxWidthDp: androidx.compose.ui.unit.Dp = 480.dp,
    maxHeightDp: androidx.compose.ui.unit.Dp = 680.dp,
    minHeightDp: androidx.compose.ui.unit.Dp = 300.dp,
    content: @Composable androidx.compose.foundation.layout.BoxScope.(
        cardWidth: androidx.compose.ui.unit.Dp,
        cardHeight: androidx.compose.ui.unit.Dp
    ) -> Unit
) {
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeightDp),
        contentAlignment = Alignment.Center
    ) {
        val availW = maxWidth.coerceAtMost(maxWidthDp)
        val availH = if (maxHeight != androidx.compose.ui.unit.Dp.Infinity && maxHeight > 0.dp) {
            maxHeight.coerceAtMost(maxHeightDp)
        } else {
            (availW / aspectRatio).coerceAtMost(maxHeightDp)
        }
        val fitHByW = availW / aspectRatio
        val (cardW, cardH) = if (fitHByW <= availH) {
            availW to fitHByW
        } else {
            (availH * aspectRatio) to availH
        }
        Box(
            modifier = Modifier
                .width(cardW.coerceAtLeast(200.dp))
                .height(cardH.coerceAtLeast(minHeightDp)),
            contentAlignment = Alignment.Center
        ) {
            content(cardW.coerceAtLeast(200.dp), cardH.coerceAtLeast(minHeightDp))
        }
    }
}

@Composable
fun KeepScreenOnEffect(enabled: Boolean) {
    val context = LocalContext.current
    DisposableEffect(context, enabled) {
        val win = context.findActivityWindow()
        if (enabled) win?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            if (enabled) win?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
