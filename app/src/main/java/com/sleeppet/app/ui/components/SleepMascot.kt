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
import com.sleeppet.app.data.PetAccessory
import com.sleeppet.app.data.PetMood
import com.sleeppet.app.ui.theme.AmberYawn
import com.sleeppet.app.ui.theme.CoralTired
import com.sleeppet.app.ui.theme.DreamMint
import com.sleeppet.app.ui.theme.MoonLavender
import com.sleeppet.app.ui.theme.StarCyan
import kotlin.math.sin

fun moodAccentColor(mood: PetMood): Color = when (mood) {
    PetMood.RADIANT -> DreamMint
    PetMood.ATHLETIC -> Color(0xFF4ADE80)
    PetMood.ENERGETIC -> Color(0xFF22D3EE)
    PetMood.ZEN -> Color(0xFF67E8F9)
    PetMood.PEACEFUL -> Color(0xFF93C5FD)
    PetMood.DREAMY -> Color(0xFFC084FC)
    PetMood.RECOVERING -> Color(0xFF2DD4BF)
    PetMood.HAPPY -> MoonLavender
    PetMood.NOCTURNAL -> Color(0xFF818CF8)
    PetMood.OVERTRAINED -> Color(0xFFF97316)
    PetMood.GROGGY -> Color(0xFFF59E0B)
    PetMood.STRESSED -> Color(0xFFF43F5E)
    PetMood.RESTLESS -> Color(0xFFFB923C)
    PetMood.SLEEPY -> AmberYawn
    PetMood.EXHAUSTED -> CoralTired
    PetMood.WAITING -> StarCyan
}

@Composable
fun SleepMascot(
    mood: PetMood,
    tapCount: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    equippedAccessory: PetAccessory = PetAccessory.NONE,
    tuckedIn: Boolean = false
) {
    val infinite = rememberInfiniteTransition(label = "mascot_idle")

    val breathPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mood) {
                    PetMood.RADIANT, PetMood.ENERGETIC, PetMood.ATHLETIC -> 1350
                    PetMood.STRESSED, PetMood.RESTLESS -> 1600
                    PetMood.HAPPY, PetMood.DREAMY -> 2150
                    PetMood.ZEN, PetMood.PEACEFUL, PetMood.RECOVERING -> 2900
                    PetMood.NOCTURNAL, PetMood.GROGGY, PetMood.OVERTRAINED -> 2950
                    PetMood.SLEEPY -> 3300
                    PetMood.EXHAUSTED -> 3900
                    PetMood.WAITING -> 2500
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "breath"
    )

    val floatPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )

    val tapBounce by animateFloatAsState(
        targetValue = if (tapCount % 2 == 0) 1f else 1.08f,
        animationSpec = spring(dampingRatio = 0.4f, stiffness = 350f),
        label = "tap_bounce"
    )

    val (bodyTop, bodyBottom) = when (mood) {
        PetMood.RADIANT -> Color(0xFF8EF0E0) to Color(0xFF3B82F6)
        PetMood.ATHLETIC -> Color(0xFF86EFAC) to Color(0xFF059669)
        PetMood.ENERGETIC -> Color(0xFF67E8F9) to Color(0xFF2563EB)
        PetMood.ZEN -> Color(0xFFA5F3FC) to Color(0xFF6366F1)
        PetMood.PEACEFUL -> Color(0xFFBAE6FD) to Color(0xFF6366F1)
        PetMood.DREAMY -> Color(0xFFE9D5FF) to Color(0xFF9333EA)
        PetMood.RECOVERING -> Color(0xFF99F6E4) to Color(0xFF0F766E)
        PetMood.HAPPY -> Color(0xFFA9B8FF) to Color(0xFF6B5CE7)
        PetMood.NOCTURNAL -> Color(0xFF818CF8) to Color(0xFF312E81)
        PetMood.OVERTRAINED -> Color(0xFFFED7AA) to Color(0xFFEA580C)
        PetMood.GROGGY -> Color(0xFFFDE68A) to Color(0xFFB45309)
        PetMood.STRESSED -> Color(0xFFFECDD3) to Color(0xFFBE123C)
        PetMood.RESTLESS -> Color(0xFFFDBA74) to Color(0xFF9A3412)
        PetMood.SLEEPY -> Color(0xFF9C93C4) to Color(0xFF5E548E)
        PetMood.EXHAUSTED -> Color(0xFF7B7691) to Color(0xFF474259)
        PetMood.WAITING -> Color(0xFF8AA8D6) to Color(0xFF4D5E82)
    }

    val auraColor = moodAccentColor(mood).copy(alpha = when (mood) {
        PetMood.RADIANT, PetMood.ENERGETIC, PetMood.ATHLETIC -> 0.36f
        PetMood.DREAMY, PetMood.PEACEFUL, PetMood.ZEN -> 0.32f
        PetMood.EXHAUSTED -> 0.16f
        else -> 0.22f
    })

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

            val bobAmp = when (mood) {
                PetMood.RADIANT, PetMood.ENERGETIC, PetMood.ATHLETIC -> h * 0.040f
                PetMood.DREAMY -> h * 0.028f
                PetMood.HAPPY, PetMood.PEACEFUL, PetMood.ZEN, PetMood.RECOVERING -> h * 0.020f
                PetMood.STRESSED, PetMood.RESTLESS -> h * 0.015f
                PetMood.EXHAUSTED -> h * 0.007f
                else -> h * 0.012f
            }
            val bobOffset = sin(breathPhase) * bobAmp
            val scaleX = 1f + sin(breathPhase) * 0.025f
            val scaleY = 1f - sin(breathPhase) * 0.02f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(auraColor, Color.Transparent),
                    center = Offset(cx, cy + bobOffset),
                    radius = w * 0.50f
                ),
                radius = w * 0.50f,
                center = Offset(cx, cy + bobOffset)
            )

            // Halo zen
            if (mood == PetMood.ZEN) {
                drawOval(
                    color = Color(0xFF67E8F9).copy(alpha = 0.65f),
                    topLeft = Offset(cx - w * 0.22f, cy - h * 0.35f + bobOffset * 0.5f),
                    size = Size(w * 0.44f, h * 0.09f),
                    style = Stroke(width = w * 0.018f)
                )
            }

            val shadowScale = 1f - (bobOffset / (h * 0.16f)).coerceIn(-0.1f, 0.15f)
            drawOval(
                color = Color.Black.copy(alpha = 0.30f),
                topLeft = Offset(cx - w * 0.26f * shadowScale, h * 0.80f),
                size = Size(w * 0.52f * shadowScale, h * 0.07f)
            )

            scale(
                scaleX = scaleX * tapBounce,
                scaleY = scaleY * tapBounce,
                pivot = Offset(cx, cy + bobOffset)
            ) {
                val bodyW = w * 0.58f
                val bodyH = if (mood == PetMood.EXHAUSTED || mood == PetMood.GROGGY || mood == PetMood.OVERTRAINED) {
                    h * 0.44f
                } else h * 0.50f
                val bodyY = cy - bodyH / 2f + bobOffset +
                    (if (mood == PetMood.EXHAUSTED || mood == PetMood.OVERTRAINED) h * 0.04f else 0f)
                val bodyLeft = cx - bodyW / 2f

                drawCircle(bodyTop, radius = w * 0.085f, center = Offset(bodyLeft + bodyW * 0.18f, bodyY + bodyH * 0.10f))
                drawCircle(bodyTop, radius = w * 0.085f, center = Offset(bodyLeft + bodyW * 0.82f, bodyY + bodyH * 0.10f))

                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(bodyTop, bodyBottom), bodyY, bodyY + bodyH),
                    topLeft = Offset(bodyLeft, bodyY),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(bodyW * 0.46f, bodyW * 0.46f)
                )

                drawOval(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(cx - bodyW * 0.30f, bodyY + bodyH * 0.52f),
                    size = Size(bodyW * 0.60f, bodyH * 0.36f)
                )

                // Vincha deportiva
                if (mood == PetMood.ATHLETIC || mood == PetMood.OVERTRAINED) {
                    val bandColor = if (mood == PetMood.ATHLETIC) Color(0xFF10B981) else Color(0xFFFB923C)
                    drawRoundRect(
                        color = bandColor,
                        topLeft = Offset(bodyLeft + bodyW * 0.04f, bodyY + bodyH * 0.18f),
                        size = Size(bodyW * 0.92f, bodyH * 0.10f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }

                // Gorrito de dormir
                if (mood == PetMood.SLEEPY || mood == PetMood.EXHAUSTED || mood == PetMood.NOCTURNAL) {
                    val hatColor = if (mood == PetMood.NOCTURNAL) Color(0xFF1E1B4B) else Color(0xFF4F46E5)
                    val hatPath = Path().apply {
                        moveTo(cx - bodyW * 0.30f, bodyY + bodyH * 0.06f)
                        quadraticTo(cx - bodyW * 0.05f, bodyY - h * 0.16f, cx + bodyW * 0.38f, bodyY - h * 0.02f)
                        lineTo(cx + bodyW * 0.25f, bodyY + bodyH * 0.08f)
                        close()
                    }
                    drawPath(hatPath, color = hatColor)
                    drawCircle(Color(0xFFFDE68A), radius = w * 0.036f, center = Offset(cx + bodyW * 0.39f, bodyY - h * 0.02f))
                }

                // Bufanda
                if (mood == PetMood.RECOVERING) {
                    drawRoundRect(
                        color = Color(0xFFFDE68A),
                        topLeft = Offset(cx - bodyW * 0.38f, bodyY + bodyH * 0.62f),
                        size = Size(bodyW * 0.76f, bodyH * 0.14f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }

                val eyeY = bodyY + bodyH * 0.44f
                val eyeOffsetX = bodyW * 0.20f
                val cheekAlpha = when (mood) {
                    PetMood.RADIANT, PetMood.ENERGETIC, PetMood.ATHLETIC, PetMood.DREAMY -> 0.55f
                    PetMood.HAPPY, PetMood.PEACEFUL, PetMood.ZEN, PetMood.RECOVERING -> 0.40f
                    else -> 0.18f
                }
                val cheek = Color(0xFFFF8FAB).copy(alpha = cheekAlpha)
                drawOval(cheek, Offset(cx - eyeOffsetX - w * 0.07f, eyeY + h * 0.035f), Size(w * 0.075f, h * 0.035f))
                drawOval(cheek, Offset(cx + eyeOffsetX - w * 0.005f, eyeY + h * 0.035f), Size(w * 0.075f, h * 0.035f))

                drawFace(if (tuckedIn) PetMood.PEACEFUL else mood, cx, eyeY, eyeOffsetX, w, h)

                // Accesorio desbloqueable equipado
                when (equippedAccessory) {
                    PetAccessory.HEART_PIN -> {
                        drawCircle(Color(0xFFFB7185), w * 0.032f, Offset(cx - bodyW * 0.24f, bodyY + bodyH * 0.14f))
                        drawCircle(Color(0xFFFFB3C1), w * 0.015f, Offset(cx - bodyW * 0.26f, bodyY + bodyH * 0.12f))
                    }
                    PetAccessory.GOLDEN_CAP -> {
                        val cap = Path().apply {
                            moveTo(cx - bodyW * 0.28f, bodyY + bodyH * 0.06f)
                            quadraticTo(cx, bodyY - h * 0.16f, cx + bodyW * 0.28f, bodyY + bodyH * 0.06f)
                            close()
                        }
                        drawPath(cap, Color(0xFFFBBF24))
                        drawCircle(Color.White, w * 0.028f, Offset(cx, bodyY - h * 0.055f))
                    }
                    PetAccessory.SKY_SCARF -> {
                        drawRoundRect(
                            Color(0xFF38BDF8),
                            Offset(cx - bodyW * 0.40f, bodyY + bodyH * 0.64f),
                            Size(bodyW * 0.80f, bodyH * 0.13f),
                            CornerRadius(14f, 14f)
                        )
                    }
                    PetAccessory.STAR_CROWN -> {
                        val crown = Path().apply {
                            moveTo(cx - bodyW * 0.22f, bodyY + bodyH * 0.04f)
                            lineTo(cx - bodyW * 0.18f, bodyY - h * 0.08f)
                            lineTo(cx - bodyW * 0.07f, bodyY - h * 0.01f)
                            lineTo(cx, bodyY - h * 0.11f)
                            lineTo(cx + bodyW * 0.07f, bodyY - h * 0.01f)
                            lineTo(cx + bodyW * 0.18f, bodyY - h * 0.08f)
                            lineTo(cx + bodyW * 0.22f, bodyY + bodyH * 0.04f)
                            close()
                        }
                        drawPath(crown, Color(0xFFFDE047))
                    }
                    PetAccessory.CHILL_SHADES -> {
                        drawRoundRect(Color(0xFF0F172A), Offset(cx - eyeOffsetX - w * 0.06f, eyeY - h * 0.028f), Size(w * 0.12f, h * 0.056f), CornerRadius(10f, 10f))
                        drawRoundRect(Color(0xFF0F172A), Offset(cx + eyeOffsetX - w * 0.06f, eyeY - h * 0.028f), Size(w * 0.12f, h * 0.056f), CornerRadius(10f, 10f))
                        drawLine(Color(0xFF0F172A), Offset(cx - w * 0.03f, eyeY), Offset(cx + w * 0.03f, eyeY), w * 0.014f)
                    }
                    PetAccessory.NONE -> Unit
                }

                // Frazada acogedora cuando el usuario arropa a Lumi
                if (tuckedIn) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF6366F1), Color(0xFF312E81))),
                        topLeft = Offset(bodyLeft - w * 0.05f, bodyY + bodyH * 0.54f),
                        size = Size(bodyW + w * 0.10f, bodyH * 0.52f),
                        cornerRadius = CornerRadius(24f, 24f)
                    )
                    drawLine(
                        color = Color(0xFFA78BFA).copy(alpha = 0.7f),
                        start = Offset(bodyLeft - w * 0.02f, bodyY + bodyH * 0.59f),
                        end = Offset(bodyLeft + bodyW + w * 0.02f, bodyY + bodyH * 0.59f),
                        strokeWidth = w * 0.020f,
                        cap = StrokeCap.Round
                    )
                }
            }

            when (mood) {
                PetMood.RADIANT -> {
                    drawSparkle(Offset(cx - w * 0.35f, cy - h * 0.26f - floatPhase * 14f), w * 0.048f, AmberYawn)
                    drawSparkle(Offset(cx + w * 0.36f, cy - h * 0.20f + floatPhase * 10f), w * 0.040f, StarCyan)
                    drawSparkle(Offset(cx + w * 0.28f, cy + h * 0.18f - floatPhase * 10f), w * 0.032f, DreamMint)
                }
                PetMood.ATHLETIC -> {
                    drawSparkle(Offset(cx + w * 0.36f, cy - h * 0.22f - floatPhase * 12f), w * 0.044f, Color(0xFF4ADE80))
                    drawLightning(Offset(cx - w * 0.36f, cy - h * 0.22f - floatPhase * 8f), w * 0.055f, Color(0xFFFDE047))
                }
                PetMood.ENERGETIC -> {
                    drawLightning(Offset(cx + w * 0.34f, cy - h * 0.24f - floatPhase * 10f), w * 0.06f, Color(0xFFFDE047))
                    drawSparkle(Offset(cx - w * 0.33f, cy - h * 0.18f + floatPhase * 8f), w * 0.035f, Color(0xFF22D3EE))
                }
                PetMood.ZEN -> {
                    drawSparkle(Offset(cx - w * 0.33f, cy - h * 0.16f - floatPhase * 10f), w * 0.030f, Color(0xFF67E8F9))
                    drawSparkle(Offset(cx + w * 0.33f, cy - h * 0.12f - floatPhase * 12f), w * 0.026f, Color(0xFFE0F2FE))
                }
                PetMood.DREAMY -> {
                    drawCircle(Color(0xFFE9D5FF).copy(alpha = 0.7f), w * 0.025f, Offset(cx + w * 0.28f, cy - h * 0.16f - floatPhase * 12f))
                    drawCircle(Color(0xFFC084FC).copy(alpha = 0.65f), w * 0.038f, Offset(cx + w * 0.36f, cy - h * 0.28f - floatPhase * 18f))
                    drawSparkle(Offset(cx - w * 0.33f, cy - h * 0.22f - floatPhase * 10f), w * 0.032f, Color(0xFFFDE68A))
                }
                PetMood.PEACEFUL, PetMood.HAPPY -> {
                    drawSparkle(Offset(cx + w * 0.33f, cy - h * 0.22f - floatPhase * 8f), w * 0.032f, Color(0xFFFDE68A))
                }
                PetMood.RECOVERING -> {
                    drawSparkle(Offset(cx - w * 0.32f, cy - h * 0.20f - floatPhase * 8f), w * 0.034f, Color(0xFF5EEAD4))
                }
                PetMood.NOCTURNAL -> {
                    drawCrescentMoon(Offset(cx + w * 0.34f, cy - h * 0.24f - floatPhase * 8f), w * 0.055f, Color(0xFFFDE68A))
                }
                PetMood.OVERTRAINED, PetMood.GROGGY -> {
                    drawCircle(StarCyan.copy(alpha = 0.85f), w * 0.024f, Offset(cx + w * 0.30f, cy - h * 0.14f + floatPhase * 10f))
                }
                PetMood.STRESSED -> {
                    drawZigZag(Offset(cx - w * 0.36f, cy - h * 0.24f - floatPhase * 6f), w * 0.06f, Color(0xFFF43F5E))
                    drawZigZag(Offset(cx + w * 0.24f, cy - h * 0.22f - floatPhase * 8f), w * 0.05f, Color(0xFFF43F5E))
                }
                PetMood.RESTLESS -> {
                    drawZigZag(Offset(cx - w * 0.36f, cy - h * 0.22f - floatPhase * 6f), w * 0.06f, Color(0xFFFB923C))
                }
                PetMood.SLEEPY, PetMood.EXHAUSTED -> {
                    drawZzz(Offset(cx + w * 0.25f, cy - h * 0.16f - floatPhase * 16f), w * 0.052f, MoonLavender.copy(alpha = 0.85f))
                    drawZzz(Offset(cx + w * 0.36f, cy - h * 0.30f - floatPhase * 22f), w * 0.038f, StarCyan.copy(alpha = 0.65f))
                }
                PetMood.WAITING -> {
                    drawCircle(StarCyan.copy(alpha = 0.65f), w * 0.020f, Offset(cx + w * 0.32f, cy - h * 0.22f - floatPhase * 10f))
                }
            }
        }
    }
}

private fun DrawScope.drawFace(
    mood: PetMood, cx: Float, eyeY: Float, eyeOffsetX: Float, w: Float, h: Float
) {
    val ink = Color(0xFF17182E)
    val lx = cx - eyeOffsetX
    val rx = cx + eyeOffsetX
    val r = w * 0.042f

    when (mood) {
        PetMood.RADIANT, PetMood.ENERGETIC, PetMood.ATHLETIC -> {
            listOf(lx, rx).forEach { ex ->
                drawCircle(ink, radius = r * 1.15f, center = Offset(ex, eyeY))
                drawCircle(Color.White, radius = r * 0.42f, center = Offset(ex - r * 0.3f, eyeY - r * 0.3f))
                drawCircle(Color.White, radius = r * 0.20f, center = Offset(ex + r * 0.3f, eyeY + r * 0.25f))
            }
            val mouth = Path().apply {
                moveTo(cx - w * 0.075f, eyeY + h * 0.052f)
                quadraticTo(cx, eyeY + h * 0.135f, cx + w * 0.075f, eyeY + h * 0.052f)
            }
            drawPath(mouth, ink, style = Stroke(w * 0.019f, cap = StrokeCap.Round))
        }
        PetMood.PEACEFUL, PetMood.ZEN -> {
            listOf(lx, rx).forEach { ex ->
                val arc = Path().apply {
                    moveTo(ex - r * 1.1f, eyeY + r * 0.2f)
                    quadraticTo(ex, eyeY - r * 0.8f, ex + r * 1.1f, eyeY + r * 0.2f)
                }
                drawPath(arc, ink, style = Stroke(w * 0.018f, cap = StrokeCap.Round))
            }
            val mouth = Path().apply {
                moveTo(cx - w * 0.055f, eyeY + h * 0.06f)
                quadraticTo(cx, eyeY + h * 0.105f, cx + w * 0.055f, eyeY + h * 0.06f)
            }
            drawPath(mouth, ink, style = Stroke(w * 0.016f, cap = StrokeCap.Round))
        }
        PetMood.DREAMY -> {
            listOf(lx, rx).forEach { ex -> drawSparkle(Offset(ex, eyeY), r * 1.15f, ink) }
            val mouth = Path().apply {
                moveTo(cx - w * 0.045f, eyeY + h * 0.065f)
                quadraticTo(cx, eyeY + h * 0.10f, cx + w * 0.045f, eyeY + h * 0.065f)
            }
            drawPath(mouth, ink, style = Stroke(w * 0.015f, cap = StrokeCap.Round))
        }
        PetMood.HAPPY, PetMood.RECOVERING -> {
            listOf(lx, rx).forEach { ex ->
                drawCircle(ink, radius = r, center = Offset(ex, eyeY))
                drawCircle(Color.White, radius = r * 0.34f, center = Offset(ex - r * 0.25f, eyeY - r * 0.25f))
            }
            val mouth = Path().apply {
                moveTo(cx - w * 0.055f, eyeY + h * 0.06f)
                quadraticTo(cx, eyeY + h * 0.105f, cx + w * 0.055f, eyeY + h * 0.06f)
            }
            drawPath(mouth, ink, style = Stroke(w * 0.016f, cap = StrokeCap.Round))
        }
        PetMood.STRESSED -> {
            // Cejas tensas y boca ondulada
            drawLine(ink, Offset(lx - r, eyeY - r * 1.1f), Offset(lx + r, eyeY - r * 0.6f), w * 0.016f, StrokeCap.Round)
            drawLine(ink, Offset(rx - r, eyeY - r * 0.6f), Offset(rx + r, eyeY - r * 1.1f), w * 0.016f, StrokeCap.Round)
            listOf(lx, rx).forEach { ex -> drawCircle(ink, radius = r * 0.85f, center = Offset(ex, eyeY)) }
            val wavy = Path().apply {
                moveTo(cx - w * 0.055f, eyeY + h * 0.085f)
                quadraticTo(cx - w * 0.02f, eyeY + h * 0.06f, cx, eyeY + h * 0.085f)
                quadraticTo(cx + w * 0.02f, eyeY + h * 0.11f, cx + w * 0.055f, eyeY + h * 0.085f)
            }
            drawPath(wavy, ink, style = Stroke(w * 0.016f, cap = StrokeCap.Round))
        }
        PetMood.OVERTRAINED -> {
            listOf(lx, rx).forEach { ex ->
                drawLine(ink, Offset(ex - r * 0.9f, eyeY - r * 0.4f), Offset(ex + r * 0.9f, eyeY + r * 0.4f), w * 0.016f, StrokeCap.Round)
                drawLine(ink, Offset(ex + r * 0.9f, eyeY - r * 0.4f), Offset(ex - r * 0.9f, eyeY + r * 0.4f), w * 0.016f, StrokeCap.Round)
            }
            drawOval(ink, Offset(cx - w * 0.03f, eyeY + h * 0.065f), Size(w * 0.06f, h * 0.035f))
        }
        PetMood.NOCTURNAL -> {
            listOf(lx, rx).forEach { ex ->
                drawCircle(ink, radius = r * 0.95f, center = Offset(ex, eyeY))
                drawRect(Color(0xFF818CF8), Offset(ex - r * 1.1f, eyeY - r * 1.05f), Size(r * 2.2f, r * 0.85f))
                drawLine(ink, Offset(ex - r, eyeY - r * 0.2f), Offset(ex + r, eyeY - r * 0.2f), w * 0.015f, StrokeCap.Round)
            }
            drawLine(ink, Offset(cx - w * 0.04f, eyeY + h * 0.075f), Offset(cx + w * 0.04f, eyeY + h * 0.075f), w * 0.015f, StrokeCap.Round)
        }
        PetMood.GROGGY -> {
            drawCircle(ink, radius = r * 0.9f, center = Offset(lx, eyeY), style = Stroke(w * 0.016f))
            drawCircle(ink, radius = r * 0.35f, center = Offset(lx, eyeY))
            drawLine(ink, Offset(rx - r, eyeY - r * 0.2f), Offset(rx + r, eyeY + r * 0.2f), w * 0.018f, StrokeCap.Round)
            val wavy = Path().apply {
                moveTo(cx - w * 0.055f, eyeY + h * 0.08f)
                quadraticTo(cx - w * 0.02f, eyeY + h * 0.055f, cx, eyeY + h * 0.08f)
                quadraticTo(cx + w * 0.02f, eyeY + h * 0.105f, cx + w * 0.055f, eyeY + h * 0.08f)
            }
            drawPath(wavy, ink, style = Stroke(w * 0.015f, cap = StrokeCap.Round))
        }
        PetMood.RESTLESS -> {
            listOf(lx, rx).forEach { ex -> drawCircle(ink, radius = r * 0.85f, center = Offset(ex + r * 0.25f, eyeY)) }
            val mouth = Path().apply {
                moveTo(cx - w * 0.05f, eyeY + h * 0.085f)
                quadraticTo(cx, eyeY + h * 0.06f, cx + w * 0.05f, eyeY + h * 0.085f)
            }
            drawPath(mouth, ink, style = Stroke(w * 0.015f, cap = StrokeCap.Round))
        }
        PetMood.SLEEPY -> {
            listOf(lx, rx).forEach { ex ->
                val lid = Path().apply {
                    moveTo(ex - r * 1.1f, eyeY)
                    quadraticTo(ex, eyeY + r * 0.9f, ex + r * 1.1f, eyeY)
                }
                drawPath(lid, ink, style = Stroke(w * 0.019f, cap = StrokeCap.Round))
            }
            drawOval(ink, Offset(cx - w * 0.028f, eyeY + h * 0.055f), Size(w * 0.056f, h * 0.038f))
        }
        PetMood.EXHAUSTED -> {
            listOf(lx, rx).forEach { ex ->
                drawArc(
                    color = Color(0xFF3E355C).copy(alpha = 0.7f),
                    startAngle = 15f, sweepAngle = 150f, useCenter = false,
                    topLeft = Offset(ex - r * 1.1f, eyeY + r * 0.3f),
                    size = Size(r * 2.2f, r * 1.1f),
                    style = Stroke(w * 0.014f, cap = StrokeCap.Round)
                )
                drawLine(ink, Offset(ex - r, eyeY), Offset(ex + r, eyeY + r * 0.25f), w * 0.018f, StrokeCap.Round)
            }
            val mouth = Path().apply {
                moveTo(cx - w * 0.055f, eyeY + h * 0.095f)
                quadraticTo(cx, eyeY + h * 0.055f, cx + w * 0.055f, eyeY + h * 0.095f)
            }
            drawPath(mouth, ink, style = Stroke(w * 0.016f, cap = StrokeCap.Round))
        }
        PetMood.WAITING -> {
            listOf(lx, rx).forEach { ex ->
                drawCircle(ink, radius = r * 0.9f, center = Offset(ex, eyeY))
                drawCircle(Color.White, radius = r * 0.30f, center = Offset(ex - r * 0.25f, eyeY - r * 0.25f))
            }
            drawLine(ink, Offset(cx - w * 0.04f, eyeY + h * 0.075f), Offset(cx + w * 0.04f, eyeY + h * 0.075f), w * 0.015f, StrokeCap.Round)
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

private fun DrawScope.drawZzz(start: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(start.x, start.y)
        lineTo(start.x + size, start.y)
        lineTo(start.x, start.y + size)
        lineTo(start.x + size, start.y + size)
    }
    drawPath(path, color, style = Stroke(size * 0.24f, cap = StrokeCap.Round))
}

private fun DrawScope.drawLightning(top: Offset, size: Float, color: Color) {
    val p = Path().apply {
        moveTo(top.x + size * 0.3f, top.y)
        lineTo(top.x - size * 0.1f, top.y + size * 0.55f)
        lineTo(top.x + size * 0.25f, top.y + size * 0.55f)
        lineTo(top.x - size * 0.15f, top.y + size * 1.15f)
        lineTo(top.x + size * 0.55f, top.y + size * 0.42f)
        lineTo(top.x + size * 0.20f, top.y + size * 0.42f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawCrescentMoon(center: Offset, r: Float, color: Color) {
    drawCircle(color, r, center)
    drawCircle(Color(0xFF0F152B), r * 0.78f, Offset(center.x + r * 0.42f, center.y - r * 0.18f))
}

private fun DrawScope.drawZigZag(start: Offset, size: Float, color: Color) {
    val p = Path().apply {
        moveTo(start.x, start.y)
        lineTo(start.x + size * 0.33f, start.y + size * 0.45f)
        lineTo(start.x + size * 0.66f, start.y)
        lineTo(start.x + size, start.y + size * 0.45f)
    }
    drawPath(p, color, style = Stroke(size * 0.18f, cap = StrokeCap.Round))
}
