package com.example.game

import androidx.compose.runtime.Immutable

@Immutable
sealed interface CardValue {
    data class Single(val value: Int) : CardValue
    data class Double(val low: Int, val high: Int) : CardValue

    fun matches(target: Int): Boolean = when (this) {
        is Single -> value == target
        is Double -> low == target || high == target
    }

    fun possibleValues(): List<Int> = when (this) {
        is Single -> listOf(value)
        is Double -> listOf(low, high)
    }

    fun displayLabel(): String = when (this) {
        is Single -> value.toString()
        is Double -> "$low/$high"
    }
}

@Immutable
data class JungoCard(
    val id: Int,
    val cardValue: CardValue
) {
    fun matches(target: Int): Boolean = cardValue.matches(target)
    fun possibleValues(): List<Int> = cardValue.possibleValues()
    val isDouble: Boolean get() = cardValue is CardValue.Double
}

@Immutable
data class TableCombination(
    val cards: List<JungoCard>,
    val declaredValue: Int,
    val ownerId: Int,
    val ownerName: String,
    val isJungoCall: Boolean = false,
    val playSequence: Long = 0L
) {
    val count: Int get() = cards.size
}

enum class GameMode {
    SOLO_AI,
    PASS_AND_PLAY
}

enum class MatchFormat(val roundsToWin: Int) {
    FIRST_TO_TWO(2),
    QUICK_ROUND(1)
}

enum class BotDifficulty {
    CASUAL,
    CLEVER
}

enum class GameSpeed(val label: String, val delayMultiplier: Float) {
    RELAXED("Relaxed", 1.35f),
    NORMAL("Normal", 1.0f),
    FAST("Fast", 0.62f);

    fun next(): GameSpeed = when (this) {
        RELAXED -> NORMAL
        NORMAL -> FAST
        FAST -> RELAXED
    }
}

enum class AvatarMood {
    IDLE,
    THINKING,
    CONFIDENT,
    SURPRISED,
    TENSE,
    CELEBRATING
}

@Immutable
sealed interface FlightAnchor {
    data object DrawPile : FlightAnchor
    data object TableCenter : FlightAnchor
    data object DiscardPile : FlightAnchor
    data class PlayerSeat(val playerId: Int) : FlightAnchor
}

@Immutable
data class CardFlightEvent(
    val id: Long,
    val cards: List<JungoCard>,
    val from: FlightAnchor,
    val to: FlightAnchor,
    val startFaceUp: Boolean,
    val endFaceUp: Boolean,
    val durationMs: Int,
    val arcHeightDp: Float = 54f,
    val calloutLabel: String? = null,
    val accentSuit: Int? = null
)

@Immutable
data class BeatComparisonBanner(
    val id: Long,
    val summary: String,
    val accentSuit: Int,
    val isJungo: Boolean = false
)

enum class BeatStyle {
    HIGHER_VALUE,
    MORE_CARDS,
    TOTAL_CRUSH
}

@Immutable
data class ComboBeatEvent(
    val id: Long,
    val style: BeatStyle,
    val headline: String,
    val detail: String,
    val accentSuit: Int,
    val beatenSuit: Int,
    val newCount: Int
)

@Immutable
data class JungoCallEvent(
    val id: Long,
    val callerName: String,
    val callerSuit: Int,
    val callerStyleIndex: Int,
    val comboLabel: String,
    val declaredValue: Int,
    val cardCount: Int
)

@Immutable
data class GameConfig(
    val mode: GameMode = GameMode.SOLO_AI,
    val playerCount: Int = 3,
    val matchFormat: MatchFormat = MatchFormat.FIRST_TO_TWO,
    val botDifficulty: BotDifficulty = BotDifficulty.CLEVER,
    val gameSpeed: GameSpeed = GameSpeed.NORMAL
)

@Immutable
data class JungoPlayer(
    val id: Int,
    val name: String,
    val isHuman: Boolean,
    val accentSuit: Int,
    val avatarStyleIndex: Int = id,
    val personality: BotPersonality? = null,
    val hand: List<JungoCard> = emptyList(),
    val roundWins: Int = 0
)

@Immutable
data class PlayableRange(
    val indices: List<Int>,
    val validValues: List<Int>
) {
    val count: Int get() = indices.size
}

@Immutable
data class JungoPlayOption(
    val handIndices: List<Int>,
    val validValues: List<Int>
) {
    val totalCount: Int get() = handIndices.size + 1
}

sealed interface TurnPhase {
    data object Intro : TurnPhase
    data object Lobby : TurnPhase
    data class Dealing(val dealtCount: Int, val targetPerPlayer: Int) : TurnPhase
    data class PassDeviceCurtain(val nextPlayerId: Int, val nextPlayerName: String) : TurnPhase
    data object PlayerTurn : TurnPhase
    data class ChoosingDoubleValue(
        val handIndices: List<Int>,
        val drawnCard: JungoCard?,
        val candidateValues: List<Int>
    ) : TurnPhase
    data class ResolvingBeatenCards(
        val remainingCards: List<JungoCard>,
        val hasStartedTaking: Boolean
    ) : TurnPhase
    data class ResolvingJungoDraw(
        val drawnCard: JungoCard,
        val playOptions: List<JungoPlayOption>,
        val selectedOptionIndex: Int? = null,
        val isFlippedFaceUp: Boolean = false
    ) : TurnPhase
    data class BotTurn(val botId: Int, val statusText: String) : TurnPhase
    data class CelebratingWin(
        val winnerId: Int,
        val roundNumber: Int,
        val isMatchOver: Boolean
    ) : TurnPhase
    data class RoundOver(val winnerId: Int, val roundNumber: Int) : TurnPhase
    data class MatchOver(val championId: Int, val totalRounds: Int) : TurnPhase
}

@Immutable
data class VisualBurstEvent(
    val id: Long,
    val label: String,
    val isJungo: Boolean = false,
    val accentSuit: Int = 4,
    val intensity: Int = 1
)

@Immutable
data class JungoUiState(
    val config: GameConfig = GameConfig(),
    val profile: PlayerProfile = PlayerProfile(),
    val stats: PlayerStats = PlayerStats(),
    val selectedTheme: TabletopTheme = TabletopTheme.DEEP_CANOPY,
    val selectedCardBack: CardBackStyle = CardBackStyle.CLASSIC_SAGE,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val players: List<JungoPlayer> = emptyList(),
    val activePlayerIndex: Int = 0,
    val roundNumber: Int = 1,
    val drawPile: List<JungoCard> = emptyList(),
    val discardPile: List<JungoCard> = emptyList(),
    val tableCombo: TableCombination? = null,
    val selectedHandIndices: List<Int> = emptyList(),
    val turnPhase: TurnPhase = TurnPhase.Intro,
    val tutorialStep: TutorialStep? = null,
    val statusBanner: String = "",
    val lastActionByPlayer: Map<Int, String> = emptyMap(),
    val botQuipByPlayer: Map<Int, String> = emptyMap(),
    val avatarMoods: Map<Int, AvatarMood> = emptyMap(),
    val activeFlights: List<CardFlightEvent> = emptyList(),
    val beatComparison: BeatComparisonBanner? = null,
    val activeBeatEffect: ComboBeatEvent? = null,
    val activeJungoCall: JungoCallEvent? = null,
    val achievementToast: AchievementToast? = null,
    val showRulesSheet: Boolean = false,
    val showTrophySheet: Boolean = false,
    val showProfileSheet: Boolean = false,
    val visualBurst: VisualBurstEvent? = null,
    val tableShakeToken: Long = 0L,
    val impactRippleToken: Long = 0L,
    val impactRippleSuit: Int = 4
) {
    val activePlayer: JungoPlayer?
        get() = players.getOrNull(activePlayerIndex)

    val bottomPlayerIndex: Int
        get() = when {
            players.isEmpty() -> 0
            config.mode == GameMode.SOLO_AI -> 0
            else -> activePlayerIndex
        }

    val bottomPlayer: JungoPlayer?
        get() = players.getOrNull(bottomPlayerIndex)

    val isHumanInteractive: Boolean
        get() = activePlayer?.isHuman == true &&
            (turnPhase is TurnPhase.PlayerTurn ||
                turnPhase is TurnPhase.ResolvingBeatenCards ||
                turnPhase is TurnPhase.ResolvingJungoDraw ||
                turnPhase is TurnPhase.ChoosingDoubleValue)
}
