package com.sleeppet.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Etapas de sueño normalizadas compatibles con Samsung Health / Galaxy Fit2 vía Health Connect.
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
    val stages: List<SleepStageBlock>,
    val isSimulated: Boolean = false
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

    fun shortSourceName(): String = when {
        isSimulated -> "Simulador"
        sourcePackage.contains("shealth", ignoreCase = true) -> "Samsung Health"
        sourcePackage.contains("google.android.apps.fitness", ignoreCase = true) -> "Google Fit"
        sourcePackage.contains("sleeppet", ignoreCase = true) -> "SleepPet (Test)"
        else -> sourcePackage.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
}

enum class PetMood(
    val displayName: String,
    val badgeText: String,
    val energyLabel: String
) {
    RADIANT("Radiante", "Energía máxima", "100%"),
    HAPPY("Contenta", "Buen descanso", "82%"),
    SLEEPY("Somnolienta", "Necesita más sueño", "58%"),
    EXHAUSTED("Agotada", "Déficit de sueño", "32%"),
    NEUTRAL("Esperando datos", "Conectá tu reloj", "—")
}

data class SleepEvaluation(
    val score: Int,
    val mood: PetMood,
    val durationPoints: Int,
    val qualityPoints: Int,
    val consistencyPoints: Int,
    val headline: String,
    val petDialogue: String,
    val tip: String
)

enum class HealthConnectState {
    AVAILABLE,
    NEEDS_UPDATE,
    UNAVAILABLE
}

data class UserSleepGoal(
    val targetHours: Float = 8.0f,
    val targetBedtimeHour: Int = 23,
    val targetBedtimeMinute: Int = 30
)

enum class SimulationPreset(val label: String) {
    OPTIMAL("Óptima (8h 20m)"),
    GOOD("Normal (7h 15m)"),
    SHORT("Corta (5h 50m)"),
    POOR("Mala (4h 15m)")
}
