package com.example.ui.cards

import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.CardBackStyle
import com.example.game.CardValue
import com.example.game.JungoCard
import com.example.ui.theme.BananaGold
import com.example.ui.theme.CardObsidian
import com.example.ui.theme.CardObsidianInner
import com.example.ui.theme.CreamText
import com.example.ui.theme.ForestInk
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.JungoCoral
import com.example.ui.theme.SageOlive
import com.example.ui.theme.SageOliveDark
import com.example.ui.theme.cardSuitColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

const val JUNGO_CARD_ASPECT_RATIO = 0.69f

/**
 * Authentic Jungo card face replicating the obsidian-black card body, vibrant color-coded
 * tribal borders, corner number tabs, and twin wide-eyed jungle monkeys with curly banana tails
 * from the Happy Camper Jungo card game.
 */
@Composable
fun JungoCardFace(
    card: JungoCard,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    isSelected: Boolean = false,
    isDimmed: Boolean = false,
    elevation: Dp = 6.dp,
    compactCornerText: Boolean = false
) {
    val shape = RoundedCornerShape(11.dp)
    val primaryColor = when (val v = card.cardValue) {
        is CardValue.Single -> cardSuitColor(v.value)
        is CardValue.Double -> cardSuitColor(v.low)
    }
    val secondaryColor = when (val v = card.cardValue) {
        is CardValue.Single -> cardSuitColor(v.value)
        is CardValue.Double -> cardSuitColor(v.high)
    }

    val ringColor = when {
        isSelected -> BananaGold
        isHighlighted -> primaryColor.copy(alpha = 0.85f)
        else -> Color(0xFF2B2A33)
    }
    val ringWidth = when {
        isSelected -> 2.5.dp
        isHighlighted -> 1.5.dp
        else -> 1.dp
    }

    Box(
        modifier = modifier
            .aspectRatio(JUNGO_CARD_ASPECT_RATIO)
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = if (isSelected) BananaGold.copy(alpha = 0.55f) else Color.Black,
                spotColor = if (isSelected) BananaGold.copy(alpha = 0.65f) else Color.Black
            )
            .clip(shape)
            .background(CardObsidian)
            .border(ringWidth, ringColor, shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCardArtwork(
                cardValue = card.cardValue,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor
            )
        }

        // Crisp Fredoka corner badges (top-left upright, bottom-right inverted, plus subtle top-right & bottom-left)
        val singleFontSize: TextUnit = if (compactCornerText) 12.sp else 15.sp
        val doubleFontSize: TextUnit = if (compactCornerText) 9.sp else 11.sp

        CornerValueBadge(
            cardValue = card.cardValue,
            singleFontSize = singleFontSize,
            doubleFontSize = doubleFontSize,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 4.dp, top = 2.dp)
        )
        CornerValueBadge(
            cardValue = card.cardValue,
            singleFontSize = singleFontSize,
            doubleFontSize = doubleFontSize,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 4.dp, top = 2.dp)
        )
        CornerValueBadge(
            cardValue = card.cardValue,
            singleFontSize = singleFontSize,
            doubleFontSize = doubleFontSize,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 4.dp, bottom = 2.dp)
                .rotate(180f)
        )
        CornerValueBadge(
            cardValue = card.cardValue,
            singleFontSize = singleFontSize,
            doubleFontSize = doubleFontSize,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp, bottom = 2.dp)
                .rotate(180f)
        )

        // Subtle gloss sheen along top edge + iridescent foil shimmer on Double cards!
        if (card.isDouble) {
            val shimmerTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "double_foil")
            val shimmerProgress = shimmerTransition.animateFloat(
                initialValue = -0.6f,
                targetValue = 1.6f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    animation = androidx.compose.animation.core.tween(
                        durationMillis = 3200,
                        easing = androidx.compose.animation.core.LinearEasing
                    )
                ),
                label = "foil_band"
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val band = shimmerProgress.value
                val startX = size.width * band
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            primaryColor.copy(alpha = 0.20f),
                            Color.White.copy(alpha = 0.30f),
                            secondaryColor.copy(alpha = 0.20f),
                            Color.Transparent
                        ),
                        start = Offset(startX - size.width * 0.45f, 0f),
                        end = Offset(startX + size.width * 0.45f, size.height)
                    )
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.28f
                    )
                )
                if (isDimmed) {
                    drawRect(color = Color.Black.copy(alpha = 0.36f))
                }
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.11f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.28f
                    )
                )
                if (isDimmed) {
                    drawRect(color = Color.Black.copy(alpha = 0.36f))
                }
            }
        }
    }
}

@Composable
private fun CornerValueBadge(
    cardValue: CardValue,
    singleFontSize: TextUnit,
    doubleFontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    when (cardValue) {
        is CardValue.Single -> {
            Text(
                text = cardValue.value.toString(),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = singleFontSize,
                lineHeight = singleFontSize,
                color = CardObsidian,
                modifier = modifier
            )
        }
        is CardValue.Double -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = modifier
            ) {
                Text(
                    text = "${cardValue.low}/${cardValue.high}",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = doubleFontSize,
                    lineHeight = doubleFontSize,
                    letterSpacing = (-0.5).sp,
                    color = CardObsidian
                )
            }
        }
    }
}

/**
 * Sage-olive Jungo card back matching the draw pile in the rulebook photos:
 * Olive frame with palm leaf corners and a dark central jungle monkey window.
 */
@Composable
fun JungoCardBack(
    modifier: Modifier = Modifier,
    elevation: Dp = 5.dp,
    cardBackStyle: CardBackStyle = CardBackStyle.CLASSIC_SAGE
) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .aspectRatio(JUNGO_CARD_ASPECT_RATIO)
            .shadow(elevation, shape)
            .clip(shape)
            .background(cardBackStyle.frameColor)
            .border(1.5.dp, cardBackStyle.frameDarkColor, shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val inset = w * 0.12f

            // Subtle woven jungle stripes on border
            val stripeColor = cardBackStyle.frameDarkColor.copy(alpha = 0.42f)
            val step = w * 0.12f
            var x = step * 0.5f
            while (x < w) {
                drawLine(stripeColor, Offset(x, 0f), Offset(x, inset * 0.7f), strokeWidth = 1.5f)
                drawLine(stripeColor, Offset(x, h - inset * 0.7f), Offset(x, h), strokeWidth = 1.5f)
                x += step
            }

            // Corner palm accents
            val cornerOffsets = listOf(
                Offset(inset * 0.65f, inset * 0.65f),
                Offset(w - inset * 0.65f, inset * 0.65f),
                Offset(inset * 0.65f, h - inset * 0.65f),
                Offset(w - inset * 0.65f, h - inset * 0.65f)
            )
            for (c in cornerOffsets) {
                drawCircle(ForestInk.copy(alpha = 0.75f), radius = w * 0.045f, center = c)
            }

            // Dark obsidian inner window
            drawRoundRect(
                color = CardObsidian,
                topLeft = Offset(inset, inset * 1.15f),
                size = Size(w - inset * 2f, h - inset * 2.3f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
            )

            // Decorative tinted jungle glow behind emblem
            drawOval(
                color = cardBackStyle.innerGlowColor,
                topLeft = Offset(w * 0.20f, h * 0.22f),
                size = Size(w * 0.60f, h * 0.56f)
            )

            // Style-specific flair (starlight sparkles or royal golden ring)
            when (cardBackStyle) {
                CardBackStyle.MIDNIGHT_STAR -> {
                    val stars = listOf(
                        Offset(w * 0.26f, h * 0.26f),
                        Offset(w * 0.74f, h * 0.24f),
                        Offset(w * 0.24f, h * 0.74f),
                        Offset(w * 0.76f, h * 0.70f),
                        Offset(w * 0.50f, h * 0.20f)
                    )
                    stars.forEachIndexed { i, pos ->
                        drawCircle(
                            color = if (i % 2 == 0) Color(0xFF7BE8D6) else BananaGold,
                            radius = w * (if (i == 4) 0.026f else 0.018f),
                            center = pos
                        )
                    }
                }
                CardBackStyle.ROYAL_GOLD -> {
                    drawOval(
                        color = BananaGold.copy(alpha = 0.45f),
                        topLeft = Offset(w * 0.20f, h * 0.22f),
                        size = Size(w * 0.60f, h * 0.56f),
                        style = Stroke(width = w * 0.022f)
                    )
                }
                CardBackStyle.VOLCANIC_CORAL -> {
                    drawOval(
                        color = Color(0xFFFF9F43).copy(alpha = 0.35f),
                        topLeft = Offset(w * 0.22f, h * 0.24f),
                        size = Size(w * 0.56f, h * 0.52f),
                        style = Stroke(width = w * 0.018f)
                    )
                }
                CardBackStyle.CLASSIC_SAGE -> Unit
            }

            // Peeking stylized monkey head + banana medallion
            drawStylizedMonkey(
                center = Offset(w * 0.50f, h * 0.44f),
                scale = w * 0.24f,
                bodyColor = cardBackStyle.monkeyColor,
                suitStyle = when (cardBackStyle) {
                    CardBackStyle.CLASSIC_SAGE -> 6
                    CardBackStyle.ROYAL_GOLD -> 2
                    CardBackStyle.VOLCANIC_CORAL -> 3
                    CardBackStyle.MIDNIGHT_STAR -> 5
                },
                upsideDown = false
            )
            drawCurvedBanana(
                center = Offset(w * 0.52f, h * 0.67f),
                radius = w * 0.13f,
                rotationDeg = -18f
            )

            // Tiny tropical accent dots
            drawCircle(BananaGold.copy(alpha = 0.85f), radius = w * 0.028f, center = Offset(w * 0.30f, h * 0.72f))
            drawCircle(cardBackStyle.frameColor.copy(alpha = 0.9f), radius = w * 0.025f, center = Offset(w * 0.70f, h * 0.28f))
        }
    }
}

private fun DrawScope.drawCardArtwork(
    cardValue: CardValue,
    primaryColor: Color,
    secondaryColor: Color
) {
    val w = size.width
    val h = size.height
    val borderThickness = w * 0.105f
    val margin = w * 0.032f

    // Inner obsidian depth gradient
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(CardObsidianInner, CardObsidian),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = h * 0.6f
        ),
        topLeft = Offset.Zero,
        size = size
    )

    // Draw tribal patterned frame border (4 edges)
    val isDouble = cardValue is CardValue.Double
    val suitId = when (cardValue) {
        is CardValue.Single -> cardValue.value
        is CardValue.Double -> cardValue.low
    }

    drawTribalBorder(
        w = w,
        h = h,
        margin = margin,
        thickness = borderThickness,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor,
        isDouble = isDouble,
        suitId = suitId
    )

    // Corner color shields behind the Fredoka numbers
    val badgeW = if (isDouble) w * 0.30f else w * 0.22f
    val badgeH = if (isDouble) h * 0.145f else h * 0.165f
    val cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)

    // Top-left & bottom-left shields
    drawCornerShield(Offset(margin, margin), Size(badgeW, badgeH), primaryColor, secondaryColor, isDouble, cornerRadius)
    drawCornerShield(Offset(w - margin - badgeW, margin), Size(badgeW, badgeH), secondaryColor, primaryColor, isDouble, cornerRadius)
    drawCornerShield(Offset(margin, h - margin - badgeH), Size(badgeW, badgeH), secondaryColor, primaryColor, isDouble, cornerRadius)
    drawCornerShield(Offset(w - margin - badgeW, h - margin - badgeH), Size(badgeW, badgeH), primaryColor, secondaryColor, isDouble, cornerRadius)

    // Subtle dark jungle botanical backdrop & looping vine in the middle
    drawJungleVineBackdrop(
        w = w,
        h = h,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor
    )

    // Twin Jungo Monkeys (upper upright + lower mirrored upside-down, matching the real deck!)
    val topSuit = when (cardValue) {
        is CardValue.Single -> cardValue.value
        is CardValue.Double -> cardValue.low
    }
    val bottomSuit = when (cardValue) {
        is CardValue.Single -> cardValue.value
        is CardValue.Double -> cardValue.high
    }

    // Center curved bananas nestled between the monkey tails
    drawCurvedBanana(
        center = Offset(w * 0.33f, h * 0.50f),
        radius = w * 0.095f,
        rotationDeg = -32f
    )
    drawCurvedBanana(
        center = Offset(w * 0.67f, h * 0.50f),
        radius = w * 0.095f,
        rotationDeg = 148f
    )

    // Upper monkey
    drawStylizedMonkey(
        center = Offset(w * 0.44f, h * 0.34f),
        scale = w * 0.205f,
        bodyColor = primaryColor,
        suitStyle = topSuit,
        upsideDown = false
    )

    // Lower mirrored monkey
    drawStylizedMonkey(
        center = Offset(w * 0.56f, h * 0.66f),
        scale = w * 0.205f,
        bodyColor = secondaryColor,
        suitStyle = bottomSuit,
        upsideDown = true
    )
}

private fun DrawScope.drawCornerShield(
    topLeft: Offset,
    shieldSize: Size,
    colorA: Color,
    colorB: Color,
    isDouble: Boolean,
    cornerRadius: CornerRadius
) {
    if (!isDouble) {
        drawRoundRect(
            color = colorA,
            topLeft = topLeft,
            size = shieldSize,
            cornerRadius = cornerRadius
        )
    } else {
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(colorA, colorA, colorB, colorB),
                start = topLeft,
                end = Offset(topLeft.x + shieldSize.width, topLeft.y + shieldSize.height)
            ),
            topLeft = topLeft,
            size = shieldSize,
            cornerRadius = cornerRadius
        )
    }
}

private fun DrawScope.drawTribalBorder(
    w: Float,
    h: Float,
    margin: Float,
    thickness: Float,
    primaryColor: Color,
    secondaryColor: Color,
    isDouble: Boolean,
    suitId: Int
) {
    val rectTopLeft = Offset(margin + thickness * 0.45f, margin + thickness * 0.45f)
    val rectSize = Size(w - (margin + thickness * 0.45f) * 2f, h - (margin + thickness * 0.45f) * 2f)

    // Base border frame
    val borderBrush = if (isDouble) {
        Brush.linearGradient(
            colors = listOf(primaryColor, secondaryColor, primaryColor, secondaryColor),
            start = Offset.Zero,
            end = Offset(w, h)
        )
    } else {
        Brush.linearGradient(listOf(primaryColor, primaryColor))
    }

    drawRoundRect(
        brush = borderBrush,
        topLeft = rectTopLeft,
        size = rectSize,
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = thickness * 0.85f)
    )

    // Intricate dark cutout geometric tribal pattern along all 4 sides (distinct per suit!)
    val patternColor = CardObsidian.copy(alpha = 0.72f)
    val step = w * 0.085f
    val topY = margin + thickness * 0.45f
    val botY = h - margin - thickness * 0.45f
    val leftX = margin + thickness * 0.45f
    val rightX = w - margin - thickness * 0.45f

    // Horizontal top & bottom motifs
    var cx = w * 0.28f
    while (cx <= w * 0.72f) {
        drawBorderMotif(Offset(cx, topY), thickness * 0.28f, suitId, patternColor, horizontal = true)
        drawBorderMotif(Offset(cx, botY), thickness * 0.28f, suitId, patternColor, horizontal = true)
        cx += step
    }

    // Vertical left & right motifs
    var cy = h * 0.22f
    while (cy <= h * 0.78f) {
        drawBorderMotif(Offset(leftX, cy), thickness * 0.28f, suitId, patternColor, horizontal = false)
        drawBorderMotif(Offset(rightX, cy), thickness * 0.28f, suitId, patternColor, horizontal = false)
        cy += step
    }
}

private fun DrawScope.drawBorderMotif(
    center: Offset,
    r: Float,
    suitId: Int,
    color: Color,
    horizontal: Boolean
) {
    when (suitId % 4) {
        1 -> { // Chevrons (1 & 5)
            val path = Path().apply {
                if (horizontal) {
                    moveTo(center.x - r, center.y - r * 0.6f)
                    lineTo(center.x, center.y + r * 0.6f)
                    lineTo(center.x + r, center.y - r * 0.6f)
                } else {
                    moveTo(center.x - r * 0.6f, center.y - r)
                    lineTo(center.x + r * 0.6f, center.y)
                    lineTo(center.x - r * 0.6f, center.y + r)
                }
            }
            drawPath(path, color = color, style = Stroke(width = r * 0.55f, cap = StrokeCap.Round))
        }
        2 -> { // Diamonds (2 & 6)
            val path = Path().apply {
                moveTo(center.x, center.y - r)
                lineTo(center.x + r, center.y)
                lineTo(center.x, center.y + r)
                lineTo(center.x - r, center.y)
                close()
            }
            drawPath(path, color = color)
        }
        3 -> { // Tribal notches / bars (3 & 7)
            if (horizontal) {
                drawLine(color, Offset(center.x, center.y - r), Offset(center.x, center.y + r), strokeWidth = r * 0.65f, cap = StrokeCap.Round)
            } else {
                drawLine(color, Offset(center.x - r, center.y), Offset(center.x + r, center.y), strokeWidth = r * 0.65f, cap = StrokeCap.Round)
            }
        }
        else -> { // Leaf dots (4 & 8)
            drawCircle(color = color, radius = r * 0.65f, center = center)
        }
    }
}

private fun DrawScope.drawJungleVineBackdrop(
    w: Float,
    h: Float,
    primaryColor: Color,
    secondaryColor: Color
) {
    // Looping vine connecting top & bottom monkeys
    val vinePath = Path().apply {
        moveTo(w * 0.25f, h * 0.28f)
        cubicTo(
            w * 0.14f, h * 0.45f,
            w * 0.86f, h * 0.55f,
            w * 0.75f, h * 0.72f
        )
    }
    drawPath(
        path = vinePath,
        brush = Brush.verticalGradient(
            listOf(primaryColor.copy(alpha = 0.45f), secondaryColor.copy(alpha = 0.45f))
        ),
        style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
    )

    // Subtle dark botanical leaves in corners of the black field
    val leafAlpha = 0.22f
    drawOval(
        color = primaryColor.copy(alpha = leafAlpha),
        topLeft = Offset(w * 0.60f, h * 0.20f),
        size = Size(w * 0.20f, h * 0.10f)
    )
    drawOval(
        color = secondaryColor.copy(alpha = leafAlpha),
        topLeft = Offset(w * 0.20f, h * 0.70f),
        size = Size(w * 0.20f, h * 0.10f)
    )
}

private fun DrawScope.drawStylizedMonkey(
    center: Offset,
    scale: Float,
    bodyColor: Color,
    suitStyle: Int,
    upsideDown: Boolean
) {
    val lightFace = lerpColor(bodyColor, CreamText, 0.48f)
    val darkShadow = lerpColor(bodyColor, CardObsidian, 0.38f)

    withTransform({
        translate(center.x, center.y)
        if (upsideDown) {
            rotate(180f, pivot = Offset.Zero)
        }
    }) {
        // Curly monkey tail looping outward
        val tailPath = Path().apply {
            moveTo(scale * 0.55f, scale * 0.42f)
            cubicTo(
                scale * 1.25f, scale * 0.35f,
                scale * 1.22f, -scale * 0.38f,
                scale * 0.78f, -scale * 0.34f
            )
            cubicTo(
                scale * 0.60f, -scale * 0.32f,
                scale * 0.62f, -scale * 0.10f,
                scale * 0.78f, -scale * 0.12f
            )
        }
        drawPath(
            path = tailPath,
            color = bodyColor,
            style = Stroke(width = scale * 0.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Compact playful body + outstretched little arms
        drawRoundRect(
            color = darkShadow,
            topLeft = Offset(-scale * 0.44f, scale * 0.18f),
            size = Size(scale * 0.88f, scale * 0.62f),
            cornerRadius = CornerRadius(scale * 0.38f, scale * 0.38f)
        )
        drawOval(
            color = lightFace.copy(alpha = 0.42f),
            topLeft = Offset(-scale * 0.24f, scale * 0.32f),
            size = Size(scale * 0.48f, scale * 0.38f)
        )

        // Round side ears
        drawCircle(color = bodyColor, radius = scale * 0.23f, center = Offset(-scale * 0.64f, -scale * 0.04f))
        drawCircle(color = lightFace, radius = scale * 0.12f, center = Offset(-scale * 0.64f, -scale * 0.04f))
        drawCircle(color = bodyColor, radius = scale * 0.23f, center = Offset(scale * 0.64f, -scale * 0.04f))
        drawCircle(color = lightFace, radius = scale * 0.12f, center = Offset(scale * 0.64f, -scale * 0.04f))

        // Suit-distinct hair tuft / crest on top of head
        val tuftPath = Path().apply {
            when (suitStyle % 3) {
                0 -> { // Spiky jungle tuft (3, 6)
                    moveTo(-scale * 0.24f, -scale * 0.45f)
                    lineTo(-scale * 0.08f, -scale * 0.78f)
                    lineTo(scale * 0.05f, -scale * 0.56f)
                    lineTo(scale * 0.22f, -scale * 0.76f)
                    lineTo(scale * 0.26f, -scale * 0.45f)
                    close()
                }
                1 -> { // Cute curled top-knot (1, 4, 7)
                    moveTo(-scale * 0.16f, -scale * 0.46f)
                    cubicTo(-scale * 0.25f, -scale * 0.82f, scale * 0.28f, -scale * 0.82f, scale * 0.14f, -scale * 0.46f)
                    close()
                }
                else -> { // Double leaf/crown ear tuft (2, 5, 8)
                    moveTo(-scale * 0.30f, -scale * 0.46f)
                    lineTo(0f, -scale * 0.74f)
                    lineTo(scale * 0.30f, -scale * 0.46f)
                    close()
                }
            }
        }
        drawPath(tuftPath, color = bodyColor)

        // Rounded head silhouette (signature Jungo wide-oval head)
        drawRoundRect(
            color = bodyColor,
            topLeft = Offset(-scale * 0.62f, -scale * 0.52f),
            size = Size(scale * 1.24f, scale * 0.92f),
            cornerRadius = CornerRadius(scale * 0.44f, scale * 0.44f)
        )

        // Lighter face mask
        drawRoundRect(
            color = lightFace,
            topLeft = Offset(-scale * 0.48f, -scale * 0.32f),
            size = Size(scale * 0.96f, scale * 0.62f),
            cornerRadius = CornerRadius(scale * 0.32f, scale * 0.32f)
        )

        // Iconic big bright Jungo oval eyes!
        val eyeRx = scale * 0.21f
        val eyeRy = scale * 0.24f
        drawOval(
            color = CreamText,
            topLeft = Offset(-scale * 0.40f, -scale * 0.28f),
            size = Size(eyeRx * 2f, eyeRy * 2f)
        )
        drawOval(
            color = CreamText,
            topLeft = Offset(scale * 0.02f, -scale * 0.28f),
            size = Size(eyeRx * 2f, eyeRy * 2f)
        )

        // Expressive dark pupils + specular catchlight
        val pupilShift = if (suitStyle % 2 == 0) scale * 0.04f else -scale * 0.04f
        drawCircle(
            color = CardObsidian,
            radius = scale * 0.11f,
            center = Offset(-scale * 0.19f + pupilShift, -scale * 0.04f)
        )
        drawCircle(
            color = CardObsidian,
            radius = scale * 0.11f,
            center = Offset(scale * 0.23f + pupilShift, -scale * 0.04f)
        )
        drawCircle(
            color = Color.White,
            radius = scale * 0.036f,
            center = Offset(-scale * 0.22f + pupilShift, -scale * 0.08f)
        )
        drawCircle(
            color = Color.White,
            radius = scale * 0.036f,
            center = Offset(scale * 0.20f + pupilShift, -scale * 0.08f)
        )

        // Cute tiny smile / snout line
        val smile = Path().apply {
            moveTo(-scale * 0.14f, scale * 0.18f)
            quadraticTo(0f, scale * 0.28f, scale * 0.14f, scale * 0.18f)
        }
        drawPath(
            path = smile,
            color = CardObsidian.copy(alpha = 0.85f),
            style = Stroke(width = scale * 0.055f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawCurvedBanana(
    center: Offset,
    radius: Float,
    rotationDeg: Float
) {
    withTransform({
        translate(center.x, center.y)
        rotate(rotationDeg, pivot = Offset.Zero)
    }) {
        val path = Path().apply {
            moveTo(-radius * 0.85f, -radius * 0.25f)
            quadraticTo(0f, radius * 0.95f, radius * 0.90f, -radius * 0.20f)
            quadraticTo(0f, radius * 0.32f, -radius * 0.85f, -radius * 0.25f)
            close()
        }
        drawPath(path, color = BananaGold)
        // Little brown stem tip
        drawCircle(
            color = Color(0xFF6B421E),
            radius = radius * 0.13f,
            center = Offset(radius * 0.88f, -radius * 0.20f)
        )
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
