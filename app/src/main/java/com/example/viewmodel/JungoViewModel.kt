package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CardSoundEffect
import com.example.audio.JungoMusicEngine
import com.example.audio.JungoSoundEngine
import com.example.data.PreferencesRepository
import com.example.game.AchievementId
import com.example.game.AchievementToast
import com.example.game.AvatarMood
import com.example.game.BeatComparisonBanner
import com.example.game.BeatStyle
import com.example.game.BotBeatenDecision
import com.example.game.BotDifficulty
import com.example.game.BotJungoDrawDecision
import com.example.game.BotPersonality
import com.example.game.BotTurnDecision
import com.example.game.CardBackStyle
import com.example.game.CardFlightEvent
import com.example.game.CardValue
import com.example.game.ComboBeatEvent
import com.example.game.FlightAnchor
import com.example.game.GameConfig
import com.example.game.GameMode
import com.example.game.GameSpeed
import com.example.game.JungoBotEngine
import com.example.game.JungoCallEvent
import com.example.game.JungoCard
import com.example.game.JungoPlayer
import com.example.game.JungoRulesEngine
import com.example.game.JungoUiState
import com.example.game.MatchFormat
import com.example.game.PlayerProfile
import com.example.game.PlayerStats
import com.example.game.TableCombination
import com.example.game.TabletopTheme
import com.example.game.TurnPhase
import com.example.game.TutorialStep
import com.example.game.VisualBurstEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

class JungoViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = PreferencesRepository(application)
    val soundEngine = JungoSoundEngine(application)
    private val musicEngine = JungoMusicEngine()

    private val _uiState = MutableStateFlow(JungoUiState())
    val uiState: StateFlow<JungoUiState> = _uiState.asStateFlow()

    private var turnJob: Job? = null
    private var burstClearJob: Job? = null
    private var beatBannerJob: Job? = null
    private var beatEffectJob: Job? = null
    private var jungoCallJob: Job? = null
    private var moodReactionJob: Job? = null
    private var toastJob: Job? = null
    private var playSequenceCounter = 0L
    private var eventIdCounter = 0L
    private var playerLostRoundInCurrentMatch = false
    private var isTutorialMatch = false
    private var tutorialBotTurnCounter = 0

    private val botRoster = listOf(
        "Koko" to BotPersonality.COLLECTOR,
        "Mango" to BotPersonality.SPEEDSTER,
        "Zuzu" to BotPersonality.GAMBLER,
        "Bongo" to BotPersonality.TRICKSTER
    )
    private val playerSuits = listOf(5, 6, 2, 8, 1)

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                soundEngine.enabled = prefs.soundEnabled
                musicEngine.setEnabled(prefs.musicEnabled)
                _uiState.update { state ->
                    val base = state.copy(
                        soundEnabled = prefs.soundEnabled,
                        musicEnabled = prefs.musicEnabled,
                        hapticsEnabled = prefs.hapticsEnabled,
                        profile = prefs.profile,
                        stats = prefs.stats,
                        selectedTheme = prefs.selectedTheme,
                        selectedCardBack = prefs.selectedCardBack
                    )
                    if (state.turnPhase is TurnPhase.Lobby || state.turnPhase is TurnPhase.Intro) {
                        base.copy(config = prefs.config)
                    } else {
                        base
                    }
                }
            }
        }
    }

    fun onAppForeground() {
        musicEngine.onAppForeground()
    }

    fun onAppBackground() {
        musicEngine.onAppBackground()
    }

    override fun onCleared() {
        turnJob?.cancel()
        burstClearJob?.cancel()
        beatBannerJob?.cancel()
        beatEffectJob?.cancel()
        jungoCallJob?.cancel()
        moodReactionJob?.cancel()
        toastJob?.cancel()
        soundEngine.release()
        musicEngine.release()
        super.onCleared()
    }

    private fun speedMult(): Float = _uiState.value.config.gameSpeed.delayMultiplier
    private fun scaledDelayMs(baseMs: Long): Long = (baseMs * speedMult()).toLong().coerceAtLeast(120L)
    private fun scaledFlightMs(baseMs: Int): Int = (baseMs * speedMult()).toInt().coerceAtLeast(220)

    // --- Lobby & Preferences ---

    fun updateGameMode(mode: GameMode) = updateConfig { it.copy(mode = mode) }

    fun updatePlayerCount(count: Int) = updateConfig { it.copy(playerCount = count.coerceIn(2, 5)) }

    fun updateMatchFormat(format: MatchFormat) = updateConfig { it.copy(matchFormat = format) }

    fun updateBotDifficulty(difficulty: BotDifficulty) = updateConfig { it.copy(botDifficulty = difficulty) }

    fun updateGameSpeed(speed: GameSpeed) = updateConfig { it.copy(gameSpeed = speed) }

    fun cycleGameSpeed() {
        val next = _uiState.value.config.gameSpeed.next()
        updateGameSpeed(next)
    }

    private fun updateConfig(transform: (GameConfig) -> GameConfig) {
        soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.55f)
        val updated = transform(_uiState.value.config)
        _uiState.update { it.copy(config = updated) }
        viewModelScope.launch { preferencesRepository.saveConfig(updated) }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEngine.enabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) soundEngine.play(CardSoundEffect.CARD_SELECT)
        viewModelScope.launch { preferencesRepository.setSoundEnabled(next) }
    }

    fun toggleMusic() {
        val next = !_uiState.value.musicEnabled
        musicEngine.setEnabled(next)
        _uiState.update { it.copy(musicEnabled = next) }
        soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.5f)
        viewModelScope.launch { preferencesRepository.setMusicEnabled(next) }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.hapticsEnabled
        _uiState.update { it.copy(hapticsEnabled = next) }
        soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.5f)
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(next) }
    }

    fun openRulesSheet() {
        soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.5f)
        _uiState.update { it.copy(showRulesSheet = true) }
    }

    fun closeRulesSheet() {
        _uiState.update { it.copy(showRulesSheet = false) }
    }

    fun openTrophySheet() {
        soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.55f)
        _uiState.update { it.copy(showTrophySheet = true) }
    }

    fun closeTrophySheet() {
        _uiState.update { it.copy(showTrophySheet = false) }
    }

    fun openProfileSheet() {
        soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.55f)
        _uiState.update { it.copy(showProfileSheet = true) }
    }

    fun closeProfileSheet() {
        _uiState.update { it.copy(showProfileSheet = false) }
    }

    fun selectTheme(theme: TabletopTheme) {
        if (_uiState.value.stats.starsEarned < theme.requiredStars) return
        soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.65f)
        _uiState.update { it.copy(selectedTheme = theme) }
        viewModelScope.launch { preferencesRepository.saveTheme(theme) }
    }

    fun selectCardBack(style: CardBackStyle) {
        if (_uiState.value.stats.starsEarned < style.requiredStars) return
        soundEngine.play(CardSoundEffect.CARD_FLIP, volume = 0.72f)
        _uiState.update { it.copy(selectedCardBack = style) }
        viewModelScope.launch { preferencesRepository.saveCardBack(style) }
    }

    fun updateProfile(profile: PlayerProfile) {
        val cleanedName = profile.playerName.trim().ifBlank { "You" }.take(14)
        val cleanedPassNames = profile.passAndPlayNames.mapIndexed { idx, n ->
            n.trim().ifBlank { "Player ${idx + 1}" }.take(14)
        }
        val sanitized = profile.copy(
            playerName = cleanedName,
            avatarSuit = profile.avatarSuit.coerceIn(1, 8),
            avatarStyleIndex = profile.avatarStyleIndex.coerceIn(0, 4),
            passAndPlayNames = cleanedPassNames
        )
        soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.6f)
        _uiState.update { it.copy(profile = sanitized) }
        viewModelScope.launch { preferencesRepository.saveProfile(sanitized) }
    }

    fun onSlotHoverTick() {
        soundEngine.play(CardSoundEffect.SLOT_TICK, volume = 0.65f, pitchVariance = 0.08f)
    }

    fun playIntroCue(effect: CardSoundEffect, volume: Float = 0.72f) {
        soundEngine.play(effect, volume = volume)
    }

    fun finishIntro() {
        if (_uiState.value.turnPhase !is TurnPhase.Intro) return
        musicEngine.transitionToLoungeMusic()
        _uiState.update { it.copy(turnPhase = TurnPhase.Lobby) }
    }

    fun replayIntro() {
        turnJob?.cancel()
        musicEngine.startIntroTheme()
        _uiState.update { it.copy(turnPhase = TurnPhase.Intro) }
    }

    // --- Flight & Avatar Choreography Helpers ---

    private fun spawnFlightAsync(
        cards: List<JungoCard>,
        from: FlightAnchor,
        to: FlightAnchor,
        startFaceUp: Boolean,
        endFaceUp: Boolean,
        durationMs: Int,
        arcHeightDp: Float = 52f,
        calloutLabel: String? = null,
        accentSuit: Int? = null
    ) {
        if (cards.isEmpty()) return
        val flightId = ++eventIdCounter
        val event = CardFlightEvent(
            id = flightId,
            cards = cards,
            from = from,
            to = to,
            startFaceUp = startFaceUp,
            endFaceUp = endFaceUp,
            durationMs = durationMs,
            arcHeightDp = arcHeightDp,
            calloutLabel = calloutLabel,
            accentSuit = accentSuit
        )
        _uiState.update { it.copy(activeFlights = it.activeFlights + event) }
        viewModelScope.launch {
            delay(durationMs.toLong() + 45L)
            _uiState.update { s -> s.copy(activeFlights = s.activeFlights.filterNot { it.id == flightId }) }
        }
    }

    private suspend fun awaitFlight(
        cards: List<JungoCard>,
        from: FlightAnchor,
        to: FlightAnchor,
        startFaceUp: Boolean,
        endFaceUp: Boolean,
        durationMs: Int,
        arcHeightDp: Float = 54f,
        calloutLabel: String? = null,
        accentSuit: Int? = null,
        playFlipMidway: Boolean = false
    ) {
        if (cards.isEmpty()) return
        val flightId = ++eventIdCounter
        val event = CardFlightEvent(
            id = flightId,
            cards = cards,
            from = from,
            to = to,
            startFaceUp = startFaceUp,
            endFaceUp = endFaceUp,
            durationMs = durationMs,
            arcHeightDp = arcHeightDp,
            calloutLabel = calloutLabel,
            accentSuit = accentSuit
        )
        _uiState.update { it.copy(activeFlights = it.activeFlights + event) }
        if (playFlipMidway) {
            delay((durationMs * 0.45f).toLong())
            soundEngine.play(CardSoundEffect.CARD_FLIP, volume = 0.80f)
            delay((durationMs * 0.55f).toLong())
        } else {
            delay(durationMs.toLong())
        }
        _uiState.update { s -> s.copy(activeFlights = s.activeFlights.filterNot { it.id == flightId }) }
    }

    private fun computeBaseMoods(
        players: List<JungoPlayer>,
        activePlayerId: Int,
        tableOwnerId: Int?,
        winnerId: Int? = null
    ): Map<Int, AvatarMood> {
        return players.associate { p ->
            val mood = when {
                winnerId == p.id -> AvatarMood.CELEBRATING
                p.hand.size == 1 && winnerId == null -> AvatarMood.TENSE
                p.id == activePlayerId && !p.isHuman -> AvatarMood.THINKING
                tableOwnerId == p.id -> AvatarMood.CONFIDENT
                else -> AvatarMood.IDLE
            }
            p.id to mood
        }
    }

    private fun triggerDramaticMoodReaction(actorId: Int, isJungo: Boolean) {
        val state = _uiState.value
        val reactionMap = state.players.associate { p ->
            val mood = when {
                p.id == actorId -> if (isJungo) AvatarMood.CELEBRATING else AvatarMood.CONFIDENT
                else -> AvatarMood.SURPRISED
            }
            p.id to mood
        }
        _uiState.update { it.copy(avatarMoods = reactionMap) }
        moodReactionJob?.cancel()
        moodReactionJob = viewModelScope.launch {
            delay(scaledDelayMs(1250L))
            _uiState.update { s ->
                val winner = when (val ph = s.turnPhase) {
                    is TurnPhase.RoundOver -> ph.winnerId
                    is TurnPhase.MatchOver -> ph.championId
                    else -> null
                }
                s.copy(
                    avatarMoods = computeBaseMoods(
                        players = s.players,
                        activePlayerId = s.activePlayer?.id ?: -1,
                        tableOwnerId = s.tableCombo?.ownerId,
                        winnerId = winner
                    )
                )
            }
        }
    }

    private fun showBeatComparison(summary: String, accentSuit: Int, isJungo: Boolean) {
        val id = ++eventIdCounter
        _uiState.update {
            it.copy(beatComparison = BeatComparisonBanner(id, summary, accentSuit, isJungo))
        }
        beatBannerJob?.cancel()
        beatBannerJob = viewModelScope.launch {
            delay(scaledDelayMs(2200L))
            _uiState.update { s ->
                if (s.beatComparison?.id == id) s.copy(beatComparison = null) else s
            }
        }
    }

    private fun triggerComboBeatEffect(
        previousCombo: TableCombination,
        newCount: Int,
        declaredValue: Int
    ) {
        val moreCards = newCount > previousCombo.count
        val higherVal = declaredValue > previousCombo.declaredValue
        val style = when {
            (moreCards && higherVal) || newCount >= 3 -> BeatStyle.TOTAL_CRUSH
            moreCards -> BeatStyle.MORE_CARDS
            else -> BeatStyle.HIGHER_VALUE
        }
        val headline = when (style) {
            BeatStyle.TOTAL_CRUSH -> if (newCount >= 4) "MEGA SLAM!" else "JUNGLE SLAM!"
            BeatStyle.MORE_CARDS -> "OVERPOWERED!"
            BeatStyle.HIGHER_VALUE -> "OUTRANKED!"
        }
        val detail = when (style) {
            BeatStyle.MORE_CARDS -> "$newCount cards vs ${previousCombo.count}"
            BeatStyle.HIGHER_VALUE -> "$declaredValue > ${previousCombo.declaredValue}"
            BeatStyle.TOTAL_CRUSH -> "${newCount}× ${declaredValue}s!"
        }
        val id = ++eventIdCounter
        val effect = ComboBeatEvent(
            id = id,
            style = style,
            headline = headline,
            detail = detail,
            accentSuit = declaredValue,
            beatenSuit = previousCombo.declaredValue,
            newCount = newCount
        )
        _uiState.update { it.copy(activeBeatEffect = effect) }
        beatEffectJob?.cancel()
        beatEffectJob = viewModelScope.launch {
            delay(scaledDelayMs(1150L))
            _uiState.update { s ->
                if (s.activeBeatEffect?.id == id) s.copy(activeBeatEffect = null) else s
            }
        }
    }

    private fun triggerJungoCallSpotlight(
        caller: JungoPlayer,
        declaredValue: Int,
        cardCount: Int
    ) {
        val id = ++eventIdCounter
        val comboLabel = if (cardCount == 1) "a $declaredValue" else "${cardCount}× ${declaredValue}s"
        val event = JungoCallEvent(
            id = id,
            callerName = caller.name,
            callerSuit = caller.accentSuit,
            callerStyleIndex = caller.avatarStyleIndex,
            comboLabel = comboLabel,
            declaredValue = declaredValue,
            cardCount = cardCount
        )
        _uiState.update { it.copy(activeJungoCall = event) }
        jungoCallJob?.cancel()
        jungoCallJob = viewModelScope.launch {
            delay(scaledDelayMs(1600L))
            _uiState.update { s ->
                if (s.activeJungoCall?.id == id) s.copy(activeJungoCall = null) else s
            }
        }
    }

    // --- Bot Quips & Progression / Achievements ---

    private fun emitBotQuip(bot: JungoPlayer, pool: List<String>) {
        if (pool.isEmpty()) return
        val quip = pool[Random.nextInt(pool.size)]
        _uiState.update { s ->
            s.copy(botQuipByPlayer = s.botQuipByPlayer + (bot.id to quip))
        }
        viewModelScope.launch {
            delay(scaledDelayMs(2450L))
            _uiState.update { s ->
                if (s.botQuipByPlayer[bot.id] == quip) {
                    s.copy(botQuipByPlayer = s.botQuipByPlayer - bot.id)
                } else s
            }
        }
    }

    private fun showAchievementToasts(newlyUnlocked: List<AchievementId>) {
        if (newlyUnlocked.isEmpty()) return
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            for (ach in newlyUnlocked) {
                val toastId = ++eventIdCounter
                soundEngine.play(CardSoundEffect.JUNGO_CALL, volume = 0.72f, pitchVariance = 0.02f)
                _uiState.update { it.copy(achievementToast = AchievementToast(toastId, ach)) }
                delay(2800L)
                _uiState.update { s ->
                    if (s.achievementToast?.id == toastId) s.copy(achievementToast = null) else s
                }
                delay(220L)
            }
        }
    }

    private fun awardProgressAndAchievements(
        cardsPlayedCount: Int = 0,
        calledJungo: Boolean = false,
        roundEnded: Boolean = false,
        humanWonRound: Boolean = false,
        humanWonMatch: Boolean = false,
        usedDoubleOnWin: Boolean = false,
        tutorialCompleted: Boolean = false
    ) {
        val current = _uiState.value.stats
        val newlyUnlocked = mutableListOf<AchievementId>()

        fun unlock(id: AchievementId) {
            if (id !in current.unlockedAchievements && id !in newlyUnlocked) {
                newlyUnlocked += id
            }
        }

        val nextBiggest = maxOf(current.biggestComboCount, cardsPlayedCount)
        val nextJungo = current.totalJungoCalls + if (calledJungo) 1 else 0
        if (cardsPlayedCount >= 3) unlock(AchievementId.JUNGLE_SLAM)
        if (cardsPlayedCount >= 4) unlock(AchievementId.BANANA_BARON)
        if (calledJungo) unlock(AchievementId.LAW_OF_THE_JUNGO)
        if (tutorialCompleted) unlock(AchievementId.JUNGLE_GRADUATE)

        var nextRoundsPlayed = current.roundsPlayed
        var nextRoundsWon = current.roundsWon
        var nextMatchesWon = current.matchesWon
        var nextStreak = current.currentWinStreak
        var nextBestStreak = current.bestWinStreak
        var bonusStars = 0

        if (roundEnded && !tutorialCompleted) {
            nextRoundsPlayed += 1
            if (humanWonRound) {
                nextRoundsWon += 1
                nextStreak += 1
                nextBestStreak = maxOf(nextBestStreak, nextStreak)
                bonusStars += 1
                unlock(AchievementId.FIRST_VICTORY)
                if (usedDoubleOnWin) unlock(AchievementId.DOUBLE_TROUBLE)
                if (humanWonMatch) {
                    nextMatchesWon += 1
                    bonusStars += 2
                    if (_uiState.value.config.matchFormat == MatchFormat.FIRST_TO_TWO) {
                        unlock(AchievementId.MATCH_CHAMPION)
                        if (!playerLostRoundInCurrentMatch) {
                            unlock(AchievementId.CLEAN_SWEEP)
                        }
                    }
                }
            } else {
                nextStreak = 0
            }
        }

        val achievementStars = newlyUnlocked.sumOf { it.starReward }
        val updated = current.copy(
            roundsPlayed = nextRoundsPlayed,
            roundsWon = nextRoundsWon,
            matchesWon = nextMatchesWon,
            currentWinStreak = nextStreak,
            bestWinStreak = nextBestStreak,
            biggestComboCount = nextBiggest,
            totalJungoCalls = nextJungo,
            starsEarned = current.starsEarned + bonusStars + achievementStars,
            unlockedAchievements = current.unlockedAchievements + newlyUnlocked
        )

        if (updated != current) {
            _uiState.update { it.copy(stats = updated) }
            viewModelScope.launch { preferencesRepository.saveStats(updated) }
            showAchievementToasts(newlyUnlocked)
        }
    }

    // --- Match, Tutorial & Round Lifecycle ---

    fun startNewMatch() {
        val state = _uiState.value
        val config = state.config
        val profile = state.profile
        isTutorialMatch = false
        tutorialBotTurnCounter = 0
        playerLostRoundInCurrentMatch = false

        val players = List(config.playerCount) { idx ->
            val isHuman = when (config.mode) {
                GameMode.SOLO_AI -> idx == 0
                GameMode.PASS_AND_PLAY -> true
            }
            val (name, personality) = when {
                config.mode == GameMode.SOLO_AI && idx == 0 -> profile.playerName to null
                config.mode == GameMode.SOLO_AI -> botRoster[(idx - 1) % botRoster.size]
                else -> (profile.passAndPlayNames.getOrNull(idx)?.ifBlank { "Player ${idx + 1}" }
                    ?: "Player ${idx + 1}") to null
            }
            val accentSuit = if (idx == 0) profile.avatarSuit else playerSuits[idx % playerSuits.size]
            val styleIdx = if (idx == 0) profile.avatarStyleIndex else (idx % 5)

            JungoPlayer(
                id = idx,
                name = name,
                isHuman = isHuman,
                accentSuit = accentSuit,
                avatarStyleIndex = styleIdx,
                personality = personality,
                hand = emptyList(),
                roundWins = 0
            )
        }
        startRound(players = players, roundNumber = 1)
    }

    /**
     * Launches a playable 4-step guided mini-round teaching every official Jungo mechanic:
     * 1. Beat by higher value (2x 7s over 2x 4s)
     * 2. Fixed-order slot insertion vs discarding beaten cards
     * 3. Beat by MORE cards regardless of value (3x 1s over 2x 8s)
     * 4. Go to the Jungo + Call "JUNGO!" (draw a 5 to slam 3x 5s over 3x 3s & win!)
     */
    fun startTutorial() {
        turnJob?.cancel()
        val profile = _uiState.value.profile
        isTutorialMatch = true
        tutorialBotTurnCounter = 0
        playerLostRoundInCurrentMatch = false

        val humanHand = listOf(
            JungoCard(9001, CardValue.Single(5)),
            JungoCard(9002, CardValue.Single(5)),
            JungoCard(9003, CardValue.Single(7)),
            JungoCard(9004, CardValue.Single(7)),
            JungoCard(9005, CardValue.Single(1)),
            JungoCard(9006, CardValue.Single(1)),
            JungoCard(9007, CardValue.Single(1))
        )
        val kokoHand = listOf(
            JungoCard(9011, CardValue.Single(8)),
            JungoCard(9012, CardValue.Single(8)),
            JungoCard(9013, CardValue.Single(3)),
            JungoCard(9014, CardValue.Single(3)),
            JungoCard(9015, CardValue.Single(3))
        )
        val openingFours = listOf(
            JungoCard(9021, CardValue.Single(4)),
            JungoCard(9022, CardValue.Single(4))
        )
        val scriptedDrawPile = listOf(
            JungoCard(9031, CardValue.Single(5)), // Lucky 5 for Step 4 JUNGO!
            JungoCard(9032, CardValue.Single(2)),
            JungoCard(9033, CardValue.Single(6)),
            JungoCard(9034, CardValue.Double(7, 8))
        )

        val human = JungoPlayer(
            id = 0,
            name = profile.playerName,
            isHuman = true,
            accentSuit = profile.avatarSuit,
            avatarStyleIndex = profile.avatarStyleIndex,
            personality = null,
            hand = humanHand,
            roundWins = 0
        )
        val koko = JungoPlayer(
            id = 1,
            name = "Koko",
            isHuman = false,
            accentSuit = 6,
            avatarStyleIndex = 1,
            personality = BotPersonality.COLLECTOR,
            hand = kokoHand,
            roundWins = 0
        )

        val openingCombo = TableCombination(
            cards = openingFours,
            declaredValue = 4,
            ownerId = koko.id,
            ownerName = koko.name,
            isJungoCall = false,
            playSequence = ++playSequenceCounter
        )

        soundEngine.play(CardSoundEffect.SHUFFLE_RIFFLE, volume = 0.8f)

        _uiState.update {
            it.copy(
                config = it.config.copy(
                    mode = GameMode.SOLO_AI,
                    playerCount = 2,
                    matchFormat = MatchFormat.QUICK_ROUND
                ),
                players = listOf(human, koko),
                activePlayerIndex = 0,
                roundNumber = 1,
                drawPile = scriptedDrawPile,
                discardPile = emptyList(),
                tableCombo = openingCombo,
                selectedHandIndices = emptyList(),
                turnPhase = TurnPhase.PlayerTurn,
                tutorialStep = TutorialStep.PLAY_HIGHER_PAIR,
                statusBanner = "Tutorial Step 1/4 · Tap both 7s & drag up to beat Koko's two 4s!",
                lastActionByPlayer = mapOf(koko.id to "Played 2× 4s"),
                botQuipByPlayer = mapOf(koko.id to "Let's learn Jungo! Beat my 4s!"),
                avatarMoods = mapOf(human.id to AvatarMood.IDLE, koko.id to AvatarMood.CONFIDENT),
                activeFlights = emptyList(),
                beatComparison = null,
                visualBurst = null
            )
        }
    }

    fun startNextRound() {
        val current = _uiState.value
        val resetPlayers = current.players.map { it.copy(hand = emptyList()) }
        startRound(players = resetPlayers, roundNumber = current.roundNumber + 1)
    }

    fun returnToLobby() {
        turnJob?.cancel()
        burstClearJob?.cancel()
        beatBannerJob?.cancel()
        beatEffectJob?.cancel()
        jungoCallJob?.cancel()
        moodReactionJob?.cancel()
        isTutorialMatch = false
        tutorialBotTurnCounter = 0
        soundEngine.play(CardSoundEffect.CARD_DISCARD, volume = 0.6f)
        _uiState.update {
            it.copy(
                turnPhase = TurnPhase.Lobby,
                tutorialStep = null,
                selectedHandIndices = emptyList(),
                tableCombo = null,
                drawPile = emptyList(),
                discardPile = emptyList(),
                lastActionByPlayer = emptyMap(),
                botQuipByPlayer = emptyMap(),
                avatarMoods = emptyMap(),
                activeFlights = emptyList(),
                beatComparison = null,
                activeBeatEffect = null,
                activeJungoCall = null,
                visualBurst = null
            )
        }
    }

    private fun startRound(players: List<JungoPlayer>, roundNumber: Int) {
        turnJob?.cancel()
        val deck = JungoRulesEngine.createStandardDeck().shuffled()
        val cardsEach = JungoRulesEngine.cardsPerPlayer(players.size)
        val starterIndex = Random.nextInt(players.size)
        val starterName = players[starterIndex].name

        val fullHands = List(players.size) { pIdx ->
            deck.subList(pIdx * cardsEach, (pIdx + 1) * cardsEach)
        }
        val remainingDrawPile = deck.drop(players.size * cardsEach)

        _uiState.update {
            it.copy(
                players = players.map { p -> p.copy(hand = emptyList()) },
                activePlayerIndex = starterIndex,
                roundNumber = roundNumber,
                drawPile = deck,
                discardPile = emptyList(),
                tableCombo = null,
                selectedHandIndices = emptyList(),
                turnPhase = TurnPhase.Dealing(dealtCount = 0, targetPerPlayer = cardsEach),
                tutorialStep = null,
                statusBanner = "$starterName ate a banana most recently and goes first!",
                lastActionByPlayer = emptyMap(),
                botQuipByPlayer = emptyMap(),
                avatarMoods = players.associate { p -> p.id to AvatarMood.IDLE },
                activeFlights = emptyList(),
                beatComparison = null,
                visualBurst = null
            )
        }

        turnJob = viewModelScope.launch {
            soundEngine.play(CardSoundEffect.SHUFFLE_RIFFLE, volume = 0.85f)
            delay(240)

            // Animated card-by-card arc deal from center Draw Pile out to every seat!
            for (step in 1..cardsEach) {
                for (pIdx in players.indices) {
                    val dealtCard = fullHands[pIdx][step - 1]
                    if (step % 2 == 1 && pIdx == 0) {
                        soundEngine.play(CardSoundEffect.CARD_DRAW, volume = 0.42f, pitchVariance = 0.10f)
                    }
                    // Shoot physical face-down card arcs from deck to seats on alternating rounds of deal
                    if (step <= 4 || step == cardsEach) {
                        spawnFlightAsync(
                            cards = listOf(dealtCard),
                            from = FlightAnchor.DrawPile,
                            to = FlightAnchor.PlayerSeat(players[pIdx].id),
                            startFaceUp = false,
                            endFaceUp = false,
                            durationMs = 230,
                            arcHeightDp = 30f
                        )
                    }
                }
                _uiState.update { state ->
                    val updatedPlayers = state.players.mapIndexed { idx, p ->
                        p.copy(hand = fullHands[idx].take(step))
                    }
                    state.copy(
                        players = updatedPlayers,
                        drawPile = deck.drop(step * players.size),
                        turnPhase = TurnPhase.Dealing(step, cardsEach)
                    )
                }
                delay(68)
            }

            _uiState.update { state -> state.copy(drawPile = remainingDrawPile) }
            soundEngine.play(CardSoundEffect.CARD_FLIP, volume = 0.78f)
            delay(260)
            beginTurnFor(starterIndex, isOpeningTurn = true)
        }
    }

    // --- Turn Progression ---

    private fun beginTurnFor(playerIndex: Int, isOpeningTurn: Boolean = false) {
        val state = _uiState.value
        val player = state.players.getOrNull(playerIndex) ?: return

        val existingTable = state.tableCombo
        if (existingTable != null && existingTable.ownerId == player.id) {
            // Animate unbeaten combo physically sweeping into the Discard Pile before leading fresh!
            turnJob?.cancel()
            turnJob = viewModelScope.launch {
                val unbeatenCards = existingTable.cards
                _uiState.update {
                    it.copy(
                        activePlayerIndex = playerIndex,
                        tableCombo = null,
                        selectedHandIndices = emptyList(),
                        statusBanner = if (player.isHuman && it.config.mode == GameMode.SOLO_AI) {
                            "No one beat your combo — clearing table to lead fresh!"
                        } else {
                            "Unbeaten! ${player.name}'s combo sweeps to discard"
                        }
                    )
                }
                soundEngine.play(CardSoundEffect.CARD_DISCARD, volume = 0.75f)
                awaitFlight(
                    cards = unbeatenCards,
                    from = FlightAnchor.TableCenter,
                    to = FlightAnchor.DiscardPile,
                    startFaceUp = true,
                    endFaceUp = true,
                    durationMs = scaledFlightMs(460),
                    arcHeightDp = 38f,
                    calloutLabel = "Unbeaten → Discard",
                    accentSuit = existingTable.declaredValue
                )
                _uiState.update { s ->
                    s.copy(discardPile = unbeatenCards + s.discardPile)
                }
                delay(scaledDelayMs(160L))
                enterActiveTurn(playerIndex, isOpeningTurn = false, customBanner = if (player.isHuman && state.config.mode == GameMode.SOLO_AI) {
                    "No one beat your combo — lead fresh!"
                } else {
                    "Unbeaten! ${player.name} leads a new round"
                })
            }
            return
        }

        enterActiveTurn(playerIndex, isOpeningTurn = isOpeningTurn, customBanner = null)
    }

    private fun enterActiveTurn(playerIndex: Int, isOpeningTurn: Boolean, customBanner: String?) {
        val state = _uiState.value
        val player = state.players.getOrNull(playerIndex) ?: return

        val banner = customBanner ?: if (isOpeningTurn) {
            state.statusBanner
        } else {
            if (player.isHuman) "${player.name}'s turn" else "${player.name} is eyeing the table..."
        }
        val shouldShowCurtain = state.config.mode == GameMode.PASS_AND_PLAY && player.isHuman

        _uiState.update {
            it.copy(
                activePlayerIndex = playerIndex,
                selectedHandIndices = emptyList(),
                statusBanner = banner,
                avatarMoods = computeBaseMoods(
                    players = it.players,
                    activePlayerId = player.id,
                    tableOwnerId = it.tableCombo?.ownerId
                ),
                turnPhase = when {
                    shouldShowCurtain -> TurnPhase.PassDeviceCurtain(player.id, player.name)
                    player.isHuman -> TurnPhase.PlayerTurn
                    else -> TurnPhase.BotTurn(player.id, "${player.name} is thinking...")
                }
            )
        }

        if (!player.isHuman) {
            turnJob?.cancel()
            turnJob = viewModelScope.launch {
                executeBotTurn(playerIndex)
            }
        }
    }

    fun revealPassDeviceHand() {
        val phase = _uiState.value.turnPhase as? TurnPhase.PassDeviceCurtain ?: return
        soundEngine.play(CardSoundEffect.CARD_FLIP, volume = 0.75f)
        _uiState.update {
            it.copy(
                turnPhase = TurnPhase.PlayerTurn,
                statusBanner = "${phase.nextPlayerName}'s turn — play or Go to Jungo"
            )
        }
    }

    private fun advanceToNextPlayer() {
        val state = _uiState.value
        if (state.players.isEmpty()) return
        val nextIndex = (state.activePlayerIndex + 1) % state.players.size
        beginTurnFor(nextIndex)
    }

    // --- Human Player Interactions ---

    fun onCardTapped(index: Int) {
        val state = _uiState.value
        if (state.turnPhase !is TurnPhase.PlayerTurn) return
        val player = state.activePlayer ?: return
        if (!player.isHuman) return

        val nextSelection = JungoRulesEngine.toggleSelection(
            hand = player.hand,
            currentSelection = state.selectedHandIndices,
            tappedIndex = index
        )
        soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.65f, pitchVariance = 0.07f)
        _uiState.update { it.copy(selectedHandIndices = nextSelection) }
    }

    fun onPlayHandIndices(indices: List<Int>) {
        val state = _uiState.value
        if (state.turnPhase !is TurnPhase.PlayerTurn) return
        val player = state.activePlayer ?: return
        if (!player.isHuman || indices.isEmpty()) return

        val sorted = indices.sorted()
        val validValues = JungoRulesEngine.validateHandSelection(
            hand = player.hand,
            indices = sorted,
            tableCombo = state.tableCombo
        )
        if (validValues.isEmpty()) return

        if (validValues.size == 1) {
            commitPlay(
                handIndices = sorted,
                drawnCard = null,
                declaredValue = validValues.first(),
                isJungoCall = false
            )
        } else {
            soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.65f)
            _uiState.update {
                it.copy(
                    selectedHandIndices = sorted,
                    turnPhase = TurnPhase.ChoosingDoubleValue(
                        handIndices = sorted,
                        drawnCard = null,
                        candidateValues = validValues
                    )
                )
            }
        }
    }

    fun onChooseDoubleValue(value: Int) {
        val state = _uiState.value
        val phase = state.turnPhase as? TurnPhase.ChoosingDoubleValue ?: return
        if (value !in phase.candidateValues) return
        commitPlay(
            handIndices = phase.handIndices,
            drawnCard = phase.drawnCard,
            declaredValue = value,
            isJungoCall = phase.drawnCard != null
        )
    }

    fun onCancelDoubleChoice() {
        val state = _uiState.value
        val phase = state.turnPhase as? TurnPhase.ChoosingDoubleValue ?: return
        if (phase.drawnCard != null) {
            val player = state.activePlayer ?: return
            val options = JungoRulesEngine.findJungoPlayOptions(player.hand, phase.drawnCard, state.tableCombo)
            _uiState.update {
                it.copy(
                    turnPhase = TurnPhase.ResolvingJungoDraw(
                        drawnCard = phase.drawnCard,
                        playOptions = options,
                        selectedOptionIndex = if (options.isNotEmpty()) 0 else null,
                        isFlippedFaceUp = true
                    )
                )
            }
        } else {
            _uiState.update { it.copy(turnPhase = TurnPhase.PlayerTurn) }
        }
    }

    private fun commitPlay(
        handIndices: List<Int>,
        drawnCard: JungoCard?,
        declaredValue: Int,
        isJungoCall: Boolean
    ) {
        val state = _uiState.value
        val playerIndex = state.activePlayerIndex
        val player = state.players.getOrNull(playerIndex) ?: return

        val playedFromHand = handIndices.sorted().map { player.hand[it] }
        val playedCards = if (drawnCard != null) playedFromHand + drawnCard else playedFromHand
        val newHand = JungoRulesEngine.removeIndices(player.hand, handIndices)
        val previousCombo = state.tableCombo

        val newCombo = TableCombination(
            cards = playedCards,
            declaredValue = declaredValue,
            ownerId = player.id,
            ownerName = player.name,
            isJungoCall = isJungoCall,
            playSequence = ++playSequenceCounter
        )

        // Tactile sound, music ducking & bespoke special animations!
        if (isJungoCall) {
            musicEngine.duckForFanfare(1350L)
            soundEngine.play(CardSoundEffect.JUNGO_CALL, volume = 0.95f, pitchVariance = 0.02f)
            triggerJungoCallSpotlight(
                caller = player,
                declaredValue = declaredValue,
                cardCount = playedCards.size
            )
        } else if (playedCards.size >= 2) {
            soundEngine.play(CardSoundEffect.CARD_POWER_SLAM, volume = 0.92f)
            if (playedCards.size >= 3 && previousCombo == null) {
                triggerVisualBurst(
                    label = "${playedCards.size}× ${declaredValue}s!",
                    isJungo = false,
                    accentSuit = declaredValue,
                    intensity = playedCards.size
                )
            }
        } else {
            soundEngine.play(CardSoundEffect.CARD_PLAY, volume = 0.88f)
        }

        // Special Beat-Combination Animation + Escalation Pill whenever an existing table combo is beaten!
        if (previousCombo != null) {
            val newDesc = if (playedCards.size == 1) "One $declaredValue" else "${playedCards.size}× ${declaredValue}s"
            val oldDesc = if (previousCombo.count == 1) "One ${previousCombo.declaredValue}" else "${previousCombo.count}× ${previousCombo.declaredValue}s"
            val prefix = if (isJungoCall) "JUNGO! " else ""
            showBeatComparison("$prefix$newDesc beat $oldDesc!", declaredValue, isJungoCall)
            if (!isJungoCall) {
                triggerComboBeatEffect(
                    previousCombo = previousCombo,
                    newCount = playedCards.size,
                    declaredValue = declaredValue
                )
            }
        }

        val actionSummary = buildString {
            if (isJungoCall) append("JUNGO! ")
            append(
                if (playedCards.size == 1) "Played $declaredValue"
                else "Played ${playedCards.size}× ${declaredValue}s"
            )
        }

        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == playerIndex) p.copy(hand = newHand) else p
        }

        // Record progression & achievements for human plays
        if (player.isHuman) {
            awardProgressAndAchievements(
                cardsPlayedCount = playedCards.size,
                calledJungo = isJungoCall
            )
        }

        // Check immediate Round / Match Victory OR Tutorial Step 4 completion!
        val completedTutorialStep4 = isTutorialMatch && player.isHuman &&
            state.tutorialStep == TutorialStep.CALL_LAW_OF_JUNGO && isJungoCall
        if (newHand.isEmpty() || completedTutorialStep4) {
            val discardedBeaten = previousCombo?.cards.orEmpty() + state.discardPile
            handleRoundWin(
                winnerIndex = playerIndex,
                players = updatedPlayers,
                finalTableCombo = newCombo,
                discardPile = discardedBeaten,
                actionSummary = actionSummary
            )
            return
        }

        val beatWithMoreCards = previousCombo != null && playedCards.size > previousCombo.count
        val shouldShake = playedCards.size >= 3 || isJungoCall || beatWithMoreCards
        val nextShake = if (shouldShake) state.tableShakeToken + 1 else state.tableShakeToken
        val nextRipple = state.impactRippleToken + 1

        // Trigger dramatic surprised avatar reactions on big plays or JUNGO!
        val bigPlay = playedCards.size >= 3 || isJungoCall

        if (previousCombo != null) {
            if (player.isHuman) {
                val nextTutorialStep = if (isTutorialMatch && state.tutorialStep == TutorialStep.PLAY_HIGHER_PAIR) {
                    TutorialStep.CLAIM_BEATEN_CARD
                } else state.tutorialStep
                _uiState.update {
                    it.copy(
                        players = updatedPlayers,
                        tableCombo = newCombo,
                        selectedHandIndices = emptyList(),
                        tutorialStep = nextTutorialStep,
                        turnPhase = TurnPhase.ResolvingBeatenCards(
                            remainingCards = previousCombo.cards,
                            hasStartedTaking = false
                        ),
                        statusBanner = if (nextTutorialStep == TutorialStep.CLAIM_BEATEN_CARD) {
                            "Step 2/4 · Drag a beaten 4 into your hand, or tap Discard All!"
                        } else {
                            "Beat ${previousCombo.count}×${previousCombo.declaredValue}! Drag cards into your hand or discard all"
                        },
                        lastActionByPlayer = it.lastActionByPlayer + (player.id to actionSummary),
                        avatarMoods = computeBaseMoods(updatedPlayers, player.id, newCombo.ownerId),
                        tableShakeToken = nextShake,
                        impactRippleToken = nextRipple,
                        impactRippleSuit = declaredValue
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        players = updatedPlayers,
                        tableCombo = newCombo,
                        selectedHandIndices = emptyList(),
                        lastActionByPlayer = it.lastActionByPlayer + (player.id to actionSummary),
                        avatarMoods = computeBaseMoods(updatedPlayers, player.id, newCombo.ownerId),
                        tableShakeToken = nextShake,
                        impactRippleToken = nextRipple,
                        impactRippleSuit = declaredValue
                    )
                }
            }
            if (bigPlay) triggerDramaticMoodReaction(player.id, isJungoCall)
        } else {
            _uiState.update {
                it.copy(
                    players = updatedPlayers,
                    tableCombo = newCombo,
                    selectedHandIndices = emptyList(),
                    lastActionByPlayer = it.lastActionByPlayer + (player.id to actionSummary),
                    avatarMoods = computeBaseMoods(updatedPlayers, player.id, newCombo.ownerId),
                    tableShakeToken = nextShake,
                    impactRippleToken = nextRipple,
                    impactRippleSuit = declaredValue
                )
            }
            if (bigPlay) triggerDramaticMoodReaction(player.id, isJungoCall)
            if (player.isHuman) {
                advanceToNextPlayer()
            }
        }
    }

    // --- Beaten Cards Resolution ---

    fun onInsertBeatenCard(cardId: Int, slotIndex: Int) {
        val state = _uiState.value
        val phase = state.turnPhase as? TurnPhase.ResolvingBeatenCards ?: return
        val playerIndex = state.activePlayerIndex
        val player = state.players.getOrNull(playerIndex) ?: return

        val card = phase.remainingCards.firstOrNull { it.id == cardId }
            ?: phase.remainingCards.firstOrNull()
            ?: return
        val remaining = phase.remainingCards.filterNot { it.id == card.id }
        val newHand = JungoRulesEngine.insertCard(player.hand, card, slotIndex)
        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == playerIndex) p.copy(hand = newHand) else p
        }

        soundEngine.play(CardSoundEffect.CARD_INSERT, volume = 0.85f)

        if (remaining.isEmpty()) {
            _uiState.update {
                it.copy(
                    players = updatedPlayers,
                    lastActionByPlayer = it.lastActionByPlayer + (player.id to "Took beaten cards")
                )
            }
            advanceToNextPlayer()
        } else {
            _uiState.update {
                it.copy(
                    players = updatedPlayers,
                    turnPhase = TurnPhase.ResolvingBeatenCards(
                        remainingCards = remaining,
                        hasStartedTaking = true
                    ),
                    statusBanner = "Place ${remaining.size} more beaten card${if (remaining.size > 1) "s" else ""} into your hand"
                )
            }
        }
    }

    fun onDiscardAllBeatenCards() {
        val state = _uiState.value
        val phase = state.turnPhase as? TurnPhase.ResolvingBeatenCards ?: return
        if (phase.hasStartedTaking) return
        val player = state.activePlayer ?: return

        soundEngine.play(CardSoundEffect.CARD_DISCARD, volume = 0.82f)
        spawnFlightAsync(
            cards = phase.remainingCards,
            from = FlightAnchor.TableCenter,
            to = FlightAnchor.DiscardPile,
            startFaceUp = true,
            endFaceUp = true,
            durationMs = scaledFlightMs(380),
            arcHeightDp = 36f
        )
        _uiState.update {
            it.copy(
                discardPile = phase.remainingCards + it.discardPile,
                lastActionByPlayer = it.lastActionByPlayer + (player.id to "Discarded beaten")
            )
        }
        advanceToNextPlayer()
    }

    // --- Go to the Jungo (Human Draw + 3D Flip) ---

    fun onDrawFromJungo() {
        val state = _uiState.value
        if (state.turnPhase !is TurnPhase.PlayerTurn) return
        val player = state.activePlayer ?: return
        if (!player.isHuman) return

        val (readyDraw, readyDiscard, reshuffled) = JungoRulesEngine.ensureDrawPile(
            drawPile = state.drawPile,
            discardPile = state.discardPile
        )

        if (readyDraw.isEmpty()) {
            _uiState.update { it.copy(statusBanner = "No cards left in Jungo or discard — passing turn") }
            advanceToNextPlayer()
            return
        }

        if (reshuffled) {
            soundEngine.play(CardSoundEffect.SHUFFLE_RIFFLE, volume = 0.85f)
        }

        val drawnCard = readyDraw.first()
        val nextDrawPile = readyDraw.drop(1)
        val options = JungoRulesEngine.findJungoPlayOptions(
            hand = player.hand,
            drawnCard = drawnCard,
            tableCombo = state.tableCombo
        )

        soundEngine.play(CardSoundEffect.CARD_DRAW, volume = 0.85f)

        _uiState.update {
            it.copy(
                drawPile = nextDrawPile,
                discardPile = readyDiscard,
                selectedHandIndices = emptyList(),
                turnPhase = TurnPhase.ResolvingJungoDraw(
                    drawnCard = drawnCard,
                    playOptions = options,
                    selectedOptionIndex = if (options.isNotEmpty()) 0 else null,
                    isFlippedFaceUp = false
                ),
                statusBanner = if (options.isNotEmpty()) {
                    "You drew ${drawnCard.cardValue.displayLabel()}! Call JUNGO!, drag to hand, or discard"
                } else {
                    "You drew ${drawnCard.cardValue.displayLabel()} — drag into your hand or discard"
                }
            )
        }

        viewModelScope.launch {
            delay(95)
            soundEngine.play(CardSoundEffect.CARD_FLIP, volume = 0.88f)
            _uiState.update { current ->
                val p = current.turnPhase
                if (p is TurnPhase.ResolvingJungoDraw && p.drawnCard.id == drawnCard.id) {
                    current.copy(turnPhase = p.copy(isFlippedFaceUp = true))
                } else current
            }
        }
    }

    fun onInsertJungoCard(slotIndex: Int) {
        val state = _uiState.value
        val phase = state.turnPhase as? TurnPhase.ResolvingJungoDraw ?: return
        val playerIndex = state.activePlayerIndex
        val player = state.players.getOrNull(playerIndex) ?: return

        val newHand = JungoRulesEngine.insertCard(player.hand, phase.drawnCard, slotIndex)
        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (idx == playerIndex) p.copy(hand = newHand) else p
        }

        soundEngine.play(CardSoundEffect.CARD_INSERT, volume = 0.86f)
        _uiState.update {
            it.copy(
                players = updatedPlayers,
                lastActionByPlayer = it.lastActionByPlayer + (player.id to "Drew & kept")
            )
        }
        advanceToNextPlayer()
    }

    fun onDiscardJungoCard() {
        val state = _uiState.value
        val phase = state.turnPhase as? TurnPhase.ResolvingJungoDraw ?: return
        val player = state.activePlayer ?: return

        soundEngine.play(CardSoundEffect.CARD_DISCARD, volume = 0.82f)
        spawnFlightAsync(
            cards = listOf(phase.drawnCard),
            from = FlightAnchor.PlayerSeat(player.id),
            to = FlightAnchor.DiscardPile,
            startFaceUp = true,
            endFaceUp = true,
            durationMs = scaledFlightMs(380),
            arcHeightDp = 40f
        )
        _uiState.update {
            it.copy(
                discardPile = listOf(phase.drawnCard) + it.discardPile,
                lastActionByPlayer = it.lastActionByPlayer + (player.id to "Drew & discarded")
            )
        }
        advanceToNextPlayer()
    }

    fun onSelectJungoPlayOption(optionIndex: Int) {
        val state = _uiState.value
        val phase = state.turnPhase as? TurnPhase.ResolvingJungoDraw ?: return
        if (optionIndex !in phase.playOptions.indices) return
        soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.65f)
        _uiState.update { it.copy(turnPhase = phase.copy(selectedOptionIndex = optionIndex)) }
    }

    fun onCallJungo(optionIndex: Int? = null) {
        val state = _uiState.value
        val phase = state.turnPhase as? TurnPhase.ResolvingJungoDraw ?: return
        if (phase.playOptions.isEmpty()) return

        val idx = (optionIndex ?: phase.selectedOptionIndex ?: 0)
            .coerceIn(0, phase.playOptions.lastIndex)
        val chosen = phase.playOptions[idx]

        if (chosen.validValues.size == 1) {
            commitPlay(
                handIndices = chosen.handIndices,
                drawnCard = phase.drawnCard,
                declaredValue = chosen.validValues.first(),
                isJungoCall = true
            )
        } else {
            soundEngine.play(CardSoundEffect.CARD_SELECT, volume = 0.65f)
            _uiState.update {
                it.copy(
                    turnPhase = TurnPhase.ChoosingDoubleValue(
                        handIndices = chosen.handIndices,
                        drawnCard = phase.drawnCard,
                        candidateValues = chosen.validValues
                    )
                )
            }
        }
    }

    // --- Round & Match Victory ---

    private fun handleRoundWin(
        winnerIndex: Int,
        players: List<JungoPlayer>,
        finalTableCombo: TableCombination,
        discardPile: List<JungoCard>,
        actionSummary: String
    ) {
        val state = _uiState.value
        val updatedPlayers = players.mapIndexed { idx, p ->
            if (idx == winnerIndex) p.copy(roundWins = p.roundWins + 1) else p
        }
        val winner = updatedPlayers[winnerIndex]
        val isMatchOver = winner.roundWins >= state.config.matchFormat.roundsToWin || isTutorialMatch
        val humanWon = winner.isHuman && (state.config.mode == GameMode.SOLO_AI || isTutorialMatch)
        if (!humanWon && state.config.mode == GameMode.SOLO_AI && !isTutorialMatch) {
            playerLostRoundInCurrentMatch = true
        }
        val usedDouble = finalTableCombo.cards.any { it.isDouble }

        awardProgressAndAchievements(
            roundEnded = true,
            humanWonRound = humanWon,
            humanWonMatch = humanWon && isMatchOver,
            usedDoubleOnWin = usedDouble,
            tutorialCompleted = isTutorialMatch && winner.isHuman
        )

        musicEngine.duckForFanfare(2200L)
        soundEngine.play(CardSoundEffect.ROUND_WIN, volume = 0.96f, pitchVariance = 0.01f)

        val currentRound = state.roundNumber
        _uiState.update {
            it.copy(
                players = updatedPlayers,
                tableCombo = finalTableCombo,
                discardPile = discardPile,
                selectedHandIndices = emptyList(),
                activeBeatEffect = null,
                activeJungoCall = null,
                lastActionByPlayer = it.lastActionByPlayer + (winner.id to actionSummary),
                avatarMoods = computeBaseMoods(updatedPlayers, winner.id, finalTableCombo.ownerId, winnerId = winner.id),
                tableShakeToken = it.tableShakeToken + 1,
                impactRippleToken = it.impactRippleToken + 1,
                impactRippleSuit = winner.accentSuit,
                statusBanner = when {
                    isTutorialMatch -> "You mastered Jungo! Sunset Tiki Beach theme unlocked!"
                    isMatchOver -> "${winner.name} is the Jungo Champion!"
                    else -> "${winner.name} emptied their hand and won Round ${it.roundNumber}!"
                },
                turnPhase = TurnPhase.CelebratingWin(
                    winnerId = winner.id,
                    roundNumber = currentRound,
                    isMatchOver = isMatchOver
                )
            )
        }

        // Dedicated full-screen victory celebration beat before raising the celebratory scoreboard!
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            delay(1300L)
            _uiState.update { s ->
                if (s.turnPhase is TurnPhase.CelebratingWin) {
                    s.copy(
                        turnPhase = if (isMatchOver) {
                            TurnPhase.MatchOver(championId = winner.id, totalRounds = currentRound)
                        } else {
                            TurnPhase.RoundOver(winnerId = winner.id, roundNumber = currentRound)
                        }
                    )
                } else s
            }
        }
    }

    // --- Richly Choreographed AI Bot Turns (Every Move Visible Across the Tabletop!) ---

    private suspend fun executeBotTurn(botIndex: Int) {
        // Spotlight pause so player clearly sees whose turn it is
        delay(scaledDelayMs(620L))
        val state = _uiState.value
        val bot = state.players.getOrNull(botIndex) ?: return
        if (bot.isHuman) return

        // Scripted guided tutorial bot responses so every coaching step lands smoothly
        val decision = if (isTutorialMatch) {
            val scripted = chooseTutorialBotMove(bot, state.tableCombo)
            tutorialBotTurnCounter++
            scripted
        } else {
            val minOpponentHand = state.players
                .filter { it.id != bot.id }
                .minOfOrNull { it.hand.size } ?: 8

            JungoBotEngine.chooseTurnAction(
                hand = bot.hand,
                tableCombo = state.tableCombo,
                difficulty = state.config.botDifficulty,
                opponentMinHandSize = minOpponentHand,
                personality = bot.personality
            )
        }

        when (decision) {
            is BotTurnDecision.PlayCards -> {
                val previousCombo = state.tableCombo
                val cardsToPlay = decision.indices.sorted().map { bot.hand[it] }
                val playLabel = if (cardsToPlay.size == 1) {
                    "${bot.name} plays ${decision.declaredValue}"
                } else {
                    "${bot.name} plays ${cardsToPlay.size}× ${decision.declaredValue}s!"
                }

                bot.personality?.let { emitBotQuip(bot, it.playQuips) }

                _uiState.update {
                    it.copy(
                        turnPhase = TurnPhase.BotTurn(bot.id, playLabel),
                        statusBanner = playLabel
                    )
                }

                // Physically fly bot's cards from their seat -> Center Table, flipping face-up mid-air!
                soundEngine.play(CardSoundEffect.CARD_DRAW, volume = 0.65f)
                awaitFlight(
                    cards = cardsToPlay,
                    from = FlightAnchor.PlayerSeat(bot.id),
                    to = FlightAnchor.TableCenter,
                    startFaceUp = false,
                    endFaceUp = true,
                    durationMs = scaledFlightMs(540),
                    arcHeightDp = 58f,
                    calloutLabel = playLabel,
                    accentSuit = decision.declaredValue,
                    playFlipMidway = true
                )

                // Slap combo onto the table right as the flight arrives!
                commitPlay(
                    handIndices = decision.indices,
                    drawnCard = null,
                    declaredValue = decision.declaredValue,
                    isJungoCall = false
                )

                val afterPlay = _uiState.value
                if (afterPlay.turnPhase is TurnPhase.CelebratingWin ||
                    afterPlay.turnPhase is TurnPhase.RoundOver ||
                    afterPlay.turnPhase is TurnPhase.MatchOver
                ) {
                    return
                }

                // Visually resolve beaten cards (fly to Discard OR fly into Bot's hand!)
                if (previousCombo != null) {
                    delay(scaledDelayMs(560L))
                    resolveBotBeatenCards(botIndex, previousCombo)
                }
                if (isTutorialMatch) {
                    val nextStep = when (tutorialBotTurnCounter) {
                        1 -> TutorialStep.PLAY_MORE_CARDS
                        else -> TutorialStep.CALL_LAW_OF_JUNGO
                    }
                    _uiState.update { it.copy(tutorialStep = nextStep) }
                }
                delay(scaledDelayMs(480L))
                advanceToNextPlayer()
            }

            BotTurnDecision.GoToJungo -> {
                _uiState.update {
                    it.copy(
                        turnPhase = TurnPhase.BotTurn(bot.id, "${bot.name} goes to the Jungo..."),
                        statusBanner = "${bot.name} goes to the Jungo!"
                    )
                }
                delay(scaledDelayMs(360L))

                val current = _uiState.value
                val (readyDraw, readyDiscard, reshuffled) = JungoRulesEngine.ensureDrawPile(
                    current.drawPile,
                    current.discardPile
                )
                if (readyDraw.isEmpty()) {
                    advanceToNextPlayer()
                    return
                }
                if (reshuffled) {
                    soundEngine.play(CardSoundEffect.SHUFFLE_RIFFLE, volume = 0.78f)
                    delay(scaledDelayMs(260L))
                }

                val drawnCard = readyDraw.first()
                soundEngine.play(CardSoundEffect.CARD_DRAW, volume = 0.78f)
                _uiState.update {
                    it.copy(drawPile = readyDraw.drop(1), discardPile = readyDiscard)
                }

                // Physically fly face-down card from Draw Pile -> Bot's seat!
                awaitFlight(
                    cards = listOf(drawnCard),
                    from = FlightAnchor.DrawPile,
                    to = FlightAnchor.PlayerSeat(bot.id),
                    startFaceUp = false,
                    endFaceUp = false,
                    durationMs = scaledFlightMs(460),
                    arcHeightDp = 48f,
                    calloutLabel = "${bot.name} draws..."
                )

                // Dramatic pause while bot inspects the drawn card
                delay(scaledDelayMs(420L))

                val refreshedBot = _uiState.value.players[botIndex]
                val drawDecision = JungoBotEngine.chooseJungoDrawAction(
                    hand = refreshedBot.hand,
                    drawnCard = drawnCard,
                    tableCombo = _uiState.value.tableCombo,
                    difficulty = current.config.botDifficulty,
                    personality = refreshedBot.personality
                )

                when (drawDecision) {
                    is BotJungoDrawDecision.CallJungo -> {
                        val previousCombo = _uiState.value.tableCombo
                        val jungoCards = drawDecision.option.handIndices.sorted().map { refreshedBot.hand[it] } + drawnCard
                        val callLabel = "JUNGO! ${bot.name} plays ${jungoCards.size}× ${drawDecision.declaredValue}s!"
                        bot.personality?.let { emitBotQuip(bot, it.jungoQuips) }

                        _uiState.update {
                            it.copy(
                                statusBanner = callLabel,
                                turnPhase = TurnPhase.BotTurn(bot.id, callLabel)
                            )
                        }

                        // Dramatic flight back from Bot's seat -> Center Table with mid-air flip!
                        awaitFlight(
                            cards = jungoCards,
                            from = FlightAnchor.PlayerSeat(bot.id),
                            to = FlightAnchor.TableCenter,
                            startFaceUp = false,
                            endFaceUp = true,
                            durationMs = scaledFlightMs(560),
                            arcHeightDp = 68f,
                            calloutLabel = "JUNGO!",
                            accentSuit = drawDecision.declaredValue,
                            playFlipMidway = true
                        )

                        commitPlay(
                            handIndices = drawDecision.option.handIndices,
                            drawnCard = drawnCard,
                            declaredValue = drawDecision.declaredValue,
                            isJungoCall = true
                        )

                        val afterCall = _uiState.value
                        if (afterCall.turnPhase is TurnPhase.CelebratingWin ||
                            afterCall.turnPhase is TurnPhase.RoundOver ||
                            afterCall.turnPhase is TurnPhase.MatchOver
                        ) {
                            return
                        }
                        if (previousCombo != null) {
                            delay(scaledDelayMs(580L))
                            resolveBotBeatenCards(botIndex, previousCombo)
                        }
                        delay(scaledDelayMs(520L))
                        advanceToNextPlayer()
                    }

                    is BotJungoDrawDecision.InsertIntoHand -> {
                        soundEngine.play(CardSoundEffect.CARD_INSERT, volume = 0.78f)
                        _uiState.update { s ->
                            val updatedPlayers = s.players.mapIndexed { idx, p ->
                                if (idx == botIndex) {
                                    p.copy(hand = JungoRulesEngine.insertCard(p.hand, drawnCard, drawDecision.slotIndex))
                                } else p
                            }
                            s.copy(
                                players = updatedPlayers,
                                statusBanner = "${bot.name} tucked the drawn card into their hand",
                                lastActionByPlayer = s.lastActionByPlayer + (bot.id to "Drew & kept"),
                                avatarMoods = computeBaseMoods(updatedPlayers, bot.id, s.tableCombo?.ownerId)
                            )
                        }
                        delay(scaledDelayMs(540L))
                        advanceToNextPlayer()
                    }

                    BotJungoDrawDecision.DiscardDrawn -> {
                        val discardLabel = "${bot.name} discards ${drawnCard.cardValue.displayLabel()}"
                        _uiState.update {
                            it.copy(
                                statusBanner = discardLabel,
                                turnPhase = TurnPhase.BotTurn(bot.id, discardLabel)
                            )
                        }
                        soundEngine.play(CardSoundEffect.CARD_DISCARD, volume = 0.78f)

                        // Flip & fly drawn card from Bot's seat -> Discard Pile so player sees what was tossed!
                        awaitFlight(
                            cards = listOf(drawnCard),
                            from = FlightAnchor.PlayerSeat(bot.id),
                            to = FlightAnchor.DiscardPile,
                            startFaceUp = false,
                            endFaceUp = true,
                            durationMs = scaledFlightMs(500),
                            arcHeightDp = 46f,
                            calloutLabel = "Discarded ${drawnCard.cardValue.displayLabel()}",
                            playFlipMidway = true
                        )

                        _uiState.update { s ->
                            s.copy(
                                discardPile = listOf(drawnCard) + s.discardPile,
                                lastActionByPlayer = s.lastActionByPlayer + (bot.id to "Tossed ${drawnCard.cardValue.displayLabel()}")
                            )
                        }
                        delay(scaledDelayMs(420L))
                        advanceToNextPlayer()
                    }
                }
            }
        }
    }

    private fun chooseTutorialBotMove(bot: JungoPlayer, tableCombo: TableCombination?): BotTurnDecision {
        // Scripted 1st bot turn: play 2x 8s; 2nd bot turn: play 3x 3s (falls back to clever engine if hand differs)
        val desiredValue = if (tutorialBotTurnCounter == 0) 8 else 3
        val matchingIndices = bot.hand.indices.filter { bot.hand[it].matches(desiredValue) }
        if (matchingIndices.isNotEmpty() &&
            JungoRulesEngine.validateHandSelection(bot.hand, matchingIndices, tableCombo).contains(desiredValue)
        ) {
            return BotTurnDecision.PlayCards(matchingIndices, desiredValue)
        }
        return JungoBotEngine.chooseTurnAction(
            hand = bot.hand,
            tableCombo = tableCombo,
            difficulty = BotDifficulty.CLEVER,
            opponentMinHandSize = 5,
            personality = bot.personality
        )
    }

    private suspend fun resolveBotBeatenCards(botIndex: Int, previousCombo: TableCombination) {
        val state = _uiState.value
        val bot = state.players.getOrNull(botIndex) ?: return
        val beatenCards = previousCombo.cards
        val minOpponentHand = state.players
            .filter { it.id != bot.id }
            .minOfOrNull { it.hand.size } ?: 8

        val decision = if (isTutorialMatch) {
            BotBeatenDecision.DiscardAll
        } else {
            JungoBotEngine.chooseBeatenCardsAction(
                hand = bot.hand,
                beatenCards = beatenCards,
                difficulty = state.config.botDifficulty,
                opponentMinHandSize = minOpponentHand,
                personality = bot.personality
            )
        }

        val beatenDesc = if (beatenCards.size == 1) {
            "${previousCombo.declaredValue}"
        } else {
            "${beatenCards.size}× ${previousCombo.declaredValue}s"
        }

        when (decision) {
            BotBeatenDecision.DiscardAll -> {
                val msg = "${bot.name} sweeps beaten $beatenDesc to discard"
                bot.personality?.let { emitBotQuip(bot, it.discardQuips) }
                _uiState.update { it.copy(statusBanner = msg) }
                soundEngine.play(CardSoundEffect.CARD_DISCARD, volume = 0.78f)
                awaitFlight(
                    cards = beatenCards,
                    from = FlightAnchor.TableCenter,
                    to = FlightAnchor.DiscardPile,
                    startFaceUp = true,
                    endFaceUp = true,
                    durationMs = scaledFlightMs(460),
                    arcHeightDp = 40f,
                    calloutLabel = "Discarded $beatenDesc",
                    accentSuit = previousCombo.declaredValue
                )
                _uiState.update { s ->
                    s.copy(
                        discardPile = beatenCards + s.discardPile,
                        lastActionByPlayer = s.lastActionByPlayer + (bot.id to "Tossed $beatenDesc")
                    )
                }
            }

            is BotBeatenDecision.TakeAll -> {
                val msg = "${bot.name} claims beaten $beatenDesc into their hand!"
                bot.personality?.let { emitBotQuip(bot, it.takeQuips) }
                _uiState.update { it.copy(statusBanner = msg) }
                soundEngine.play(CardSoundEffect.CARD_DRAW, volume = 0.70f)

                // Physically fly beaten cards from Table -> Bot's seat!
                awaitFlight(
                    cards = beatenCards,
                    from = FlightAnchor.TableCenter,
                    to = FlightAnchor.PlayerSeat(bot.id),
                    startFaceUp = true,
                    endFaceUp = false,
                    durationMs = scaledFlightMs(540),
                    arcHeightDp = 54f,
                    calloutLabel = "${bot.name} kept $beatenDesc!",
                    accentSuit = previousCombo.declaredValue,
                    playFlipMidway = true
                )

                var hand = bot.hand
                for ((card, slot) in decision.insertions) {
                    hand = JungoRulesEngine.insertCard(hand, card, slot)
                    soundEngine.play(CardSoundEffect.CARD_INSERT, volume = 0.65f)
                    delay(scaledDelayMs(110L))
                }
                _uiState.update { s ->
                    val updatedPlayers = s.players.mapIndexed { idx, p ->
                        if (idx == botIndex) p.copy(hand = hand) else p
                    }
                    s.copy(
                        players = updatedPlayers,
                        lastActionByPlayer = s.lastActionByPlayer + (bot.id to "Kept $beatenDesc"),
                        avatarMoods = computeBaseMoods(updatedPlayers, bot.id, s.tableCombo?.ownerId)
                    )
                }
            }
        }
    }

    private fun triggerVisualBurst(label: String, isJungo: Boolean, accentSuit: Int, intensity: Int) {
        val id = ++eventIdCounter
        _uiState.update {
            it.copy(
                visualBurst = VisualBurstEvent(
                    id = id,
                    label = label,
                    isJungo = isJungo,
                    accentSuit = accentSuit,
                    intensity = intensity
                )
            )
        }
        burstClearJob?.cancel()
        burstClearJob = viewModelScope.launch {
            delay(scaledDelayMs(1600L))
            _uiState.update { s ->
                if (s.visualBurst?.id == id) s.copy(visualBurst = null) else s
            }
        }
    }
}
