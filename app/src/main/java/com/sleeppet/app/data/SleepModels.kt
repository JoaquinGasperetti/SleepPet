package com.sleeppet.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Etapas de sueño normalizadas compatibles con cualquier smartwatch o app de salud vía Health Connect.
 */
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

/**
 * Mapea paquetes de apps de salud y smartwatches populares a nombres legibles.
 */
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
 * 12 estados distintos de la mascota Lumi según duración, fases (profundo/REM/ligero),
 * interrupciones, consistencia horaria y deuda de sueño acumulada.
 */
enum class PetMood(
    val displayName: String,
    val badgeText: String,
    val energyLabel: String
) {
    RADIANT("Radiante", "Descanso ideal", "100%"),
    ENERGETIC("Energética", "Batería llena", "92%"),
    PEACEFUL("Serena", "Sueño continuo", "86%"),
    DREAMY("Soñadora", "REM destacado", "84%"),
    RECOVERING("Recuperándose", "Buen sueño profundo", "78%"),
    HAPPY("Contenta", "Buen equilibrio", "75%"),
    NOCTURNAL("Trasnochada", "Horario tardío", "64%"),
    GROGGY("Aturdida", "Sueño fragmentado", "56%"),
    RESTLESS("Inquieta", "Pocas fases profundas", "52%"),
    SLEEPY("Somnolienta", "Faltan horas", "46%"),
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
