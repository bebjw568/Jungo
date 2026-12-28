package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AchievementId
import com.example.game.AvatarMood
import com.example.game.CardBackStyle
import com.example.game.PlayerProfile
import com.example.game.PlayerStats
import com.example.game.TabletopTheme
import com.example.ui.cards.JungoCardBack
import com.example.ui.components.MonkeyAvatar
import com.example.ui.theme.BananaGold
import com.example.ui.theme.CanopyBorder
import com.example.ui.theme.CanopySurface
import com.example.ui.theme.CanopySurfaceVariant
import com.example.ui.theme.CreamText
import com.example.ui.theme.ForestInk
import com.example.ui.theme.JungoCoral
import com.example.ui.theme.JungoMint
import com.example.ui.theme.MutedLeafText
import com.example.ui.theme.cardSuitColor

private enum class TrophyTab(val label: String) {
    STATS("Stats & Badges"),
    THEMES("Themes"),
    CARDS("Card Backs")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrophyAndStyleSheet(
    stats: PlayerStats,
    selectedTheme: TabletopTheme,
    selectedCardBack: CardBackStyle,
    onSelectTheme: (TabletopTheme) -> Unit,
    onSelectCardBack: (CardBackStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableStateOf(TrophyTab.STATS) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CanopySurface,
        contentColor = CreamText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row with Star balance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = BananaGold,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = stringResource(R.string.trophy_room_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = CreamText
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BananaGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, BananaGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = BananaGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${stats.starsEarned} Stars",
                                style = MaterialTheme.typography.labelLarge,
                                color = BananaGold
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_trophy_sheet")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.close_label),
                            tint = MutedLeafText
                        )
                    }
                }
            }

            // 3-Tab Switcher (full 48.dp touch targets!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrophyTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) BananaGold else CanopySurfaceVariant,
                        border = BorderStroke(1.dp, if (selected) BananaGold else CanopyBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { activeTab = tab }
                            .testTag("trophy_tab_${tab.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) ForestInk else CreamText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Scrollable Tab Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    TrophyTab.STATS -> StatsAndAchievementsTab(stats = stats)
                    TrophyTab.THEMES -> TabletopThemesTab(
                        starsEarned = stats.starsEarned,
                        selectedTheme = selectedTheme,
                        onSelectTheme = onSelectTheme
                    )
                    TrophyTab.CARDS -> CardBacksTab(
                        starsEarned = stats.starsEarned,
                        selectedCardBack = selectedCardBack,
                        onSelectCardBack = onSelectCardBack
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun StatsAndAchievementsTab(stats: PlayerStats) {
    val winRate = if (stats.roundsPlayed > 0) {
        ((stats.roundsWon * 100f) / stats.roundsPlayed).toInt()
    } else 0

    // 2x2 Career Stats Grid
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile(
                value = "${stats.matchesWon}",
                label = "Matches Won",
                accent = BananaGold,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = "${stats.roundsWon} ($winRate%)",
                label = "Rounds Won",
                accent = JungoMint,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile(
                value = "${stats.bestWinStreak}",
                label = "Best Streak",
                accent = JungoCoral,
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = "${stats.biggestComboCount}x · ${stats.totalJungoCalls} JUNGO!",
                label = "Top Set & Calls",
                accent = cardSuitColor(8),
                modifier = Modifier.weight(1f)
            )
        }
    }

    Spacer(Modifier.height(4.dp))
    Text(
        text = "Achievements (${stats.unlockedAchievements.size}/${AchievementId.entries.size})",
        style = MaterialTheme.typography.titleMedium,
        color = CreamText
    )

    AchievementId.entries.forEach { achievement ->
        val unlocked = achievement in stats.unlockedAchievements
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (unlocked) BananaGold.copy(alpha = 0.14f) else CanopySurfaceVariant,
            border = BorderStroke(
                width = if (unlocked) 1.5.dp else 1.dp,
                color = if (unlocked) BananaGold.copy(alpha = 0.8f) else CanopyBorder.copy(alpha = 0.6f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (unlocked) BananaGold else CanopySurface,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (unlocked) ForestInk else MutedLeafText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = achievement.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (unlocked) BananaGold else CreamText
                    )
                    Text(
                        text = achievement.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedLeafText
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (unlocked) JungoMint.copy(alpha = 0.2f) else CanopySurface,
                    border = BorderStroke(1.dp, if (unlocked) JungoMint else CanopyBorder)
                ) {
                    Text(
                        text = if (unlocked) "✓ +${achievement.starReward}★" else "+${achievement.starReward}★",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (unlocked) JungoMint else BananaGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CanopySurfaceVariant,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedLeafText
            )
        }
    }
}

@Composable
private fun TabletopThemesTab(
    starsEarned: Int,
    selectedTheme: TabletopTheme,
    onSelectTheme: (TabletopTheme) -> Unit
) {
    Text(
        text = "Earn Stars from wins & achievements to unlock jungle tabletops!",
        style = MaterialTheme.typography.bodySmall,
        color = MutedLeafText
    )

    TabletopTheme.entries.forEach { theme ->
        val unlocked = starsEarned >= theme.requiredStars
        val equipped = theme == selectedTheme
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (equipped) theme.accentColor.copy(alpha = 0.16f) else CanopySurfaceVariant,
            border = BorderStroke(
                width = if (equipped) 2.dp else 1.dp,
                color = when {
                    equipped -> BananaGold
                    unlocked -> CanopyBorder
                    else -> CanopyBorder.copy(alpha = 0.45f)
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(enabled = unlocked) { onSelectTheme(theme) }
                .testTag("theme_option_${theme.name.lowercase()}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live gradient swatch preview
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(theme.centerColor, theme.midColor, theme.deepColor)
                            )
                        )
                        .border(1.5.dp, theme.accentColor, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Default.Palette else Icons.Default.Lock,
                        contentDescription = null,
                        tint = theme.fireflyColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = theme.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (equipped) BananaGold else CreamText
                    )
                    Text(
                        text = theme.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedLeafText
                    )
                    if (!unlocked) {
                        val progress = (starsEarned.toFloat() / theme.requiredStars.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { progress },
                                color = BananaGold,
                                trackColor = CanopySurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Text(
                                text = "$starsEarned/${theme.requiredStars}★",
                                style = MaterialTheme.typography.labelSmall,
                                color = BananaGold
                            )
                        }
                    }
                }

                if (equipped) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Equipped",
                        tint = BananaGold,
                        modifier = Modifier.size(26.dp)
                    )
                } else if (unlocked) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CanopySurface,
                        border = BorderStroke(1.dp, JungoMint)
                    ) {
                        Text(
                            text = "Equip",
                            style = MaterialTheme.typography.labelMedium,
                            color = JungoMint,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardBacksTab(
    starsEarned: Int,
    selectedCardBack: CardBackStyle,
    onSelectCardBack: (CardBackStyle) -> Unit
) {
    Text(
        text = "Customize the Jungo Draw Pile & opponent card backs across the tabletop!",
        style = MaterialTheme.typography.bodySmall,
        color = MutedLeafText
    )

    CardBackStyle.entries.forEach { style ->
        val unlocked = starsEarned >= style.requiredStars
        val equipped = style == selectedCardBack
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (equipped) BananaGold.copy(alpha = 0.14f) else CanopySurfaceVariant,
            border = BorderStroke(
                width = if (equipped) 2.dp else 1.dp,
                color = if (equipped) BananaGold else CanopyBorder.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(enabled = unlocked) { onSelectCardBack(style) }
                .testTag("card_back_option_${style.name.lowercase()}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                JungoCardBack(
                    cardBackStyle = style,
                    elevation = 4.dp,
                    modifier = Modifier.width(44.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = style.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (equipped) BananaGold else CreamText
                    )
                    Text(
                        text = style.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedLeafText
                    )
                    if (!unlocked) {
                        val progress = (starsEarned.toFloat() / style.requiredStars.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { progress },
                                color = BananaGold,
                                trackColor = CanopySurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Text(
                                text = "$starsEarned/${style.requiredStars}★",
                                style = MaterialTheme.typography.labelSmall,
                                color = BananaGold
                            )
                        }
                    }
                }

                if (equipped) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Equipped",
                        tint = BananaGold,
                        modifier = Modifier.size(26.dp)
                    )
                } else if (unlocked) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CanopySurface,
                        border = BorderStroke(1.dp, JungoMint)
                    ) {
                        Text(
                            text = "Equip",
                            style = MaterialTheme.typography.labelMedium,
                            color = JungoMint,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = MutedLeafText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerProfileSheet(
    profile: PlayerProfile,
    onSaveProfile: (PlayerProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var playerName by remember(profile) { mutableStateOf(profile.playerName) }
    var selectedSuit by remember(profile) { mutableIntStateOf(profile.avatarSuit) }
    var selectedStyle by remember(profile) { mutableIntStateOf(profile.avatarStyleIndex) }
    var passNames by remember(profile) { mutableStateOf(profile.passAndPlayNames) }

    val accessoryLabels = listOf("Crown", "Hibiscus", "Punk", "Visor", "Knot")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CanopySurface,
        contentColor = CreamText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.profile_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = CreamText
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_profile_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.close_label),
                        tint = MutedLeafText
                    )
                }
            }

            // Live Avatar Preview + Name Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MonkeyAvatar(
                    accentSuit = selectedSuit,
                    seatStyleIndex = selectedStyle,
                    mood = AvatarMood.CELEBRATING,
                    isActiveTurn = true,
                    size = 64.dp
                )
                OutlinedTextField(
                    value = playerName,
                    onValueChange = { if (it.length <= 14) playerName = it },
                    label = { Text("Your Display Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BananaGold,
                        unfocusedBorderColor = CanopyBorder,
                        focusedLabelColor = BananaGold,
                        unfocusedLabelColor = MutedLeafText,
                        focusedTextColor = CreamText,
                        unfocusedTextColor = CreamText
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_name_input")
                )
            }

            // Monkey Accessory Style Picker (5 options, 48.dp touch targets)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mascot Style",
                    style = MaterialTheme.typography.titleSmall,
                    color = CreamText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    accessoryLabels.forEachIndexed { idx, label ->
                        val active = selectedStyle == idx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) BananaGold.copy(alpha = 0.22f) else CanopySurfaceVariant,
                            border = BorderStroke(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) BananaGold else CanopyBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedStyle = idx }
                                .testTag("mascot_style_$idx")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(4.dp)
                            ) {
                                MonkeyAvatar(
                                    accentSuit = selectedSuit,
                                    seatStyleIndex = idx,
                                    mood = AvatarMood.IDLE,
                                    isActiveTurn = false,
                                    size = 30.dp
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = if (active) BananaGold else MutedLeafText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Suit Color Tint Picker (1..8, full 48.dp touch targets!)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Mascot Suit Color",
                    style = MaterialTheme.typography.titleSmall,
                    color = CreamText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    (1..8).forEach { suit ->
                        val color = cardSuitColor(suit)
                        val active = selectedSuit == suit
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedSuit = suit }
                                .testTag("mascot_suit_$suit"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (active) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) CreamText else CanopyBorder,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected suit $suit",
                                        tint = ForestInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pass & Play Custom Seat Names
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pass & Play Names",
                    style = MaterialTheme.typography.titleSmall,
                    color = CreamText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    passNames.take(3).forEachIndexed { idx, nameVal ->
                        OutlinedTextField(
                            value = nameVal,
                            onValueChange = { updated ->
                                if (updated.length <= 12) {
                                    passNames = passNames.toMutableList().also { it[idx] = updated }
                                }
                            },
                            label = { Text("P${idx + 1}") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JungoMint,
                                unfocusedBorderColor = CanopyBorder,
                                focusedTextColor = CreamText,
                                unfocusedTextColor = CreamText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    passNames.drop(3).forEachIndexed { offset, nameVal ->
                        val idx = offset + 3
                        OutlinedTextField(
                            value = nameVal,
                            onValueChange = { updated ->
                                if (updated.length <= 12) {
                                    passNames = passNames.toMutableList().also { it[idx] = updated }
                                }
                            },
                            label = { Text("P${idx + 1}") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = JungoMint,
                                unfocusedBorderColor = CanopyBorder,
                                focusedTextColor = CreamText,
                                unfocusedTextColor = CreamText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSaveProfile(
                        PlayerProfile(
                            playerName = playerName,
                            avatarSuit = selectedSuit,
                            avatarStyleIndex = selectedStyle,
                            passAndPlayNames = passNames
                        )
                    )
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BananaGold,
                    contentColor = ForestInk
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_profile_button")
            ) {
                Icon(Icons.Default.Style, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Save Profile & Mascot",
                    style = MaterialTheme.typography.titleMedium,
                    color = ForestInk
                )
            }
        }
    }
}
