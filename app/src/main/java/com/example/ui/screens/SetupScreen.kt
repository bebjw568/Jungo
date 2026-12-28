package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AvatarMood
import com.example.game.BotDifficulty
import com.example.game.CardValue
import com.example.game.GameMode
import com.example.game.GameSpeed
import com.example.game.JungoCard
import com.example.game.JungoRulesEngine
import com.example.game.JungoUiState
import com.example.game.MatchFormat
import com.example.game.TabletopTheme
import com.example.ui.cards.JungoCardFace
import com.example.ui.components.MonkeyAvatar
import com.example.ui.theme.BananaGold
import com.example.ui.theme.CanopyBorder
import com.example.ui.theme.CanopyCenter
import com.example.ui.theme.CanopyDeep
import com.example.ui.theme.CanopyMid
import com.example.ui.theme.CanopySurface
import com.example.ui.theme.CanopySurfaceVariant
import com.example.ui.theme.CreamText
import com.example.ui.theme.ForestInk
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.JungoMint
import com.example.ui.theme.MutedLeafText
import com.example.ui.theme.SageOlive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SetupScreen(
    uiState: JungoUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectPlayerCount: (Int) -> Unit,
    onSelectMatchFormat: (MatchFormat) -> Unit,
    onSelectBotDifficulty: (BotDifficulty) -> Unit,
    onSelectGameSpeed: (GameSpeed) -> Unit,
    onStartGame: () -> Unit,
    onStartTutorial: () -> Unit,
    onOpenTrophies: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenRules: () -> Unit,
    onReplayIntro: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleHaptics: () -> Unit
) {
    val showcaseCards = remember {
        listOf(
            JungoCard(901, CardValue.Single(1)),
            JungoCard(902, CardValue.Single(4)),
            JungoCard(903, CardValue.Double(5, 6)),
            JungoCard(904, CardValue.Single(7)),
            JungoCard(905, CardValue.Single(8))
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "hero_cards_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )

    val theme = uiState.selectedTheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(theme.centerColor, theme.midColor, theme.deepColor),
                    radius = 1200f
                )
            )
    ) {
        JungleBackdropCanvas(
            spotlightTarget = null,
            theme = theme,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top controls row (Replay Intro on left · Music, Card SFX, Haptics on right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Player Mascot & Profile Pill (48.dp touch target)
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenProfile)
                            .testTag("lobby_profile_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CanopySurface.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, CanopyBorder.copy(alpha = 0.8f))
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MonkeyAvatar(
                                    accentSuit = uiState.profile.avatarSuit,
                                    seatStyleIndex = uiState.profile.avatarStyleIndex,
                                    mood = AvatarMood.IDLE,
                                    isActiveTurn = false,
                                    size = 28.dp
                                )
                                Text(
                                    text = uiState.profile.playerName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CreamText,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Trophy Room & Unlockable Styles Pill (48.dp touch target)
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenTrophies)
                            .testTag("lobby_trophies_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = BananaGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, BananaGold.copy(alpha = 0.75f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = stringResource(R.string.trophy_room_title),
                                    tint = BananaGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${uiState.stats.starsEarned}★",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BananaGold
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = CanopySurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, CanopyBorder.copy(alpha = 0.6f))
                    ) {
                        IconButton(
                            onClick = onReplayIntro,
                            modifier = Modifier.testTag("lobby_replay_intro")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircleOutline,
                                contentDescription = stringResource(R.string.replay_intro),
                                tint = SageOlive
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = CanopySurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, CanopyBorder.copy(alpha = 0.6f))
                    ) {
                        IconButton(
                            onClick = onToggleMusic,
                            modifier = Modifier.testTag("lobby_music_toggle")
                        ) {
                            Icon(
                                imageVector = if (uiState.musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                                contentDescription = stringResource(
                                    if (uiState.musicEnabled) R.string.music_on else R.string.music_off
                                ),
                                tint = if (uiState.musicEnabled) JungoMint else MutedLeafText.copy(alpha = 0.55f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = CanopySurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, CanopyBorder.copy(alpha = 0.6f))
                    ) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier.testTag("lobby_sound_toggle")
                        ) {
                            Icon(
                                imageVector = if (uiState.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = stringResource(
                                    if (uiState.soundEnabled) R.string.sound_on else R.string.sound_off
                                ),
                                tint = if (uiState.soundEnabled) BananaGold else MutedLeafText.copy(alpha = 0.55f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = CanopySurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, CanopyBorder.copy(alpha = 0.6f))
                    ) {
                        IconButton(
                            onClick = onToggleHaptics,
                            modifier = Modifier.testTag("lobby_haptics_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = stringResource(
                                    if (uiState.hapticsEnabled) R.string.haptics_on else R.string.haptics_off
                                ),
                                tint = if (uiState.hapticsEnabled) SageOlive else MutedLeafText.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Hero fanned showcase of authentic Jungo cards (featuring foil 5/6 Double card!)
            Box(
                modifier = Modifier
                    .height(142.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                showcaseCards.forEachIndexed { idx, card ->
                    val centerIdx = 2
                    val delta = idx - centerIdx
                    val angle = delta * 11f
                    val xShift = (delta * 42).dp
                    val yArc = (kotlin.math.abs(delta) * kotlin.math.abs(delta) * 5).dp
                    val breathe = if (idx % 2 == 0) floatOffset else -floatOffset

                    JungoCardFace(
                        card = card,
                        elevation = (6 + (3 - kotlin.math.abs(delta)) * 2).dp,
                        compactCornerText = true,
                        modifier = Modifier
                            .width(80.dp)
                            .offset(x = xShift, y = yArc + breathe.dp)
                            .rotate(angle)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "JUNGO",
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 46.sp,
                letterSpacing = 4.sp,
                color = CreamText
            )
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedLeafText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Match Configuration Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(24.dp),
                color = CanopySurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, CanopyBorder.copy(alpha = 0.7f)),
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Game Mode Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ModeChip(
                            label = stringResource(R.string.mode_solo_ai),
                            icon = Icons.Default.SmartToy,
                            selected = uiState.config.mode == GameMode.SOLO_AI,
                            onClick = { onSelectMode(GameMode.SOLO_AI) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_solo_button")
                        )
                        ModeChip(
                            label = stringResource(R.string.mode_pass_and_play),
                            icon = Icons.Default.Groups,
                            selected = uiState.config.mode == GameMode.PASS_AND_PLAY,
                            onClick = { onSelectMode(GameMode.PASS_AND_PLAY) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_pass_button")
                        )
                    }

                    // Player Count (2-5) with official deal hint
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.players_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = CreamText
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SageOlive.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, SageOlive.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.cards_dealt_hint,
                                        JungoRulesEngine.cardsPerPlayer(uiState.config.playerCount)
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BananaGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (2..5).forEach { count ->
                                val selected = uiState.config.playerCount == count
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) BananaGold else CanopySurfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) BananaGold else CanopyBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectPlayerCount(count) }
                                        .testTag("player_count_$count")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) ForestInk else CreamText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Match Format (First to 2 Rounds / Quick Round)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.match_format_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = CreamText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SelectablePill(
                                text = stringResource(R.string.format_first_to_two),
                                selected = uiState.config.matchFormat == MatchFormat.FIRST_TO_TWO,
                                onClick = { onSelectMatchFormat(MatchFormat.FIRST_TO_TWO) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("format_first_to_two")
                            )
                            SelectablePill(
                                text = stringResource(R.string.format_quick_round),
                                selected = uiState.config.matchFormat == MatchFormat.QUICK_ROUND,
                                onClick = { onSelectMatchFormat(MatchFormat.QUICK_ROUND) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("format_quick_round")
                            )
                        }
                    }

                    // Bot Difficulty & Turn Pace
                    AnimatedVisibility(visible = uiState.config.mode == GameMode.SOLO_AI) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.bot_difficulty_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreamText
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SelectablePill(
                                        text = stringResource(R.string.bot_casual),
                                        selected = uiState.config.botDifficulty == BotDifficulty.CASUAL,
                                        onClick = { onSelectBotDifficulty(BotDifficulty.CASUAL) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("bot_casual_button")
                                    )
                                    SelectablePill(
                                        text = stringResource(R.string.bot_clever),
                                        selected = uiState.config.botDifficulty == BotDifficulty.CLEVER,
                                        onClick = { onSelectBotDifficulty(BotDifficulty.CLEVER) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("bot_clever_button")
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.game_speed_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CreamText
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GameSpeed.entries.forEach { speed ->
                                        SelectablePill(
                                            text = speed.label,
                                            selected = uiState.config.gameSpeed == speed,
                                            onClick = { onSelectGameSpeed(speed) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("speed_${speed.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Deal Cards CTA
            Button(
                onClick = onStartGame,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BananaGold,
                    contentColor = ForestInk
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .height(58.dp)
                    .testTag("start_game_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.start_game),
                    style = MaterialTheme.typography.titleLarge,
                    color = ForestInk
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary Interactive Tutorial + Rules Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onStartTutorial,
                    border = BorderStroke(1.5.dp, JungoMint.copy(alpha = 0.85f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CanopySurface.copy(alpha = 0.72f),
                        contentColor = JungoMint
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("lobby_tutorial_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = JungoMint
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.play_tutorial),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onOpenRules,
                    border = BorderStroke(1.dp, SageOlive.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CreamText),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("lobby_rules_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = SageOlive
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.rules_short),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) JungoMint else CanopySurfaceVariant,
        border = BorderStroke(1.5.dp, if (selected) JungoMint else CanopyBorder),
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ForestInk else MutedLeafText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) ForestInk else CreamText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SelectablePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) BananaGold.copy(alpha = 0.2f) else CanopySurfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) BananaGold else CanopyBorder
        ),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) BananaGold else CreamText,
                maxLines = 1
            )
        }
    }
}

/**
 * Living sun-dappled jungle canopy backdrop:
 * - Gently swaying botanical palm fronds in the corners
 * - Soft drifting golden fireflies/pollen motes
 * - Optional directional warm spotlight pool tracking the active player's turn!
 */
@Composable
fun JungleBackdropCanvas(
    spotlightTarget: Offset? = null,
    theme: TabletopTheme = TabletopTheme.DEEP_CANOPY,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "living_canopy")
    val swayDeg by transition.animateFloat(
        initialValue = -2.8f,
        targetValue = 2.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "leaf_sway"
    )
    val driftPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "firefly_drift"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val leafColor = theme.leafColor.copy(alpha = 0.42f)
        val leafSecondary = theme.leafSecondary.copy(alpha = 0.50f)

        // Directional warm canopy lantern spotlight tracking active turn seat
        val poolCenter = spotlightTarget ?: Offset(w * 0.5f, h * 0.44f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    theme.fireflyColor.copy(alpha = if (spotlightTarget != null) 0.14f else 0.08f),
                    theme.leafColor.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = poolCenter,
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = poolCenter
        )

        // Swaying top-left tropical monstera/palm frond
        withTransform({
            rotate(degrees = swayDeg, pivot = Offset(0f, 0f))
        }) {
            val topLeftLeaf = Path().apply {
                moveTo(0f, 0f)
                quadraticTo(w * 0.40f, h * 0.04f, w * 0.44f, h * 0.22f)
                quadraticTo(w * 0.16f, h * 0.20f, 0f, h * 0.34f)
                close()
            }
            drawPath(topLeftLeaf, leafColor)

            val topLeftSmall = Path().apply {
                moveTo(0f, h * 0.08f)
                quadraticTo(w * 0.24f, h * 0.18f, w * 0.20f, h * 0.36f)
                quadraticTo(w * 0.06f, h * 0.28f, 0f, h * 0.38f)
                close()
            }
            drawPath(topLeftSmall, leafSecondary)
        }

        // Swaying bottom-right tropical frond
        withTransform({
            rotate(degrees = -swayDeg * 0.9f, pivot = Offset(w, h))
        }) {
            val bottomRightLeaf = Path().apply {
                moveTo(w, h)
                quadraticTo(w * 0.58f, h * 0.94f, w * 0.54f, h * 0.74f)
                quadraticTo(w * 0.84f, h * 0.77f, w, h * 0.62f)
                close()
            }
            drawPath(bottomRightLeaf, leafColor)
        }

        // Gentle drifting themed fireflies / glowing lantern motes
        val fireflies = listOf(
            Triple(0.18f, 0.26f, 0.0f),
            Triple(0.82f, 0.22f, 1.3f),
            Triple(0.12f, 0.58f, 2.4f),
            Triple(0.88f, 0.54f, 3.7f),
            Triple(0.32f, 0.72f, 4.8f),
            Triple(0.74f, 0.78f, 5.5f)
        )
        for ((fx, fy, offset) in fireflies) {
            val t = driftPhase + offset
            val px = w * fx + cos(t.toDouble()).toFloat() * 18f
            val py = h * fy + sin((t * 0.8f).toDouble()).toFloat() * 14f
            val glowAlpha = (0.14f + 0.18f * ((sin((t * 1.5f).toDouble()).toFloat() + 1f) * 0.5f))
            drawCircle(
                color = theme.fireflyColor.copy(alpha = glowAlpha * 0.45f),
                radius = 10f,
                center = Offset(px, py)
            )
            drawCircle(
                color = theme.fireflyColor.copy(alpha = glowAlpha),
                radius = 3.2f,
                center = Offset(px, py)
            )
        }
    }
}
