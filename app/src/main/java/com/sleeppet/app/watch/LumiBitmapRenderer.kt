package com.sleeppet.app.watch

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.sleeppet.app.data.PetMood

/**
 * Renderiza a Lumi en un Bitmap nativo para:
 * - Notificaciones enriquecidas (BigPictureStyle y largeIcon) espejadas a relojes/bandas.
 * - Fondos estáticos exportables a la galería (esfera tipo Foto en bandas cerradas).
 */
object LumiBitmapRenderer {

    private fun auraColor(mood: PetMood): Int = when (mood) {
        PetMood.RADIANT, PetMood.ENERGETIC -> Color.parseColor("#67E8F9")
        PetMood.ATHLETIC -> Color.parseColor("#6EE7B7")
        PetMood.ZEN, PetMood.PEACEFUL -> Color.parseColor("#86EFAC")
        PetMood.DREAMY -> Color.parseColor("#C4B5FD")
        PetMood.RECOVERING, PetMood.HAPPY -> Color.parseColor("#A5B4FC")
        PetMood.NOCTURNAL -> Color.parseColor("#818CF8")
        PetMood.OVERTRAINED, PetMood.STRESSED -> Color.parseColor("#FB923C")
        PetMood.GROGGY, PetMood.RESTLESS -> Color.parseColor("#FBBF24")
        PetMood.SLEEPY -> Color.parseColor("#93C5FD")
        PetMood.EXHAUSTED -> Color.parseColor("#F87171")
        PetMood.WAITING -> Color.parseColor("#94A3B8")
    }

    private fun bodyColor(mood: PetMood): Int = when (mood) {
        PetMood.RADIANT -> Color.parseColor("#E0F2FE")
        PetMood.ATHLETIC, PetMood.ZEN -> Color.parseColor("#DCFCE7")
        PetMood.DREAMY -> Color.parseColor("#EDE9FE")
        PetMood.STRESSED, PetMood.OVERTRAINED -> Color.parseColor("#FFEDD5")
        PetMood.EXHAUSTED -> Color.parseColor("#FEE2E2")
        else -> Color.parseColor("#E2E8F0")
    }

    fun moodEmoji(mood: PetMood): String = when (mood) {
        PetMood.RADIANT -> "✨"
        PetMood.ATHLETIC -> "💪"
        PetMood.ENERGETIC -> "⚡"
        PetMood.ZEN -> "🧘"
        PetMood.PEACEFUL -> "🌙"
        PetMood.DREAMY -> "💭"
        PetMood.RECOVERING -> "🛌"
        PetMood.HAPPY -> "😊"
        PetMood.NOCTURNAL -> "🦉"
        PetMood.OVERTRAINED -> "🥵"
        PetMood.GROGGY -> "😵"
        PetMood.STRESSED -> "😰"
        PetMood.RESTLESS -> "😕"
        PetMood.SLEEPY -> "😴"
        PetMood.EXHAUSTED -> "🪫"
        PetMood.WAITING -> "⌚"
    }

    fun renderWatchAvatar(mood: PetMood, sizePx: Int = 256): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                Color.parseColor("#0F172A"), Color.parseColor("#1E1B4B"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(
            RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()),
            sizePx * 0.22f, sizePx * 0.22f, bg
        )
        drawLumi(canvas, sizePx * 0.5f, sizePx * 0.54f, sizePx * 0.34f, mood)
        return bmp
    }

    fun renderNotificationBanner(
        mood: PetMood,
        score: Int,
        sleepLabel: String,
        streakDays: Int,
        width: Int = 800,
        height: Int = 380
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.parseColor("#0B1120"), Color.parseColor("#1E1B4B"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

        // Estrellas suaves
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(120, 226, 232, 240)
        }
        listOf(
            0.08f to 0.18f, 0.16f to 0.78f, 0.42f to 0.15f,
            0.78f to 0.16f, 0.91f to 0.34f, 0.85f to 0.82f
        ).forEachIndexed { idx, (fx, fy) ->
            canvas.drawCircle(width * fx, height * fy, if (idx % 2 == 0) 3.5f else 2.2f, starPaint)
        }

        // Lumi a la izquierda
        drawLumi(canvas, width * 0.25f, height * 0.55f, height * 0.31f, mood)

        // Texto a la derecha
        val textX = width * 0.49f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = auraColor(mood)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 25f
        }

        canvas.drawText("Lumi · ${mood.displayName}", textX, height * 0.36f, titlePaint)
        val scoreText = if (score > 0) "$score pts de descanso" else "Esperando sincronización"
        canvas.drawText(scoreText, textX, height * 0.52f, subPaint)
        canvas.drawText("Sueño: $sleepLabel   •   Racha: ${streakDays}d", textX, height * 0.68f, metaPaint)
        canvas.drawText(mood.badgeText, textX, height * 0.81f, metaPaint.apply { textSize = 21f; color = Color.parseColor("#94A3B8") })
        return bmp
    }

    fun renderWallpaper(
        mood: PetMood,
        score: Int,
        sleepLabel: String,
        streakDays: Int,
        width: Int,
        height: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                Color.parseColor("#070B18"), Color.parseColor("#1D1B4B"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

        // Dejar la parte superior limpia para la hora de la esfera de foto
        val isPortrait = height > width * 1.2f
        val lumiY = if (isPortrait) height * 0.60f else height * 0.58f
        val radius = if (isPortrait) width * 0.28f else width * 0.24f

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 226, 232, 240)
        }
        val pts = listOf(
            0.14f to 0.14f, 0.82f to 0.12f, 0.24f to 0.36f, 0.78f to 0.38f,
            0.12f to 0.72f, 0.88f to 0.74f, 0.30f to 0.90f, 0.72f to 0.88f
        )
        pts.forEachIndexed { idx, (fx, fy) ->
            canvas.drawCircle(width * fx, height * fy, (width * if (idx % 2 == 0) 0.008f else 0.005f), starPaint)
        }

        drawLumi(canvas, width * 0.5f, lumiY, radius, mood)

        val moodPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textAlign = Paint.Align.CENTER
            textSize = width * if (isPortrait) 0.082f else 0.070f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = auraColor(mood)
            textAlign = Paint.Align.CENTER
            textSize = width * if (isPortrait) 0.052f else 0.044f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val infoY = lumiY + radius * 1.52f
        canvas.drawText(mood.displayName, width * 0.5f, infoY, moodPaint)
        val detail = if (score > 0) "$score pts · $sleepLabel · ${streakDays}d" else "SleepPet"
        canvas.drawText(detail, width * 0.5f, infoY + moodPaint.textSize * 0.95f, metaPaint)
        return bmp
    }

    private fun drawLumi(canvas: Canvas, cx: Float, cy: Float, r: Float, mood: PetMood) {
        val aura = auraColor(mood)
        // Halo suave
        canvas.drawCircle(
            cx, cy, r * 1.24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(46, Color.red(aura), Color.green(aura), Color.blue(aura))
            }
        )
        canvas.drawCircle(
            cx, cy, r * 1.07f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(72, Color.red(aura), Color.green(aura), Color.blue(aura))
            }
        )

        // Orejitas / nubecita superior
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bodyColor(mood) }
        val earPath = Path().apply {
            moveTo(cx - r * 0.65f, cy - r * 0.48f)
            lineTo(cx - r * 0.86f, cy - r * 1.02f)
            lineTo(cx - r * 0.22f, cy - r * 0.82f)
            close()
        }
        val earRight = Path().apply {
            moveTo(cx + r * 0.65f, cy - r * 0.48f)
            lineTo(cx + r * 0.86f, cy - r * 1.02f)
            lineTo(cx + r * 0.22f, cy - r * 0.82f)
            close()
        }
        canvas.drawPath(earPath, bodyPaint)
        canvas.drawPath(earRight, bodyPaint)

        // Cuerpo redondeado
        val bodyRect = RectF(cx - r, cy - r * 0.88f, cx + r, cy + r * 0.90f)
        canvas.drawOval(bodyRect, bodyPaint)

        // Mejillas
        val cheekPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(95, 244, 114, 182)
        }
        canvas.drawCircle(cx - r * 0.48f, cy + r * 0.14f, r * 0.13f, cheekPaint)
        canvas.drawCircle(cx + r * 0.48f, cy + r * 0.14f, r * 0.13f, cheekPaint)

        // Ojos y boca según estado
        val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            style = Paint.Style.STROKE
            strokeWidth = r * 0.085f
            strokeCap = Paint.Cap.ROUND
        }
        val eyeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            style = Paint.Style.FILL
        }

        val eyeY = cy - r * 0.08f
        when (mood) {
            PetMood.SLEEPY, PetMood.EXHAUSTED, PetMood.PEACEFUL, PetMood.ZEN -> {
                // Ojos cerrados curvos
                canvas.drawArc(
                    RectF(cx - r * 0.46f, eyeY - r * 0.08f, cx - r * 0.14f, eyeY + r * 0.14f),
                    20f, 140f, false, facePaint
                )
                canvas.drawArc(
                    RectF(cx + r * 0.14f, eyeY - r * 0.08f, cx + r * 0.46f, eyeY + r * 0.14f),
                    20f, 140f, false, facePaint
                )
            }
            PetMood.RADIANT, PetMood.HAPPY, PetMood.ATHLETIC, PetMood.ENERGETIC -> {
                // Ojos brillantes grandes
                canvas.drawCircle(cx - r * 0.30f, eyeY, r * 0.12f, eyeFill)
                canvas.drawCircle(cx + r * 0.30f, eyeY, r * 0.12f, eyeFill)
                val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                canvas.drawCircle(cx - r * 0.34f, eyeY - r * 0.04f, r * 0.045f, shine)
                canvas.drawCircle(cx + r * 0.26f, eyeY - r * 0.04f, r * 0.045f, shine)
            }
            else -> {
                canvas.drawCircle(cx - r * 0.30f, eyeY, r * 0.105f, eyeFill)
                canvas.drawCircle(cx + r * 0.30f, eyeY, r * 0.105f, eyeFill)
            }
        }

        // Boca
        when (mood) {
            PetMood.RADIANT, PetMood.HAPPY, PetMood.ATHLETIC, PetMood.ENERGETIC, PetMood.ZEN, PetMood.PEACEFUL, PetMood.DREAMY -> {
                canvas.drawArc(
                    RectF(cx - r * 0.18f, cy + r * 0.08f, cx + r * 0.18f, cy + r * 0.36f),
                    15f, 150f, false, facePaint
                )
            }
            PetMood.STRESSED, PetMood.EXHAUSTED, PetMood.OVERTRAINED, PetMood.RESTLESS -> {
                canvas.drawArc(
                    RectF(cx - r * 0.16f, cy + r * 0.24f, cx + r * 0.16f, cy + r * 0.44f),
                    200f, 140f, false, facePaint
                )
            }
            else -> {
                canvas.drawLine(cx - r * 0.12f, cy + r * 0.28f, cx + r * 0.12f, cy + r * 0.28f, facePaint)
            }
        }

        // Zzz si tiene sueño
        if (mood == PetMood.SLEEPY || mood == PetMood.EXHAUSTED || mood == PetMood.DREAMY) {
            val zPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = aura
                textSize = r * 0.44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Z", cx + r * 0.62f, cy - r * 0.65f, zPaint)
            zPaint.textSize = r * 0.30f
            canvas.drawText("z", cx + r * 0.90f, cy - r * 0.94f, zPaint)
        }
    }
}
