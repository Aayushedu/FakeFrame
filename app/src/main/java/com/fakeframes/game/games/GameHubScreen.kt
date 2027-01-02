package com.fakeframes.game.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.graphicsLayer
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
    var only3d by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var activeRuleSheetGame by remember { mutableStateOf<GameDefinition?>(null) }
    var pendingAdultsConfirm by remember { mutableStateOf(false) }
    var showPenaltyDialog by remember { mutableStateOf(false) }

    val squadClamped = s.playerSlots.size.coerceIn(2, 20)
    val baseMatchingGames = remember(searchQuery, selectedCategory, only3d, hubState.playersTonight, hubState.contentLevel) {
        allPartyGames.filter {
            val matches3d = !only3d || it.id in supported3dPartyGameIds
            matches3d && it.matchesFilters(
                query = searchQuery,
                categoryFilter = selectedCategory,
                playersTonight = hubState.playersTonight,
                level = hubState.contentLevel
            )
        }
    }
    val pinnedFilteredGames = baseMatchingGames.filter { hubState.isFavorite(it.id) }
    val filteredGames = if (favoritesOnly) pinnedFilteredGames else baseMatchingGames
    val unpinnedFilteredGames = baseMatchingGames.filter { !hubState.isFavorite(it.id) }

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
                    .padding(top = Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm + 2.dp)
            ) {
                // Row 1: Clean header with quiet subtitle + Surprise Me icon + Rules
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

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All games",
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${filteredGames.size} games · ${hubState.playersTonight}p · ${hubState.contentLevel.label}",
                            color = p.textMuted,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("hub_count_pill")
                        )
                    }

                    Surface(
                        onClick = triggerSurprisePick,
                        shape = FakeFrameShapes.pill,
                        color = p.coral,
                        modifier = Modifier
                            .size(SizeTokens.minTouchTarget)
                            .testTag("hub_surprise_me")
                            .semantics { contentDescription = "Surprise Me: pick a random game" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            ShuffleSparkIcon(tint = p.onCoral, modifier = Modifier.size(18.dp))
                        }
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
                                color = p.text,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Row 2: Search bar + Filter button (Players tonight + Chill/Spicy/18+ inside sheet)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = p.surface,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = SizeTokens.minTouchTarget)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.md + 2.dp, vertical = Spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            MagnifierIcon(tint = p.textMuted, modifier = Modifier.size(20.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search games",
                                        color = p.textMuted,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.text),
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
                                        .size(36.dp)
                                        .semantics { contentDescription = "Clear search" }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CloseCrossIcon(tint = p.text, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    val filterCustomized = hubState.contentLevel != ContentLevel.CHILL || hubState.playersTonight != squadClamped
                    Surface(
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            showFilterSheet = true
                        },
                        shape = FakeFrameShapes.pill,
                        color = if (filterCustomized) p.lemon.copy(alpha = 0.22f) else p.surface,
                        border = BorderStroke(
                            1.dp,
                            if (filterCustomized) p.lemon.copy(alpha = 0.7f) else p.outline.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .heightIn(min = SizeTokens.minTouchTarget)
                            .testTag("hub_filter_button")
                            .semantics { contentDescription = "Filter by players and content level" }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = Spacing.md + 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Filter",
                                color = if (filterCustomized) p.accentText else p.text,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Row 3: Horizontally scrolling category chips (with Favorites & 3D Beta)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs + 2.dp)
                ) {
                    CategoryFilterPill(
                        label = "All",
                        selected = !favoritesOnly && !only3d && selectedCategory == null,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SELECT)
                            favoritesOnly = false
                            only3d = false
                            selectedCategory = null
                        }
                    )
                    if (hubState.favoriteCount() > 0) {
                        CategoryFilterPill(
                            label = "★ Favorites (${pinnedFilteredGames.size})",
                            selected = favoritesOnly,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.SELECT)
                                only3d = false
                                favoritesOnly = !favoritesOnly
                            }
                        )
                    }
                    CategoryFilterPill(
                        label = "3D Beta",
                        selected = only3d,
                        animationsOn = animationsOn,
                        onClick = {
                            feedback?.trigger(HapticEvent.SELECT)
                            favoritesOnly = false
                            selectedCategory = null
                            only3d = !only3d
                        }
                    )
                    GameCategory.entries.forEach { cat ->
                        CategoryFilterPill(
                            label = cat.label,
                            selected = !favoritesOnly && !only3d && selectedCategory == cat,
                            animationsOn = animationsOn,
                            onClick = {
                                feedback?.trigger(HapticEvent.SELECT)
                                favoritesOnly = false
                                only3d = false
                                selectedCategory = cat
                            }
                        )
                    }
                }

                // Row 4: Side-by-side compact shortcuts (Playlist + 3D Beta Pack)
                val running = s.gameNightSession.phase == GameNightPhase.RUNNING
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    Surface(
                        onClick = {
                            feedback?.trigger(HapticEvent.TAP)
                            onLaunchRoute("game_night")
                        },
                        shape = FakeFrameShapes.medium,
                        color = if (running) p.lemon else p.surface,
                        border = BorderStroke(1.dp, if (running) p.lemon else p.outline.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .weight(1.18f)
                            .heightIn(min = 54.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(FakeFrameShapes.chipMeta)
                                    .background(if (running) p.onLemon.copy(alpha = 0.14f) else p.lemon)
                            ) {
                                PlaylistIcon(tint = p.onLemon, modifier = Modifier.size(16.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (running) "Resume Night" else "Playlist",
                                    color = if (running) p.onLemon else p.text,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (running) "In progress" else "Queue night",
                                    color = if (running) p.onLemon.copy(alpha = 0.85f) else p.textMuted,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            feedback?.trigger(HapticEvent.SELECT)
                            favoritesOnly = false
                            selectedCategory = null
                            only3d = !only3d
                        },
                        shape = FakeFrameShapes.medium,
                        color = if (only3d) p.mint.copy(alpha = 0.22f) else p.surface,
                        border = BorderStroke(1.dp, p.mint.copy(alpha = if (only3d) 0.85f else 0.42f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("hub_3d_games_beta_shortcut")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(FakeFrameShapes.chipMeta)
                                    .background(p.mint.copy(alpha = 0.22f))
                            ) {
                                Text(
                                    text = "3D",
                                    color = p.successText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Beta Pack",
                                    color = p.text,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${supported3dPartyGameIds.size} titles ›",
                                    color = p.successText,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        val listItemsBlock: LazyListScope.() -> Unit = {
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
                                    only3d = false
                                }
                            )
                        }
                    }
                }
            } else if (!favoritesOnly && !only3d && selectedCategory == null && pinnedFilteredGames.isNotEmpty()) {
                item(key = "hub_pinned_header") {
                    Text(
                        text = "★ PINNED (${pinnedFilteredGames.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.accentText,
                        modifier = Modifier.padding(top = Spacing.xs, bottom = 2.dp)
                    )
                }
                itemsIndexed(pinnedFilteredGames, key = { _, g -> "pin_${g.id}" }) { idx, game ->
                    GameCatalogRow(
                        game = game,
                        index = idx,
                        isFavorite = true,
                        animationsOn = animationsOn,
                        onToggleFavorite = {
                            val nowPinned = hubState.toggleFavorite(game.id)
                            feedback?.trigger(if (nowPinned) HapticEvent.CONFIRM else HapticEvent.TAP)
                        },
                        onClick = { openOrStartGame(game) }
                    )
                }
                if (unpinnedFilteredGames.isNotEmpty()) {
                    item(key = "hub_all_header") {
                        Text(
                            text = "ALL GAMES (${unpinnedFilteredGames.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.textMuted,
                            modifier = Modifier.padding(top = Spacing.sm, bottom = 2.dp)
                        )
                    }
                    itemsIndexed(unpinnedFilteredGames, key = { _, g -> g.id }) { idx, game ->
                        GameCatalogRow(
                            game = game,
                            index = idx,
                            isFavorite = false,
                            animationsOn = animationsOn,
                            onToggleFavorite = {
                                val nowPinned = hubState.toggleFavorite(game.id)
                                feedback?.trigger(if (nowPinned) HapticEvent.CONFIRM else HapticEvent.TAP)
                            },
                            onClick = { openOrStartGame(game) }
                        )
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

    if (showFilterSheet) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showFilterSheet = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.gutter)
            ) {
                Surface(
                    shape = FakeFrameShapes.card,
                    color = p.surface,
                    border = BorderStroke(1.5.dp, p.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .widthIn(max = SizeTokens.maxTabletWidth)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(Spacing.lg)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Filter games", style = MaterialTheme.typography.headlineSmall, color = p.text)
                            Surface(
                                onClick = { showFilterSheet = false },
                                shape = FakeFrameShapes.pill,
                                color = p.surfaceHigh,
                                modifier = Modifier
                                    .size(SizeTokens.iconControl)
                                    .semantics { contentDescription = "Close filters" }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CloseCrossIcon(tint = p.text, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Players tonight", style = MaterialTheme.typography.titleSmall, color = p.text)
                                Text(
                                    "Hides games outside your group size",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textMuted
                                )
                            }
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
                            androidx.compose.animation.AnimatedContent(
                                targetState = hubState.playersTonight,
                                transitionSpec = {
                                    if (!animationsOn) {
                                        androidx.compose.animation.EnterTransition.None togetherWith
                                            androidx.compose.animation.ExitTransition.None
                                    } else {
                                        val slideDir = if (targetState > initialState) 1 else -1
                                        (androidx.compose.animation.slideInVertically(
                                            tween(MotionTokens.DURATION_FAST, easing = MotionTokens.easeStandard)
                                        ) { h -> h * slideDir / 2 } + androidx.compose.animation.fadeIn(
                                            tween(MotionTokens.DURATION_FAST)
                                        )) togetherWith (androidx.compose.animation.slideOutVertically(
                                            tween(MotionTokens.DURATION_FAST, easing = MotionTokens.easeStandard)
                                        ) { h -> -h * slideDir / 2 } + androidx.compose.animation.fadeOut(
                                            tween(MotionTokens.DURATION_FAST)
                                        ))
                                    }
                                },
                                label = "playersTonightSheetRoll"
                            ) { count ->
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                    color = p.text,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .widthIn(min = 32.dp)
                                        .testTag("hub_players_count")
                                )
                            }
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

                        if (hubState.playersTonight != squadClamped) {
                            ExpressiveSecondaryButton(
                                label = "Sync to squad (${s.playerSlots.size} players)",
                                animationsOn = animationsOn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hub_sync_squad"),
                                onClick = {
                                    feedback?.trigger(HapticEvent.CONFIRM)
                                    hubState.updatePlayersTonight(squadClamped)
                                    showSnackbar?.invoke("Synced hub filter to ${s.playerSlots.size} players in squad", null, null)
                                }
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            Text(
                                text = "VIBE / CONTENT LEVEL",
                                style = MaterialTheme.typography.labelMedium,
                                color = p.textMuted
                            )
                            Surface(
                                shape = FakeFrameShapes.pill,
                                color = p.bg,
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
                                            targetValue = if (selected) p.lemon else Color.Transparent,
                                            animationSpec = if (animationsOn) tween(MotionTokens.DURATION_FAST) else tween(0),
                                            label = "sheetLevelBg"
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
                                                    color = if (selected) p.onLemon else p.text,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ExpressivePrimaryButton(
                            label = "Show ${filteredGames.size} games",
                            containerColor = p.coral,
                            contentColor = p.onCoral,
                            animationsOn = animationsOn,
                            onClick = { showFilterSheet = false }
                        )
                    }
                }
            }
        }
    }

    if (pendingAdultsConfirm) {
        com.fakeframes.game.ExpressiveConfirmDialog(
            title = "Enable 18+ mode?",
            message = "18+ unlocks bold adult prompts and the fictional-characters Kiss/Marry/Kill variant in Three-Way Choice. Skips remain free anytime and unsafe dares stay banned.",
            confirmLabel = "Confirm 18+",
            dismissLabel = "Stay on ${hubState.contentLevel.label}",
            animationsOn = animationsOn,
            confirmContainerColor = p.coral,
            confirmContentColor = p.onCoral,
            badgeText = "18+",
            badgeBackgroundColor = p.pink.copy(alpha = 0.22f),
            badgeTextColor = p.dangerText,
            onConfirm = {
                pendingAdultsConfirm = false
                hubState.setLevel(ContentLevel.ADULTS, hostConfirmedAdults = true)
            },
            onDismiss = { pendingAdultsConfirm = false }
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
    val badgeShape = RoundedCornerShape(12.dp)
    val is3d = game.id in supported3dPartyGameIds
    val playersMeta = if (game.minPlayers == game.maxPlayers) {
        "${game.minPlayers}p"
    } else {
        "${game.minPlayers}–${game.maxPlayers} players"
    }
    val metaTags = buildList {
        add("$playersMeta · ${game.durationMinutes} min")
        if (game.supportsTwoPlayerSplit) add("2P")
        if (is3d) add("3D")
        if (game.isNew) add("NEW")
    }.joinToString(" · ")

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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = metaTags,
                        color = if (is3d) p.successText else p.textMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val starScale = remember(game.id) { androidx.compose.animation.core.Animatable(1f) }
                val ringProgress = remember(game.id) { androidx.compose.animation.core.Animatable(1f) }
                var prevFav by remember(game.id) { mutableStateOf(isFavorite) }
                androidx.compose.runtime.LaunchedEffect(isFavorite, animationsOn) {
                    if (isFavorite && !prevFav && animationsOn) {
                        starScale.snapTo(0.85f)
                        ringProgress.snapTo(0f)
                        starScale.animateTo(1.36f, tween(130, easing = MotionTokens.easeStandard))
                        starScale.animateTo(1f, MotionTokens.bouncySpring())
                    } else {
                        starScale.snapTo(1f)
                    }
                    prevFav = isFavorite
                }
                androidx.compose.runtime.LaunchedEffect(isFavorite, animationsOn) {
                    if (isFavorite && animationsOn && ringProgress.value < 1f) {
                        ringProgress.animateTo(1f, tween(380, easing = MotionTokens.easeStandard))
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
                        if (animationsOn && ringProgress.value < 0.99f) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .androidxGraphicsRing(ringProgress.value, p.lemon)
                            )
                        }
                        PinStarIcon(
                            filled = isFavorite,
                            tint = if (isFavorite) p.accentText else p.textMuted,
                            modifier = Modifier
                                .size(20.dp)
                                .androidxStarScale(starScale.value)
                        )
                    }
                }

                ChevronRightIcon(tint = p.textMuted, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private fun Modifier.androidxStarScale(scale: Float): Modifier =
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }

private fun Modifier.androidxGraphicsRing(progress: Float, ringColor: Color): Modifier =
    this
        .graphicsLayer {
            val sc = 0.65f + progress * 0.95f
            scaleX = sc
            scaleY = sc
            alpha = (1f - progress) * 0.85f
        }
        .border(width = 2.dp, color = ringColor, shape = CircleShape)
