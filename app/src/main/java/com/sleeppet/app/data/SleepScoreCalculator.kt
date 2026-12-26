package com.sleeppet.app.data

import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Motor de evaluación que traduce métricas reales de sueño en un puntaje (0–100)
 * y en el estado de ánimo, diálogo y recomendación de la mascota.
 */
object SleepScoreCalculator {

    fun evaluate(
        latest: SleepRecordUi?,
        goal: UserSleepGoal = UserSleepGoal()
    ): SleepEvaluation {
        if (latest == null) {
            return SleepEvaluation(
                score = 0,
                mood = PetMood.NEUTRAL,
                durationPoints = 0,
                qualityPoints = 0,
                consistencyPoints = 0,
                headline = "Todavía no leímos tu última noche",
                petDialogue = "¡Hola! Soy Lumi. Conectá Samsung Health en Ajustes o probá el simulador para verme reaccionar.",
                tip = "Asegurate de abrir Samsung Health después de despertarte para que el Galaxy Fit2 sincronice el sueño."
            )
        }

        val targetMinutes = (goal.targetHours * 60f).roundToInt().coerceAtLeast(300)
        val total = latest.totalMinutes.toFloat()

        // 1. Duración total (0–50 pts)
        val ratio = (total / targetMinutes).coerceIn(0f, 1.15f)
        val durationPoints = when {
            ratio >= 0.95f && ratio <= 1.15f -> 50
            ratio >= 0.85f -> 40 + ((ratio - 0.85f) / 0.10f * 10f).roundToInt()
            ratio >= 0.70f -> 26 + ((ratio - 0.70f) / 0.15f * 14f).roundToInt()
            else -> (ratio / 0.70f * 26f).roundToInt()
        }.coerceIn(0, 50)

        // 2. Calidad de fases (0–30 pts)
        // Ideal aproximado: >= 38% combinado entre sueño profundo y REM, y poco tiempo despierto.
        val qualityPoints = if (latest.stages.any { it.kind == SleepStageKind.DEEP || it.kind == SleepStageKind.REM }) {
            val restorativeMinutes = latest.deepMinutes + latest.remMinutes
            val restorativePct = (restorativeMinutes.toFloat() / total.coerceAtLeast(1f))
            val awakePenalty = ((latest.awakeMinutes.toFloat() / latest.totalInBedMinutes.coerceAtLeast(1L).toFloat()) * 18f)
                .roundToInt().coerceIn(0, 10)
            val base = (restorativePct / 0.42f * 30f).roundToInt().coerceIn(6, 30)
            (base - awakePenalty).coerceIn(4, 30)
        } else {
            // Si el dispositivo no exportó fases detalladas, damos un puntaje neutro proporcional.
            if (total >= 420) 20 else 14
        }

        // 3. Consistencia respecto a la hora objetivo de acostarse (0–20 pts)
        val zonedStart = latest.startTime.atZone(ZoneId.systemDefault())
        val startMinutesOfDay = zonedStart.hour * 60 + zonedStart.minute
        val targetBedtimeMin = goal.targetBedtimeHour * 60 + goal.targetBedtimeMinute
        val rawDiff = abs(startMinutesOfDay - targetBedtimeMin)
        val wrappedDiff = minOf(rawDiff, 1440 - rawDiff)
        val consistencyPoints = when {
            wrappedDiff <= 30 -> 20
            wrappedDiff <= 60 -> 16
            wrappedDiff <= 120 -> 11
            wrappedDiff <= 180 -> 6
            else -> 2
        }

        val score = (durationPoints + qualityPoints + consistencyPoints).coerceIn(0, 100)
        val mood = when {
            score >= 85 -> PetMood.RADIANT
            score >= 70 -> PetMood.HAPPY
            score >= 50 -> PetMood.SLEEPY
            else -> PetMood.EXHAUSTED
        }

        val (headline, dialogue, tip) = when (mood) {
            PetMood.RADIANT -> Triple(
                "¡Noche espectacular!",
                "¡Estoy súper recargada! Gracias por dormir ${latest.formattedDuration()}, hoy brillamos juntos.",
                "Mantené tu horario de dormir cercano a las ${formatTime(goal.targetBedtimeHour, goal.targetBedtimeMinute)} para sostener esta racha."
            )
            PetMood.HAPPY -> Triple(
                "Buen descanso",
                "Me siento tranquila y despejada. Con un poquito más de sueño profundo llegamos a nivel radiante.",
                "Evitá pantallas brillantes 30 minutos antes de acostarte para potenciar tu fase REM y profunda."
            )
            PetMood.SLEEPY -> Triple(
                "Un poco corto de sueño",
                "Mmm... todavía tengo sueño (*bostezo*). Dormiste ${latest.formattedDuration()}, me faltan pilas para saltar.",
                "Intentá adelantar la hora de dormir unos 30 a 45 minutos esta noche para recuperar energía."
            )
            PetMood.EXHAUSTED -> Triple(
                "Déficit de sueño",
                "Uy... me cuesta mantener los ojos abiertos. Hoy bajemos un cambio y tratemos de dormir más temprano.",
                "Una siesta corta de 20 minutos antes de las 16:00 puede ayudar sin arruinar tu sueño nocturno."
            )
            PetMood.NEUTRAL -> Triple("", "", "")
        }

        return SleepEvaluation(
            score = score,
            mood = mood,
            durationPoints = durationPoints,
            qualityPoints = qualityPoints,
            consistencyPoints = consistencyPoints,
            headline = headline,
            petDialogue = dialogue,
            tip = tip
        )
    }

    private fun formatTime(hour: Int, minute: Int): String =
        "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}
