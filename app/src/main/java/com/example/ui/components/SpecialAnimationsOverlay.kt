package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AvatarMood
import com.example.game.BeatStyle
import com.example.game.ComboBeatEvent
import com.example.game.JungoCallEvent
import com.example.ui.theme.BananaGold
import com.example.ui.theme.CanopySurface
import com.example.ui.theme.CreamText
import com.example.ui.theme.ForestInk
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.JungoCoral
import com.example.ui.theme.JungoMint
import com.example.ui.theme.cardSuitColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bespoke tabletop impact animation whenever a combination beats the previous table combination:
 * - HIGHER_VALUE: Diagonal golden kinetic clash slash + shattered shards of the beaten suit
 * - MORE_CARDS: Expanding emerald-gold jungle swarm rings + flying banana/leaf sparks
 * - TOTAL_CRUSH: Twin shockwaves + super starlight explosion + bold slam callout
 */
@Composable
fun ComboBeatEffectOverlay(
    event: ComboBeatEvent?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(90)),
        exit = fadeOut(tween(220)),
        modifier = modifier
    ) {
        if (event != null) {
            val progress = remember(event.id) { Animatable(0f) }
            val badgeScale = remember(event.id) { Animatable(0.45f) }

            LaunchedEffect(event.id) {
                badgeScale.snapTo(0.45f)
                progress.snapTo(0f)
                badgeScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            LaunchedEffect(event.id) {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1050, easing = LinearOutSlowInEasing)
                )
            }

            val p = progress.value
            val newColor = cardSuitColor(event.accentSuit)
            val beatenColor = cardSuitColor(event.beatenSuit)

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.48f
                    val maxR = size.minDimension * 0.56f
                    val fade = (1f - p).coerceIn(0f, 1f)

                    when (event.style) {
                        BeatStyle.HIGHER_VALUE -> {
                            // Kinetic diagonal clash slash sweeping cleanly across the beaten cards
                            val slashProgress = (p * 2.2f).coerceIn(0f, 1f)
                            val slashAlpha = (1f - (p * 1.4f)).coerceIn(0f, 1f)
                            if (slashAlpha > 0.01f) {
                                val start = Offset(cx - maxR * 0.85f, cy + maxR * 0.42f)
                                val end = Offset(
                                    start.x + (maxR * 1.70f) * slashProgress,
                                    start.y - (maxR * 0.84f) * slashProgress
                                )
                                drawLine(
                                    brush = Brush.linearGradient(
                                        listOf(Color.Transparent, BananaGold.copy(alpha = slashAlpha), CreamText.copy(alpha = slashAlpha)),
                                        start = start,
                                        end = end
                                    ),
                                    start = start,
                                    end = end,
                                    strokeWidth = 14f * slashAlpha + 2f,
                                    cap = StrokeCap.Round
                                )
                            }
                            // Shattered diamond shards of the beaten suit bursting outward
                            for (i in 0 until 10) {
                                val angle = (2.0 * PI * i / 10.0) + 0.3
                                val dist = maxR * (0.20f + 0.85f * p)
                                val sx = cx + cos(angle).toFloat() * dist
                                val sy = cy + sin(angle).toFloat() * dist * 0.72f
                                val shardR = (9f + (i % 3) * 3f) * fade
                                drawDiamondShard(
                                    center = Offset(sx, sy),
                                    radius = shardR,
                                    rotationDeg = (i * 36f) + p * 180f,
                                    color = if (i % 2 == 0) beatenColor.copy(alpha = fade * 0.9f) else newColor.copy(alpha = fade)
                                )
                            }
                        }

                        BeatStyle.MORE_CARDS -> {
                            // Expanding jungle swarm shockwaves (celebrating "More cards beat higher value!")
                            for (ring in 0 until 3) {
                                val ringP = (p - ring * 0.12f).coerceIn(0f, 1f)
                                val ringAlpha = (1f - ringP).coerceIn(0f, 1f)
                                if (ringP > 0f && ringAlpha > 0.01f) {
                                    drawCircle(
                                        color = (if (ring == 0) JungoMint else if (ring == 1) newColor else BananaGold)
                                            .copy(alpha = ringAlpha * 0.65f),
                                        radius = maxR * (0.16f + 0.88f * ringP),
                                        center = Offset(cx, cy),
                                        style = Stroke(width = (10f - ring * 2f) * ringAlpha + 1f)
                                    )
                                }
                            }
                            // Swirling tropical sparks + mini bananas
                            for (i in 0 until 12) {
                                val angle = (2.0 * PI * i / 12.0) + p * 1.4
                                val dist = maxR * (0.24f + 0.78f * p)
                                val sx = cx + cos(angle).toFloat() * dist
                                val sy = cy + sin(angle).toFloat() * dist * 0.74f
                                if (i % 3 == 0) {
                                    drawMiniBanana(
                                        center = Offset(sx, sy),
                                        radius = 12f * (0.5f + 0.5f * fade),
                                        rotationDeg = (i * 45f) + p * 220f,
                                        alpha = fade
                                    )
                                } else {
                                    drawCircle(
                                        color = (if (i % 2 == 0) BananaGold else newColor).copy(alpha = fade * 0.88f),
                                        radius = 6.5f * fade + 1f,
                                        center = Offset(sx, sy)
                                    )
                                }
                            }
                        }

                        BeatStyle.TOTAL_CRUSH -> {
                            // Super slam radial flash + double neon shockwaves + starburst shards
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        BananaGold.copy(alpha = fade * 0.34f),
                                        newColor.copy(alpha = fade * 0.20f),
                                        Color.Transparent
                                    ),
                                    center = Offset(cx, cy),
                                    radius = maxR * (0.4f + 0.9f * p)
                                ),
                                radius = maxR * (0.4f + 0.9f * p),
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = BananaGold.copy(alpha = fade * 0.82f),
                                radius = maxR * (0.20f + 0.92f * p),
                                center = Offset(cx, cy),
                                style = Stroke(width = 12f * fade + 1.5f)
                            )
                            drawCircle(
                                color = newColor.copy(alpha = fade * 0.72f),
                                radius = maxR * (0.12f + 0.68f * p),
                                center = Offset(cx, cy),
                                style = Stroke(width = 7f * fade + 1f)
                            )
                            for (i in 0 until 16) {
                                val angle = (2.0 * PI * i / 16.0)
                                val dist = maxR * (0.22f + (0.65f + (i % 3) * 0.14f) * p)
                                val sx = cx + cos(angle).toFloat() * dist
                                val sy = cy + sin(angle).toFloat() * dist * 0.72f
                                if (i % 4 == 0) {
                                    drawMiniBanana(Offset(sx, sy), 13f * fade + 3f, i * 30f + p * 260f, fade)
                                } else {
                                    drawDiamondShard(
                                        center = Offset(sx, sy),
                                        radius = (9f + (i % 2) * 4f) * fade,
                                        rotationDeg = i * 24f + p * 210f,
                                        color = if (i % 2 == 0) BananaGold.copy(alpha = fade) else newColor.copy(alpha = fade)
                                    )
                                }
                            }
                        }
                    }
                }

                // Crisp kinetic beat badge floating above the table combo
                val pillAlpha = if (p > 0.74f) ((1f - p) / 0.26f).coerceIn(0f, 1f) else 1f
                val badgeBg = when (event.style) {
                    BeatStyle.HIGHER_VALUE -> newColor
                    BeatStyle.MORE_CARDS -> JungoMint
                    BeatStyle.TOTAL_CRUSH -> BananaGold
                }
                val badgeIcon = when (event.style) {
                    BeatStyle.HIGHER_VALUE -> Icons.Default.KeyboardDoubleArrowUp
                    BeatStyle.MORE_CARDS -> Icons.Default.Bolt
                    BeatStyle.TOTAL_CRUSH -> Icons.Default.AutoAwesome
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg,
                    border = BorderStroke(2.dp, CreamText.copy(alpha = 0.92f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .graphicsLayer {
                            scaleX = badgeScale.value
                            scaleY = badgeScale.value
                            translationY = -18f * p
                            alpha = pillAlpha
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = ForestInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = event.headline,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = ForestInk
                        )
                        Text(
                            text = "· ${event.detail}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ForestInk.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Show-stopping full-tabletop special animation when ANY player calls "LAW OF THE JUNGO!":
 * - Rotating golden sunburst & speed lines flashing behind the banner
 * - Letter-by-letter staggered Fredoka "J U N G O !" slam
 * - Cheering caller MonkeyAvatar + swirling banana & leaf confetti burst
 */
@Composable
fun JungoCallSpotlightOverlay(
    event: JungoCallEvent?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = event != null,
        enter = scaleIn(
            initialScale = 0.72f,
            animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)
        ) + fadeIn(tween(120)),
        exit = scaleOut(targetScale = 1.08f, animationSpec = tween(220)) + fadeOut(tween(220)),
        modifier = modifier
    ) {
        if (event != null) {
            val progress = remember(event.id) { Animatable(0f) }
            val infinite = rememberInfiniteTransition(label = "jungo_call_rays")
            val rayRotation by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
                label = "rays"
            )

            LaunchedEffect(event.id) {
                progress.snapTo(0f)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1550, easing = FastOutSlowInEasing)
                )
            }

            val p = progress.value
            val suitColor = cardSuitColor(event.declaredValue)
            val glowAlpha = if (p < 0.72f) 1f else ((1f - p) / 0.28f).coerceIn(0f, 1f)

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Full-arena rotating golden sunburst + dual shockwaves + banana/leaf explosion
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.45f
                    val maxR = size.maxDimension * 0.62f

                    // Warm radial spotlight flash
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                BananaGold.copy(alpha = 0.26f * glowAlpha),
                                suitColor.copy(alpha = 0.16f * glowAlpha),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = maxR * 0.75f
                        ),
                        radius = maxR * 0.75f,
                        center = Offset(cx, cy)
                    )

                    // Spinning tropical sunburst rays
                    val rayCount = 12
                    for (i in 0 until rayCount) {
                        val a1 = (rayRotation + i * (360f / rayCount)) * PI / 180.0
                        val a2 = (rayRotation + i * (360f / rayCount) + 12f) * PI / 180.0
                        val path = Path().apply {
                            moveTo(cx, cy)
                            lineTo(cx + cos(a1).toFloat() * maxR, cy + sin(a1).toFloat() * maxR)
                            lineTo(cx + cos(a2).toFloat() * maxR, cy + sin(a2).toFloat() * maxR)
                            close()
                        }
                        drawPath(
                            path = path,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BananaGold.copy(alpha = 0.22f * glowAlpha),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = maxR * 0.75f
                            )
                        )
                    }

                    // Dual expanding shockwaves
                    val wave1 = (p * 1.45f).coerceIn(0f, 1f)
                    val wave2 = ((p - 0.12f) * 1.45f).coerceIn(0f, 1f)
                    if (wave1 < 1f) {
                        drawCircle(
                            color = BananaGold.copy(alpha = (1f - wave1) * 0.85f),
                            radius = maxR * 0.65f * wave1,
                            center = Offset(cx, cy),
                            style = Stroke(width = (14f * (1f - wave1)).coerceAtLeast(1f))
                        )
                    }
                    if (wave2 in 0.01f..0.99f) {
                        drawCircle(
                            color = suitColor.copy(alpha = (1f - wave2) * 0.75f),
                            radius = maxR * 0.52f * wave2,
                            center = Offset(cx, cy),
                            style = Stroke(width = (9f * (1f - wave2)).coerceAtLeast(1f))
                        )
                    }

                    // 22 exploding confetti pieces + spinning golden bananas!
                    val palette = listOf(BananaGold, suitColor, JungoMint, JungoCoral, CreamText)
                    for (i in 0 until 22) {
                        val angle = (2.0 * PI * i / 22.0) + 0.12
                        val dist = (70f + (i % 4) * 72f) * (0.25f + 0.95f * p)
                        val px = cx + cos(angle).toFloat() * dist
                        val py = cy + sin(angle).toFloat() * dist * 0.78f + (p * p * 38f)
                        val pieceAlpha = (1f - p * 0.82f).coerceIn(0f, 1f)
                        if (i % 4 == 0) {
                            drawMiniBanana(
                                center = Offset(px, py),
                                radius = 15f,
                                rotationDeg = (i * 42f) + p * 320f,
                                alpha = pieceAlpha
                            )
                        } else {
                            drawDiamondShard(
                                center = Offset(px, py),
                                radius = 8f + (i % 3) * 3f,
                                rotationDeg = (i * 28f) + p * 280f,
                                color = palette[i % palette.size].copy(alpha = pieceAlpha)
                            )
                        }
                    }
                }

                // Foreground Hero Banner Card with cheering Monkey & staggered "JUNGO!" letters
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .graphicsLayer { alpha = glowAlpha }
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = CanopySurface.copy(alpha = 0.96f),
                        border = BorderStroke(3.dp, BananaGold),
                        shadowElevation = 18.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MonkeyAvatar(
                                    accentSuit = event.callerSuit,
                                    seatStyleIndex = event.callerStyleIndex,
                                    mood = AvatarMood.CELEBRATING,
                                    isActiveTurn = true,
                                    size = 44.dp
                                )
                                Column {
                                    Text(
                                        text = "LAW OF THE JUNGO!",
                                        style = MaterialTheme.typography.labelSmall,
                                        letterSpacing = 1.6.sp,
                                        color = JungoMint,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val letters = listOf("J", "U", "N", "G", "O", "!")
                                    val letterColors = listOf(BananaGold, CreamText, suitColor, BananaGold, JungoMint, JungoCoral)
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        letters.forEachIndexed { idx, ch ->
                                            val letterWave = ((p * 4.5f) - idx * 0.14f).coerceIn(0f, 1f)
                                            val bounce = if (letterWave < 0.7f) {
                                                0.5f + 0.72f * (letterWave / 0.7f)
                                            } else {
                                                1.22f - 0.22f * ((letterWave - 0.7f) / 0.3f)
                                            }
                                            Text(
                                                text = ch,
                                                fontFamily = FredokaFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 36.sp,
                                                color = letterColors[idx],
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = bounce
                                                    scaleY = bounce
                                                    rotationZ = (idx - 2.5f) * 3.2f
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = suitColor,
                                border = BorderStroke(1.5.dp, CreamText.copy(alpha = 0.85f))
                            ) {
                                Text(
                                    text = "${event.callerName} slammed ${event.comboLabel}!",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = ForestInk,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen continuous jungle victory celebration (multi-wave confetti ribbons, curved golden
 * bananas, tropical leaves, rotating golden sunburst, and sparkling firework bursts!).
 */
@Composable
fun VictoryCelebrationCanvas(
    winnerSuit: Int,
    isGrandMatchWin: Boolean,
    isHumanWin: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "victory_celebration")
    val fallPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isGrandMatchWin) 3600 else 4400, easing = LinearEasing)
        ),
        label = "confetti_fall"
    )
    val fireworkPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearOutSlowInEasing)
        ),
        label = "firework_cycle"
    )
    val rayAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing)
        ),
        label = "sunburst_spin"
    )

    val winnerColor = cardSuitColor(winnerSuit)
    val palette = remember(winnerSuit) {
        listOf(
            BananaGold,
            winnerColor,
            JungoMint,
            JungoCoral,
            cardSuitColor(1),
            cardSuitColor(8),
            CreamText
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.44f
        val maxR = size.maxDimension * 0.78f

        // 1. Rotating warm victory sunburst rays behind the celebration
        val rays = if (isGrandMatchWin) 16 else 12
        for (i in 0 until rays) {
            val a1 = (rayAngle + i * (360f / rays)) * PI / 180.0
            val a2 = (rayAngle + i * (360f / rays) + 10f) * PI / 180.0
            val path = Path().apply {
                moveTo(cx, cy)
                lineTo(cx + cos(a1).toFloat() * maxR, cy + sin(a1).toFloat() * maxR)
                lineTo(cx + cos(a2).toFloat() * maxR, cy + sin(a2).toFloat() * maxR)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isHumanWin) BananaGold else winnerColor).copy(alpha = if (isGrandMatchWin) 0.20f else 0.13f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = maxR * 0.72f
                )
            )
        }

        // 2. Three staggered jungle firework bursts popping around the upper sky!
        val fireworkOrigins = listOf(
            Triple(w * 0.20f, h * 0.18f, 0.0f),
            Triple(w * 0.82f, h * 0.20f, 0.33f),
            Triple(w * 0.50f, h * 0.13f, 0.66f)
        )
        val fireworkCount = if (isHumanWin || isGrandMatchWin) 3 else 1
        for (fIdx in 0 until fireworkCount) {
            val (fx, fy, offset) = fireworkOrigins[fIdx]
            val localP = (fireworkPhase + offset) % 1f
            val alpha = if (localP < 0.15f) localP / 0.15f else (1f - localP).coerceIn(0f, 1f)
            val burstR = (size.minDimension * (if (isGrandMatchWin) 0.24f else 0.18f)) * localP
            val spokes = if (isGrandMatchWin) 14 else 10
            val fwColor = palette[(fIdx * 2) % palette.size]

            for (s in 0 until spokes) {
                val angle = (2.0 * PI * s / spokes)
                val sx = fx + cos(angle).toFloat() * burstR
                val sy = fy + sin(angle).toFloat() * burstR + localP * localP * 26f
                val innerX = fx + cos(angle).toFloat() * (burstR * 0.55f)
                val innerY = fy + sin(angle).toFloat() * (burstR * 0.55f) + localP * localP * 14f
                drawLine(
                    color = fwColor.copy(alpha = alpha * 0.72f),
                    start = Offset(innerX, innerY),
                    end = Offset(sx, sy),
                    strokeWidth = 3.5f * alpha + 1f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = CreamText.copy(alpha = alpha * 0.92f),
                    radius = 3.5f * alpha + 0.8f,
                    center = Offset(sx, sy)
                )
            }
        }

        // 3. Continuous cascading confetti ribbons, golden bananas & tropical leaf sparks!
        val pieceCount = if (isGrandMatchWin) 42 else if (isHumanWin) 32 else 18
        for (i in 0 until pieceCount) {
            // Deterministic golden-ratio horizontal spread & staggered drop phases
            val seedX = ((i * 0.6180339f) % 1f)
            val seedPhase = ((i * 0.371f) % 1f)
            val speedMult = 1f + (i % 3) * 0.25f
            val yFrac = ((fallPhase * speedMult + seedPhase) % 1.18f) - 0.10f
            val swayX = sin((yFrac * 2.0 * PI + i).toDouble()).toFloat() * (22f + (i % 4) * 8f)
            val px = w * seedX + swayX
            val py = h * yFrac
            val rot = (fallPhase * 360f * (if (i % 2 == 0) 1f else -1f)) + i * 37f
            val pieceAlpha = when {
                yFrac < 0.05f -> ((yFrac + 0.10f) / 0.15f).coerceIn(0f, 1f)
                yFrac > 0.88f -> ((1.08f - yFrac) / 0.20f).coerceIn(0f, 1f)
                else -> 0.92f
            }

            when {
                isHumanWin && i % 6 == 0 -> {
                    // Spinning celebratory golden bananas!
                    drawMiniBanana(
                        center = Offset(px, py),
                        radius = 13f + (i % 2) * 3f,
                        rotationDeg = rot,
                        alpha = pieceAlpha
                    )
                }
                i % 3 == 0 -> {
                    // Twirling confetti ribbon rectangle
                    withTransform({
                        translate(px, py)
                        rotate(rot, pivot = Offset.Zero)
                    }) {
                        drawRoundRect(
                            color = palette[i % palette.size].copy(alpha = pieceAlpha),
                            topLeft = Offset(-7f, -4f),
                            size = Size(14f, 8f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }
                else -> {
                    // Tropical diamond gem / star confetti
                    drawDiamondShard(
                        center = Offset(px, py),
                        radius = 6f + (i % 3) * 2.2f,
                        rotationDeg = rot,
                        color = palette[i % palette.size].copy(alpha = pieceAlpha)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawDiamondShard(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color
) {
    if (radius <= 0.5f) return
    withTransform({
        translate(center.x, center.y)
        rotate(rotationDeg, pivot = Offset.Zero)
    }) {
        val path = Path().apply {
            moveTo(0f, -radius)
            lineTo(radius * 0.65f, 0f)
            lineTo(0f, radius)
            lineTo(-radius * 0.65f, 0f)
            close()
        }
        drawPath(path, color = color)
    }
}

private fun DrawScope.drawMiniBanana(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    alpha: Float
) {
    if (radius <= 1f || alpha <= 0.01f) return
    withTransform({
        translate(center.x, center.y)
        rotate(rotationDeg, pivot = Offset.Zero)
    }) {
        val path = Path().apply {
            moveTo(-radius * 0.85f, -radius * 0.25f)
            quadraticTo(0f, radius * 0.95f, radius * 0.90f, -radius * 0.20f)
            quadraticTo(0f, radius * 0.34f, -radius * 0.85f, -radius * 0.25f)
            close()
        }
        drawPath(path, color = BananaGold.copy(alpha = alpha))
        drawCircle(
            color = Color(0xFF6B421E).copy(alpha = alpha),
            radius = radius * 0.14f,
            center = Offset(radius * 0.88f, -radius * 0.20f)
        )
    }
}
