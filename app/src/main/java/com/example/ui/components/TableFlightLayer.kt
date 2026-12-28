package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.game.CardBackStyle
import com.example.game.CardFlightEvent
import com.example.game.FlightAnchor
import com.example.ui.cards.JungoCardBack
import com.example.ui.cards.JungoCardFace
import com.example.ui.theme.BananaGold
import com.example.ui.theme.CanopySurface
import com.example.ui.theme.CreamText
import com.example.ui.theme.JungoMint
import com.example.ui.theme.cardSuitColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class TableAnchorCoords(
    val rootTopLeft: Offset = Offset.Zero,
    val drawPileCenter: Offset? = null,
    val tableCenter: Offset? = null,
    val discardPileCenter: Offset? = null,
    val seatCenters: Map<Int, Offset> = emptyMap()
) {
    fun resolve(anchor: FlightAnchor): Offset? {
        val raw = when (anchor) {
            FlightAnchor.DrawPile -> drawPileCenter
            FlightAnchor.TableCenter -> tableCenter
            FlightAnchor.DiscardPile -> discardPileCenter
            is FlightAnchor.PlayerSeat -> seatCenters[anchor.playerId]
        } ?: return null
        return raw - rootTopLeft
    }
}

/**
 * Overlay layer that physically flies Jungo cards across the tabletop along parabolic arcs
 * with mid-air 3D flip rotations and floating action tags so every bot & player move is crystal clear.
 */
@Composable
fun TableFlightLayer(
    flights: List<CardFlightEvent>,
    anchors: TableAnchorCoords,
    cardBackStyle: CardBackStyle = CardBackStyle.CLASSIC_SAGE,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        flights.forEach { flight ->
            val fromPos = anchors.resolve(flight.from)
            val toPos = anchors.resolve(flight.to)
            if (fromPos != null && toPos != null) {
                FlyingCardGroup(
                    flight = flight,
                    fromPos = fromPos,
                    toPos = toPos,
                    cardBackStyle = cardBackStyle
                )
            }
        }
    }
}

@Composable
private fun FlyingCardGroup(
    flight: CardFlightEvent,
    fromPos: Offset,
    toPos: Offset,
    cardBackStyle: CardBackStyle
) {
    val density = LocalDensity.current
    val progress = remember(flight.id) { Animatable(0f) }

    LaunchedEffect(flight.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = flight.durationMs.coerceAtLeast(180),
                easing = FastOutSlowInEasing
            )
        )
    }

    val p = progress.value
    val cardWidthDp = 68.dp
    val halfCardW = with(density) { (cardWidthDp / 2).toPx() }
    val halfCardH = with(density) { (cardWidthDp / 0.69f / 2).toPx() }
    val arcLiftPx = with(density) { flight.arcHeightDp.dp.toPx() }

    // Smooth parabolic arc from start -> target
    val curX = fromPos.x + (toPos.x - fromPos.x) * p
    val curY = fromPos.y + (toPos.y - fromPos.y) * p - sin(PI * p).toFloat() * arcLiftPx

    // Scale swells gently at apex of arc like a tossed physical card
    val scale = 0.84f + 0.28f * sin(PI * p).toFloat() + 0.10f * p

    // Mid-air 3D flip if startFaceUp != endFaceUp
    val flipAngle = when {
        !flight.startFaceUp && flight.endFaceUp -> (p * 180f).coerceIn(0f, 180f)
        flight.startFaceUp && !flight.endFaceUp -> (180f - p * 180f).coerceIn(0f, 180f)
        flight.endFaceUp -> 180f
        else -> 0f
    }
    val showFront = flipAngle >= 90f

    // Subtle organic flight bank rotation
    val bankTilt = ((toPos.x - fromPos.x) / 38f).coerceIn(-16f, 16f) * sin(PI * p).toFloat()
    val alpha = if (p > 0.88f) ((1f - p) / 0.12f).coerceIn(0f, 1f) else 1f

    val visibleCards = flight.cards.take(4)

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (curX - halfCardW).roundToInt(),
                    y = (curY - halfCardH).roundToInt()
                )
            }
            .zIndex(95f)
            .graphicsLayer {
                this.alpha = alpha
            }
    ) {
        visibleCards.forEachIndexed { idx, card ->
            val spread = (idx - (visibleCards.size - 1) / 2f)
            Box(
                modifier = Modifier
                    .offset(x = (spread * 18f).dp, y = (kotlin.math.abs(spread) * 3f).dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        rotationZ = bankTilt + spread * 7f
                        rotationY = flipAngle
                        cameraDistance = 14f * density.density
                    }
            ) {
                if (showFront) {
                    JungoCardFace(
                        card = card,
                        isHighlighted = true,
                        elevation = 14.dp,
                        compactCornerText = true,
                        modifier = Modifier
                            .width(cardWidthDp)
                            .graphicsLayer { rotationY = 180f }
                    )
                } else {
                    JungoCardBack(
                        elevation = 12.dp,
                        cardBackStyle = cardBackStyle,
                        modifier = Modifier.width(cardWidthDp)
                    )
                }
            }
        }

        // Optional floating action label riding cleanly above the flying cards
        if (!flight.calloutLabel.isNullOrBlank() && p in 0.10f..0.92f) {
            val pillBorder = flight.accentSuit?.let { cardSuitColor(it) } ?: BananaGold
            Surface(
                shape = RoundedCornerShape(50),
                color = CanopySurface.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, pillBorder),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-34).dp)
            ) {
                Text(
                    text = flight.calloutLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = CreamText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Expanding felt-impact ring and organic jungle dust/leaf puffs triggered right where cards slap down.
 */
@Composable
fun ImpactFeltRipple(
    triggerToken: Long,
    accentSuit: Int,
    modifier: Modifier = Modifier
) {
    val anim = remember { Animatable(1f) }
    LaunchedEffect(triggerToken) {
        if (triggerToken > 0L) {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(durationMillis = 520, easing = LinearOutSlowInEasing))
        }
    }

    val p = anim.value
    if (p < 0.99f && triggerToken > 0L) {
        val suitColor = cardSuitColor(accentSuit)
        Canvas(modifier = modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.48f)
            val maxR = size.minDimension * 0.52f
            val alpha = (1f - p).coerceIn(0f, 1f)

            // Primary expanding felt impact ring
            drawCircle(
                color = suitColor.copy(alpha = alpha * 0.55f),
                radius = maxR * (0.28f + 0.72f * p),
                center = center,
                style = Stroke(width = (8f * alpha).coerceAtLeast(1f))
            )
            // Secondary golden shockwave
            drawCircle(
                color = BananaGold.copy(alpha = alpha * 0.35f),
                radius = maxR * (0.18f + 0.55f * p),
                center = center,
                style = Stroke(width = (4f * alpha).coerceAtLeast(1f))
            )

            // Subtle felt dust / leaf puffs radiating outward
            val puffColors = listOf(BananaGold, suitColor, JungoMint)
            for (i in 0 until 8) {
                val angle = (2.0 * PI * i / 8.0) + 0.25
                val dist = maxR * (0.22f + 0.65f * p)
                val px = center.x + cos(angle).toFloat() * dist
                val py = center.y + sin(angle).toFloat() * dist * 0.72f
                drawCircle(
                    color = puffColors[i % puffColors.size].copy(alpha = alpha * 0.7f),
                    radius = (5.5f * alpha).coerceAtLeast(1f),
                    center = Offset(px, py)
                )
            }
        }
    }
}
