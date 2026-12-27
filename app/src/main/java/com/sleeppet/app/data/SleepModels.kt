package com.sleeppet.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class SleepStageKind(val label: String) {
    AWAKE("Despierto"),
    LIGHT("Ligero"),
    DEEP("Profundo"),
    REM("REM"),
    SLEEPING("Dormido"),
    UNKNOWN("Otro")
}

data class SleepStageBlock(
    val startTime: Instant,
    val endTime: Instant,
    val kind: SleepStageKind
) {
    val durationMinutes: Long
        get() = ((endTime.epochSecond - startTime.epochSecond) / 60L).coerceAtLeast(0L)
}

data class SleepRecordUi(
    val id: String,
    val title: String,
    val startTime: Instant,
    val endTime: Instant,
    val sourcePackage: String,
    val stages: List<SleepStageBlock>
) {
    val totalMinutes: Long
        get() = if (stages.isNotEmpty()) {
            stages.filter { it.kind != SleepStageKind.AWAKE }.sumOf { it.durationMinutes }
                .takeIf { it > 0L }
                ?: ((endTime.epochSecond - startTime.epochSecond) / 60L).coerceAtLeast(0L)
        } else {
            ((endTime.epochSecond - startTime.epochSecond) / 60L).coerceAtLeast(0L)
        }

    val totalInBedMinutes: Long
        get() = ((endTime.epochSecond - startTime.epochSecond) / 60L).coerceAtLeast(0L)

    val deepMinutes: Long
        get() = stages.filter { it.kind == SleepStageKind.DEEP }.sumOf { it.durationMinutes }

    val remMinutes: Long
        get() = stages.filter { it.kind == SleepStageKind.REM }.sumOf { it.durationMinutes }

    val lightMinutes: Long
        get() = stages.filter { it.kind == SleepStageKind.LIGHT || it.kind == SleepStageKind.SLEEPING }
            .sumOf { it.durationMinutes }

    val awakeMinutes: Long
        get() = stages.filter { it.kind == SleepStageKind.AWAKE }.sumOf { it.durationMinutes }

    val awakeInterruptionsCount: Int
        get() = stages.count { it.kind == SleepStageKind.AWAKE && it.durationMinutes >= 2L }

    val efficiencyPercent: Int
        get() {
            val bed = totalInBedMinutes.coerceAtLeast(1L)
            return ((totalMinutes.toFloat() / bed.toFloat()) * 100f).toInt().coerceIn(0, 100)
        }

    val hasDetailedStages: Boolean
        get() = stages.any { it.kind == SleepStageKind.DEEP || it.kind == SleepStageKind.REM }

    val deepPercent: Int
        get() = if (totalMinutes > 0L) ((deepMinutes * 100f) / totalMinutes).toInt() else 0

    val remPercent: Int
        get() = if (totalMinutes > 0L) ((remMinutes * 100f) / totalMinutes).toInt() else 0

    val lightPercent: Int
        get() = if (totalMinutes > 0L) ((lightMinutes * 100f) / totalMinutes).toInt() else 0

    val date: LocalDate
        get() = endTime.atZone(ZoneId.systemDefault()).toLocalDate()

    fun formattedDuration(): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return "${h}h ${m.toString().padStart(2, '0')}m"
    }

    fun formattedRange(): String {
        val fmt = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
        return "${fmt.format(startTime)} – ${fmt.format(endTime)}"
    }

    fun shortSourceName(): String = knownHealthSourceLabel(sourcePackage)
}

enum class StressLevel(val label: String) {
    CALM("Calmo"),
    NORMAL("Normal"),
    ELEVATED("Elevado"),
    HIGH("Alto"),
    UNKNOWN("Sin datos")
}

enum class ActivityLevel(val label: String) {
    VERY_ACTIVE("Muy activa"),
    ACTIVE("Activa"),
    LIGHT("Ligera"),
    SEDENTARY("Baja"),
    UNKNOWN("Sin datos")
}

/**
 * Resumen diario de signos vitales y actividad física leídos desde Health Connect.
 * El estrés se estima de forma transparente usando VFC (HRV RMSSD) y frecuencia cardíaca.
 */
data class DailyWellnessSnapshot(
    val latestHeartRateBpm: Long? = null,
    val avgHeartRateBpm: Long? = null,
    val restingHeartRateBpm: Long? = null,
    val hrvRmssdMs: Double? = null,
    val stepsToday: Long? = null,
    val activeCaloriesToday: Double? = null,
    val exerciseMinutesToday: Long = 0L,
    val exerciseSessionsCount: Int = 0
) {
    val stressScore: Int?
        get() {
            val hrv = hrvRmssdMs
            val rhr = restingHeartRateBpm
            val hr = latestHeartRateBpm ?: avgHeartRateBpm
            if (hrv == null && rhr == null && hr == null) return null

            var score = 50
            if (hrv != null) {
                score = when {
                    hrv >= 70.0 -> 20
                    hrv >= 55.0 -> 32
                    hrv >= 40.0 -> 48
                    hrv >= 28.0 -> 66
                    else -> 82
                }
            }
            if (rhr != null) {
                val adj = when {
                    rhr <= 56L -> -10
                    rhr <= 65L -> -2
                    rhr <= 74L -> 8
                    rhr <= 82L -> 18
                    else -> 26
                }
                score = if (hrv != null) score + (adj / 2) else 48 + adj
            } else if (hrv == null && hr != null) {
                score = when {
                    hr <= 65L -> 28
                    hr <= 78L -> 46
                    hr <= 92L -> 66
                    else -> 82
                }
            }
            return score.coerceIn(5, 98)
        }

    val stressLevel: StressLevel
        get() = when (val s = stressScore) {
            null -> StressLevel.UNKNOWN
            in 0..30 -> StressLevel.CALM
            in 31..55 -> StressLevel.NORMAL
            in 56..74 -> StressLevel.ELEVATED
            else -> StressLevel.HIGH
        }

    val activityLevel: ActivityLevel
        get() {
            val steps = stepsToday
            val exMin = exerciseMinutesToday
            if (steps == null && exMin == 0L && (activeCaloriesToday ?: 0.0) <= 0.0) {
                return ActivityLevel.UNKNOWN
            }
            val safeSteps = steps ?: 0L
            return when {
                safeSteps >= 9000L || exMin >= 45L -> ActivityLevel.VERY_ACTIVE
                safeSteps >= 6000L || exMin >= 25L -> ActivityLevel.ACTIVE
                safeSteps >= 2500L || exMin >= 10L -> ActivityLevel.LIGHT
                else -> ActivityLevel.SEDENTARY
            }
        }
}

fun knownHealthSourceLabel(packageName: String): String = when {
    packageName.contains("shealth", ignoreCase = true) -> "Samsung Health"
    packageName.contains("google.android.apps.fitness", ignoreCase = true) -> "Google Fit"
    packageName.contains("fitbit", ignoreCase = true) -> "Fitbit"
    packageName.contains("garmin", ignoreCase = true) -> "Garmin Connect"
    packageName.contains("xiaomi.wearable", ignoreCase = true) -> "Mi Fitness (Xiaomi)"
    packageName.contains("hmwatchmanager", ignoreCase = true) ||
        packageName.contains("zepp", ignoreCase = true) -> "Zepp (Amazfit)"
    packageName.contains("ouraring", ignoreCase = true) -> "Oura"
    packageName.contains("polar", ignoreCase = true) -> "Polar Flow"
    packageName.contains("withings", ignoreCase = true) -> "Withings"
    packageName.contains("whoop", ignoreCase = true) -> "WHOOP"
    packageName.contains("urbandroid.sleep", ignoreCase = true) -> "Sleep as Android"
    packageName.contains("healthsync", ignoreCase = true) -> "Health Sync"
    packageName.contains("huawei", ignoreCase = true) -> "Huawei Health"
    packageName.isBlank() -> "Health Connect"
    else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
}

data class HealthAppEntry(
    val name: String,
    val packageName: String,
    val devicesHint: String,
    val isInstalled: Boolean = false
)

/**
 * 16 estados distintos de Lumi combinando sueño, pulsaciones, estrés estimado (VFC/FC)
 * y actividad física diaria.
 */
enum class PetMood(
    val displayName: String,
    val badgeText: String,
    val energyLabel: String
) {
    RADIANT("Radiante", "Descanso y vitalidad ideales", "100%"),
    ATHLETIC("En forma", "Buen sueño y mucha actividad", "96%"),
    ENERGETIC("Energética", "Batería llena", "92%"),
    ZEN("Zen", "Estrés bajo y calma total", "90%"),
    PEACEFUL("Serena", "Sueño continuo", "86%"),
    DREAMY("Soñadora", "REM destacado", "84%"),
    RECOVERING("Recuperándose", "Buen sueño profundo", "78%"),
    HAPPY("Contenta", "Buen equilibrio", "75%"),
    NOCTURNAL("Trasnochada", "Horario tardío", "64%"),
    OVERTRAINED("Sobrecargada", "Mucha actividad y poco sueño", "58%"),
    GROGGY("Aturdida", "Sueño fragmentado", "54%"),
    STRESSED("Estresada", "Tensión fisiológica elevada", "50%"),
    RESTLESS("Inquieta", "Pocas fases profundas", "48%"),
    SLEEPY("Somnolienta", "Faltan horas", "44%"),
    EXHAUSTED("Agotada", "Déficit severo", "28%"),
    WAITING("Esperando datos", "Conectá tu app de salud", "—")
}

data class SleepEvaluation(
    val score: Int,
    val mood: PetMood,
    val durationPoints: Int,
    val qualityPoints: Int,
    val consistencyPoints: Int,
    val efficiencyPoints: Int,
    val weeklyDebtMinutes: Long,
    val recommendedBedtime: LocalTime,
    val headline: String,
    val petDialogue: String,
    val tip: String,
    val reasonSummary: String
)

enum class HealthConnectState {
    AVAILABLE,
    NEEDS_UPDATE,
    UNAVAILABLE
}

data class UserProfile(
    val name: String = "",
    val age: Int = 25,
    val onboardingCompleted: Boolean = false
)

data class UserSleepGoal(
    val targetHours: Float = 8.0f,
    val targetBedtimeHour: Int = 23,
    val targetBedtimeMinute: Int = 0,
    val targetWakeHour: Int = 7,
    val targetWakeMinute: Int = 0,
    val bedtimeReminderEnabled: Boolean = false,
    val reminderMinutesBefore: Int = 45,
    val wakeAlarmEnabled: Boolean = false
) {
    fun bedtimeTime(): LocalTime = LocalTime.of(targetBedtimeHour % 24, targetBedtimeMinute % 60)
    fun wakeTime(): LocalTime = LocalTime.of(targetWakeHour % 24, targetWakeMinute % 60)

    companion object {
        fun recommendedHoursForAge(age: Int): Float = when {
            age <= 12 -> 10.0f
            age <= 17 -> 9.0f
            age <= 25 -> 8.0f
            age <= 64 -> 7.5f
            else -> 7.5f
        }
    }
}
