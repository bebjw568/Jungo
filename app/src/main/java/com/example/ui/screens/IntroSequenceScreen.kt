package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.CardSoundEffect
import com.example.game.AvatarMood
import com.example.game.CardBackStyle
import com.example.game.CardValue
import com.example.game.JungoCard
import com.example.game.TabletopTheme
import com.example.ui.cards.FlippableJungoCard
import com.example.ui.components.MonkeyAvatar
import com.example.ui.theme.BananaGold
import com.example.ui.theme.CanopyBorder
import com.example.ui.theme.CanopyCenter
import com.example.ui.theme.CanopyDeep
import com.example.ui.theme.CanopyMid
import com.example.ui.theme.CanopySurface
import com.example.ui.theme.CreamText
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.JungoCoral
import com.example.ui.theme.JungoMint
import com.example.ui.theme.MutedLeafText
import com.example.ui.theme.SageOlive
import com.example.ui.theme.cardSuitColor
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Choreographed 60fps animated opening introduction sequence (~6.4 seconds) synchronized with
 * the upbeat F-Major tropical marimba & kalimba Opening Theme Overture:
 *  - Scene 1: Lush jungle leaf curtains part to reveal a warm golden sunburst
 *  - Scene 2: Four playful Jungo monkeys pop out cheering as cards burst into a hero fan & flip 3D
 *  - Scene 3: Letter-by-letter JUNGO title slam with jungle confetti burst & tagline
 *  - Scene 4: Silky transition straight into the live Main Menu & cozy gameplay lounge loop
 */
@Composable
fun IntroSequenceScreen(
    musicEnabled: Boolean,
    theme: TabletopTheme = TabletopTheme.DEEP_CANOPY,
    cardBackStyle: CardBackStyle = CardBackStyle.CLASSIC_SAGE,
    onToggleMusic: () -> Unit,
    onPlayCue: (CardSoundEffect, Float) -> Unit,
    onIntroComplete: () -> Unit
) {
    val introCards = remember {
        listOf(
            JungoCard(801, CardValue.Single(1)),
            JungoCard(802, CardValue.Single(4)),
            JungoCard(803, CardValue.Double(5, 6)),
            JungoCard(804, CardValue.Single(7)),
            JungoCard(805, CardValue.Single(8))
        )
    }

    // Master animation choreography states
    val curtainOpen = remember { Animatable(0f) }
    val cardSpread = remember { Animatable(0f) }
    val confettiProgress = remember { Animatable(0f) }
    var monkeysVisible by remember { mutableStateOf(false) }
    var flippedCardCount by remember { mutableIntStateOf(0) }
    var revealedLetters by remember { mutableIntStateOf(0) }
    var showTagline by remember { mutableStateOf(false) }
    var fadingOut by remember { mutableStateOf(false) }

    val infinite = rememberInfiniteTransition(label = "intro_sunburst")
    val sunburstAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
        label = "rays_rot"
    )

    // Timed sequence aligned to the 118 BPM Opening Theme beats!
    LaunchedEffect(Unit) {
        // Beat 0-1: Part the jungle curtains
        curtainOpen.animateTo(1f, tween(durationMillis = 1050, easing = FastOutSlowInEasing))

        // Beat 2: Monkeys bounce in & cards burst outward!
        monkeysVisible = true
        onPlayCue(CardSoundEffect.SHUFFLE_RIFFLE, 0.72f)
        cardSpread.animateTo(
            1f,
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        )

        // Beat 4-6: Staggered 3D card flips from sage-olive backs to obsidian faces!
        for (i in 1..introCards.size) {
            flippedCardCount = i
            if (i % 2 == 1 || i == introCards.size) {
                onPlayCue(CardSoundEffect.CARD_FLIP, 0.65f)
            }
            delay(165)
        }

        delay(220)

        // Beat 7-9: Letter-by-letter "J U N G O" title slam!
        for (l in 1..5) {
            revealedLetters = l
            if (l == 5) {
                onPlayCue(CardSoundEffect.CARD_POWER_SLAM, 0.70f)
            }
            delay(130)
        }

        // Beat 9+: Confetti burst + tagline reveal during grand Fmaj9 finale chord!
        showTagline = true
        confettiProgress.animateTo(1f, tween(durationMillis = 1100, easing = FastOutSlowInEasing))

        delay(950)
        fadingOut = true
        delay(340)
        onIntroComplete()
    }

    val exitAlpha by animateFloatAsState(
        targetValue = if (fadingOut) 0f else 1f,
        animationSpec = tween(340),
        label = "intro_exit_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(theme.centerColor, theme.midColor, theme.deepColor),
                    radius = 1250f
                )
            )
            .graphicsLayer { alpha = exitAlpha }
    ) {
        // 1. Rotating warm golden jungle sunburst & drifting fireflies
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.43f
            val maxR = size.maxDimension * 0.82f
            val rayCount = 12

            for (i in 0 until rayCount) {
                val startDeg = sunburstAngle + i * (360f / rayCount)
                val endDeg = startDeg + 14f
                val rad1 = startDeg * PI / 180.0
                val rad2 = endDeg * PI / 180.0
                val rayPath = Path().apply {
                    moveTo(cx, cy)
                    lineTo(cx + cos(rad1).toFloat() * maxR, cy + sin(rad1).toFloat() * maxR)
                    lineTo(cx + cos(rad2).toFloat() * maxR, cy + sin(rad2).toFloat() * maxR)
                    close()
                }
                drawPath(
                    path = rayPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BananaGold.copy(alpha = 0.14f * curtainOpen.value),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = maxR * 0.78f
                    )
                )
            }

            // Celebratory confetti burst around the JUNGO title slam
            val cp = confettiProgress.value
            if (cp > 0.01f) {
                val palette = listOf(BananaGold, JungoMint, JungoCoral, cardSuitColor(1), cardSuitColor(8))
                val count = 20
                for (i in 0 until count) {
                    val angle = (2.0 * PI * i / count) + 0.15
                    val dist = (45f + (i % 4) * 58f) * cp
                    val px = cx + cos(angle).toFloat() * dist
                    val py = cy + sin(angle).toFloat() * dist * 0.78f
                    val a = (1f - cp * 0.72f).coerceIn(0f, 1f)
                    drawCircle(
                        color = palette[i % palette.size].copy(alpha = a),
                        radius = (7f + (i % 3) * 3f) * (1.1f - cp * 0.35f),
                        center = Offset(px, py)
                    )
                }
            }
        }

        // 2. Center Stage: Cheering Monkey Crew + 3D Flipping Card Fan + JUNGO Title Slam
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Cheering Jungo Monkey Squad arc
            val squadScale by animateFloatAsState(
                targetValue = if (monkeysVisible) 1f else 0f,
                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow),
                label = "monkey_squad_scale"
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .height(64.dp)
                    .graphicsLayer {
                        scaleX = squadScale
                        scaleY = squadScale
                        alpha = squadScale.coerceIn(0f, 1f)
                    }
            ) {
                val squad = listOf(
                    Triple(6, 1, AvatarMood.CELEBRATING),
                    Triple(2, 2, AvatarMood.CONFIDENT),
                    Triple(5, 0, AvatarMood.CELEBRATING),
                    Triple(8, 3, AvatarMood.CONFIDENT)
                )
                squad.forEachIndexed { idx, (suit, styleIdx, mood) ->
                    val archLift = if (idx == 1 || idx == 2) (-10).dp else 0.dp
                    MonkeyAvatar(
                        accentSuit = suit,
                        seatStyleIndex = styleIdx,
                        mood = mood,
                        isActiveTurn = true,
                        size = if (idx == 1 || idx == 2) 52.dp else 44.dp,
                        modifier = Modifier.offset(y = archLift)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero Fan of 5 Real Jungo Cards bursting out & 3D-flipping to reveal!
            val spread = cardSpread.value
            Box(
                modifier = Modifier
                    .height(166.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                introCards.forEachIndexed { idx, card ->
                    val delta = idx - 2
                    val angle = delta * 13f * spread
                    val xShift = (delta * 46f * spread).dp
                    val yArc = (abs(delta) * abs(delta) * 6f * spread).dp
                    val cardScale = (0.35f + 0.65f * spread).coerceIn(0f, 1.15f)

                    FlippableJungoCard(
                        card = card,
                        isFaceUp = idx < flippedCardCount,
                        isHighlighted = card.isDouble && idx < flippedCardCount,
                        elevation = (8 + (3 - abs(delta)) * 2).dp,
                        flipDurationMs = 380,
                        cardBackStyle = cardBackStyle,
                        modifier = Modifier
                            .width(86.dp)
                            .offset(x = xShift, y = yArc)
                            .rotate(angle)
                            .graphicsLayer {
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = spread.coerceIn(0f, 1f)
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Letter-by-letter "JUNGO" Fredoka Title Slam!
            val letters = listOf("J", "U", "N", "G", "O")
            val letterColors = listOf(CreamText, BananaGold, CreamText, JungoMint, CreamText)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                letters.forEachIndexed { idx, letter ->
                    val visible = idx < revealedLetters
                    val popScale by animateFloatAsState(
                        targetValue = if (visible) 1f else 0.2f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "letter_$idx"
                    )
                    Text(
                        text = letter,
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 58.sp,
                        color = letterColors[idx],
                        modifier = Modifier.graphicsLayer {
                            scaleX = popScale
                            scaleY = popScale
                            alpha = if (visible) 1f else 0f
                            rotationZ = if (visible) (idx - 2) * 2.5f else -18f
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Subtitle & Tagline Wipe
            val taglineAlpha by animateFloatAsState(
                targetValue = if (showTagline) 1f else 0f,
                animationSpec = tween(420),
                label = "tagline_alpha"
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer { alpha = taglineAlpha }
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SageOlive.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, SageOlive.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = stringResource(R.string.intro_presents),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 2.sp,
                        color = BananaGold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedLeafText,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 3. Parting Jungle Leaf Theater Curtains (Scene 1 opening!)
        val cOpen = curtainOpen.value
        if (cOpen < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val leftShift = -w * 0.68f * cOpen
                val rightShift = w * 0.68f * cOpen

                // Left lush jungle frond curtain
                val leftCurtain = Path().apply {
                    moveTo(leftShift, 0f)
                    lineTo(leftShift + w * 0.60f, 0f)
                    quadraticTo(leftShift + w * 0.72f, h * 0.28f, leftShift + w * 0.54f, h * 0.52f)
                    quadraticTo(leftShift + w * 0.68f, h * 0.78f, leftShift + w * 0.52f, h)
                    lineTo(leftShift, h)
                    close()
                }
                drawPath(leftCurtain, Color(0xFF0E2419))

                // Right lush jungle frond curtain
                val rightCurtain = Path().apply {
                    moveTo(w + rightShift, 0f)
                    lineTo(w * 0.40f + rightShift, 0f)
                    quadraticTo(w * 0.28f + rightShift, h * 0.28f, w * 0.46f + rightShift, h * 0.52f)
                    quadraticTo(w * 0.32f + rightShift, h * 0.78f, w * 0.48f + rightShift, h)
                    lineTo(w + rightShift, h)
                    close()
                }
                drawPath(rightCurtain, Color(0xFF132D20))
            }
        }

        // 4. Top Overlay Controls: Music Mute + Skip Intro (both full 48.dp touch targets!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = CanopySurface.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, CanopyBorder.copy(alpha = 0.65f))
            ) {
                IconButton(
                    onClick = onToggleMusic,
                    modifier = Modifier.testTag("intro_music_toggle")
                ) {
                    Icon(
                        imageVector = if (musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                        contentDescription = stringResource(if (musicEnabled) R.string.music_on else R.string.music_off),
                        tint = if (musicEnabled) JungoMint else MutedLeafText.copy(alpha = 0.6f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onIntroComplete)
                    .testTag("intro_skip_button"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CanopySurface.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, CanopyBorder.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.intro_skip),
                            style = MaterialTheme.typography.labelLarge,
                            color = CreamText
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = null,
                            tint = BananaGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
