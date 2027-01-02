package com.fakeframes.game.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fakeframes.game.CloseCrossIcon
import com.fakeframes.game.ExpressivePrimaryButton
import com.fakeframes.game.ExpressiveTextAction
import com.fakeframes.game.FakeFrameShapes
import com.fakeframes.game.HapticEvent
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalFeedback
import com.fakeframes.game.SectionLabel
import com.fakeframes.game.SizeTokens
import com.fakeframes.game.SolidPlayTriangleIcon
import com.fakeframes.game.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HowToPlayBottomSheet(
    game: GameDefinition,
    animationsOn: Boolean,
    onDismiss: () -> Unit,
    onStartGame: () -> Unit,
    onSkipRulesNextTime: () -> Unit,
    onReportBug: (GameDefinition) -> Unit = {}
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val badgeStyles = listOf(
        Triple(p.coral, p.onCoral, FakeFrameShapes.chipMeta),
        Triple(p.lemon, p.onLemon, FakeFrameShapes.chipMeta),
        Triple(p.mint, p.onMint, FakeFrameShapes.chipMeta),
        Triple(p.sky, p.onSky, FakeFrameShapes.chipMeta),
        Triple(p.pink, p.onPink, FakeFrameShapes.chipMeta)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.surface,
        contentColor = p.text,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = Spacing.md, bottom = Spacing.xs)
                    .size(width = 44.dp, height = 5.dp)
                    .clip(FakeFrameShapes.pill)
                    .background(p.outline.copy(alpha = 0.6f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.gutter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(top = Spacing.sm, bottom = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = p.text
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        val playerText = if (game.minPlayers == game.maxPlayers) {
                            "${game.minPlayers} players"
                        } else {
                            "${game.minPlayers} to ${game.maxPlayers} players"
                        }
                        Surface(shape = FakeFrameShapes.chipMeta, color = p.surfaceHigh) {
                            Text(
                                text = playerText,
                                color = p.text,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp)
                            )
                        }
                        Surface(shape = FakeFrameShapes.chipMeta, color = p.surfaceHigh) {
                            Text(
                                text = "${game.durationMinutes} min",
                                color = p.text,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp)
                            )
                        }
                        if (game.isNew) {
                            Surface(shape = FakeFrameShapes.badge, color = p.mint) {
                                Text(
                                    text = "NEW",
                                    color = p.onMint,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp)
                                )
                            }
                        }
                        if (game.maxContentLevel != ContentLevel.CHILL) {
                            Surface(shape = FakeFrameShapes.badge, color = p.pink) {
                                Text(
                                    text = game.maxContentLevel.label,
                                    color = p.onPink,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                Surface(
                    onClick = {
                        feedback?.trigger(HapticEvent.TAP)
                        onDismiss()
                    },
                    shape = FakeFrameShapes.pill,
                    color = p.surfaceHigh,
                    modifier = Modifier
                        .size(SizeTokens.iconControl)
                        .semantics { contentDescription = "Close rules" }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CloseCrossIcon(tint = p.text, modifier = Modifier.size(20.dp))
                    }
                }
            }

            val goalText = game.howToPlay.goal.ifBlank { game.oneLiner }
            if (goalText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 10.dp,
                        topEnd = 24.dp,
                        bottomEnd = 24.dp,
                        bottomStart = 24.dp
                    ),
                    color = p.surfaceHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Surface(shape = FakeFrameShapes.badge, color = p.lemon) {
                            Text(
                                text = "GOAL",
                                color = p.onLemon,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = Spacing.sm + 2.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = goalText,
                            color = p.text,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            SectionLabel("HOW TO PLAY IN 30 SECONDS")

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm + 2.dp)) {
                game.howToPlay.steps.forEachIndexed { idx, stepText ->
                    val (bg, fg, shape) = badgeStyles[idx % badgeStyles.size]
                    StaggerIn(index = idx, animationsOn = animationsOn) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md + 2.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(shape)
                                    .background(bg)
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    color = fg,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = stepText,
                                color = p.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            SectionLabel("SCORING")
            val cols = if (game.howToPlay.scoringPills.size == 4) 2 else 3
            val scoringRows = game.howToPlay.scoringPills.withIndex().chunked(cols)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
            ) {
                scoringRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        rowItems.forEach { (idx, entry) ->
                            val (value, label) = entry
                            val valColor = when (idx % 3) {
                                0 -> p.successText
                                1 -> p.accentText
                                else -> p.dangerText
                            }
                            Surface(
                                shape = FakeFrameShapes.card,
                                color = p.surfaceHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = Spacing.md, horizontal = Spacing.sm),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                                ) {
                                    Text(
                                        text = value,
                                        color = valColor,
                                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        maxLines = 2
                                    )
                                    Text(
                                        text = label,
                                        color = p.textMuted,
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        maxLines = 3
                                    )
                                }
                            }
                        }
                        repeat((cols - rowItems.size).coerceAtLeast(0)) {
                            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(
                    topStart = 24.dp,
                    topEnd = 24.dp,
                    bottomEnd = 24.dp,
                    bottomStart = 10.dp
                ),
                color = p.surfaceHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Surface(shape = FakeFrameShapes.badge, color = p.pink) {
                        Text(
                            text = "TWIST",
                            color = p.onPink,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = Spacing.sm + 2.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = game.howToPlay.twist,
                        color = p.text,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(p.outline.copy(alpha = 0.14f))
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.sm, bottom = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ExpressivePrimaryButton(
                    label = "Start game",
                    containerColor = p.coral,
                    contentColor = p.onCoral,
                    animationsOn = animationsOn,
                    leadingIcon = {
                        SolidPlayTriangleIcon(tint = p.onCoral, modifier = Modifier.size(20.dp))
                    },
                    onClick = onStartGame
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExpressiveTextAction(
                        label = "Skip the rules next time",
                        color = p.textMuted,
                        onClick = {
                            feedback?.trigger(HapticEvent.SELECT)
                            onSkipRulesNextTime()
                        },
                        modifier = Modifier.height(SizeTokens.minTouchTarget)
                    )
                    ExpressiveTextAction(
                        label = "Report a bug",
                        color = p.coral,
                        onClick = { onReportBug(game) },
                        modifier = Modifier.height(SizeTokens.minTouchTarget)
                    )
                }
            }
        }
    }
}
