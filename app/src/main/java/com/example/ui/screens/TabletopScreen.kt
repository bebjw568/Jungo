package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AvatarMood
import com.example.game.BeatComparisonBanner
import com.example.game.CardBackStyle
import com.example.game.FlightAnchor
import com.example.game.GameSpeed
import com.example.game.JungoPlayer
import com.example.game.JungoUiState
import com.example.game.MatchFormat
import com.example.game.TableCombination
import com.example.game.TurnPhase
import com.example.game.TutorialStep
import com.example.ui.cards.JungoCardBack
import com.example.ui.cards.JungoCardFace
import com.example.ui.components.ComboBeatEffectOverlay
import com.example.ui.components.DragZoneFeedback
import com.example.ui.components.ImpactFeltRipple
import com.example.ui.components.JungoCallSpotlightOverlay
import com.example.ui.components.MonkeyAvatar
import com.example.ui.components.PhysicsHandArea
import com.example.ui.components.TableAnchorCoords
import com.example.ui.components.TableFlightLayer
import com.example.ui.theme.BananaGold
import com.example.ui.theme.CanopyBorder
import com.example.ui.theme.CanopyCenter
import com.example.ui.theme.CanopyDeep
import com.example.ui.theme.CanopyMid
import com.example.ui.theme.CanopySurface
import com.example.ui.theme.CanopySurfaceVariant
import com.example.ui.theme.CreamText
import com.example.ui.theme.ForestInk
import com.example.ui.theme.JungoCoral
import com.example.ui.theme.JungoMint
import com.example.ui.theme.MutedLeafText
import com.example.ui.theme.SageOlive
import com.example.ui.theme.cardSuitColor
import kotlin.math.roundToInt

@Composable
fun TabletopScreen(
    uiState: JungoUiState,
    onBackToLobby: () -> Unit,
    onOpenRules: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCardTapped: (Int) -> Unit,
    onPlayHandIndices: (List<Int>) -> Unit,
    onDrawFromJungo: () -> Unit,
    onInsertBeatenCard: (Int, Int) -> Unit,
    onDiscardAllBeaten: () -> Unit,
    onInsertJungoCard: (Int) -> Unit,
    onDiscardJungoCard: () -> Unit,
    onSelectJungoOption: (Int) -> Unit,
    onCallJungo: () -> Unit,
    onChooseDoubleValue: (Int) -> Unit,
    onCancelDoubleChoice: () -> Unit,
    onRevealPassDevice: () -> Unit,
    onNextRound: () -> Unit,
    onRematch: () -> Unit,
    onSlotHoverTick: () -> Unit
) {
    BackHandler {
        onBackToLobby()
    }

    var dragFeedback by remember { mutableStateOf(DragZoneFeedback()) }
    var anchors by remember { mutableStateOf(TableAnchorCoords()) }
    val shakeOffset = remember { Animatable(0f) }

    // Tactile table micro-shake on big 3+ card slams or JUNGO! calls
    LaunchedEffect(uiState.tableShakeToken) {
        if (uiState.tableShakeToken > 0L) {
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(10f, tween(45))
            shakeOffset.animateTo(-9f, tween(45))
            shakeOffset.animateTo(5f, tween(45))
            shakeOffset.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
        }
    }

    val opponents = remember(uiState.players, uiState.bottomPlayerIndex) {
        uiState.players.filterIndexed { idx, _ -> idx != uiState.bottomPlayerIndex }
    }

    val isMyPlayerTurn = uiState.turnPhase is TurnPhase.PlayerTurn &&
        uiState.activePlayerIndex == uiState.bottomPlayerIndex &&
        uiState.bottomPlayer?.isHuman == true

    // Smooth directional turn spotlight tracking whoever currently holds the turn!
    val activeSeatRaw = uiState.activePlayer?.let { p ->
        anchors.resolve(FlightAnchor.PlayerSeat(p.id))
    } ?: anchors.resolve(FlightAnchor.TableCenter)
    val animatedSpotlight by animateOffsetAsState(
        targetValue = activeSeatRaw ?: Offset(500f, 650f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 120f),
        label = "turn_spotlight"
    )

    val theme = uiState.selectedTheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val topLeft = coords.boundsInRoot().topLeft
                if (anchors.rootTopLeft != topLeft) {
                    anchors = anchors.copy(rootTopLeft = topLeft)
                }
            }
            .background(
                Brush.radialGradient(
                    colors = listOf(theme.centerColor, theme.midColor, theme.deepColor),
                    radius = 1250f
                )
            )
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
    ) {
        // Living canopy with swaying fronds, themed fireflies & directional turn spotlight!
        JungleBackdropCanvas(
            spotlightTarget = if (activeSeatRaw != null) animatedSpotlight else null,
            theme = theme,
            modifier = Modifier.fillMaxSize()
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
        ) {
            val isWideLandscape = maxWidth >= 600.dp && maxWidth > maxHeight && opponents.size >= 2
            val leftOpponent = if (isWideLandscape) opponents.firstOrNull() else null
            val rightOpponent = if (isWideLandscape) opponents.lastOrNull() else null
            val topOpponents = if (isWideLandscape) {
                if (opponents.size > 2) opponents.subList(1, opponents.lastIndex) else emptyList()
            } else {
                opponents
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // --- 1. Top HUD Bar (with Speed, Rules, Music, SFX controls) ---
                TopTableHud(
                    roundNumber = uiState.roundNumber,
                    matchFormat = uiState.config.matchFormat,
                    gameSpeed = uiState.config.gameSpeed,
                    soundEnabled = uiState.soundEnabled,
                    musicEnabled = uiState.musicEnabled,
                    isTutorial = uiState.tutorialStep != null,
                    onBack = onBackToLobby,
                    onCycleSpeed = onCycleSpeed,
                    onRules = onOpenRules,
                    onToggleMusic = onToggleMusic,
                    onToggleSound = onToggleSound
                )

                // --- 2. Top Opponent Arc (Portrait shows all; Wide Landscape shows middle opponents) ---
                if (topOpponents.isNotEmpty()) {
                    OpponentArcRow(
                        opponents = topOpponents,
                        activePlayerId = uiState.activePlayer?.id ?: -1,
                        matchFormat = uiState.config.matchFormat,
                        cardBackStyle = uiState.selectedCardBack,
                        lastActionByPlayer = uiState.lastActionByPlayer,
                        botQuipByPlayer = uiState.botQuipByPlayer,
                        avatarMoods = uiState.avatarMoods,
                        onSeatPositioned = { playerId, center ->
                            if (anchors.seatCenters[playerId] != center) {
                                anchors = anchors.copy(seatCenters = anchors.seatCenters + (playerId to center))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                // --- 3. Interactive Tutorial Coach Card OR Live Status Banner ---
                if (uiState.tutorialStep != null) {
                    TutorialCoachCard(
                        step = uiState.tutorialStep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                    )
                } else if (uiState.statusBanner.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CanopySurface.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, CanopyBorder.copy(alpha = 0.75f)),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = uiState.statusBanner,
                            style = MaterialTheme.typography.labelMedium,
                            color = CreamText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }

                // --- 4. Center Felt Arena (flanked by Left/Right opponents on wide landscape tablets!) ---
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = if (isWideLandscape) 960.dp else 640.dp)
                        .padding(horizontal = if (isWideLandscape) 8.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isWideLandscape && leftOpponent != null) {
                        OpponentSeatCard(
                            opponent = leftOpponent,
                            isActive = leftOpponent.id == (uiState.activePlayer?.id ?: -1),
                            matchFormat = uiState.config.matchFormat,
                            cardBackStyle = uiState.selectedCardBack,
                            actionNote = uiState.lastActionByPlayer[leftOpponent.id],
                            quip = uiState.botQuipByPlayer[leftOpponent.id],
                            mood = uiState.avatarMoods[leftOpponent.id] ?: AvatarMood.IDLE,
                            compact = false,
                            onSeatPositioned = { center ->
                                if (anchors.seatCenters[leftOpponent.id] != center) {
                                    anchors = anchors.copy(seatCenters = anchors.seatCenters + (leftOpponent.id to center))
                                }
                            },
                            modifier = Modifier.width(146.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CenterArena(
                            drawCount = uiState.drawPile.size,
                            discardPile = uiState.discardPile,
                            tableCombo = uiState.tableCombo,
                            cardBackStyle = uiState.selectedCardBack,
                            beatComparison = uiState.beatComparison,
                            impactRippleToken = uiState.impactRippleToken,
                            impactRippleSuit = uiState.impactRippleSuit,
                            canDrawNow = isMyPlayerTurn,
                            dragFeedback = dragFeedback,
                            hapticsEnabled = uiState.hapticsEnabled,
                            onDrawClickOrDrag = onDrawFromJungo,
                            onDrawPilePositioned = { center ->
                                if (anchors.drawPileCenter != center) {
                                    anchors = anchors.copy(drawPileCenter = center)
                                }
                            },
                            onTablePositioned = { center ->
                                if (anchors.tableCenter != center) {
                                    anchors = anchors.copy(tableCenter = center)
                                }
                            },
                            onDiscardPositioned = { center ->
                                if (anchors.discardPileCenter != center) {
                                    anchors = anchors.copy(discardPileCenter = center)
                                }
                            }
                        )

                        // Special Beat-Combination Impact Animation (Clash Slash / Swarm Shockwave / Jungle Slam!)
                        ComboBeatEffectOverlay(
                            event = uiState.activeBeatEffect,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Celebratory Combo Particle Burst
                        JungoBurstOverlay(
                            burst = uiState.visualBurst,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                        )
                    }

                    if (isWideLandscape && rightOpponent != null) {
                        OpponentSeatCard(
                            opponent = rightOpponent,
                            isActive = rightOpponent.id == (uiState.activePlayer?.id ?: -1),
                            matchFormat = uiState.config.matchFormat,
                            cardBackStyle = uiState.selectedCardBack,
                            actionNote = uiState.lastActionByPlayer[rightOpponent.id],
                            quip = uiState.botQuipByPlayer[rightOpponent.id],
                            mood = uiState.avatarMoods[rightOpponent.id] ?: AvatarMood.IDLE,
                            compact = false,
                            onSeatPositioned = { center ->
                                if (anchors.seatCenters[rightOpponent.id] != center) {
                                    anchors = anchors.copy(seatCenters = anchors.seatCenters + (rightOpponent.id to center))
                                }
                            },
                            modifier = Modifier.width(146.dp)
                        )
                    }
                }

                // --- 5. Interactive Physics Hand & Floating Card Stage ---
                PhysicsHandArea(
                    uiState = uiState,
                    onCardTapped = onCardTapped,
                    onPlayHandIndices = onPlayHandIndices,
                    onDrawFromJungo = onDrawFromJungo,
                    onInsertBeatenCard = onInsertBeatenCard,
                    onDiscardAllBeaten = onDiscardAllBeaten,
                    onInsertJungoCard = onInsertJungoCard,
                    onDiscardJungoCard = onDiscardJungoCard,
                    onSelectJungoOption = onSelectJungoOption,
                    onCallJungo = onCallJungo,
                    onSlotHoverTick = onSlotHoverTick,
                    onDragZoneFeedback = { dragFeedback = it },
                    onBottomSeatPositioned = { center ->
                        val bottomId = uiState.bottomPlayer?.id
                        if (bottomId != null && anchors.seatCenters[bottomId] != center) {
                            anchors = anchors.copy(seatCenters = anchors.seatCenters + (bottomId to center))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                )
            }
        }

        // --- Full-Tabletop Physical Flying Card Layer (Bots, Deals, Sweeps & Discards!) ---
        TableFlightLayer(
            flights = uiState.activeFlights,
            anchors = anchors,
            cardBackStyle = uiState.selectedCardBack,
            modifier = Modifier.fillMaxSize()
        )

        // --- Show-Stopping "LAW OF THE JUNGO!" Full-Tabletop Call Animation ---
        JungoCallSpotlightOverlay(
            event = uiState.activeJungoCall,
            modifier = Modifier.fillMaxSize()
        )

        // --- Live Achievement Unlock Toast Banner ---
        AchievementToastBanner(
            toast = uiState.achievementToast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 56.dp)
        )

        // --- Modal Overlays ---
        when (val phase = uiState.turnPhase) {
            is TurnPhase.PassDeviceCurtain -> {
                PassDeviceOverlay(
                    playerName = phase.nextPlayerName,
                    cardBackStyle = uiState.selectedCardBack,
                    onRevealHand = onRevealPassDevice
                )
            }

            is TurnPhase.ChoosingDoubleValue -> {
                val player = uiState.activePlayer
                val cards = buildList {
                    if (player != null) {
                        phase.handIndices.forEach { idx ->
                            player.hand.getOrNull(idx)?.let(::add)
                        }
                    }
                    phase.drawnCard?.let(::add)
                }
                DoubleValuePickerOverlay(
                    cards = cards,
                    candidateValues = phase.candidateValues,
                    onChooseValue = onChooseDoubleValue,
                    onCancel = onCancelDoubleChoice
                )
            }

            is TurnPhase.CelebratingWin -> {
                val winner = uiState.players.firstOrNull { it.id == phase.winnerId }
                if (winner != null) {
                    VictoryMomentBanner(
                        winner = winner,
                        roundNumber = phase.roundNumber,
                        isMatchOver = phase.isMatchOver,
                        isTutorialComplete = uiState.tutorialStep != null
                    )
                }
            }

            is TurnPhase.RoundOver -> {
                val winner = uiState.players.firstOrNull { it.id == phase.winnerId }
                if (winner != null) {
                    RoundOrMatchEndOverlay(
                        isMatchOver = false,
                        isTutorialComplete = false,
                        winner = winner,
                        roundNumber = phase.roundNumber,
                        matchFormat = uiState.config.matchFormat,
                        players = uiState.players,
                        onNextRound = onNextRound,
                        onRematch = onRematch,
                        onLobby = onBackToLobby
                    )
                }
            }

            is TurnPhase.MatchOver -> {
                val champion = uiState.players.firstOrNull { it.id == phase.championId }
                if (champion != null) {
                    RoundOrMatchEndOverlay(
                        isMatchOver = true,
                        isTutorialComplete = uiState.tutorialStep != null,
                        winner = champion,
                        roundNumber = phase.totalRounds,
                        matchFormat = uiState.config.matchFormat,
                        players = uiState.players,
                        onNextRound = onNextRound,
                        onRematch = onRematch,
                        onLobby = onBackToLobby
                    )
                }
            }

            else -> Unit
        }
    }
}

@Composable
private fun TopTableHud(
    roundNumber: Int,
    matchFormat: MatchFormat,
    gameSpeed: GameSpeed,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    isTutorial: Boolean = false,
    onBack: () -> Unit,
    onCycleSpeed: () -> Unit,
    onRules: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleSound: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("table_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back_to_lobby),
                tint = CreamText
            )
        }

        // Round + 1-tap Pace chip
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = CanopySurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, if (isTutorial) JungoMint else CanopyBorder)
            ) {
                Text(
                    text = if (isTutorial) "TUTORIAL" else "R$roundNumber/${matchFormat.roundsToWin}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isTutorial) JungoMint else BananaGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onCycleSpeed)
                    .testTag("table_speed_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CanopySurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, CanopyBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = stringResource(R.string.speed_toggle_cd),
                            tint = JungoMint,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = gameSpeed.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = CreamText
                        )
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onRules,
                modifier = Modifier.testTag("table_rules_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = stringResource(R.string.how_to_play),
                    tint = SageOlive
                )
            }
            IconButton(
                onClick = onToggleMusic,
                modifier = Modifier.testTag("table_music_button")
            ) {
                Icon(
                    imageVector = if (musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                    contentDescription = stringResource(if (musicEnabled) R.string.music_on else R.string.music_off),
                    tint = if (musicEnabled) JungoMint else MutedLeafText.copy(alpha = 0.55f)
                )
            }
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier.testTag("table_sound_button")
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = stringResource(if (soundEnabled) R.string.sound_on else R.string.sound_off),
                    tint = if (soundEnabled) BananaGold else MutedLeafText.copy(alpha = 0.55f)
                )
            }
        }
    }
}

@Composable
private fun TutorialCoachCard(
    step: TutorialStep,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CanopySurface.copy(alpha = 0.94f),
        border = BorderStroke(1.5.dp, JungoMint),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("tutorial_coach_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = JungoMint.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, JungoMint)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = JungoMint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${step.stepNumber}/${step.totalSteps}",
                        style = MaterialTheme.typography.labelLarge,
                        color = JungoMint
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = BananaGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = step.coachingTip,
                    style = MaterialTheme.typography.bodySmall,
                    color = CreamText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OpponentArcRow(
    opponents: List<JungoPlayer>,
    activePlayerId: Int,
    matchFormat: MatchFormat,
    cardBackStyle: CardBackStyle,
    lastActionByPlayer: Map<Int, String>,
    botQuipByPlayer: Map<Int, String>,
    avatarMoods: Map<Int, AvatarMood>,
    onSeatPositioned: (playerId: Int, center: Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top
    ) {
        opponents.forEach { opponent ->
            OpponentSeatCard(
                opponent = opponent,
                isActive = opponent.id == activePlayerId,
                matchFormat = matchFormat,
                cardBackStyle = cardBackStyle,
                actionNote = lastActionByPlayer[opponent.id],
                quip = botQuipByPlayer[opponent.id],
                mood = avatarMoods[opponent.id] ?: AvatarMood.IDLE,
                compact = opponents.size >= 4,
                onSeatPositioned = { center -> onSeatPositioned(opponent.id, center) },
                modifier = Modifier.weight(1f, fill = opponents.size >= 3)
            )
        }
    }
}

@Composable
private fun OpponentSeatCard(
    opponent: JungoPlayer,
    isActive: Boolean,
    matchFormat: MatchFormat,
    cardBackStyle: CardBackStyle,
    actionNote: String?,
    quip: String?,
    mood: AvatarMood,
    compact: Boolean,
    onSeatPositioned: (center: Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "last_card_pulse_${opponent.id}")
    val alertAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "alert_alpha"
    )
    val isLastCard = opponent.hand.size == 1

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (isActive) CanopySurfaceVariant else CanopySurface.copy(alpha = 0.84f),
            border = BorderStroke(
                width = if (isActive || isLastCard) 2.dp else 1.dp,
                color = when {
                    isLastCard -> JungoCoral.copy(alpha = alertAlpha)
                    isActive -> BananaGold
                    else -> CanopyBorder.copy(alpha = 0.65f)
                }
            ),
            shadowElevation = if (isActive) 8.dp else 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    onSeatPositioned(coords.boundsInRoot().center)
                }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    MonkeyAvatar(
                        accentSuit = opponent.accentSuit,
                        seatStyleIndex = opponent.avatarStyleIndex,
                        mood = mood,
                        isActiveTurn = isActive,
                        size = if (compact) 28.dp else 34.dp
                    )
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = opponent.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = if (compact) 12.sp else 13.sp,
                            color = if (isActive) BananaGold else CreamText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!compact && opponent.personality != null) {
                            Text(
                                text = opponent.personality.displayTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color = MutedLeafText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // Card fan + count + round stars
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val fanCount = opponent.hand.size.coerceAtMost(3)
                                for (i in 0 until fanCount) {
                                    JungoCardBack(
                                        elevation = 1.dp,
                                        cardBackStyle = cardBackStyle,
                                        modifier = Modifier
                                            .width(12.dp)
                                            .offset(x = ((i - (fanCount - 1) / 2f) * 4f).dp)
                                            .rotate((i - (fanCount - 1) / 2f) * 11f)
                                    )
                                }
                            }
                            Text(
                                text = "${opponent.hand.size}",
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 14.sp,
                                color = if (opponent.hand.size <= 2) JungoCoral else CreamText
                            )
                            if (matchFormat.roundsToWin > 1 && opponent.roundWins > 0) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = BananaGold,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                if (isLastCard) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = JungoCoral.copy(alpha = alertAlpha)
                    ) {
                        Text(
                            text = "1 CARD LEFT!",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = CreamText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                } else if (!actionNote.isNullOrBlank()) {
                    Text(
                        text = actionNote,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (isActive) BananaGold.copy(alpha = 0.92f) else MutedLeafText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Animated Playful Bot Personality Speech Quip Bubble!
        AnimatedVisibility(
            visible = !quip.isNullOrBlank(),
            enter = scaleIn(initialScale = 0.7f) + fadeIn(),
            exit = fadeOut()
        ) {
            if (!quip.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BananaGold.copy(alpha = 0.94f),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = "“$quip”",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ForestInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CenterArena(
    drawCount: Int,
    discardPile: List<com.example.game.JungoCard>,
    tableCombo: TableCombination?,
    cardBackStyle: CardBackStyle,
    beatComparison: BeatComparisonBanner?,
    impactRippleToken: Long,
    impactRippleSuit: Int,
    canDrawNow: Boolean,
    dragFeedback: DragZoneFeedback,
    hapticsEnabled: Boolean,
    onDrawClickOrDrag: () -> Unit,
    onDrawPilePositioned: (Offset) -> Unit,
    onTablePositioned: (Offset) -> Unit,
    onDiscardPositioned: (Offset) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val pulseTransition = rememberInfiniteTransition(label = "deck_pulse")
    val deckPulse by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "deck_scale"
    )

    val dropZoneScale by animateFloatAsState(
        targetValue = if (dragFeedback.isOverPlayZone && dragFeedback.isValidPlayDrag) 1.07f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "drop_zone_scale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // --- LEFT: Jungo Draw Pile ---
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            var deckDragTriggered by remember { mutableStateOf(false) }

            Box(
                modifier = Modifier
                    .size(width = 74.dp, height = 104.dp)
                    .onGloballyPositioned { coords ->
                        onDrawPilePositioned(coords.boundsInRoot().center)
                    }
                    .graphicsLayer {
                        val s = if (canDrawNow) deckPulse else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = canDrawNow) {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDrawClickOrDrag()
                    }
                    .pointerInput(canDrawNow) {
                        if (!canDrawNow) return@pointerInput
                        detectDragGestures(
                            onDragStart = { deckDragTriggered = false },
                            onDrag = { _, dragAmount ->
                                if (!deckDragTriggered && (dragAmount.y > 14f || dragAmount.x > 14f)) {
                                    deckDragTriggered = true
                                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDrawClickOrDrag()
                                }
                            }
                        )
                    }
                    .testTag("jungo_draw_pile"),
                contentAlignment = Alignment.Center
            ) {
                if (drawCount > 0) {
                    val layers = drawCount.coerceAtMost(3)
                    for (i in (layers - 1) downTo 0) {
                        JungoCardBack(
                            elevation = (4 + (layers - i) * 2).dp,
                            cardBackStyle = cardBackStyle,
                            modifier = Modifier
                                .width(64.dp)
                                .offset(x = (-i * 2).dp, y = (i * 2).dp)
                        )
                    }
                    if (canDrawNow) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .border(
                                    width = 2.dp,
                                    color = JungoMint.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CanopySurface.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, CanopyBorder),
                        modifier = Modifier.size(64.dp, 94.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Reshuffle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedLeafText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = CanopySurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, if (canDrawNow) JungoMint else CanopyBorder)
            ) {
                Text(
                    text = "${stringResource(R.string.draw_pile)} · $drawCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (canDrawNow) JungoMint else MutedLeafText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        // --- CENTER: Active Table Combination + Impact Ripple + Beat Comparison Pill ---
        val dropRingColor = when {
            dragFeedback.isOverPlayZone && dragFeedback.isValidPlayDrag -> BananaGold
            dragFeedback.isDraggingToPlay && dragFeedback.isValidPlayDrag -> BananaGold.copy(alpha = 0.55f)
            dragFeedback.isDraggingToPlay && !dragFeedback.isValidPlayDrag -> JungoCoral.copy(alpha = 0.65f)
            else -> CanopyBorder.copy(alpha = 0.45f)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Escalation Beat Comparison Pill ("2× 7s beat 2× 4s!")
            Box(
                modifier = Modifier.height(26.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = beatComparison != null,
                    enter = slideInVertically { it / 2 } + fadeIn(),
                    exit = fadeOut()
                ) {
                    if (beatComparison != null) {
                        val accent = if (beatComparison.isJungo) BananaGold else cardSuitColor(beatComparison.accentSuit)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, accent)
                        ) {
                            Text(
                                text = beatComparison.summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = CreamText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        onTablePositioned(coords.boundsInRoot().center)
                    }
                    .graphicsLayer {
                        scaleX = dropZoneScale
                        scaleY = dropZoneScale
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (dragFeedback.isOverPlayZone && dragFeedback.isValidPlayDrag) {
                        BananaGold.copy(alpha = 0.14f)
                    } else {
                        CanopyDeep.copy(alpha = 0.38f)
                    },
                    border = BorderStroke(
                        width = if (dragFeedback.isOverPlayZone) 2.5.dp else 1.5.dp,
                        color = dropRingColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        // Expanding felt slap impact ring & dust puffs!
                        ImpactFeltRipple(
                            triggerToken = impactRippleToken,
                            accentSuit = impactRippleSuit,
                            modifier = Modifier.fillMaxSize()
                        )

                        AnimatedContent(
                            targetState = tableCombo,
                            transitionSpec = {
                                (scaleIn(
                                    initialScale = 1.24f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                ) + fadeIn(tween(130))) togetherWith fadeOut(tween(100))
                            },
                            label = "table_combo_anim"
                        ) { combo ->
                            if (combo == null) {
                                Text(
                                    text = if (dragFeedback.isOverPlayZone && dragFeedback.isValidPlayDrag) {
                                        stringResource(R.string.drop_here_to_play)
                                    } else {
                                        stringResource(R.string.table_empty_hint)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (dragFeedback.isOverPlayZone) BananaGold else MutedLeafText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(12.dp)
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.height(114.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val count = combo.cards.size
                                        val spreadDp = when {
                                            count <= 2 -> 32f
                                            count == 3 -> 24f
                                            else -> 18f
                                        }
                                        combo.cards.forEachIndexed { idx, card ->
                                            val delta = idx - (count - 1) / 2f
                                            JungoCardFace(
                                                card = card,
                                                isHighlighted = combo.isJungoCall,
                                                elevation = 10.dp,
                                                compactCornerText = count >= 4,
                                                modifier = Modifier
                                                    .width(72.dp)
                                                    .offset(x = (delta * spreadDp).dp, y = (kotlin.math.abs(delta) * 3f).dp)
                                                    .rotate(delta * 6.5f)
                                            )
                                        }
                                    }

                                    val suitColor = cardSuitColor(combo.declaredValue)
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = CanopySurface,
                                        border = BorderStroke(1.5.dp, suitColor)
                                    ) {
                                        val comboText = if (combo.count == 1) {
                                            "One ${combo.declaredValue}"
                                        } else {
                                            "${combo.count}× ${combo.declaredValue}s"
                                        }
                                        val prefix = if (combo.isJungoCall) "JUNGO · " else ""
                                        Text(
                                            text = "$prefix$comboText · ${combo.ownerName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = CreamText,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (dragFeedback.isOverPlayZone && dragFeedback.isValidPlayDrag) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = BananaGold,
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 6.dp)
                            ) {
                                Text(
                                    text = if (dragFeedback.isJungoDrag) "Release for JUNGO!" else stringResource(R.string.drop_here_to_play),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ForestInk,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- RIGHT: Discard Pile ---
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val topDiscard = discardPile.firstOrNull()
            Box(
                modifier = Modifier
                    .size(width = 70.dp, height = 102.dp)
                    .onGloballyPositioned { coords ->
                        onDiscardPositioned(coords.boundsInRoot().center)
                    }
                    .border(
                        width = if (dragFeedback.isOverDiscardZone) 2.5.dp else 1.dp,
                        color = if (dragFeedback.isOverDiscardZone) JungoCoral else CanopyBorder.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .background(
                        color = if (dragFeedback.isOverDiscardZone) JungoCoral.copy(alpha = 0.22f) else CanopyDeep.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (topDiscard != null) {
                    JungoCardFace(
                        card = topDiscard,
                        isDimmed = true,
                        elevation = 4.dp,
                        compactCornerText = true,
                        modifier = Modifier
                            .width(60.dp)
                            .rotate(4f)
                    )
                } else {
                    Text(
                        text = "Empty",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedLeafText.copy(alpha = 0.65f)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = CanopySurface.copy(alpha = 0.85f),
                border = BorderStroke(
                    1.dp,
                    if (dragFeedback.isOverDiscardZone) JungoCoral else CanopyBorder
                )
            ) {
                Text(
                    text = "${stringResource(R.string.discard_pile)} · ${discardPile.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (dragFeedback.isOverDiscardZone) JungoCoral else MutedLeafText,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
