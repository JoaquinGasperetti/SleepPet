package com.sleeppet.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Datos realistas de prueba para testear todos los estados de la mascota en el emulador
 * o en el teléfono antes de sincronizar la primera noche con el Galaxy Fit2.
 */
object MockSleepData {

    fun buildSession(preset: SimulationPreset, daysAgo: Long = 0): SleepRecordUi {
        val zone = ZoneId.systemDefault()
        val wakeDay = LocalDate.now(zone).minusDays(daysAgo)

        val (startHour, startMin, stageSpec) = when (preset) {
            SimulationPreset.OPTIMAL -> Triple(
                23, 20, listOf(
                    SleepStageKind.LIGHT to 45L,
                    SleepStageKind.DEEP to 65L,
                    SleepStageKind.REM to 35L,
                    SleepStageKind.LIGHT to 90L,
                    SleepStageKind.DEEP to 50L,
                    SleepStageKind.AWAKE to 10L,
                    SleepStageKind.LIGHT to 80L,
                    SleepStageKind.REM to 65L,
                    SleepStageKind.LIGHT to 55L,
                    SleepStageKind.REM to 15L
                )
            )
            SimulationPreset.GOOD -> Triple(
                0, 10, listOf(
                    SleepStageKind.LIGHT to 55L,
                    SleepStageKind.DEEP to 45L,
                    SleepStageKind.REM to 25L,
                    SleepStageKind.AWAKE to 15L,
                    SleepStageKind.LIGHT to 105L,
                    SleepStageKind.DEEP to 35L,
                    SleepStageKind.LIGHT to 95L,
                    SleepStageKind.REM to 55L,
                    SleepStageKind.LIGHT to 20L
                )
            )
            SimulationPreset.SHORT -> Triple(
                1, 25, listOf(
                    SleepStageKind.LIGHT to 70L,
                    SleepStageKind.DEEP to 30L,
                    SleepStageKind.AWAKE to 20L,
                    SleepStageKind.LIGHT to 120L,
                    SleepStageKind.REM to 35L,
                    SleepStageKind.LIGHT to 95L
                )
            )
            SimulationPreset.POOR -> Triple(
                2, 45, listOf(
                    SleepStageKind.LIGHT to 65L,
                    SleepStageKind.AWAKE to 30L,
                    SleepStageKind.LIGHT to 90L,
                    SleepStageKind.DEEP to 20L,
                    SleepStageKind.AWAKE to 25L,
                    SleepStageKind.LIGHT to 60L,
                    SleepStageKind.REM to 20L
                )
            )
        }

        val startDay = if (startHour >= 18) wakeDay.minusDays(1) else wakeDay
        var cursor: Instant = startDay.atTime(startHour, startMin).atZone(zone).toInstant()
        val start = cursor
        val blocks = stageSpec.map { (kind, mins) ->
            val end = cursor.plus(mins, ChronoUnit.MINUTES)
            val block = SleepStageBlock(cursor, end, kind)
            cursor = end
            block
        }

        return SleepRecordUi(
            id = "sim_${preset.name}_$daysAgo",
            title = "Sueño nocturno (${preset.label})",
            startTime = start,
            endTime = cursor,
            sourcePackage = "com.sleeppet.app.simulator",
            stages = blocks,
            isSimulated = true
        )
    }

    fun buildWeeklyHistory(todayPreset: SimulationPreset): List<SleepRecordUi> {
        val pattern = listOf(
            todayPreset,
            SimulationPreset.GOOD,
            SimulationPreset.OPTIMAL,
            SimulationPreset.SHORT,
            SimulationPreset.GOOD,
            SimulationPreset.POOR,
            SimulationPreset.OPTIMAL
        )
        return pattern.mapIndexed { index, preset ->
            buildSession(preset, daysAgo = index.toLong())
        }
    }
}
