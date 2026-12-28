package com.example.ui.cards

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.CardBackStyle
import com.example.game.JungoCard

/**
 * 3D flippable Jungo card using perspective cameraDistance and rotationY.
 * Smoothly swaps between JungoCardBack (0..90 deg) and JungoCardFace (90..180 deg)
 * with zero backward text mirroring.
 */
@Composable
fun FlippableJungoCard(
    card: JungoCard,
    isFaceUp: Boolean,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    isSelected: Boolean = false,
    isDimmed: Boolean = false,
    elevation: Dp = 8.dp,
    flipDurationMs: Int = 420,
    cardBackStyle: CardBackStyle = CardBackStyle.CLASSIC_SAGE
) {
    val rotation = animateFloatAsState(
        targetValue = if (isFaceUp) 180f else 0f,
        animationSpec = tween(durationMillis = flipDurationMs, easing = FastOutSlowInEasing),
        label = "card_3d_flip"
    )

    val angle = rotation.value
    val showFront = angle >= 90f

    Box(
        modifier = modifier.graphicsLayer {
            rotationY = angle
            cameraDistance = 14f * density
        }
    ) {
        if (showFront) {
            JungoCardFace(
                card = card,
                isHighlighted = isHighlighted,
                isSelected = isSelected,
                isDimmed = isDimmed,
                elevation = elevation,
                modifier = Modifier.graphicsLayer {
                    // Counter-rotate so the front face reads left-to-right at 180 deg
                    rotationY = 180f
                }
            )
        } else {
            JungoCardBack(
                elevation = elevation,
                cardBackStyle = cardBackStyle
            )
        }
    }
}
