package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.CardBackStyle
import com.example.game.JungoCard
import com.example.game.JungoRulesEngine
import com.example.game.JungoUiState
import com.example.game.TurnPhase
import com.example.ui.cards.FlippableJungoCard
import com.example.ui.cards.JUNGO_CARD_ASPECT_RATIO
import com.example.ui.cards.JungoCardFace
import com.example.ui.theme.BananaGold
import com.example.ui.theme.CanopyBorder
import com.example.ui.theme.CanopySurface
import com.example.ui.theme.CanopySurfaceVariant
import com.example.ui.theme.CreamText
import com.example.ui.theme.ForestInk
import com.example.ui.theme.JungoCoral
import com.example.ui.theme.JungoMint
import com.example.ui.theme.MutedLeafText
import com.example.ui.theme.SageOlive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import com.example.game.AvatarMood

data class DragZoneFeedback(
    val isDraggingToPlay: Boolean = false,
    val isOverPlayZone: Boolean = false,
    val isValidPlayDrag: Boolean = false,
    val isJungoDrag: Boolean = false,
    val isOverDiscardZone: Boolean = false
)

/**
 * Interactive fixed-order Jungo hand fan with spring physics drag-and-drop:
 * 1) Drag selected matching cards upward to slap onto the table (with velocity tilt & bounce-back)
 * 2) Drag drawn or beaten cards downward over the hand to magnetically part cards open into exact slots
 * 3) Full tap fallbacks (Play button, Go to Jungo button, JUNGO! chips, and tap-to-insert slot pills)
 */
@Composable
fun PhysicsHandArea(
    uiState: JungoUiState,
    onCardTapped: (Int) -> Unit,
    onPlayHandIndices: (List<Int>) -> Unit,
    onDrawFromJungo: () -> Unit,
    onInsertBeatenCard: (cardId: Int, slotIndex: Int) -> Unit,
    onDiscardAllBeaten: () -> Unit,
    onInsertJungoCard: (slotIndex: Int) -> Unit,
    onDiscardJungoCard: () -> Unit,
    onSelectJungoOption: (Int) -> Unit,
    onCallJungo: () -> Unit,
    onSlotHoverTick: () -> Unit,
    onDragZoneFeedback: (DragZoneFeedback) -> Unit,
    onBottomSeatPositioned: (Offset) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val player = uiState.bottomPlayer ?: return
    val hand = player.hand
    val phase = uiState.turnPhase
    val isMyTurn = uiState.activePlayerIndex == uiState.bottomPlayerIndex && player.isHuman

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()

    val isPlayerTurn = isMyTurn && phase is TurnPhase.PlayerTurn
    val isResolvingBeaten = isMyTurn && phase is TurnPhase.ResolvingBeatenCards
    val isResolvingJungo = isMyTurn && phase is TurnPhase.ResolvingJungoDraw
    val isInsertionMode = isResolvingBeaten || (isResolvingJungo && phase.isFlippedFaceUp)

    // Precompute playable card indices & whether current selection beats the table
    val playableIndices = remember(hand, uiState.tableCombo, isPlayerTurn) {
        if (isPlayerTurn) JungoRulesEngine.playableCardIndices(hand, uiState.tableCombo)
        else emptySet()
    }
    val selectedValidValues = remember(hand, uiState.selectedHandIndices, uiState.tableCombo, isPlayerTurn) {
        if (isPlayerTurn && uiState.selectedHandIndices.isNotEmpty()) {
            JungoRulesEngine.validateHandSelection(hand, uiState.selectedHandIndices, uiState.tableCombo)
        } else emptyList()
    }
    val canPlaySelection = selectedValidValues.isNotEmpty()

    // Highlighted hand cards for currently selected Law of the Jungo option
    val jungoHighlightedIndices = remember(phase) {
        if (phase is TurnPhase.ResolvingJungoDraw && phase.playOptions.isNotEmpty()) {
            val idx = (phase.selectedOptionIndex ?: 0).coerceIn(0, phase.playOptions.lastIndex)
            phase.playOptions[idx].handIndices.toSet()
        } else emptySet()
    }

    // --- Shared Physics Drag State for Hand -> Table ---
    val handDragOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var handDragIndices by remember { mutableStateOf<List<Int>>(emptyList()) }
    var handDragTilt by remember { mutableFloatStateOf(0f) }

    // --- Shared Physics Drag State for Stage Card -> Hand Insertion / JUNGO / Discard ---
    val stageDragOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var isDraggingStageCard by remember { mutableStateOf(false) }
    var stageDragTilt by remember { mutableFloatStateOf(0f) }
    var hoveredSlotIndex by remember { mutableStateOf<Int?>(null) }

    // Reset drag states when phase changes
    LaunchedEffect(phase) {
        handDragIndices = emptyList()
        handDragTilt = 0f
        handDragOffset.snapTo(Offset.Zero)
        isDraggingStageCard = false
        stageDragTilt = 0f
        hoveredSlotIndex = null
        stageDragOffset.snapTo(Offset.Zero)
        onDragZoneFeedback(DragZoneFeedback())
    }

    val playThresholdPx = with(density) { 82.dp.toPx() }
    val insertDownThresholdPx = with(density) { 42.dp.toPx() }
    val discardRightThresholdPx = with(density) { 108.dp.toPx() }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- 1. Action & Floating Card Stage (above the hand fan) ---
        when {
            isResolvingBeaten -> {
                val activeCard = phase.remainingCards.firstOrNull()
                if (activeCard != null) {
                    StageCardArea(
                        card = activeCard,
                        isFaceUp = true,
                        cardBackStyle = uiState.selectedCardBack,
                        badgeText = if (phase.remainingCards.size > 1) {
                            "Beaten (${phase.remainingCards.size} left)"
                        } else {
                            "Beaten Card"
                        },
                        helperText = stringResource(R.string.keep_card_hint),
                        canDiscard = !phase.hasStartedTaking,
                        discardLabel = stringResource(R.string.discard_all),
                        canCallJungo = false,
                        jungoOptionLabels = emptyList(),
                        selectedJungoOption = null,
                        dragOffset = stageDragOffset.value,
                        dragTilt = stageDragTilt,
                        isDragging = isDraggingStageCard,
                        onDragStart = {
                            isDraggingStageCard = true
                            if (uiState.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragDelta = { delta, handWidthPx ->
                            scope.launch {
                                val next = stageDragOffset.value + delta
                                stageDragOffset.snapTo(next)
                                stageDragTilt = (delta.x * 0.45f).coerceIn(-16f, 16f)

                                val overHand = next.y >= insertDownThresholdPx
                                val overDiscard = !phase.hasStartedTaking && next.x > discardRightThresholdPx && !overHand

                                if (overHand) {
                                    val slot = computeSlotFromOffset(
                                        offsetX = next.x,
                                        handWidthPx = handWidthPx,
                                        handSize = hand.size
                                    )
                                    if (slot != hoveredSlotIndex) {
                                        hoveredSlotIndex = slot
                                        onSlotHoverTick()
                                        if (uiState.hapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                } else {
                                    hoveredSlotIndex = null
                                }

                                onDragZoneFeedback(
                                    DragZoneFeedback(
                                        isOverDiscardZone = overDiscard
                                    )
                                )
                            }
                        },
                        onDragEnd = {
                            val current = stageDragOffset.value
                            val slot = hoveredSlotIndex
                            val overDiscard = !phase.hasStartedTaking && current.x > discardRightThresholdPx && slot == null
                            isDraggingStageCard = false
                            stageDragTilt = 0f
                            hoveredSlotIndex = null
                            onDragZoneFeedback(DragZoneFeedback())

                            when {
                                slot != null -> {
                                    if (uiState.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch { stageDragOffset.snapTo(Offset.Zero) }
                                    onInsertBeatenCard(activeCard.id, slot)
                                }
                                overDiscard -> {
                                    if (uiState.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    scope.launch { stageDragOffset.snapTo(Offset.Zero) }
                                    onDiscardAllBeaten()
                                }
                                else -> {
                                    scope.launch {
                                        stageDragOffset.animateTo(
                                            Offset.Zero,
                                            spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)
                                        )
                                    }
                                }
                            }
                        },
                        onDiscardClick = onDiscardAllBeaten,
                        onCallJungoClick = {},
                        onSelectJungoOption = {}
                    )
                }
            }

            isResolvingJungo -> {
                val jungoLabels = phase.playOptions.map { opt ->
                    val valLabel = if (opt.validValues.size == 1) {
                        opt.validValues.first().toString()
                    } else {
                        opt.validValues.joinToString("/")
                    }
                    if (opt.handIndices.isEmpty()) "Solo $valLabel"
                    else "${opt.totalCount}× $valLabel (+${opt.handIndices.size} hand)"
                }

                StageCardArea(
                    card = phase.drawnCard,
                    isFaceUp = phase.isFlippedFaceUp,
                    cardBackStyle = uiState.selectedCardBack,
                    badgeText = "Jungo Draw",
                    helperText = if (phase.playOptions.isNotEmpty()) {
                        "Drag up to call JUNGO!, or down into your hand"
                    } else {
                        stringResource(R.string.keep_card_hint)
                    },
                    canDiscard = phase.isFlippedFaceUp,
                    discardLabel = stringResource(R.string.discard_card),
                    canCallJungo = phase.isFlippedFaceUp && phase.playOptions.isNotEmpty(),
                    jungoOptionLabels = jungoLabels,
                    selectedJungoOption = phase.selectedOptionIndex,
                    dragOffset = stageDragOffset.value,
                    dragTilt = stageDragTilt,
                    isDragging = isDraggingStageCard,
                    onDragStart = {
                        if (!phase.isFlippedFaceUp) return@StageCardArea
                        isDraggingStageCard = true
                        if (uiState.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDragDelta = { delta, handWidthPx ->
                        if (!phase.isFlippedFaceUp) return@StageCardArea
                        scope.launch {
                            val next = stageDragOffset.value + delta
                            stageDragOffset.snapTo(next)
                            stageDragTilt = (delta.x * 0.45f).coerceIn(-16f, 16f)

                            val overHand = next.y >= insertDownThresholdPx
                            val overJungoPlay = phase.playOptions.isNotEmpty() && next.y < -playThresholdPx * 0.65f
                            val overDiscard = next.x > discardRightThresholdPx && !overHand && !overJungoPlay

                            if (overHand) {
                                val slot = computeSlotFromOffset(
                                    offsetX = next.x,
                                    handWidthPx = handWidthPx,
                                    handSize = hand.size
                                )
                                if (slot != hoveredSlotIndex) {
                                    hoveredSlotIndex = slot
                                    onSlotHoverTick()
                                    if (uiState.hapticsEnabled) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            } else {
                                hoveredSlotIndex = null
                            }

                            onDragZoneFeedback(
                                DragZoneFeedback(
                                    isDraggingToPlay = overJungoPlay || (phase.playOptions.isNotEmpty() && next.y < -20f),
                                    isOverPlayZone = overJungoPlay,
                                    isValidPlayDrag = phase.playOptions.isNotEmpty(),
                                    isJungoDrag = true,
                                    isOverDiscardZone = overDiscard
                                )
                            )
                        }
                    },
                    onDragEnd = {
                        val current = stageDragOffset.value
                        val slot = hoveredSlotIndex
                        val overJungo = phase.playOptions.isNotEmpty() && current.y < -playThresholdPx * 0.65f
                        val overDiscard = current.x > discardRightThresholdPx && slot == null && !overJungo
                        isDraggingStageCard = false
                        stageDragTilt = 0f
                        hoveredSlotIndex = null
                        onDragZoneFeedback(DragZoneFeedback())

                        when {
                            overJungo -> {
                                if (uiState.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch { stageDragOffset.snapTo(Offset.Zero) }
                                onCallJungo()
                            }
                            slot != null -> {
                                if (uiState.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch { stageDragOffset.snapTo(Offset.Zero) }
                                onInsertJungoCard(slot)
                            }
                            overDiscard -> {
                                if (uiState.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch { stageDragOffset.snapTo(Offset.Zero) }
                                onDiscardJungoCard()
                            }
                            else -> {
                                scope.launch {
                                    stageDragOffset.animateTo(
                                        Offset.Zero,
                                        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow)
                                    )
                                }
                            }
                        }
                    },
                    onDiscardClick = onDiscardJungoCard,
                    onCallJungoClick = onCallJungo,
                    onSelectJungoOption = onSelectJungoOption
                )
            }

            isPlayerTurn -> {
                // Crisp turn controls right above the hand fan
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onPlayHandIndices(uiState.selectedHandIndices) },
                        enabled = canPlaySelection,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BananaGold,
                            contentColor = ForestInk,
                            disabledContainerColor = CanopySurfaceVariant.copy(alpha = 0.65f),
                            disabledContentColor = MutedLeafText.copy(alpha = 0.65f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(50.dp)
                            .testTag("play_selected_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (canPlaySelection) {
                                val count = uiState.selectedHandIndices.size
                                val label = if (selectedValidValues.size == 1) {
                                    "${selectedValidValues.first()}"
                                } else {
                                    selectedValidValues.joinToString("/")
                                }
                                "Play ${count}× $label"
                            } else if (uiState.selectedHandIndices.isNotEmpty()) {
                                "Need stronger set"
                            } else {
                                stringResource(R.string.drag_up_to_play)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onDrawFromJungo,
                        border = BorderStroke(1.5.dp, JungoMint.copy(alpha = 0.85f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CanopySurface.copy(alpha = 0.8f),
                            contentColor = JungoMint
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(0.95f)
                            .height(50.dp)
                            .testTag("go_to_jungo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Style,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.go_to_jungo),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // --- 2. Quick Tap-to-Insert Slot Bar (visible during insertion mode for easy 1-tap play) ---
        AnimatedVisibility(
            visible = isInsertionMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (hoveredSlotIndex != null) {
                        "Release to tuck into slot #${hoveredSlotIndex!! + 1}"
                    } else {
                        "Drag card down into your hand, or tap a + slot below"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = BananaGold
                )
            }
        }

        // --- 3. Fixed-Order Physics Hand Fan ---
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(142.dp)
                .onGloballyPositioned { coords ->
                    onBottomSeatPositioned(coords.boundsInRoot().center)
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val cardWidthDp = when {
                maxWidth >= 480.dp -> 82.dp
                maxWidth >= 380.dp -> 76.dp
                else -> 70.dp
            }
            val cardWidthPx = with(density) { cardWidthDp.toPx() }
            val cardHeightDp = cardWidthDp / JUNGO_CARD_ASPECT_RATIO

            val count = hand.size
            val maxStepPx = cardWidthPx * 0.90f
            val stepPx = if (count <= 1) {
                0f
            } else {
                ((totalWidthPx - cardWidthPx - with(density) { 12.dp.toPx() }) / (count - 1))
                    .coerceIn(with(density) { 22.dp.toPx() }, maxStepPx)
            }
            val fanWidthPx = cardWidthPx + stepPx * (count - 1).coerceAtLeast(0)
            val startX = (totalWidthPx - fanWidthPx) / 2f

            // Insertion mode: if hand is empty (rare) show single drop slot
            if (hand.isEmpty()) {
                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (phase is TurnPhase.Dealing) "Dealing..." else "Hand empty!",
                        style = MaterialTheme.typography.titleMedium,
                        color = MutedLeafText
                    )
                }
            } else {
                // Glowing vertical drop slot bar when dragging a card over the hand
                if (isInsertionMode && hoveredSlotIndex != null) {
                    val slot = hoveredSlotIndex!!.coerceIn(0, count)
                    val slotCenterX = when {
                        slot == 0 -> startX - with(density) { 8.dp.toPx() }
                        slot == count -> startX + fanWidthPx + with(density) { 8.dp.toPx() }
                        else -> startX + slot * stepPx + cardWidthPx * 0.25f
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset { IntOffset((slotCenterX - with(density) { 4.dp.toPx() }).roundToInt(), -with(density) { 14.dp.toPx() }.roundToInt()) }
                            .zIndex(40f)
                            .width(8.dp)
                            .height(cardHeightDp - 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(BananaGold)
                    )
                }

                // Render every card strictly in fixed hand order (never reordered!)
                hand.forEachIndexed { index, card ->
                    val isSelected = index in uiState.selectedHandIndices
                    val isJungoHighlighted = index in jungoHighlightedIndices
                    val isPlayable = isPlayerTurn && index in playableIndices
                    val isDragged = index in handDragIndices

                    // Magnetic parting shift when user drags a card over a hand slot
                    val targetPartDp = when {
                        hoveredSlotIndex == null -> 0.dp
                        index < hoveredSlotIndex!! -> (-16).dp
                        else -> 16.dp
                    }
                    val partShiftPx by animateDpAsState(
                        targetValue = targetPartDp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "hand_part_$index"
                    )

                    // Subtle fan arc rotation & vertical curve
                    val mid = (count - 1) / 2f
                    val distFromMid = index - mid
                    val baseAngle = (distFromMid * 1.6f).coerceIn(-9f, 9f)
                    val arcDropDp = (abs(distFromMid) * abs(distFromMid) * 0.9f).coerceAtMost(12f).dp

                    val targetLiftDp = when {
                        isDragged -> (-24).dp
                        isSelected || isJungoHighlighted -> (-18).dp
                        else -> 0.dp
                    }
                    val animatedLiftDp by animateDpAsState(
                        targetValue = targetLiftDp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "card_lift_$index"
                    )

                    val animatedScale by animateFloatAsState(
                        targetValue = if (isDragged) 1.09f else if (isSelected || isJungoHighlighted) 1.03f else 1f,
                        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                        label = "card_scale_$index"
                    )

                    val latestSelected by rememberUpdatedState(uiState.selectedHandIndices)
                    val latestHand by rememberUpdatedState(hand)
                    val latestTable by rememberUpdatedState(uiState.tableCombo)
                    val latestIsPlayerTurn by rememberUpdatedState(isPlayerTurn)
                    val latestIsInsertionMode by rememberUpdatedState(isInsertionMode)

                    val baseX = startX + index * stepPx + with(density) { partShiftPx.toPx() }
                    val dragDx = if (isDragged) handDragOffset.value.x else 0f
                    val dragDy = if (isDragged) handDragOffset.value.y else 0f
                    val finalRotation = if (isDragged) handDragTilt else baseAngle

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset {
                                IntOffset(
                                    x = (baseX + dragDx).roundToInt(),
                                    y = (with(density) { (animatedLiftDp + arcDropDp - 10.dp).toPx() } + dragDy).roundToInt()
                                )
                            }
                            .zIndex(if (isDragged) 60f else if (isSelected) 20f + index else index.toFloat())
                            .graphicsLayer {
                                scaleX = animatedScale
                                scaleY = animatedScale
                                rotationZ = finalRotation
                            }
                            .pointerInput(card.id, index) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var totalDrag = Offset.Zero
                                    var startedDragging = false
                                    var activeGroup: List<Int> = emptyList()
                                    var groupIsValid = false

                                    val touchSlop = viewConfig.touchSlop

                                    drag(down.id) { change ->
                                        val delta = change.positionChange()
                                        totalDrag += delta

                                        if (!startedDragging && totalDrag.getDistance() > touchSlop) {
                                            if (latestIsPlayerTurn) {
                                                startedDragging = true
                                                // Drag entire selected valid group if this card is part of it, else drag this card alone
                                                val sel = latestSelected
                                                activeGroup = if (index in sel) sel.sorted() else listOf(index)
                                                groupIsValid = JungoRulesEngine.validateHandSelection(
                                                    latestHand,
                                                    activeGroup,
                                                    latestTable
                                                ).isNotEmpty()
                                                handDragIndices = activeGroup
                                                if (uiState.hapticsEnabled) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }

                                        if (startedDragging) {
                                            change.consume()
                                            scope.launch {
                                                // If invalid combo, add gentle rubber-band damping upward so user feels it's not ready
                                                val resistance = if (!groupIsValid && handDragOffset.value.y < -30f) 0.35f else 1f
                                                val next = handDragOffset.value + Offset(delta.x, delta.y * resistance)
                                                handDragOffset.snapTo(next)
                                                handDragTilt = (delta.x * 0.42f).coerceIn(-15f, 15f)
                                                val overPlay = next.y < -playThresholdPx
                                                onDragZoneFeedback(
                                                    DragZoneFeedback(
                                                        isDraggingToPlay = next.y < -20f,
                                                        isOverPlayZone = overPlay,
                                                        isValidPlayDrag = groupIsValid
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    if (!startedDragging) {
                                        // Clean tap!
                                        if (latestIsPlayerTurn) {
                                            if (uiState.hapticsEnabled) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onCardTapped(index)
                                        } else if (latestIsInsertionMode) {
                                            // Tapping a card during insertion mode inserts right beside it!
                                            val targetSlot = index + 1
                                            if (phase is TurnPhase.ResolvingBeatenCards) {
                                                val c = phase.remainingCards.firstOrNull()
                                                if (c != null) onInsertBeatenCard(c.id, targetSlot)
                                            } else if (phase is TurnPhase.ResolvingJungoDraw) {
                                                onInsertJungoCard(targetSlot)
                                            }
                                        }
                                    } else {
                                        val releaseY = handDragOffset.value.y
                                        onDragZoneFeedback(DragZoneFeedback())
                                        handDragTilt = 0f

                                        if (releaseY < -playThresholdPx && groupIsValid && activeGroup.isNotEmpty()) {
                                            if (uiState.hapticsEnabled) {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            handDragIndices = emptyList()
                                            scope.launch { handDragOffset.snapTo(Offset.Zero) }
                                            onPlayHandIndices(activeGroup)
                                        } else {
                                            scope.launch {
                                                handDragOffset.animateTo(
                                                    Offset.Zero,
                                                    spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                )
                                                handDragIndices = emptyList()
                                            }
                                        }
                                    }
                                }
                            }
                            .testTag("hand_card_$index")
                    ) {
                        JungoCardFace(
                            card = card,
                            isHighlighted = isPlayable || isJungoHighlighted,
                            isSelected = isSelected || isDragged || isJungoHighlighted,
                            isDimmed = isPlayerTurn && !isPlayable && !isSelected,
                            elevation = if (isDragged) 18.dp else if (isSelected) 12.dp else 5.dp,
                            compactCornerText = count >= 9,
                            modifier = Modifier.width(cardWidthDp)
                        )
                    }
                }
            }
        }

        // --- 4. Tap-to-Insert Slot Pills (quick accessible slots during insertion) OR Order Locked Footer ---
        if (isInsertionMode) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                itemsIndexed((0..hand.size).toList()) { _, slot ->
                    val label = when (slot) {
                        0 -> "Left"
                        hand.size -> "Right"
                        else -> "#${slot + 1}"
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (hoveredSlotIndex == slot) BananaGold else CanopySurfaceVariant,
                        border = BorderStroke(1.dp, BananaGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                if (uiState.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                when (phase) {
                                    is TurnPhase.ResolvingBeatenCards -> {
                                        phase.remainingCards.firstOrNull()?.let { c ->
                                            onInsertBeatenCard(c.id, slot)
                                        }
                                    }
                                    is TurnPhase.ResolvingJungoDraw -> onInsertJungoCard(slot)
                                    else -> Unit
                                }
                            }
                            .testTag("insert_slot_$slot")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Insert at slot $label",
                                tint = if (hoveredSlotIndex == slot) ForestInk else BananaGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hoveredSlotIndex == slot) ForestInk else CreamText
                            )
                        }
                    }
                }
            }
        } else {
            // Player identity bar with reactive MonkeyAvatar, fixed-order reminder & 1-card alert!
            val myMood = uiState.avatarMoods[player.id] ?: AvatarMood.IDLE
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MonkeyAvatar(
                        accentSuit = player.accentSuit,
                        seatStyleIndex = player.avatarStyleIndex,
                        mood = myMood,
                        isActiveTurn = isMyTurn,
                        size = 32.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${player.name} · ${hand.size} card${if (hand.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isMyTurn) BananaGold else CreamText
                            )
                            if (hand.size == 1) {
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = JungoCoral
                                ) {
                                    Text(
                                        text = "LAST CARD!",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        color = CreamText,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = SageOlive,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.hand_locked_hint),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MutedLeafText
                            )
                        }
                    }
                }
                if (player.roundWins > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BananaGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BananaGold.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "★ ${player.roundWins}/${uiState.config.matchFormat.roundsToWin}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BananaGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StageCardArea(
    card: JungoCard,
    isFaceUp: Boolean,
    cardBackStyle: CardBackStyle,
    badgeText: String,
    helperText: String,
    canDiscard: Boolean,
    discardLabel: String,
    canCallJungo: Boolean,
    jungoOptionLabels: List<String>,
    selectedJungoOption: Int?,
    dragOffset: Offset,
    dragTilt: Float,
    isDragging: Boolean,
    onDragStart: () -> Unit,
    onDragDelta: (delta: Offset, containerWidthPx: Float) -> Unit,
    onDragEnd: () -> Unit,
    onDiscardClick: () -> Unit,
    onCallJungoClick: () -> Unit,
    onSelectJungoOption: (Int) -> Unit
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .zIndex(70f)
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val cardScale by animateFloatAsState(
            targetValue = if (isDragging) 1.12f else 1f,
            animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
            label = "stage_card_scale"
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CanopySurface.copy(alpha = 0.94f),
            border = BorderStroke(
                1.5.dp,
                if (canCallJungo) BananaGold.copy(alpha = 0.85f) else JungoMint.copy(alpha = 0.7f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Draggable 3D Flippable Stage Card!
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
                            .zIndex(80f)
                            .graphicsLayer {
                                scaleX = cardScale
                                scaleY = cardScale
                                rotationZ = dragTilt
                            }
                            .pointerInput(card.id, isFaceUp) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var dragging = false
                                    drag(down.id) { change ->
                                        val delta = change.positionChange()
                                        if (!dragging) {
                                            dragging = true
                                            onDragStart()
                                        }
                                        change.consume()
                                        onDragDelta(delta, widthPx)
                                    }
                                    if (dragging) {
                                        onDragEnd()
                                    }
                                }
                            }
                            .testTag("draggable_stage_card")
                    ) {
                        FlippableJungoCard(
                            card = card,
                            isFaceUp = isFaceUp,
                            isHighlighted = true,
                            isSelected = isDragging,
                            elevation = if (isDragging) 20.dp else 10.dp,
                            cardBackStyle = cardBackStyle,
                            modifier = Modifier.width(66.dp)
                        )
                    }

                    // Contextual actions beside the draggable card
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.titleMedium,
                            color = BananaGold
                        )
                        Text(
                            text = helperText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedLeafText,
                            maxLines = 2
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (canCallJungo) {
                                Button(
                                    onClick = onCallJungoClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BananaGold,
                                        contentColor = ForestInk
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("call_jungo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.call_jungo),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = ForestInk
                                    )
                                }
                            }
                            if (canDiscard) {
                                OutlinedButton(
                                    onClick = onDiscardClick,
                                    border = BorderStroke(1.dp, JungoCoral.copy(alpha = 0.8f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JungoCoral),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("stage_discard_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = discardLabel,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                // If multiple Law of the Jungo combo options exist, allow picking which adjacent hand group to pair!
                if (canCallJungo && jungoOptionLabels.size > 1) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(jungoOptionLabels) { idx, label ->
                            val selected = idx == (selectedJungoOption ?: 0)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) BananaGold.copy(alpha = 0.24f) else CanopySurfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) BananaGold else CanopyBorder
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectJungoOption(idx) }
                                    .testTag("jungo_option_$idx")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) BananaGold else CreamText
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

private fun computeSlotFromOffset(
    offsetX: Float,
    handWidthPx: Float,
    handSize: Int
): Int {
    if (handSize <= 0) return 0
    // Stage card starts near left-quarter of stage panel, so center reference is ~0.22 * width
    val estimatedCardCenterX = handWidthPx * 0.22f + offsetX
    val fraction = (estimatedCardCenterX / handWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
    return (fraction * handSize).roundToInt().coerceIn(0, handSize)
}
