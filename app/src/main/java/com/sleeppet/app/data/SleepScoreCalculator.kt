package com.sleeppet.app.data

import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

object SleepScoreCalculator {

    fun evaluate(
        latest: SleepRecordUi?,
        history: List<SleepRecordUi>,
        goal: UserSleepGoal,
        userName: String = "",
        wellness: DailyWellnessSnapshot = DailyWellnessSnapshot()
    ): SleepEvaluation {
        val greetingName = userName.trim().ifEmpty { "amigo" }
        val baseBedtime = computeRecommendedBedtime(goal, weeklyDebtMinutes = 0L)

        if (latest == null) {
            return SleepEvaluation(
                score = 0,
                mood = PetMood.WAITING,
                durationPoints = 0,
                qualityPoints = 0,
                consistencyPoints = 0,
                efficiencyPoints = 0,
                weeklyDebtMinutes = 0L,
                recommendedBedtime = baseBedtime,
                headline = "Esperando tu primera noche real",
                petDialogue = "¡Hola $greetingName! Soy Lumi. Vinculá tu reloj o app de salud en Health Connect para leer tu sueño, pulsaciones, estrés y actividad.",
                tip = "Funciona con Samsung Health, Google Fit, Fitbit, Garmin, Mi Fitness, Zepp, Oura y cualquier app compatible con Health Connect.",
                reasonSummary = "Todavía no hay registros de sueño en Health Connect."
            )
        }

        val targetMinutes = (goal.targetHours * 60f).roundToInt().coerceAtLeast(300)
        val total = latest.totalMinutes.toFloat()

        val recent = history.take(7)
        val weeklyDebtMinutes = if (recent.isNotEmpty()) {
            recent.sumOf { (targetMinutes - it.totalMinutes).coerceAtLeast(0L) }
                .coerceAtMost(600L)
        } else 0L

        val recommendedBedtime = computeRecommendedBedtime(goal, weeklyDebtMinutes)

        // 1. Duración total (0–40 pts)
        val ratio = (total / targetMinutes).coerceIn(0f, 1.15f)
        val durationPoints = when {
            ratio >= 0.95f && ratio <= 1.15f -> 40
            ratio >= 0.85f -> 32 + ((ratio - 0.85f) / 0.10f * 8f).roundToInt()
            ratio >= 0.70f -> 20 + ((ratio - 0.70f) / 0.15f * 12f).roundToInt()
            else -> (ratio / 0.70f * 20f).roundToInt()
        }.coerceIn(0, 40)

        // 2. Fases de sueño (0–25 pts)
        val hasStages = latest.hasDetailedStages
        val deepPct = latest.deepPercent
        val remPct = latest.remPercent
        val qualityPoints = if (hasStages) {
            val deepScore = ((deepPct / 20f) * 12.5f).roundToInt().coerceIn(0, 13)
            val remScore = ((remPct / 22f) * 12.5f).roundToInt().coerceIn(0, 12)
            (deepScore + remScore).coerceIn(3, 25)
        } else {
            if (total >= targetMinutes * 0.9f) 17 else 12
        }

        // 3. Eficiencia / interrupciones (0–15 pts)
        val eff = latest.efficiencyPercent
        val awakePenalty = ((latest.awakeMinutes.toFloat() / latest.totalInBedMinutes.coerceAtLeast(1L).toFloat()) * 15f)
            .roundToInt().coerceIn(0, 8)
        val efficiencyPoints = when {
            eff >= 92 -> 15
            eff >= 86 -> 12
            eff >= 80 -> 9
            eff >= 72 -> 6
            else -> 3
        }.let { (it - (awakePenalty / 2)).coerceIn(2, 15) }

        // 4. Consistencia de horario (0–20 pts)
        val zonedStart = latest.startTime.atZone(ZoneId.systemDefault())
        val startMinutesOfDay = zonedStart.hour * 60 + zonedStart.minute
        val targetBedtimeMin = goal.targetBedtimeHour * 60 + goal.targetBedtimeMinute
        val rawDiff = abs(startMinutesOfDay - targetBedtimeMin)
        val wrappedDiff = minOf(rawDiff, 1440 - rawDiff)
        val consistencyPoints = when {
            wrappedDiff <= 30 -> 20
            wrappedDiff <= 60 -> 16
            wrappedDiff <= 90 -> 12
            wrappedDiff <= 150 -> 7
            else -> 2
        }

        val score = (durationPoints + qualityPoints + efficiencyPoints + consistencyPoints).coerceIn(0, 100)

        // Factores combinados de sueño + signos vitales + actividad
        val wentToBedVeryLate = wrappedDiff > 90 && isLaterThanTarget(startMinutesOfDay, targetBedtimeMin)
        val highFragmentation = latest.efficiencyPercent < 80 || latest.awakeMinutes >= 45L || latest.awakeInterruptionsCount >= 4
        val strongDeep = hasStages && deepPct >= 22
        val strongRem = hasStages && remPct >= 24
        val poorStages = hasStages && (deepPct < 12 || remPct < 12)
        val highStress = wellness.stressLevel == StressLevel.HIGH || wellness.stressLevel == StressLevel.ELEVATED
        val calmStress = wellness.stressLevel == StressLevel.CALM
        val highActivity = wellness.activityLevel == ActivityLevel.VERY_ACTIVE || wellness.activityLevel == ActivityLevel.ACTIVE

        val (mood, reason) = when {
            total < 330 || score < 45 ->
                PetMood.EXHAUSTED to "Duración muy corta (${latest.formattedDuration()}) o descanso insuficiente."
            highActivity && (total < 390 || score < 62) ->
                PetMood.OVERTRAINED to "Mucha actividad hoy (${wellness.stepsToday ?: 0} pasos / ${wellness.exerciseMinutesToday}m ejercicio) con poco descanso."
            wellness.stressLevel == StressLevel.HIGH && score < 82 ->
                PetMood.STRESSED to "Estrés fisiológico estimado alto${wellness.hrvRmssdMs?.let { " (VFC ${it.toInt()} ms)" } ?: wellness.restingHeartRateBpm?.let { " (FC reposo $it bpm)" } ?: ""}."
            score >= 88 && ratio >= 0.94f && (!hasStages || (deepPct >= 16 && remPct >= 18)) ->
                PetMood.RADIANT to "Sueño ideal, buena energía y signos vitales equilibrados."
            score >= 74 && highActivity ->
                PetMood.ATHLETIC to "Buen descanso (${latest.formattedDuration()}) sumado a gran actividad física hoy."
            score >= 74 && calmStress ->
                PetMood.ZEN to "Buen sueño y estrés fisiológico bajo (${wellness.stressLevel.label})."
            strongRem && score >= 72 ->
                PetMood.DREAMY to "Fase REM destacada (${remPct}% · ${latest.remMinutes}m) con buen descanso mental."
            score >= 80 && consistencyPoints >= 12 ->
                PetMood.PEACEFUL to "Sueño continuo (${latest.efficiencyPercent}% eficiencia) y buena regularidad."
            score >= 76 && ratio >= 0.92f ->
                PetMood.ENERGETIC to "Gran cantidad de sueño (${latest.formattedDuration()}), con margen en el horario."
            strongDeep && total >= 360 ->
                PetMood.RECOVERING to "Buena recuperación física con ${latest.deepMinutes}m de sueño profundo (${deepPct}%)."
            highStress && total >= 360 ->
                PetMood.STRESSED to "Tensión fisiológica elevada combinada con descanso incompleto."
            wentToBedVeryLate && total >= 360 ->
                PetMood.NOCTURNAL to "Te acostaste $wrappedDiff min después de tu meta (${formatTime(goal.targetBedtimeHour, goal.targetBedtimeMinute)})."
            highFragmentation && total >= 360 ->
                PetMood.GROGGY to "Sueño fragmentado: ${latest.awakeMinutes}m despierto (eficiencia ${latest.efficiencyPercent}%)."
            poorStages && total >= 360 ->
                PetMood.RESTLESS to "Pocas fases reparadoras (Profundo ${deepPct}% · REM ${remPct}%)."
            score >= 66 ->
                PetMood.HAPPY to "Buen descanso general (${latest.formattedDuration()})."
            else ->
                PetMood.SLEEPY to "Dormiste menos de tu meta (${latest.formattedDuration()} vs ${"%.1f".format(goal.targetHours)} h)."
        }

        val recBedStr = formatTime(recommendedBedtime.hour, recommendedBedtime.minute)
        val wellnessNote = buildWellnessNote(wellness)

        val (headline, dialogue, tip) = when (mood) {
            PetMood.RADIANT -> Triple(
                "¡Noche espectacular!",
                "¡$greetingName, estoy radiante! Dormiste ${latest.formattedDuration()} y tus métricas de hoy acompañan increíble.$wellnessNote",
                "Mantené tu hora de dormir cerca de las $recBedStr para sostener esta racha."
            )
            PetMood.ATHLETIC -> Triple(
                "¡Ritmo imparable!",
                "¡Bien ahí entrenando, $greetingName! Dormiste bien y te moviste un montón hoy.$wellnessNote",
                "Hidratate bien y descansá a las $recBedStr para asimilar la actividad de hoy."
            )
            PetMood.ZEN -> Triple(
                "Calma total",
                "Tu cuerpo se ve relajado y descansado hoy. Me siento en modo zen.$wellnessNote",
                "Seguí cuidando tus momentos de pausa antes de acostarte cerca de las $recBedStr."
            )
            PetMood.ENERGETIC -> Triple(
                "Batería al máximo",
                "¡Qué buena energía siento hoy, $greetingName! Con ${latest.formattedDuration()} estoy lista para todo.$wellnessNote",
                "Si te acostás hoy a las $recBedStr, vas a mejorar también tu consistencia."
            )
            PetMood.PEACEFUL -> Triple(
                "Descanso muy sereno",
                "Dormimos de corrido (${latest.efficiencyPercent}% de eficiencia). Me siento tranquila.$wellnessNote",
                "Repetir tu rutina nocturna 30 minutos antes de las $recBedStr mantiene esta continuidad."
            )
            PetMood.DREAMY -> Triple(
                "Mente recargada",
                "¡Tuviste un sueño REM increíble (${latest.remMinutes}m)! Me siento creativa y liviana.$wellnessNote",
                "El REM se concentra en las últimas horas: dormí completo hasta tu alarma."
            )
            PetMood.RECOVERING -> Triple(
                "Recuperación física",
                "Excelente fase profunda (${latest.deepMinutes}m). Mi cuerpo se siente fuerte.$wellnessNote",
                "Esta noche intentá dormir cerca de las $recBedStr para sumar más REM."
            )
            PetMood.HAPPY -> Triple(
                "Buen descanso",
                "Me siento contenta y equilibrada, $greetingName. Fue una noche de ${latest.formattedDuration()}.$wellnessNote",
                "Evitá pantallas brillantes 30 minutos antes de las $recBedStr para subir tu puntaje."
            )
            PetMood.NOCTURNAL -> Triple(
                "Modo trasnochador",
                "Dormiste ${latest.formattedDuration()}, pero nos acostamos bastante tarde.$wellnessNote",
                "Hoy te recomiendo ir a dormir a las $recBedStr para volver a tu ritmo."
            )
            PetMood.OVERTRAINED -> Triple(
                "Hora de recuperar",
                "¡Metiste mucha actividad pero dormiste poco! Estoy un poco sobrecargada, $greetingName.$wellnessNote",
                "Bajá el ritmo el resto del día y priorizá acostarte temprano (ideal: $recBedStr)."
            )
            PetMood.STRESSED -> Triple(
                "Tensión elevada",
                "Tus pulsaciones o VFC muestran algo de estrés físico hoy. Respiremos juntos.$wellnessNote",
                "Probá 3 minutos de respiración lenta (inhala 4s, exhala 6s) y descansá cerca de las $recBedStr."
            )
            PetMood.GROGGY -> Triple(
                "Sueño entrecortado",
                "Hubo varios despertares (${latest.awakeMinutes}m despierto). Me siento un poco aturdida.$wellnessNote",
                "Revisá luz, temperatura y notificaciones nocturnas; hoy probá acostarte a las $recBedStr."
            )
            PetMood.RESTLESS -> Triple(
                "Noche inquieta",
                "Dormimos un buen rato, pero con poco sueño profundo o REM.$wellnessNote",
                "Evitá cafeína tarde y relajate con respiración suave antes de las $recBedStr."
            )
            PetMood.SLEEPY -> Triple(
                "Un poco corto de sueño",
                "Mmm... todavía tengo sueño, $greetingName. Dormiste ${latest.formattedDuration()}.$wellnessNote",
                "Adelantá la hora de dormir: hoy el ideal es las $recBedStr."
            )
            PetMood.EXHAUSTED -> Triple(
                "Déficit importante",
                "Uy... me cuesta mantener los ojos abiertos. Hoy bajemos un cambio.$wellnessNote",
                "Una siesta breve de 20 min antes de las 16:00 ayuda; hoy andá a la cama a las $recBedStr."
            )
            PetMood.WAITING -> Triple("", "", "")
        }

        return SleepEvaluation(
            score = score,
            mood = mood,
            durationPoints = durationPoints,
            qualityPoints = qualityPoints,
            consistencyPoints = consistencyPoints,
            efficiencyPoints = efficiencyPoints,
            weeklyDebtMinutes = weeklyDebtMinutes,
            recommendedBedtime = recommendedBedtime,
            headline = headline,
            petDialogue = dialogue,
            tip = tip,
            reasonSummary = reason
        )
    }

    private fun buildWellnessNote(w: DailyWellnessSnapshot): String {
        val bits = mutableListOf<String>()
        w.restingHeartRateBpm?.let { bits.add("FC reposo $it bpm") }
            ?: w.latestHeartRateBpm?.let { bits.add("FC $it bpm") }
        w.stepsToday?.let { if (it > 0L) bits.add("$it pasos") }
        return if (bits.isEmpty()) "" else " (${bits.joinToString(" · ")})"
    }

    fun computeRecommendedBedtime(goal: UserSleepGoal, weeklyDebtMinutes: Long): LocalTime {
        val wakeTotalMin = goal.targetWakeHour * 60 + goal.targetWakeMinute
        val targetSleepMin = (goal.targetHours * 60f).roundToInt()
        val debtRecoveryBonus = when {
            weeklyDebtMinutes >= 240L -> 45
            weeklyDebtMinutes >= 150L -> 30
            weeklyDebtMinutes >= 75L -> 15
            else -> 0
        }
        val bedMin = (wakeTotalMin - targetSleepMin - debtRecoveryBonus).mod(1440)
        return LocalTime.of(bedMin / 60, bedMin % 60)
    }

    private fun isLaterThanTarget(startMin: Int, targetMin: Int): Boolean {
        val diff = (startMin - targetMin).mod(1440)
        return diff in 1..720
    }

    fun formatTime(hour: Int, minute: Int): String =
        "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}
