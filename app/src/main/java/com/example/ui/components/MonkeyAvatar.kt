package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.AvatarMood
import com.example.ui.theme.BananaGold
import com.example.ui.theme.CanopyDeep
import com.example.ui.theme.CardObsidian
import com.example.ui.theme.CreamText
import com.example.ui.theme.JungoCoral
import com.example.ui.theme.JungoMint
import com.example.ui.theme.cardSuitColor

/**
 * Custom illustrated Jungo Monkey character portrait matching the wide-eyed card art style.
 * Reacts dynamically to live game state (THINKING, CONFIDENT, SURPRISED, TENSE, CELEBRATING)
 * with subtle idle motion and distinct character accessories per seat.
 */
@Composable
fun MonkeyAvatar(
    accentSuit: Int,
    seatStyleIndex: Int,
    mood: AvatarMood,
    isActiveTurn: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val bodyColor = cardSuitColor(accentSuit)
    val faceTint = lerpColor(bodyColor, CreamText, 0.50f)

    val transition = rememberInfiniteTransition(label = "monkey_avatar_$seatStyleIndex")
    val bobPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    AvatarMood.CELEBRATING -> 420
                    AvatarMood.THINKING -> 820
                    AvatarMood.TENSE -> 520
                    else -> 2100
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )

    val translateY = when (mood) {
        AvatarMood.CELEBRATING -> -5f * bobPhase
        AvatarMood.THINKING -> -2.2f * bobPhase
        AvatarMood.SURPRISED -> -3f * bobPhase
        AvatarMood.TENSE -> -1.5f * bobPhase
        else -> if (isActiveTurn) -1.5f * bobPhase else 0f
    }
    val tiltZ = when (mood) {
        AvatarMood.THINKING -> -6f + 12f * bobPhase
        AvatarMood.CELEBRATING -> -8f + 16f * bobPhase
        AvatarMood.TENSE -> -3f + 6f * bobPhase
        else -> 0f
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = translateY
                rotationZ = tiltZ
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.54f
            val r = w * 0.36f

            // Circular medallion backdrop
            drawCircle(
                color = CanopyDeep.copy(alpha = 0.9f),
                radius = w * 0.48f,
                center = Offset(cx, h * 0.50f)
            )
            drawCircle(
                color = when {
                    mood == AvatarMood.TENSE -> JungoCoral
                    isActiveTurn || mood == AvatarMood.CELEBRATING -> BananaGold
                    else -> bodyColor.copy(alpha = 0.65f)
                },
                radius = w * 0.47f,
                center = Offset(cx, h * 0.50f),
                style = Stroke(width = w * 0.06f)
            )

            // Side ears
            drawCircle(bodyColor, radius = r * 0.36f, center = Offset(cx - r * 0.96f, cy - r * 0.04f))
            drawCircle(faceTint, radius = r * 0.18f, center = Offset(cx - r * 0.96f, cy - r * 0.04f))
            drawCircle(bodyColor, radius = r * 0.36f, center = Offset(cx + r * 0.96f, cy - r * 0.04f))
            drawCircle(faceTint, radius = r * 0.18f, center = Offset(cx + r * 0.96f, cy - r * 0.04f))

            // Head silhouette
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(cx - r * 0.95f, cy - r * 0.80f),
                size = Size(r * 1.90f, r * 1.48f),
                cornerRadius = CornerRadius(r * 0.68f, r * 0.68f)
            )

            // Character accessory by seat index
            when (seatStyleIndex % 5) {
                0 -> { // Golden explorer crown-tuft (You)
                    val crown = Path().apply {
                        moveTo(cx - r * 0.36f, cy - r * 0.72f)
                        lineTo(cx - r * 0.24f, cy - r * 1.12f)
                        lineTo(cx, cy - r * 0.88f)
                        lineTo(cx + r * 0.24f, cy - r * 1.12f)
                        lineTo(cx + r * 0.36f, cy - r * 0.72f)
                        close()
                    }
                    drawPath(crown, BananaGold)
                }
                1 -> { // Tropical hibiscus blossom by ear (Koko)
                    val fx = cx + r * 0.68f
                    val fy = cy - r * 0.66f
                    drawCircle(Color(0xFFFF6CA8), radius = r * 0.20f, center = Offset(fx - r * 0.12f, fy))
                    drawCircle(Color(0xFFFF6CA8), radius = r * 0.20f, center = Offset(fx + r * 0.12f, fy))
                    drawCircle(Color(0xFFFF6CA8), radius = r * 0.20f, center = Offset(fx, fy - r * 0.12f))
                    drawCircle(BananaGold, radius = r * 0.10f, center = Offset(fx, fy))
                }
                2 -> { // Spiky punk tuft (Mango)
                    val spike = Path().apply {
                        moveTo(cx - r * 0.32f, cy - r * 0.74f)
                        lineTo(cx - r * 0.08f, cy - r * 1.18f)
                        lineTo(cx + r * 0.08f, cy - r * 0.92f)
                        lineTo(cx + r * 0.32f, cy - r * 1.15f)
                        lineTo(cx + r * 0.36f, cy - r * 0.74f)
                        close()
                    }
                    drawPath(spike, bodyColor)
                }
                3 -> { // Cool emerald leaf crest (Zuzu)
                    drawOval(
                        color = JungoMint,
                        topLeft = Offset(cx - r * 0.48f, cy - r * 1.05f),
                        size = Size(r * 0.96f, r * 0.36f)
                    )
                }
                else -> { // Playful curled banana top-knot (Bongo)
                    drawCircle(bodyColor, radius = r * 0.26f, center = Offset(cx, cy - r * 0.88f))
                    drawCircle(BananaGold, radius = r * 0.12f, center = Offset(cx, cy - r * 0.90f))
                }
            }

            // Lighter face mask
            drawRoundRect(
                color = faceTint,
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.45f),
                size = Size(r * 1.44f, r * 0.98f),
                cornerRadius = CornerRadius(r * 0.46f, r * 0.46f)
            )

            // Eyes (reactive to mood!)
            val eyeY = cy - r * 0.06f
            val leftEyeX = cx - r * 0.32f
            val rightEyeX = cx + r * 0.32f

            if (mood == AvatarMood.CELEBRATING) {
                // Happy laughing crescent eyes
                val leftArc = Path().apply {
                    moveTo(leftEyeX - r * 0.22f, eyeY + r * 0.04f)
                    quadraticTo(leftEyeX, eyeY - r * 0.24f, leftEyeX + r * 0.22f, eyeY + r * 0.04f)
                }
                val rightArc = Path().apply {
                    moveTo(rightEyeX - r * 0.22f, eyeY + r * 0.04f)
                    quadraticTo(rightEyeX, eyeY - r * 0.24f, rightEyeX + r * 0.22f, eyeY + r * 0.04f)
                }
                drawPath(leftArc, CardObsidian, style = Stroke(width = r * 0.12f, cap = StrokeCap.Round))
                drawPath(rightArc, CardObsidian, style = Stroke(width = r * 0.12f, cap = StrokeCap.Round))
            } else {
                val eyeRadius = if (mood == AvatarMood.SURPRISED) r * 0.31f else r * 0.26f
                drawCircle(CreamText, radius = eyeRadius, center = Offset(leftEyeX, eyeY))
                drawCircle(CreamText, radius = eyeRadius, center = Offset(rightEyeX, eyeY))

                val pupilRadius = if (mood == AvatarMood.SURPRISED) r * 0.11f else r * 0.14f
                val pupilDx = when (mood) {
                    AvatarMood.THINKING -> r * 0.07f * (bobPhase * 2f - 1f)
                    AvatarMood.CONFIDENT -> r * 0.04f
                    else -> 0f
                }
                val pupilDy = when (mood) {
                    AvatarMood.THINKING -> -r * 0.08f
                    else -> 0f
                }
                drawCircle(CardObsidian, radius = pupilRadius, center = Offset(leftEyeX + pupilDx, eyeY + pupilDy))
                drawCircle(CardObsidian, radius = pupilRadius, center = Offset(rightEyeX + pupilDx, eyeY + pupilDy))
                // Catchlight
                drawCircle(Color.White, radius = r * 0.048f, center = Offset(leftEyeX + pupilDx - r * 0.04f, eyeY + pupilDy - r * 0.05f))
                drawCircle(Color.White, radius = r * 0.048f, center = Offset(rightEyeX + pupilDx - r * 0.04f, eyeY + pupilDy - r * 0.05f))

                // Determined eyebrows when TENSE or CONFIDENT
                if (mood == AvatarMood.TENSE) {
                    drawLine(
                        CardObsidian,
                        Offset(leftEyeX - r * 0.22f, eyeY - r * 0.34f),
                        Offset(leftEyeX + r * 0.18f, eyeY - r * 0.22f),
                        strokeWidth = r * 0.09f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        CardObsidian,
                        Offset(rightEyeX + r * 0.22f, eyeY - r * 0.34f),
                        Offset(rightEyeX - r * 0.18f, eyeY - r * 0.22f),
                        strokeWidth = r * 0.09f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Expressive mouth
            val mouthY = cy + r * 0.30f
            when (mood) {
                AvatarMood.SURPRISED -> {
                    drawOval(
                        color = CardObsidian,
                        topLeft = Offset(cx - r * 0.13f, mouthY - r * 0.10f),
                        size = Size(r * 0.26f, r * 0.24f)
                    )
                }
                AvatarMood.TENSE -> {
                    val squiggle = Path().apply {
                        moveTo(cx - r * 0.22f, mouthY + r * 0.04f)
                        quadraticTo(cx - r * 0.08f, mouthY - r * 0.06f, cx, mouthY + r * 0.04f)
                        quadraticTo(cx + r * 0.08f, mouthY + r * 0.12f, cx + r * 0.22f, mouthY + r * 0.02f)
                    }
                    drawPath(squiggle, CardObsidian, style = Stroke(width = r * 0.08f, cap = StrokeCap.Round))
                }
                AvatarMood.THINKING -> {
                    drawLine(
                        CardObsidian,
                        Offset(cx - r * 0.14f, mouthY + r * 0.02f),
                        Offset(cx + r * 0.16f, mouthY - r * 0.03f),
                        strokeWidth = r * 0.08f,
                        cap = StrokeCap.Round
                    )
                }
                AvatarMood.CONFIDENT -> {
                    val smirk = Path().apply {
                        moveTo(cx - r * 0.18f, mouthY + r * 0.04f)
                        quadraticTo(cx + r * 0.06f, mouthY + r * 0.14f, cx + r * 0.26f, mouthY - r * 0.08f)
                    }
                    drawPath(smirk, CardObsidian, style = Stroke(width = r * 0.09f, cap = StrokeCap.Round))
                }
                else -> {
                    val smile = Path().apply {
                        moveTo(cx - r * 0.22f, mouthY - r * 0.02f)
                        quadraticTo(cx, mouthY + r * 0.18f, cx + r * 0.22f, mouthY - r * 0.02f)
                    }
                    drawPath(smile, CardObsidian, style = Stroke(width = r * 0.09f, cap = StrokeCap.Round))
                }
            }

            // Little cyan sweat drop when down to 1 card (TENSE)
            if (mood == AvatarMood.TENSE) {
                val dropX = cx + r * 0.78f
                val dropY = cy - r * 0.34f + r * 0.14f * bobPhase
                val drop = Path().apply {
                    moveTo(dropX, dropY - r * 0.18f)
                    quadraticTo(dropX + r * 0.14f, dropY + r * 0.06f, dropX, dropY + r * 0.14f)
                    quadraticTo(dropX - r * 0.14f, dropY + r * 0.06f, dropX, dropY - r * 0.18f)
                    close()
                }
                drawPath(drop, Color(0xFF7ADBF5))
            }
        }
    }
}

private fun lerpColor(start: Color, end: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * f,
        green = start.green + (end.green - start.green) * f,
        blue = start.blue + (end.blue - start.blue) * f,
        alpha = start.alpha + (end.alpha - start.alpha) * f
    )
}
