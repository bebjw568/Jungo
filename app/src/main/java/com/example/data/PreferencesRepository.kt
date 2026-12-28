package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.AchievementId
import com.example.game.BotDifficulty
import com.example.game.CardBackStyle
import com.example.game.GameConfig
import com.example.game.GameMode
import com.example.game.GameSpeed
import com.example.game.MatchFormat
import com.example.game.PlayerProfile
import com.example.game.PlayerStats
import com.example.game.TabletopTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jungoDataStore: DataStore<Preferences> by preferencesDataStore(name = "jungo_prefs")

data class JungoPreferences(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val config: GameConfig = GameConfig(),
    val profile: PlayerProfile = PlayerProfile(),
    val stats: PlayerStats = PlayerStats(),
    val selectedTheme: TabletopTheme = TabletopTheme.DEEP_CANOPY,
    val selectedCardBack: CardBackStyle = CardBackStyle.CLASSIC_SAGE
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val PLAYER_COUNT = intPreferencesKey("player_count")
        val GAME_MODE = stringPreferencesKey("game_mode")
        val MATCH_FORMAT = stringPreferencesKey("match_format")
        val BOT_DIFFICULTY = stringPreferencesKey("bot_difficulty")
        val GAME_SPEED = stringPreferencesKey("game_speed")

        // Profile & Customization
        val PLAYER_NAME = stringPreferencesKey("player_name")
        val AVATAR_SUIT = intPreferencesKey("avatar_suit")
        val AVATAR_STYLE = intPreferencesKey("avatar_style")
        val PASS_NAMES = stringPreferencesKey("pass_names_csv")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val SELECTED_CARD_BACK = stringPreferencesKey("selected_card_back")

        // Stats & Progression
        val ROUNDS_PLAYED = intPreferencesKey("rounds_played")
        val ROUNDS_WON = intPreferencesKey("rounds_won")
        val MATCHES_WON = intPreferencesKey("matches_won")
        val CURRENT_STREAK = intPreferencesKey("current_streak")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val BIGGEST_COMBO = intPreferencesKey("biggest_combo")
        val TOTAL_JUNGO_CALLS = intPreferencesKey("total_jungo_calls")
        val STARS_EARNED = intPreferencesKey("stars_earned")
        val ACHIEVEMENTS = stringSetPreferencesKey("unlocked_achievements")
    }

    val preferencesFlow: Flow<JungoPreferences> = context.jungoDataStore.data.map { prefs ->
        val mode = prefs[Keys.GAME_MODE]?.let { runCatching { GameMode.valueOf(it) }.getOrNull() }
            ?: GameMode.SOLO_AI
        val format = prefs[Keys.MATCH_FORMAT]?.let { runCatching { MatchFormat.valueOf(it) }.getOrNull() }
            ?: MatchFormat.FIRST_TO_TWO
        val difficulty = prefs[Keys.BOT_DIFFICULTY]?.let { runCatching { BotDifficulty.valueOf(it) }.getOrNull() }
            ?: BotDifficulty.CLEVER
        val speed = prefs[Keys.GAME_SPEED]?.let { runCatching { GameSpeed.valueOf(it) }.getOrNull() }
            ?: GameSpeed.NORMAL
        val count = (prefs[Keys.PLAYER_COUNT] ?: 3).coerceIn(2, 5)

        val theme = prefs[Keys.SELECTED_THEME]?.let { runCatching { TabletopTheme.valueOf(it) }.getOrNull() }
            ?: TabletopTheme.DEEP_CANOPY
        val cardBack = prefs[Keys.SELECTED_CARD_BACK]?.let { runCatching { CardBackStyle.valueOf(it) }.getOrNull() }
            ?: CardBackStyle.CLASSIC_SAGE

        val defaultPassNames = listOf("Player 1", "Player 2", "Player 3", "Player 4", "Player 5")
        val parsedPassNames = prefs[Keys.PASS_NAMES]
            ?.split("|")
            ?.mapIndexed { idx, s -> s.ifBlank { defaultPassNames[idx] } }
            ?.take(5)
            ?.let { list ->
                if (list.size == 5) list else defaultPassNames
            } ?: defaultPassNames

        val achievements = prefs[Keys.ACHIEVEMENTS].orEmpty()
            .mapNotNull { name -> runCatching { AchievementId.valueOf(name) }.getOrNull() }
            .toSet()

        JungoPreferences(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            config = GameConfig(
                mode = mode,
                playerCount = count,
                matchFormat = format,
                botDifficulty = difficulty,
                gameSpeed = speed
            ),
            profile = PlayerProfile(
                playerName = (prefs[Keys.PLAYER_NAME] ?: "You").ifBlank { "You" },
                avatarSuit = (prefs[Keys.AVATAR_SUIT] ?: 5).coerceIn(1, 8),
                avatarStyleIndex = (prefs[Keys.AVATAR_STYLE] ?: 0).coerceIn(0, 4),
                passAndPlayNames = parsedPassNames
            ),
            stats = PlayerStats(
                roundsPlayed = prefs[Keys.ROUNDS_PLAYED] ?: 0,
                roundsWon = prefs[Keys.ROUNDS_WON] ?: 0,
                matchesWon = prefs[Keys.MATCHES_WON] ?: 0,
                currentWinStreak = prefs[Keys.CURRENT_STREAK] ?: 0,
                bestWinStreak = prefs[Keys.BEST_STREAK] ?: 0,
                biggestComboCount = prefs[Keys.BIGGEST_COMBO] ?: 0,
                totalJungoCalls = prefs[Keys.TOTAL_JUNGO_CALLS] ?: 0,
                starsEarned = prefs[Keys.STARS_EARNED] ?: 0,
                unlockedAchievements = achievements
            ),
            selectedTheme = theme,
            selectedCardBack = cardBack
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.jungoDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.jungoDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.jungoDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun saveConfig(config: GameConfig) {
        context.jungoDataStore.edit {
            it[Keys.PLAYER_COUNT] = config.playerCount
            it[Keys.GAME_MODE] = config.mode.name
            it[Keys.MATCH_FORMAT] = config.matchFormat.name
            it[Keys.BOT_DIFFICULTY] = config.botDifficulty.name
            it[Keys.GAME_SPEED] = config.gameSpeed.name
        }
    }

    suspend fun saveProfile(profile: PlayerProfile) {
        context.jungoDataStore.edit {
            it[Keys.PLAYER_NAME] = profile.playerName.trim().ifBlank { "You" }
            it[Keys.AVATAR_SUIT] = profile.avatarSuit
            it[Keys.AVATAR_STYLE] = profile.avatarStyleIndex
            it[Keys.PASS_NAMES] = profile.passAndPlayNames.joinToString("|") { name -> name.replace("|", "") }
        }
    }

    suspend fun saveTheme(theme: TabletopTheme) {
        context.jungoDataStore.edit { it[Keys.SELECTED_THEME] = theme.name }
    }

    suspend fun saveCardBack(cardBack: CardBackStyle) {
        context.jungoDataStore.edit { it[Keys.SELECTED_CARD_BACK] = cardBack.name }
    }

    suspend fun saveStats(stats: PlayerStats) {
        context.jungoDataStore.edit {
            it[Keys.ROUNDS_PLAYED] = stats.roundsPlayed
            it[Keys.ROUNDS_WON] = stats.roundsWon
            it[Keys.MATCHES_WON] = stats.matchesWon
            it[Keys.CURRENT_STREAK] = stats.currentWinStreak
            it[Keys.BEST_STREAK] = stats.bestWinStreak
            it[Keys.BIGGEST_COMBO] = stats.biggestComboCount
            it[Keys.TOTAL_JUNGO_CALLS] = stats.totalJungoCalls
            it[Keys.STARS_EARNED] = stats.starsEarned
            it[Keys.ACHIEVEMENTS] = stats.unlockedAchievements.map { a -> a.name }.toSet()
        }
    }
}
