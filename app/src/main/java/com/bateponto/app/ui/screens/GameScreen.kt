package com.bateponto.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bateponto.app.R
import com.bateponto.app.billing.BillingUiState
import com.bateponto.app.domain.FabAnchor
import com.bateponto.app.domain.GridLayoutCalculator
import com.bateponto.app.domain.PlayerColorPalette
import com.bateponto.app.domain.SmartInitials
import com.bateponto.app.domain.model.Player
import com.bateponto.app.ui.components.ScoreEditDialog
import com.bateponto.app.ui.theme.BrandCobalt
import com.bateponto.app.ui.theme.BrandCoral
import com.bateponto.app.ui.theme.BrandEmerald
import com.bateponto.app.ui.theme.SwissInk
import kotlin.math.roundToInt

private val GRID_GAP_DP = 3.dp
private val FAB_SIZE_DP = 52.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    players: List<Player>,
    billingState: BillingUiState,
    isPrivacyOptionsRequired: Boolean,
    onIncrementScore: (String, Int) -> Unit,
    onSetExactScore: (String, Int) -> Unit,
    onMovePlayer: (Int, Int) -> Unit,
    onOpenEditPlayers: () -> Unit,
    onResetScores: () -> Unit,
    onNewMatch: () -> Unit,
    onRemoveAdsClick: () -> Unit,
    onRestorePurchaseClick: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenPrivacyOptions: () -> Unit,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Immersive sticky fullscreen + Keep screen always on while active
    DisposableEffect(view, context) {
        view.keepScreenOn = true
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            view.keepScreenOn = false
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val fallbackPrefix = stringResource(R.string.setup_fallback_prefix)
    val smartLabels = remember(players, fallbackPrefix) {
        SmartInitials.compute(players, fallbackPrefix)
    }

    var isReorderMode by remember { mutableStateOf(false) }
    var isMenuOpen by remember { mutableStateOf(false) }
    var editingScorePlayerId by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showNewMatchConfirm by remember { mutableStateOf(false) }

    // Drag-and-drop live state
    var draggingPlayerId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val tileBounds = remember { mutableStateMapOf<String, Rect>() }
    val currentPlayers by rememberUpdatedState(players)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        val density = LocalDensity.current
        val gridSpec = remember(players.size, isLandscape, maxHeight) {
            GridLayoutCalculator.calculate(
                playerCount = players.size,
                isLandscape = isLandscape,
                viewportHeightDp = maxHeight.value,
            )
        }

        val scrollState = rememberScrollState()
        val columnModifier = if (gridSpec.shouldScroll && draggingPlayerId == null) {
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        } else {
            Modifier.fillMaxSize()
        }

        // Dynamic proportional grid (Column of Rows — odd final row expands 100% width)
        Column(
            modifier = columnModifier,
            verticalArrangement = Arrangement.spacedBy(GRID_GAP_DP),
        ) {
            var cursor = 0
            val totalRows = gridSpec.rowCounts.size
            gridSpec.rowCounts.forEachIndexed { rowIndex, countInRow ->
                val rowPlayers = players.subList(
                    fromIndex = cursor,
                    toIndex = (cursor + countInRow).coerceAtMost(players.size),
                )
                cursor += countInRow

                val rowModifier = if (gridSpec.shouldScroll) {
                    Modifier
                        .fillMaxWidth()
                        .height(gridSpec.rowHeightDp.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                }

                Row(
                    modifier = rowModifier,
                    horizontalArrangement = Arrangement.spacedBy(GRID_GAP_DP),
                ) {
                    rowPlayers.forEach { player ->
                        val isDragging = draggingPlayerId == player.id
                        val isTopRow = rowIndex == 0
                        val tileModifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .zIndex(if (isDragging) 20f else 0f)
                            .onGloballyPositioned { coords: LayoutCoordinates ->
                                val pos = coords.positionInRoot()
                                tileBounds[player.id] = Rect(
                                    left = pos.x,
                                    top = pos.y,
                                    right = pos.x + coords.size.width,
                                    bottom = pos.y + coords.size.height,
                                )
                            }
                            .graphicsLayer {
                                if (isDragging) {
                                    translationX = dragOffset.x
                                    translationY = dragOffset.y
                                    scaleX = 1.04f
                                    scaleY = 1.04f
                                    shadowElevation = with(density) { 18.dp.toPx() }
                                }
                            }
                            .then(
                                if (isReorderMode) {
                                    Modifier.pointerInput(player.id, isReorderMode) {
                                        detectDragGestures(
                                            onDragStart = {
                                                draggingPlayerId = player.id
                                                dragOffset = Offset.Zero
                                                view.performHapticFeedback(
                                                    HapticFeedbackConstants.LONG_PRESS
                                                )
                                            },
                                            onDragEnd = {
                                                draggingPlayerId = null
                                                dragOffset = Offset.Zero
                                            },
                                            onDragCancel = {
                                                draggingPlayerId = null
                                                dragOffset = Offset.Zero
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffset += dragAmount

                                                val activeId = draggingPlayerId ?: return@detectDragGestures
                                                val ownRect = tileBounds[activeId] ?: return@detectDragGestures
                                                val draggedCenter = ownRect.center + dragOffset

                                                val targetEntry = tileBounds.entries.firstOrNull { (id, rect) ->
                                                    id != activeId && rect.contains(draggedCenter)
                                                }
                                                if (targetEntry != null) {
                                                    val list = currentPlayers
                                                    val fromIdx = list.indexOfFirst { it.id == activeId }
                                                    val toIdx = list.indexOfFirst { it.id == targetEntry.key }
                                                    if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
                                                        // Keep dragged tile smoothly glued under pointer after swap
                                                        dragOffset += (ownRect.center - targetEntry.value.center)
                                                        onMovePlayer(fromIdx, toIdx)
                                                        view.performHapticFeedback(
                                                            HapticFeedbackConstants.CLOCK_TICK
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    }
                                } else {
                                    Modifier
                                }
                            )

                        PlayerScoreTile(
                            player = player,
                            smartLabel = smartLabels[player.id].orEmpty(),
                            isReorderMode = isReorderMode,
                            isDragging = isDragging,
                            isTopRow = isTopRow,
                            isCompact = totalRows >= 4 || countInRow >= 3,
                            onTap = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                onIncrementScore(player.id, 1)
                            },
                            onLongPress = {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                editingScorePlayerId = player.id
                            },
                            modifier = tileModifier,
                        )
                    }
                }
            }
        }

        // Dedicated Reorder Mode banner (top-center, display cutout safe)
        if (isReorderMode) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .displayCutoutPadding()
                    .padding(top = 14.dp, start = 16.dp, end = 16.dp)
                    .zIndex(30f),
                shape = RoundedCornerShape(28.dp),
                color = SwissInk,
                contentColor = Color.White,
                shadowElevation = 10.dp,
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.game_reorder_banner),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { isReorderMode = false },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = SwissInk,
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 14.dp,
                            vertical = 6.dp,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.game_reorder_done),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        } else {
            // Smart non-intrusive Floating Action Button
            when (val anchor = gridSpec.fabAnchor) {
                is FabAnchor.Intersection -> {
                    val xPx = with(density) { (maxWidth.toPx() * anchor.xFraction) - (FAB_SIZE_DP.toPx() / 2f) }
                    val yPx = with(density) { (maxHeight.toPx() * anchor.yFraction) - (FAB_SIZE_DP.toPx() / 2f) }
                    CenterMenuFab(
                        onClick = { isMenuOpen = true },
                        modifier = Modifier
                            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                            .zIndex(25f),
                    )
                }

                FabAnchor.TopCenterSafe -> {
                    CenterMenuFab(
                        onClick = { isMenuOpen = true },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .displayCutoutPadding()
                            .padding(top = 12.dp)
                            .zIndex(25f),
                    )
                }
            }
        }
    }

    // Floating Match Menu Bottom Sheet
    if (isMenuOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { isMenuOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = stringResource(R.string.menu_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )

                if (players.size > 1) {
                    MenuActionItem(
                        icon = Icons.Rounded.GridView,
                        title = stringResource(R.string.menu_reorder_table),
                        subtitle = stringResource(R.string.menu_reorder_table_desc),
                        onClick = {
                            isMenuOpen = false
                            isReorderMode = true
                        },
                    )
                }

                MenuActionItem(
                    icon = Icons.Rounded.Edit,
                    title = stringResource(R.string.menu_edit_players),
                    subtitle = stringResource(R.string.menu_edit_players_desc),
                    onClick = {
                        isMenuOpen = false
                        onOpenEditPlayers()
                    },
                )

                MenuActionItem(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(R.string.menu_reset_scores),
                    subtitle = stringResource(R.string.menu_reset_scores_desc),
                    onClick = {
                        isMenuOpen = false
                        showResetConfirm = true
                    },
                )

                MenuActionItem(
                    icon = Icons.Rounded.RestartAlt,
                    title = stringResource(R.string.menu_new_match),
                    subtitle = stringResource(R.string.menu_new_match_desc),
                    tint = BrandCoral,
                    onClick = {
                        isMenuOpen = false
                        showNewMatchConfirm = true
                    },
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outline,
                )

                if (billingState.isAdFree) {
                    MenuActionItem(
                        icon = Icons.Rounded.CheckCircle,
                        title = stringResource(R.string.remove_ads_active),
                        subtitle = null,
                        tint = BrandEmerald,
                        onClick = { isMenuOpen = false },
                    )
                } else {
                    val removeAdsSubtitle = when {
                        billingState.isPurchasePending -> stringResource(R.string.remove_ads_pending)
                        !billingState.formattedPrice.isNullOrBlank() -> stringResource(
                            R.string.remove_ads_menu_desc_price,
                            billingState.formattedPrice,
                        )
                        else -> stringResource(R.string.remove_ads_menu_desc)
                    }
                    MenuActionItem(
                        icon = Icons.Rounded.WorkspacePremium,
                        title = stringResource(R.string.remove_ads_cta),
                        subtitle = removeAdsSubtitle,
                        tint = BrandCobalt,
                        onClick = {
                            isMenuOpen = false
                            onRemoveAdsClick()
                        },
                    )
                    MenuActionItem(
                        icon = Icons.Rounded.Restore,
                        title = stringResource(R.string.remove_ads_restore),
                        subtitle = null,
                        onClick = {
                            isMenuOpen = false
                            onRestorePurchaseClick()
                        },
                    )
                }

                MenuActionItem(
                    icon = Icons.Rounded.Policy,
                    title = stringResource(R.string.menu_privacy_policy),
                    subtitle = null,
                    onClick = {
                        isMenuOpen = false
                        onOpenPrivacyPolicy()
                    },
                )

                if (isPrivacyOptionsRequired && !billingState.isAdFree) {
                    MenuActionItem(
                        icon = Icons.Rounded.PrivacyTip,
                        title = stringResource(R.string.menu_privacy_options),
                        subtitle = null,
                        onClick = {
                            isMenuOpen = false
                            onOpenPrivacyOptions()
                        },
                    )
                }
            }
        }
    }

    // Long-press Score Edit Modal
    val editingPlayer = players.firstOrNull { it.id == editingScorePlayerId }
    if (editingPlayer != null) {
        ScoreEditDialog(
            player = editingPlayer,
            displayLabel = smartLabels[editingPlayer.id].orEmpty(),
            onAdjustScore = { delta -> onIncrementScore(editingPlayer.id, delta) },
            onSetExactScore = { exact -> onSetExactScore(editingPlayer.id, exact) },
            onDismiss = { editingScorePlayerId = null },
        )
    }

    // Reset Scores Confirmation Dialog
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.confirm_reset_title)) },
            text = { Text(stringResource(R.string.confirm_reset_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetScores()
                    },
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(stringResource(R.string.confirm_reset_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    // New Match Confirmation Dialog
    if (showNewMatchConfirm) {
        AlertDialog(
            onDismissRequest = { showNewMatchConfirm = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.confirm_new_match_title)) },
            text = { Text(stringResource(R.string.confirm_new_match_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showNewMatchConfirm = false
                        onNewMatch()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(stringResource(R.string.confirm_new_match_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewMatchConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun PlayerScoreTile(
    player: Player,
    smartLabel: String,
    isReorderMode: Boolean,
    isDragging: Boolean,
    isTopRow: Boolean,
    isCompact: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor = Color(player.colorArgb)
    val useDarkContent = remember(player.colorArgb) {
        PlayerColorPalette.shouldUseDarkContent(player.colorArgb)
    }
    val contentColor = Color(PlayerColorPalette.contentColorArgb(player.colorArgb))

    // Proposta 1 pill badge: white pill with colored text on dark tiles; dark ink pill on light tiles
    val badgeBgColor = if (useDarkContent) SwissInk else Color.White
    val badgeTextColor = if (useDarkContent) backgroundColor else backgroundColor

    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 900f),
        label = "tilePressScale",
    )

    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongPress by rememberUpdatedState(onLongPress)

    BoxWithConstraints(
        modifier = modifier
            .then(
                if (isReorderMode) {
                    Modifier
                        .padding(6.dp)
                        .clip(RoundedCornerShape(18.dp))
                } else {
                    Modifier
                }
            )
            .background(backgroundColor)
            .pointerInput(player.id, isReorderMode) {
                if (isReorderMode) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        val slop = viewConfiguration.touchSlop
                        val longPressMs = viewConfiguration.longPressTimeoutMillis
                        isPressed = true

                        var cancelled = false
                        val completedBeforeTimeout = withTimeoutOrNull(longPressMs) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null) {
                                    cancelled = true
                                    break
                                }
                                if (!change.pressed) {
                                    if (change.isConsumed || (change.position - downPos).getDistance() > slop) {
                                        cancelled = true
                                    } else {
                                        change.consume()
                                    }
                                    break
                                }
                                if ((change.position - downPos).getDistance() > slop) {
                                    cancelled = true
                                    break
                                }
                            }
                        }

                        if (completedBeforeTimeout == null && !cancelled) {
                            isPressed = false
                            currentOnLongPress()
                            // Drain remaining events for this pointer until lift
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) break
                                change.consume()
                            }
                        } else {
                            isPressed = false
                            if (!cancelled) {
                                currentOnTap()
                            }
                        }
                    }
                }
            },
    ) {
        val scoreText = player.score.toString()
        val scoreFontSize = computeResponsiveScoreFontSize(
            tileWidthDp = maxWidth.value,
            tileHeightDp = maxHeight.value,
            digitCount = scoreText.length,
        )

        // Smart Initial Pill Badge (top-left, display-cutout safe on top row)
        val badgePaddingModifier = if (isTopRow) {
            Modifier
                .displayCutoutPadding()
                .padding(start = 14.dp, top = 14.dp, end = 14.dp)
        } else {
            Modifier.padding(start = 14.dp, top = 14.dp, end = 14.dp)
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .then(badgePaddingModifier),
            shape = RoundedCornerShape(50),
            color = badgeBgColor,
            shadowElevation = if (isDragging) 4.dp else 1.dp,
        ) {
            Text(
                text = smartLabel,
                color = badgeTextColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (isCompact) 13.sp else 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(
                    horizontal = if (smartLabel.length <= 2) 12.dp else 10.dp,
                    vertical = if (isCompact) 4.dp else 5.dp,
                ),
            )
        }

        // Drag handle indicator in Reorder Mode
        if (isReorderMode) {
            Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .then(if (isTopRow) Modifier.displayCutoutPadding() else Modifier)
                    .padding(14.dp)
                    .size(26.dp),
            )
        }

        // Giant centered tabular score numeral
        Text(
            text = scoreText,
            color = contentColor,
            fontSize = scoreFontSize.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontFeatureSettings = "tnum"
            ),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 12.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
        )
    }
}

private fun computeResponsiveScoreFontSize(
    tileWidthDp: Float,
    tileHeightDp: Float,
    digitCount: Int,
): Float {
    val byHeight = tileHeightDp * 0.42f
    val charWidthFactor = when {
        digitCount <= 2 -> 0.56f
        digitCount == 3 -> 0.40f
        digitCount == 4 -> 0.30f
        else -> 0.23f
    }
    val byWidth = tileWidthDp * charWidthFactor
    return minOf(byHeight, byWidth).coerceIn(28f, 118f)
}

@Composable
private fun CenterMenuFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.White,
        contentColor = SwissInk,
        shadowElevation = 8.dp,
        modifier = modifier
            .size(FAB_SIZE_DP)
            .shadow(8.dp, CircleShape),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = stringResource(R.string.game_menu_cd),
                tint = SwissInk,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun MenuActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
            )
        },
        headlineContent = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tint,
            )
        },
        supportingContent = subtitle?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
