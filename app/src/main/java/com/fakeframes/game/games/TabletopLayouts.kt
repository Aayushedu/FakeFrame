package com.fakeframes.game.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fakeframes.game.FakeFrameShapes
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.MotionTokens
import com.fakeframes.game.PlayerAvatar
import com.fakeframes.game.PlayerSlot
import com.fakeframes.game.SizeTokens
import com.fakeframes.game.Spacing

/**
 * Full-screen 50/50 split-tabletop layout built specifically for two facing players
 * sitting across one phone: Player B occupies the top half rotated 180°, Player A owns
 * the bottom half upright, and an optional shared center bar sits cleanly between halves.
 * Falls back safely to internal scroll inside halves on ultra-short viewports.
 */
@Composable
fun SplitTabletopArena(
    playerA: PlayerSlot,
    playerB: PlayerSlot,
    activeIsA: Boolean?,
    scoreLabelA: String,
    scoreLabelB: String,
    animationsOn: Boolean,
    modifier: Modifier = Modifier,
    topHalfContent: @Composable ColumnScope.() -> Unit,
    centerBridge: @Composable () -> Unit,
    bottomHalfContent: @Composable ColumnScope.() -> Unit
) {
    val p = LocalFakeFramePalette.current
    val bgTop by animateColorAsState(
        targetValue = if (activeIsA == false) p.coral.copy(alpha = 0.22f) else p.surface,
        animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST) else tween(0),
        label = "splitTopBg"
    )
    val bgBottom by animateColorAsState(
        targetValue = if (activeIsA == true) p.mint.copy(alpha = 0.22f) else p.surface,
        animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST) else tween(0),
        label = "splitBotBg"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("split_tabletop_arena")
    ) {
        val compact = maxHeight < 480.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.gutter, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            // Player B (Top half, rotated 180 degrees to face opposite side of table)
            Surface(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = 36.dp,
                    bottomEnd = 36.dp
                ),
                color = bgTop,
                border = BorderStroke(
                    width = if (activeIsA == false) 2.5.dp else 1.dp,
                    color = if (activeIsA == false) p.coral else p.outline.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer { rotationZ = 180f }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        PlayerAvatar(player = playerB, index = 1, size = 36.dp, animationsOn = animationsOn)
                        Text(
                            text = playerB.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = p.text,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(shape = FakeFrameShapes.pill, color = p.surfaceHigh) {
                            Text(
                                text = scoreLabelB,
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = p.accentText,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = 4.dp)
                            )
                        }
                    }
                    topHalfContent()
                }
            }

            // Center shared seam strip
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                centerBridge()
            }

            // Player A (Bottom half, facing upright)
            Surface(
                shape = RoundedCornerShape(
                    topStart = 36.dp,
                    topEnd = 36.dp,
                    bottomStart = 16.dp,
                    bottomEnd = 16.dp
                ),
                color = bgBottom,
                border = BorderStroke(
                    width = if (activeIsA == true) 2.5.dp else 1.dp,
                    color = if (activeIsA == true) p.mint else p.outline.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .padding(Spacing.lg),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        PlayerAvatar(player = playerA, index = 0, size = 36.dp, animationsOn = animationsOn)
                        Text(
                            text = playerA.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = p.text,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(shape = FakeFrameShapes.pill, color = p.surfaceHigh) {
                            Text(
                                text = scoreLabelA,
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = p.successText,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = 4.dp)
                            )
                        }
                    }
                    bottomHalfContent()
                }
            }
        }
    }
}

/**
 * Animated glowing duel ball sliding vertically between Top (Player B = 0f) and Bottom (Player A = 1f)
 * inside 2P split-screen modes like Rapid Duel.
 */
@Composable
fun DuelOrbIndicator(
    ballOnBottomPlayerA: Boolean,
    animationsOn: Boolean,
    categoryText: String,
    modifier: Modifier = Modifier
) {
    val p = LocalFakeFramePalette.current
    val frac = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (ballOnBottomPlayerA) 1f else -1f,
        animationSpec = if (animationsOn) MotionTokens.bouncySpring() else tween(0),
        label = "duelOrb"
    )
    Surface(
        shape = FakeFrameShapes.pill,
        color = p.surfaceHigh,
        border = BorderStroke(1.dp, p.outline.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer { translationY = frac.value * 4.dp.toPx() }
                    .clip(CircleShape)
                    .background(if (ballOnBottomPlayerA) p.mint else p.coral)
            )
            Text(
                text = categoryText,
                style = MaterialTheme.typography.titleMedium,
                color = p.text,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .graphicsLayer { translationY = frac.value * 4.dp.toPx() }
                    .clip(CircleShape)
                    .background(if (ballOnBottomPlayerA) p.mint else p.coral)
            )
        }
    }
}
