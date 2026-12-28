package com.example.game

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class BotPersonality(
    val displayTitle: String,
    val tagline: String,
    val playQuips: List<String>,
    val takeQuips: List<String>,
    val discardQuips: List<String>,
    val jungoQuips: List<String>
) {
    COLLECTOR(
        displayTitle = "The Collector",
        tagline = "Hoards beaten cards to build huge combos",
        playQuips = listOf("Watch this set!", "Been saving these!", "Boom! Big hand energy!"),
        takeQuips = listOf("Ooh, I'll take those!", "Mine now!", "Building a monster set..."),
        discardQuips = listOf("Nah, pass on those.", "Don't need 'em."),
        jungoQuips = listOf("JUNGO! Lucky draw!", "Collector's jackpot!")
    ),
    SPEEDSTER(
        displayTitle = "The Speedster",
        tagline = "Sheds cards fast & races to zero",
        playQuips = listOf("Zooming right past!", "Outta my hand!", "Too fast for you!"),
        takeQuips = listOf("Quick grab!", "Just one combo boost!"),
        discardQuips = listOf("No time to hoard!", "Toss 'em! Gotta go fast!"),
        jungoQuips = listOf("Turbo JUNGO!", "Speed-run JUNGO!")
    ),
    GAMBLER(
        displayTitle = "The Gambler",
        tagline = "Loves pulling surprise JUNGO! steals",
        playQuips = listOf("Raising the stakes!", "Beat that if you dare!", "Feeling bold!"),
        takeQuips = listOf("I like these odds!", "Sweet pickup!"),
        discardQuips = listOf("Folding those.", "Not worth the risk."),
        jungoQuips = listOf("JUNGO! Called it!", "Top-deck magic!")
    ),
    TRICKSTER(
        displayTitle = "The Trickster",
        tagline = "Saves Double cards for cheeky ambushes",
        playQuips = listOf("Bet you didn't expect that!", "Sneaky combo!", "Hehehe..."),
        takeQuips = listOf("This'll be fun later!", "Yoink!"),
        discardQuips = listOf("Bye-bye cards!", "Keep 'em moving."),
        jungoQuips = listOf("Surprise JUNGO!", "Tricky top-deck!")
    )
}

@Immutable
enum class TabletopTheme(
    val title: String,
    val subtitle: String,
    val requiredStars: Int,
    val centerColor: Color,
    val midColor: Color,
    val deepColor: Color,
    val leafColor: Color,
    val leafSecondary: Color,
    val fireflyColor: Color,
    val accentColor: Color
) {
    DEEP_CANOPY(
        title = "Deep Canopy",
        subtitle = "Lush emerald jungle felt & golden fireflies",
        requiredStars = 0,
        centerColor = Color(0xFF1D3B2C),
        midColor = Color(0xFF142A1F),
        deepColor = Color(0xFF0A1610),
        leafColor = Color(0xFF234836),
        leafSecondary = Color(0xFF1A3A2B),
        fireflyColor = Color(0xFFF6C945),
        accentColor = Color(0xFF57BDA8)
    ),
    SUNSET_TIKI(
        title = "Sunset Tiki Beach",
        subtitle = "Warm coral-amber twilight & glowing lanterns",
        requiredStars = 3,
        centerColor = Color(0xFF3E242E),
        midColor = Color(0xFF291822),
        deepColor = Color(0xFF160D15),
        leafColor = Color(0xFF552A36),
        leafSecondary = Color(0xFF3B1D29),
        fireflyColor = Color(0xFFFFA552),
        accentColor = Color(0xFFE45340)
    ),
    MOONLIT_TEMPLE(
        title = "Moonlit Temple",
        subtitle = "Mystical indigo ruins & silver-mint glow",
        requiredStars = 6,
        centerColor = Color(0xFF1C2744),
        midColor = Color(0xFF131B31),
        deepColor = Color(0xFF0A0E1C),
        leafColor = Color(0xFF26365C),
        leafSecondary = Color(0xFF1A2542),
        fireflyColor = Color(0xFF7BE8D6),
        accentColor = Color(0xFF3E86DC)
    ),
    GOLDEN_BAMBOO(
        title = "Golden Bamboo",
        subtitle = "Warm teak sanctuary & sunlit bamboo motes",
        requiredStars = 10,
        centerColor = Color(0xFF3A311A),
        midColor = Color(0xFF282111),
        deepColor = Color(0xFF171209),
        leafColor = Color(0xFF4F4423),
        leafSecondary = Color(0xFF383017),
        fireflyColor = Color(0xFFFFD863),
        accentColor = Color(0xFFC6D258)
    )
}

@Immutable
enum class CardBackStyle(
    val title: String,
    val subtitle: String,
    val requiredStars: Int,
    val frameColor: Color,
    val frameDarkColor: Color,
    val innerGlowColor: Color,
    val monkeyColor: Color
) {
    CLASSIC_SAGE(
        title = "Classic Sage",
        subtitle = "Authentic Happy Camper olive jungle frame",
        requiredStars = 0,
        frameColor = Color(0xFF9AA879),
        frameDarkColor = Color(0xFF6B7B4E),
        innerGlowColor = Color(0xFF1E3A2B),
        monkeyColor = Color(0xFFE45340)
    ),
    ROYAL_GOLD(
        title = "Royal Banana Gold",
        subtitle = "Gleaming gold trim & regal emerald crest",
        requiredStars = 4,
        frameColor = Color(0xFFE4A63B),
        frameDarkColor = Color(0xFF9F6D19),
        innerGlowColor = Color(0xFF2E2614),
        monkeyColor = Color(0xFFF6C945)
    ),
    VOLCANIC_CORAL(
        title = "Volcanic Coral",
        subtitle = "Vibrant coral-crimson tropical weave",
        requiredStars = 7,
        frameColor = Color(0xFFE45340),
        frameDarkColor = Color(0xFF962D20),
        innerGlowColor = Color(0xFF36191D),
        monkeyColor = Color(0xFFFF9F43)
    ),
    MIDNIGHT_STAR(
        title = "Midnight Starlight",
        subtitle = "Deep starry indigo & luminous mint emblem",
        requiredStars = 11,
        frameColor = Color(0xFF5A56C4),
        frameDarkColor = Color(0xFF353282),
        innerGlowColor = Color(0xFF18223D),
        monkeyColor = Color(0xFF57BDA8)
    )
}

enum class AchievementId(
    val title: String,
    val description: String,
    val starReward: Int
) {
    JUNGLE_GRADUATE(
        title = "Jungle Graduate",
        description = "Complete the Interactive Tutorial",
        starReward = 3
    ),
    FIRST_VICTORY(
        title = "First Victory",
        description = "Win your first round of Jungo",
        starReward = 2
    ),
    MATCH_CHAMPION(
        title = "Match Champion",
        description = "Win a First-to-2-Rounds match",
        starReward = 3
    ),
    LAW_OF_THE_JUNGO(
        title = "Law of the Jungo",
        description = "Draw a card and immediately call JUNGO!",
        starReward = 2
    ),
    JUNGLE_SLAM(
        title = "Jungle Slam",
        description = "Play a combination of 3 or more cards",
        starReward = 2
    ),
    BANANA_BARON(
        title = "Banana Baron",
        description = "Slam a massive 4+ card combination",
        starReward = 3
    ),
    DOUBLE_TROUBLE(
        title = "Double Trouble",
        description = "Win a round by playing a Double card",
        starReward = 2
    ),
    CLEAN_SWEEP(
        title = "Clean Sweep",
        description = "Win a First-to-2 match 2–0 without dropping a round",
        starReward = 3
    )
}

@Immutable
data class PlayerProfile(
    val playerName: String = "You",
    val avatarSuit: Int = 5,
    val avatarStyleIndex: Int = 0,
    val passAndPlayNames: List<String> = listOf("Player 1", "Player 2", "Player 3", "Player 4", "Player 5")
)

@Immutable
data class PlayerStats(
    val roundsPlayed: Int = 0,
    val roundsWon: Int = 0,
    val matchesWon: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val biggestComboCount: Int = 0,
    val totalJungoCalls: Int = 0,
    val starsEarned: Int = 0,
    val unlockedAchievements: Set<AchievementId> = emptySet()
)

@Immutable
data class AchievementToast(
    val id: Long,
    val achievement: AchievementId
)

enum class TutorialStep(
    val stepNumber: Int,
    val totalSteps: Int,
    val title: String,
    val coachingTip: String
) {
    PLAY_HIGHER_PAIR(
        stepNumber = 1,
        totalSteps = 4,
        title = "Beat with Higher Value",
        coachingTip = "Koko played two 4s! Tap both adjacent 7s and drag them upward (or tap Play) to beat them."
    ),
    CLAIM_BEATEN_CARD(
        stepNumber = 2,
        totalSteps = 4,
        title = "Build Sets via Slot Insertion",
        coachingTip = "Nice beat! You can NEVER rearrange your hand—so drag a beaten 4 right next to your other cards, or tap Discard All to move on!"
    ),
    PLAY_MORE_CARDS(
        stepNumber = 3,
        totalSteps = 4,
        title = "More Cards Beat Higher Value!",
        coachingTip = "Koko slammed two 8s! Select all THREE adjacent 1s—more cards ALWAYS beat fewer cards, even low 1s!"
    ),
    CALL_LAW_OF_JUNGO(
        stepNumber = 4,
        totalSteps = 4,
        title = "Go to the Jungo & Call JUNGO!",
        coachingTip = "Can't beat the table? Tap the Jungo Draw Pile to flip a lucky 5, then hit JUNGO! (or drag it up) to combine with your 5s and win!"
    )
}
