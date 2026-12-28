package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.TurnPhase
import com.example.ui.screens.IntroSequenceScreen
import com.example.ui.screens.PlayerProfileSheet
import com.example.ui.screens.RulesSheet
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.TabletopScreen
import com.example.ui.screens.TrophyAndStyleSheet
import com.example.ui.theme.JungoTheme
import com.example.viewmodel.JungoViewModel

class MainActivity : ComponentActivity() {

    private val jungoViewModel: JungoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            JungoTheme {
                JungoApp(viewModel = jungoViewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        jungoViewModel.onAppForeground()
    }

    override fun onStop() {
        jungoViewModel.onAppBackground()
        super.onStop()
    }
}

private enum class AppRoute { INTRO, LOBBY, TABLETOP }

@Composable
fun JungoApp(viewModel: JungoViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val currentRoute = when (uiState.turnPhase) {
        is TurnPhase.Intro -> AppRoute.INTRO
        is TurnPhase.Lobby -> AppRoute.LOBBY
        else -> AppRoute.TABLETOP
    }

    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(340)) },
        label = "app_route_transition"
    ) { route ->
        when (route) {
            AppRoute.INTRO -> {
                IntroSequenceScreen(
                    musicEnabled = uiState.musicEnabled,
                    theme = uiState.selectedTheme,
                    cardBackStyle = uiState.selectedCardBack,
                    onToggleMusic = viewModel::toggleMusic,
                    onPlayCue = viewModel::playIntroCue,
                    onIntroComplete = viewModel::finishIntro
                )
            }

            AppRoute.LOBBY -> {
                SetupScreen(
                    uiState = uiState,
                    onSelectMode = viewModel::updateGameMode,
                    onSelectPlayerCount = viewModel::updatePlayerCount,
                    onSelectMatchFormat = viewModel::updateMatchFormat,
                    onSelectBotDifficulty = viewModel::updateBotDifficulty,
                    onSelectGameSpeed = viewModel::updateGameSpeed,
                    onStartGame = viewModel::startNewMatch,
                    onStartTutorial = viewModel::startTutorial,
                    onOpenTrophies = viewModel::openTrophySheet,
                    onOpenProfile = viewModel::openProfileSheet,
                    onOpenRules = viewModel::openRulesSheet,
                    onReplayIntro = viewModel::replayIntro,
                    onToggleSound = viewModel::toggleSound,
                    onToggleMusic = viewModel::toggleMusic,
                    onToggleHaptics = viewModel::toggleHaptics
                )
            }

            AppRoute.TABLETOP -> {
                TabletopScreen(
                    uiState = uiState,
                    onBackToLobby = viewModel::returnToLobby,
                    onOpenRules = viewModel::openRulesSheet,
                    onToggleSound = viewModel::toggleSound,
                    onToggleMusic = viewModel::toggleMusic,
                    onCycleSpeed = viewModel::cycleGameSpeed,
                    onCardTapped = viewModel::onCardTapped,
                    onPlayHandIndices = viewModel::onPlayHandIndices,
                    onDrawFromJungo = viewModel::onDrawFromJungo,
                    onInsertBeatenCard = viewModel::onInsertBeatenCard,
                    onDiscardAllBeaten = viewModel::onDiscardAllBeatenCards,
                    onInsertJungoCard = viewModel::onInsertJungoCard,
                    onDiscardJungoCard = viewModel::onDiscardJungoCard,
                    onSelectJungoOption = viewModel::onSelectJungoPlayOption,
                    onCallJungo = { viewModel.onCallJungo() },
                    onChooseDoubleValue = viewModel::onChooseDoubleValue,
                    onCancelDoubleChoice = viewModel::onCancelDoubleChoice,
                    onRevealPassDevice = viewModel::revealPassDeviceHand,
                    onNextRound = viewModel::startNextRound,
                    onRematch = viewModel::startNewMatch,
                    onSlotHoverTick = viewModel::onSlotHoverTick
                )
            }
        }
    }

    if (uiState.showRulesSheet) {
        RulesSheet(onDismiss = viewModel::closeRulesSheet)
    }

    if (uiState.showTrophySheet) {
        TrophyAndStyleSheet(
            stats = uiState.stats,
            selectedTheme = uiState.selectedTheme,
            selectedCardBack = uiState.selectedCardBack,
            onSelectTheme = viewModel::selectTheme,
            onSelectCardBack = viewModel::selectCardBack,
            onDismiss = viewModel::closeTrophySheet
        )
    }

    if (uiState.showProfileSheet) {
        PlayerProfileSheet(
            profile = uiState.profile,
            onSaveProfile = viewModel::updateProfile,
            onDismiss = viewModel::closeProfileSheet
        )
    }
}
