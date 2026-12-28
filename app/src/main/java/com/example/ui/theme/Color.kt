package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Lush Jungle Tabletop Palette
val CanopyDeep = Color(0xFF0A1610)
val CanopyMid = Color(0xFF142A1F)
val CanopyCenter = Color(0xFF1D3B2C)
val CanopySurface = Color(0xFF183125)
val CanopySurfaceVariant = Color(0xFF224232)
val CanopyBorder = Color(0xFF355E49)

// Warm Parchment & Rulebook Palette
val ParchmentCream = Color(0xFFF4EFE1)
val ParchmentWarm = Color(0xFFEAE2CC)
val ForestInk = Color(0xFF1A2920)
val SageOlive = Color(0xFF9AA879)
val SageOliveDark = Color(0xFF6B7B4E)

// Vibrant Accents
val BananaGold = Color(0xFFF6C945)
val BananaGoldDark = Color(0xFFD69F1C)
val JungoCoral = Color(0xFFE45340)
val JungoMint = Color(0xFF57BDA8)
val CreamText = Color(0xFFF7F4EA)
val MutedLeafText = Color(0xFFAEC4B6)

// Authentic Jungo Card Colors (Faithful to Happy Camper Jungo PDF)
val CardObsidian = Color(0xFF15141A)
val CardObsidianInner = Color(0xFF1D1B24)
val CardSuit1Magenta = Color(0xFFDE3F8E)
val CardSuit2Ochre = Color(0xFFE4A63B)
val CardSuit3Indigo = Color(0xFF5A56C4)
val CardSuit4Chartreuse = Color(0xFFC6D258)
val CardSuit5Mint = Color(0xFF57BDA8)
val CardSuit6Coral = Color(0xFFE45340)
val CardSuit7Emerald = Color(0xFF3FA966)
val CardSuit8Cobalt = Color(0xFF3E86DC)

fun cardSuitColor(value: Int): Color = when (value) {
    1 -> CardSuit1Magenta
    2 -> CardSuit2Ochre
    3 -> CardSuit3Indigo
    4 -> CardSuit4Chartreuse
    5 -> CardSuit5Mint
    6 -> CardSuit6Coral
    7 -> CardSuit7Emerald
    8 -> CardSuit8Cobalt
    else -> BananaGold
}
