package com.fakeframes.game.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fakeframes.game.ChevronBackIcon
import com.fakeframes.game.CloseCrossIcon
import com.fakeframes.game.ExpressivePrimaryButton
import com.fakeframes.game.ExpressiveSecondaryButton
import com.fakeframes.game.ExpressiveTextAction
import com.fakeframes.game.FakeFrameShapes
import com.fakeframes.game.GameNightPhase
import com.fakeframes.game.GameState
import com.fakeframes.game.HapticEvent
import com.fakeframes.game.LocalFakeFramePalette
import com.fakeframes.game.LocalFeedback
import com.fakeframes.game.LocalShowSnackbar
import com.fakeframes.game.MotionTokens
import com.fakeframes.game.PlaylistIcon
import com.fakeframes.game.SizeTokens
import com.fakeframes.game.Spacing

@Composable
private fun MagnifierIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val sw = w * 0.11f
        drawCircle(
            color = tint,
            radius = w * 0.29f,
            center = Offset(w * 0.43f, h * 0.43f),
            style = Stroke(width = sw)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.65f, h * 0.65f),
            end = Offset(w * 0.86f, h * 0.86f),
            strokeWidth = sw,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun ChevronRightIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val path = Path().apply {
            moveTo(w * 0.36f, h * 0.22f)
            lineTo(w * 0.68f, h * 0.50f)
            lineTo(w * 0.36f, h * 0.78f)
        }
        drawPath(
            path,
            color = tint,
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun PinStarIcon(filled: Boolean, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val m = size.minDimension
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val outerR = m * 0.42f
        val innerR = m * 0.19f
        val star = Path().apply {
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outerR else innerR
                val a = Math.toRadians(-90.0 + i * 36.0)
                val x = cx + (r * kotlin.math.cos(a)).toFloat()
                val y = cy + (r * kotlin.math.sin(a)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        if (filled) {
            drawPath(star, color = tint)
        } else {
            drawPath(star, color = tint, style = Stroke(width = m * 0.085f, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun ShuffleSparkIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val m = size.minDimension
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val outer = m * 0.42f
        val inner = m * 0.14f
        val spark = Path().apply {
            moveTo(cx, cy - outer)
            lineTo(cx + inner, cy - inner)
            lineTo(cx + outer, cy)
            lineTo(cx + inner, cy + inner)
            lineTo(cx, cy + outer)
            lineTo(cx - inner, cy + inner)
            lineTo(cx - outer, cy)
            lineTo(cx - inner, cy - inner)
            close()
        }
        drawPath(spark, color = tint)
    }
}

/**
 * Searchable, filterable 49-game Party Pack hub matching the All-games canvas,
 * while preserving Fake Frame's Home navigation and Settings architecture.
 */
@OptIn(ExperimentalLayoutApi::class)
/**
 * Party Pack games that currently integrate optional beta 3D visual stages.
 * Shown in a dedicated subsection inside the Party Pack hub.
 */
internal val supported3dPartyGameIds: List<String> = listOf(
    "hot_bomb",
    "stopwatch",
    "secret_scale",
    "rapid_duel",
    "village_mystery"
)

@Composable
fun GameHubScreen(
    s: GameState,
    hubState: PartyHubState,
    animationsOn: Boolean,
    onLaunchRoute: (String) -> Unit,
    onOpenGameHelp: ((GameDefinition) -> Unit)? = null
) {
    val p = LocalFakeFramePalette.current
    val feedback = LocalFeedback.current
    val showSnackbar = LocalShowSnackbar.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<GameCategory?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var activeRuleSheetGame by remember { mutableStateOf<GameDefinition?>(null) }
    var pendingAdultsConfirm by remember { mutableStateOf(false) }
    var showPenaltyDialog by remember { mutableStateOf(false) }

    val squadClamped = s.playerSlots.size.coerceIn(2, 20)
    val baseMatchingGames = remember(searchQuery, selectedCategory, hubState.playersTonight, hubState.contentLevel) {
        allPartyGames.filter {
            it.matchesFilters(
                query = searchQuery,
                categoryFilter = selectedCategory,
                playersTonight = hubState.playersTonight,
                level = hubState.contentLevel
            )
        }
    }
    val pinnedFilteredGames = baseMatchingGames.filter { hubState.isFavorite(it.id) }
    val filteredGames = if (favoritesOnly) pinnedFilteredGames else baseMatchingGames

    val openOrStartGame: (GameDefinition) -> Unit = { game ->
        feedback?.trigger(HapticEvent.TAP)
        if (onOpenGameHelp != null) {
            onOpenGameHelp(game)
        } else if (hubState.shouldSkipRules(game.id)) {
            onLaunchRoute(game.route)
        } else {
            activeRuleSheetGame = game
        }
    }

    val triggerSurprisePick: () -> Unit = {
        val pool = filteredGames.ifEmpty { baseMatchingGames }
        if (pool.isNotEmpty()) {
            feedback?.trigger(HapticEvent.SPIN)
            val picked = pool[partySecureRng.nextInt(pool.size)]
            openOrStartGame(picked)
        } else {
            feedback?.trigger(HapticEvent.ERROR)
            showSnackbar?.invoke("No games match these filters yet.", null, null)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.gutter)
    ) {
        val compactLandscapeOrHugeFont = maxHeight < 520.dp

        val headerAndControls: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.lg),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                // Header: Back + All games + count pill + Group penalty config
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Surface(
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            s.navigateTo("home")
                        },
                        shape = FakeFrameShapes.pill,
                        color = p.surface,
                        modifier = Modifier
                            .size(SizeTokens.iconControl)
                            .semantics { contentDescription = "Back to Home" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ChevronBackIcon(tint = p.text, modifier = Modifier.size(22.dp))
                        }
                    }

                    Text(
                        text = "All games",
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(shape = FakeFrameShapes.pill, color = p.lemon, modifier = Modifier.testTag("hub_count_pill")) {
                        Text(
                            text = "${filteredGames.size} games",
                            color = p.onLemon,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm)
                        )
                    }

                    Surface(
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            showPenaltyDialog = true
                        },
                        shape = FakeFrameShapes.pill,
                        color = p.surfaceHigh,
                        modifier = Modifier
                            .heightIn(min = SizeTokens.minTouchTarget)
                            .semantics { contentDescription = "House rules and group penalty" }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = Spacing.md),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Rules",
                                color = p.accentText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Search bar pill
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = p.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                    ) {
                        MagnifierIcon(tint = p.textMuted, modifier = Modifier.size(22.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search games",
                                    color = p.textMuted,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = p.text),
                                cursorBrush = SolidColor(p.accentText),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics { contentDescription = "Search games" }
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Surface(
                                onClick = { searchQuery = "" },
                                shape = FakeFrameShapes.pill,
                                color = p.surfaceHigh,
                                modifier = Modifier
                                    .size(SizeTokens.iconControl)
                                    .semantics { contentDescription = "Clear search" }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CloseCrossIcon(tint = p.text, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Players tonight stepper (48dp accessible touch targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    Text(
                        text = "PLAYERS TONIGHT",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = {
                            if (hubState.playersTonight > 2) {
                                feedback?.trigger(HapticEvent.SELECT)
                                hubState.updatePlayersTonight(hubState.playersTonight - 1)
                            }
                        },
                        enabled = hubState.playersTonight > 2,
                        shape = CircleShape,
                        color = p.surfaceHigh,
                        modifier = Modifier
                            .size(SizeTokens.minTouchTarget)
                            .semantics { contentDescription = "Fewer players" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "−",
                                color = if (hubState.playersTonight > 2) p.text else p.textMuted.copy(alpha = 0.4f),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "${hubState.playersTonight}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                        color = p.text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .widthIn(min = 32.dp)
                            .testTag("hub_players_count")
                    )
                    Surface(
                        onClick = {
                            if (hubState.playersTonight < 20) {
                                feedback?.trigger(HapticEvent.SELECT)
                                hubState.updatePlayersTonight(hubState.playersTonight + 1)
                            }
                        },
                        enabled = hubState.playersTonight < 20,
                        shape = CircleShape,
                        color = p.surfaceHigh,
                        modifier = Modifier
                            .size(SizeTokens.minTouchTarget)
                            .semantics { contentDescription = "More players" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+",
                                color = if (hubState.playersTonight < 20) p.text else p.textMuted.copy(alpha = 0.4f),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Quick actions: Surprise Me + Sync Squad pill (when squad differs)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Surface(
                        onClick = triggerSurprisePick,
                        shape = FakeFrameShapes.pill,
                        color = p.coral,
                        modifier = Modifier
                            .heightIn(min = SizeTokens.minTouchTarget)
                            .testTag("hub_surprise_me")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs + 2.dp)
                        ) {
                            ShuffleSparkIcon(tint = p.onCoral, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Surprise Me",
                                color = p.onCoral,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (hubState.playersTonight != squadClamped) {
                        Surface(
                            onClick = {
                                feedback?.trigger(HapticEvent.CONFIRM)
                                hubState.updatePlayersTonight(squadClamped)
                                showSnackbar?.invoke("Synced hub filter to ${s.playerSlots.size} players in squad", null, null)
                            },
                            shape = FakeFrameShapes.pill,
                            color = p.mint,
                            modifier = Modifier
                                .heightIn(min = SizeTokens.minTouchTarget)
                                .testTag("hub_sync_squad")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Sync Squad (${s.playerSlots.size})",
                                    color = p.onMint,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Content level selector (Chill, Spicy, 18+)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = p.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.xs),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ContentLevel.entries.forEach { level ->
                            val selected = hubState.contentLevel == level
                            val bg by animateColorAsState(
                                targetValue = if (selected) p.coral else Color.Transparent,
                                animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST) else tween(0),
                                label = "levelBg"
                            )
                            Surface(
                                onClick = {
                                    feedback?.trigger(HapticEvent.SELECT)
                                    if (level == ContentLevel.ADULTS && !hubState.adultsConfirmed) {
                                        pendingAdultsConfirm = true
                                    } else {
                                        hubState.setLevel(level)
                                    }
                                },
                                shape = FakeFrameShapes.pill,
                                color = bg,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = SizeTokens.minTouchTarget)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = level.label,
                                        color = if (selected) p.onCoral else p.text,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Horizontally scrolling category chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    CategoryFilterPill(
                        label = "All",
                        selected = !favoritesOnly && selectedCategory == null,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SELECT)
                            favoritesOnly = false
                            selectedCategory = null
                        }
                    )
                    if (hubState.favoriteCount() > 0) {
                        CategoryFilterPill(
                            label = "Favorites (${pinnedFilteredGames.size})",
                            selected = favoritesOnly,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.SELECT)
                                favoritesOnly = !favoritesOnly
                            }
                        )
                    }
                    GameCategory.entries.forEach { cat ->
                        CategoryFilterPill(
                            label = cat.label,
                            selected = !favoritesOnly && selectedCategory == cat,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.SELECT)
                                favoritesOnly = false
                                selectedCategory = cat
                            }
                        )
                    }
                }
            }
        }

        val listItemsBlock: LazyListScope.() -> Unit = {
            if (!favoritesOnly && pinnedFilteredGames.isNotEmpty()) {
                item(key = "hub_pinned_favorites") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = Spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Text(
                            text = "PINNED FAVORITES",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.accentText
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            pinnedFilteredGames.forEach { favGame ->
                                Surface(
                                    onClick = { openOrStartGame(favGame) },
                                    shape = FakeFrameShapes.pill,
                                    color = p.surfaceHigh,
                                    border = BorderStroke(1.dp, p.lemon.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .heightIn(min = SizeTokens.minTouchTarget)
                                        .testTag("hub_fav_${favGame.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
                                    ) {
                                        PinStarIcon(filled = true, tint = p.lemon, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = favGame.title,
                                            color = p.text,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!favoritesOnly && selectedCategory == null && searchQuery.isBlank()) {
                val games3d = supported3dPartyGameIds.mapNotNull { id ->
                    allPartyGames.firstOrNull { it.id == id }
                }
                if (games3d.isNotEmpty()) {
                    item(key = "hub_3d_games_beta_section") {
                        Surface(
                            shape = RoundedCornerShape(26.dp, 26.dp, 26.dp, 12.dp),
                            color = p.surface,
                            border = BorderStroke(1.dp, p.mint.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = Spacing.xs)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Spacing.md),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                ) {
                                    Text(
                                        text = "3D GAMES",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = p.text,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Surface(shape = FakeFrameShapes.pill, color = p.mint.copy(alpha = 0.22f)) {
                                        Text(
                                            text = "BETA",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = p.mint,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Games with optional beta 3D animations (enable in Settings).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                ) {
                                    games3d.forEach { g3d ->
                                        Surface(
                                            onClick = { openOrStartGame(g3d) },
                                            shape = FakeFrameShapes.pill,
                                            color = p.surfaceHigh,
                                            border = BorderStroke(1.dp, p.mint.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .heightIn(min = SizeTokens.minTouchTarget)
                                                .testTag("hub_3d_${g3d.id}")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)
                                            ) {
                                                Text(
                                                    text = g3d.title,
                                                    color = p.text,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "game_night_playlist_banner") {
                val running = s.gameNightSession.phase == GameNightPhase.RUNNING
                val curTitle = s.gameNightSession.currentItem?.title
                Surface(
                    onClick = {
                        feedback?.trigger(HapticEvent.TAP)
                        onLaunchRoute("game_night")
                    },
                    shape = RoundedCornerShape(30.dp, 30.dp, 30.dp, 12.dp),
                    color = if (running) p.lemon else p.surfaceHigh,
                    border = if (running) null else BorderStroke(1.dp, p.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm + 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(SizeTokens.avatarDefault)
                                .clip(CircleShape)
                                .background(if (running) p.onLemon.copy(alpha = 0.14f) else p.lemon)
                        ) {
                            PlaylistIcon(
                                tint = if (running) p.onLemon else p.onLemon,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (running && curTitle != null) "Resume Game Night · $curTitle" else "Game Night Playlist",
                                color = if (running) p.onLemon else p.text,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Queue any of the 49 games & keep session scores together.",
                                color = if (running) p.onLemon.copy(alpha = 0.85f) else p.textMuted,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        ChevronRightIcon(
                            tint = if (running) p.onLemon else p.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (filteredGames.isEmpty()) {
                item(key = "hub_empty_state") {
                    Surface(
                        shape = FakeFrameShapes.hero,
                        color = p.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Text(
                                text = "No games fit these filters. Try a different group size or category.",
                                color = p.textMuted,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            ExpressiveSecondaryButton(
                                label = "Reset filters",
                                animationsOn = animationsOn,
                                onClick = {
                                    searchQuery = ""
                                    selectedCategory = null
                                    favoritesOnly = false
                                }
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(filteredGames, key = { _, g -> g.id }) { idx, game ->
                    val pinned = hubState.isFavorite(game.id)
                    GameCatalogRow(
                        game = game,
                        index = idx,
                        isFavorite = pinned,
                        animationsOn = animationsOn,
                        onToggleFavorite = {
                            val nowPinned = hubState.toggleFavorite(game.id)
                            feedback?.trigger(if (nowPinned) HapticEvent.CONFIRM else HapticEvent.TAP)
                        },
                        onClick = { openOrStartGame(game) }
                    )
                }
            }

            item(key = "hub_bottom_inset") {
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .height(Spacing.md)
                )
            }
        }

        if (compactLandscapeOrHugeFont) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("hub_games_list"),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm + 2.dp),
                contentPadding = PaddingValues(bottom = Spacing.xl)
            ) {
                item(key = "compact_controls") { headerAndControls() }
                listItemsBlock()
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                headerAndControls()
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("hub_games_list"),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm + 2.dp),
                    contentPadding = PaddingValues(bottom = Spacing.md)
                ) {
                    listItemsBlock()
                }
            }
        }
    }

    if (activeRuleSheetGame != null) {
        val g = activeRuleSheetGame!!
        HowToPlayBottomSheet(
            game = g,
            animationsOn = animationsOn,
            onDismiss = { activeRuleSheetGame = null },
            onStartGame = {
                activeRuleSheetGame = null
                onLaunchRoute(g.route)
            },
            onSkipRulesNextTime = {
                hubState.setSkipRules(g.id, true)
                activeRuleSheetGame = null
                showSnackbar?.invoke("Skipped intro rules for ${g.title} — tap ? anytime", null, null)
                onLaunchRoute(g.route)
            },
            onReportBug = { game ->
                activeRuleSheetGame = null
                s.openFeedback(com.fakeframes.game.FeedbackKind.BUG, "${game.title}: ")
            }
        )
    }

    if (pendingAdultsConfirm) {
        AlertDialog(
            onDismissRequest = { pendingAdultsConfirm = false },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text("Enable 18+ mode?") },
            text = {
                Text("18+ unlocks bold adult prompts and the fictional-characters Kiss/Marry/Kill variant in Three-Way Choice. Skips remain free anytime and unsafe dares stay banned.")
            },
            confirmButton = {
                ExpressiveTextAction(
                    label = "Confirm 18+",
                    color = p.coral,
                    onClick = {
                        pendingAdultsConfirm = false
                        hubState.setLevel(ContentLevel.ADULTS, hostConfirmedAdults = true)
                    }
                )
            },
            dismissButton = {
                ExpressiveTextAction(
                    label = "Stay on ${hubState.contentLevel.label}",
                    color = p.text,
                    onClick = { pendingAdultsConfirm = false }
                )
            }
        )
    }

    if (showPenaltyDialog) {
        AlertDialog(
            onDismissRequest = { showPenaltyDialog = false },
            containerColor = p.surface,
            titleContentColor = p.text,
            textContentColor = p.textMuted,
            title = { Text("House rules & penalty") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(
                        "Everyone gets 2 free skips per game (-1 pt afterward). Drinking is never a penalty. Pick tonight's fallback penalty:",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textMuted
                    )
                    GroupPenalty.entries.forEach { pen ->
                        val picked = hubState.selectedPenalty == pen
                        Surface(
                            onClick = { hubState.updatePenalty(pen) },
                            shape = FakeFrameShapes.pill,
                            color = if (picked) p.coral else p.surfaceHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = SizeTokens.minTouchTarget)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = pen.label,
                                    color = if (picked) p.onCoral else p.text,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                    ExpressiveTextAction(
                        label = "Reset 'Skip rules' choices",
                        color = p.accentText,
                        onClick = {
                            hubState.resetSkipRules()
                            showPenaltyDialog = false
                            showSnackbar?.invoke("Rules sheets re-enabled for all 49 games", null, null)
                        }
                    )
                }
            },
            confirmButton = {
                ExpressiveTextAction(
                    label = "Done",
                    color = p.accentText,
                    onClick = { showPenaltyDialog = false }
                )
            }
        )
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    selected: Boolean,
    animationsOn: Boolean,
    onClick: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val bg by animateColorAsState(
        targetValue = if (selected) p.lemon else p.surfaceHigh,
        animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST) else tween(0),
        label = "catBg"
    )
    Surface(
        onClick = onClick,
        shape = FakeFrameShapes.pill,
        color = bg,
        modifier = Modifier.heightIn(min = SizeTokens.minTouchTarget)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = Spacing.lg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) p.onLemon else p.text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GameCatalogRow(
    game: GameDefinition,
    index: Int,
    isFavorite: Boolean,
    animationsOn: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val p = LocalFakeFramePalette.current
    val (badgeBg, badgeFg) = game.category.badgeColors(p)
    val badgeShape = if (game.ruleNumber % 2 == 1) CircleShape else RoundedCornerShape(16.dp)
    val playersMeta = if (game.minPlayers == game.maxPlayers) {
        "${game.minPlayers} players"
    } else {
        "${game.minPlayers} to ${game.maxPlayers} players"
    }

    StaggerIn(index = index, animationsOn = animationsOn && index < 6) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(32.dp, 32.dp, 32.dp, 12.dp),
            color = p.surface,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .testTag("hub_game_${game.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.sm, top = Spacing.sm, bottom = Spacing.sm, end = Spacing.md + 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(SizeTokens.avatarDefault)
                        .clip(badgeShape)
                        .background(badgeBg)
                ) {
                    Text(
                        text = "${game.ruleNumber}",
                        color = badgeFg,
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = game.title,
                        color = p.text,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$playersMeta · ${game.durationMinutes} min",
                        color = p.textMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (game.supportsTwoPlayerSplit) {
                    Surface(shape = FakeFrameShapes.pill, color = p.sky) {
                        Text(
                            text = "2P SPLIT",
                            color = p.onSky,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = 4.dp)
                        )
                    }
                }

                if (game.isNew) {
                    Surface(shape = FakeFrameShapes.pill, color = p.mint) {
                        Text(
                            text = "NEW",
                            color = p.onMint,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = Spacing.sm + 2.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    color = if (isFavorite) p.lemon.copy(alpha = 0.16f) else Color.Transparent,
                    modifier = Modifier
                        .size(SizeTokens.minTouchTarget)
                        .testTag("hub_pin_${game.id}")
                        .semantics {
                            contentDescription = if (isFavorite) "Unpin ${game.title} from favorites" else "Pin ${game.title} to favorites"
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        PinStarIcon(
                            filled = isFavorite,
                            tint = if (isFavorite) p.lemon else p.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                ChevronRightIcon(tint = p.textMuted, modifier = Modifier.size(20.dp))
            }
        }
    }
}
