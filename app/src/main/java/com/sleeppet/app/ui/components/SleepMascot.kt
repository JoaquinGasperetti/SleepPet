package com.sleeppet.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sleeppet.app.data.PetMood
import com.sleeppet.app.ui.theme.AmberYawn
import com.sleeppet.app.ui.theme.CoralTired
import com.sleeppet.app.ui.theme.DreamMint
import com.sleeppet.app.ui.theme.MoonLavender
import com.sleeppet.app.ui.theme.StarCyan
import kotlin.math.sin

/**
 * Mascota animada "Lumi" dibujada íntegramente en Jetpack Compose Canvas.
 * Sus expresiones, postura, aura, respiración y partículas cambian según el [PetMood].
 */
@Composable
fun SleepMascot(
    mood: PetMood,
    tapCount: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp
) {
    val infinite = rememberInfiniteTransition(label = "mascot_idle")

    val breathPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    PetMood.RADIANT -> 1600
                    PetMood.HAPPY -> 2200
                    PetMood.SLEEPY -> 3200
                    PetMood.EXHAUSTED -> 3800
                    PetMood.NEUTRAL -> 2600
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath"
    )

    val sparkleFloat by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle"
    )

    val tapBounce by animateFloatAsState(
        targetValue = if (tapCount % 2 == 0) 1f else 1.07f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 350f),
        label = "tap_bounce"
    )

    val bodyTopColor = when (mood) {
        PetMood.RADIANT -> Color(0xFF8EF0E0)
        PetMood.HAPPY -> Color(0xFFA9B8FF)
        PetMood.SLEEPY -> Color(0xFF9C93C4)
        PetMood.EXHAUSTED -> Color(0xFF7B7691)
        PetMood.NEUTRAL -> Color(0xFF8AA8D6)
    }

    val bodyBottomColor = when (mood) {
        PetMood.RADIANT -> Color(0xFF5A7CFF)
        PetMood.HAPPY -> Color(0xFF6B5CE7)
        PetMood.SLEEPY -> Color(0xFF5E548E)
        PetMood.EXHAUSTED -> Color(0xFF474259)
        PetMood.NEUTRAL -> Color(0xFF4D5E82)
    }

    val auraColor = when (mood) {
        PetMood.RADIANT -> DreamMint.copy(alpha = 0.35f)
        PetMood.HAPPY -> MoonLavender.copy(alpha = 0.28f)
        PetMood.SLEEPY -> AmberYawn.copy(alpha = 0.18f)
        PetMood.EXHAUSTED -> CoralTired.copy(alpha = 0.16f)
        PetMood.NEUTRAL -> StarCyan.copy(alpha = 0.20f)
    }

    Box(
        modifier = modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            val bobAmplitude = when (mood) {
                PetMood.RADIANT -> h * 0.035f
                PetMood.HAPPY -> h * 0.022f
                PetMood.SLEEPY -> h * 0.012f
                PetMood.EXHAUSTED -> h * 0.008f
                PetMood.NEUTRAL -> h * 0.016f
            }
            val bobOffset = sin(breathPhase) * bobAmplitude
            val breathScaleX = 1f + sin(breathPhase) * 0.025f
            val breathScaleY = 1f - sin(breathPhase) * 0.02f

            // 1. Aura exterior suave
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(auraColor, Color.Transparent),
                    center = Offset(cx, cy + bobOffset),
                    radius = w * 0.50f
                ),
                radius = w * 0.50f,
                center = Offset(cx, cy + bobOffset)
            )

            // 2. Sombra en el piso
            val shadowScale = 1f - (bobOffset / (h * 0.16f)).coerceIn(-0.1f, 0.15f)
            drawOval(
                color = Color.Black.copy(alpha = 0.30f),
                topLeft = Offset(cx - w * 0.26f * shadowScale, h * 0.80f),
                size = Size(w * 0.52f * shadowScale, h * 0.07f)
            )

            // 3. Cuerpo de Lumi (nube/búho nocturno adorable)
            scale(
                scaleX = breathScaleX * tapBounce,
                scaleY = breathScaleY * tapBounce,
                pivot = Offset(cx, cy + bobOffset)
            ) {
                val bodyW = w * 0.58f
                val bodyH = if (mood == PetMood.EXHAUSTED) h * 0.44f else h * 0.50f
                val bodyTop = cy - bodyH / 2f + bobOffset + (if (mood == PetMood.EXHAUSTED) h * 0.05f else 0f)
                val bodyLeft = cx - bodyW / 2f

                // Orejitas / penachos redondeados
                val earColor = bodyTopColor
                drawCircle(
                    color = earColor,
                    radius = w * 0.085f,
                    center = Offset(bodyLeft + bodyW * 0.18f, bodyTop + bodyH * 0.10f)
                )
                drawCircle(
                    color = earColor,
                    radius = w * 0.085f,
                    center = Offset(bodyLeft + bodyW * 0.82f, bodyTop + bodyH * 0.10f)
                )

                // Cuerpo principal
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(bodyTopColor, bodyBottomColor),
                        startY = bodyTop,
                        endY = bodyTop + bodyH
                    ),
                    topLeft = Offset(bodyLeft, bodyTop),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(bodyW * 0.46f, bodyW * 0.46f)
                )

                // Pancita iluminada
                drawOval(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(cx - bodyW * 0.30f, bodyTop + bodyH * 0.52f),
                    size = Size(bodyW * 0.60f, bodyH * 0.36f)
                )

                // Gorrito de dormir (para Somnolienta / Agotada)
                if (mood == PetMood.SLEEPY || mood == PetMood.EXHAUSTED) {
                    val hatPath = Path().apply {
                        moveTo(cx - bodyW * 0.30f, bodyTop + bodyH * 0.06f)
                        quadraticTo(
                            cx - bodyW * 0.05f, bodyTop - h * 0.16f,
                            cx + bodyW * 0.38f, bodyTop - h * 0.02f
                        )
                        lineTo(cx + bodyW * 0.25f, bodyTop + bodyH * 0.08f)
                        close()
                    }
                    drawPath(hatPath, color = Color(0xFF4F46E5))
                    drawCircle(
                        color = Color(0xFFFDE68A),
                        radius = w * 0.036f,
                        center = Offset(cx + bodyW * 0.39f, bodyTop - h * 0.02f)
                    )
                }

                // Mejillas ruborizadas
                val cheekColor = when (mood) {
                    PetMood.RADIANT -> Color(0xFFFF8FAB).copy(alpha = 0.55f)
                    PetMood.HAPPY -> Color(0xFFFF9EB5).copy(alpha = 0.42f)
                    else -> Color(0xFFFF9EB5).copy(alpha = 0.18f)
                }
                val eyeY = bodyTop + bodyH * 0.44f
                val eyeOffsetX = bodyW * 0.20f

                drawOval(
                    color = cheekColor,
                    topLeft = Offset(cx - eyeOffsetX - w * 0.07f, eyeY + h * 0.035f),
                    size = Size(w * 0.075f, h * 0.035f)
                )
                drawOval(
                    color = cheekColor,
                    topLeft = Offset(cx + eyeOffsetX - w * 0.005f, eyeY + h * 0.035f),
                    size = Size(w * 0.075f, h * 0.035f)
                )

                // Ojos y boca según el estado de ánimo
                drawFace(
                    mood = mood,
                    cx = cx,
                    eyeY = eyeY,
                    eyeOffsetX = eyeOffsetX,
                    w = w,
                    h = h
                )
            }

            // 4. Partículas ambientales (estrellitas, destellos o Zzz)
            when (mood) {
                PetMood.RADIANT -> {
                    drawSparkle(Offset(cx - w * 0.35f, cy - h * 0.26f - sparkleFloat * 14f), w * 0.045f, AmberYawn)
                    drawSparkle(Offset(cx + w * 0.36f, cy - h * 0.20f + sparkleFloat * 10f), w * 0.038f, StarCyan)
                    drawSparkle(Offset(cx + w * 0.28f, cy + h * 0.18f - sparkleFloat * 10f), w * 0.030f, DreamMint)
                }
                PetMood.HAPPY -> {
                    drawSparkle(Offset(cx + w * 0.34f, cy - h * 0.24f - sparkleFloat * 8f), w * 0.032f, Color(0xFFFDE68A))
                }
                PetMood.SLEEPY, PetMood.EXHAUSTED -> {
                    drawZzzBubble(
                        start = Offset(cx + w * 0.25f, cy - h * 0.16f - sparkleFloat * 18f),
                        size = w * 0.055f,
                        color = MoonLavender.copy(alpha = 0.85f)
                    )
                    drawZzzBubble(
                        start = Offset(cx + w * 0.36f, cy - h * 0.30f - sparkleFloat * 24f),
                        size = w * 0.040f,
                        color = StarCyan.copy(alpha = 0.65f)
                    )
                }
                PetMood.NEUTRAL -> {
                    drawCircle(
                        color = StarCyan.copy(alpha = 0.6f),
                        radius = w * 0.018f,
                        center = Offset(cx + w * 0.33f, cy - h * 0.24f - sparkleFloat * 10f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawFace(
    mood: PetMood,
    cx: Float,
    eyeY: Float,
    eyeOffsetX: Float,
    w: Float,
    h: Float
) {
    val ink = Color(0xFF17182E)
    val leftEyeX = cx - eyeOffsetX
    val rightEyeX = cx + eyeOffsetX
    val eyeR = w * 0.042f

    when (mood) {
        PetMood.RADIANT -> {
            // Ojos brillantes grandes con doble reflejo
            listOf(leftEyeX, rightEyeX).forEach { ex ->
                drawCircle(ink, radius = eyeR * 1.15f, center = Offset(ex, eyeY))
                drawCircle(Color.White, radius = eyeR * 0.42f, center = Offset(ex - eyeR * 0.30f, eyeY - eyeR * 0.30f))
                drawCircle(Color.White, radius = eyeR * 0.20f, center = Offset(ex + eyeR * 0.32f, eyeY + eyeR * 0.25f))
            }
            // Gran sonrisa feliz
            val mouth = Path().apply {
                moveTo(cx - w * 0.07f, eyeY + h * 0.055f)
                quadraticTo(cx, eyeY + h * 0.13f, cx + w * 0.07f, eyeY + h * 0.055f)
            }
            drawPath(mouth, color = ink, style = Stroke(width = w * 0.018f, cap = StrokeCap.Round))
        }

        PetMood.HAPPY -> {
            listOf(leftEyeX, rightEyeX).forEach { ex ->
                drawCircle(ink, radius = eyeR, center = Offset(ex, eyeY))
                drawCircle(Color.White, radius = eyeR * 0.34f, center = Offset(ex - eyeR * 0.25f, eyeY - eyeR * 0.25f))
            }
            val mouth = Path().apply {
                moveTo(cx - w * 0.055f, eyeY + h * 0.06f)
                quadraticTo(cx, eyeY + h * 0.105f, cx + w * 0.055f, eyeY + h * 0.06f)
            }
            drawPath(mouth, color = ink, style = Stroke(width = w * 0.016f, cap = StrokeCap.Round))
        }

        PetMood.SLEEPY -> {
            // Ojos semicerrados con párpado pesado
            listOf(leftEyeX, rightEyeX).forEach { ex ->
                val lid = Path().apply {
                    moveTo(ex - eyeR * 1.1f, eyeY)
                    quadraticTo(ex, eyeY + eyeR * 0.9f, ex + eyeR * 1.1f, eyeY)
                }
                drawPath(lid, color = ink, style = Stroke(width = w * 0.019f, cap = StrokeCap.Round))
            }
            // Boca de bostezo pequeño
            drawOval(
                color = ink,
                topLeft = Offset(cx - w * 0.028f, eyeY + h * 0.055f),
                size = Size(w * 0.056f, h * 0.038f)
            )
        }

        PetMood.EXHAUSTED -> {
            // Ojeras suaves
            listOf(leftEyeX, rightEyeX).forEach { ex ->
                drawArc(
                    color = Color(0xFF3E355C).copy(alpha = 0.65f),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(ex - eyeR * 1.1f, eyeY + eyeR * 0.3f),
                    size = Size(eyeR * 2.2f, eyeR * 1.1f),
                    style = Stroke(width = w * 0.014f, cap = StrokeCap.Round)
                )
                drawLine(
                    color = ink,
                    start = Offset(ex - eyeR, eyeY),
                    end = Offset(ex + eyeR, eyeY + eyeR * 0.25f),
                    strokeWidth = w * 0.018f,
                    cap = StrokeCap.Round
                )
            }
            // Boca triste/agotada
            val mouth = Path().apply {
                moveTo(cx - w * 0.055f, eyeY + h * 0.095f)
                quadraticTo(cx, eyeY + h * 0.055f, cx + w * 0.055f, eyeY + h * 0.095f)
            }
            drawPath(mouth, color = ink, style = Stroke(width = w * 0.016f, cap = StrokeCap.Round))
        }

        PetMood.NEUTRAL -> {
            listOf(leftEyeX, rightEyeX).forEach { ex ->
                drawCircle(ink, radius = eyeR * 0.9f, center = Offset(ex, eyeY))
                drawCircle(Color.White, radius = eyeR * 0.30f, center = Offset(ex - eyeR * 0.25f, eyeY - eyeR * 0.25f))
            }
            drawLine(
                color = ink,
                start = Offset(cx - w * 0.04f, eyeY + h * 0.075f),
                end = Offset(cx + w * 0.04f, eyeY + h * 0.075f),
                strokeWidth = w * 0.015f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawZzzBubble(start: Offset, size: Float, color: Color) {
    val stroke = Stroke(width = size * 0.24f, cap = StrokeCap.Round)
    val path = Path().apply {
        moveTo(start.x, start.y)
        lineTo(start.x + size, start.y)
        lineTo(start.x, start.y + size)
        lineTo(start.x + size, start.y + size)
    }
    drawPath(path, color = color, style = stroke)
}
