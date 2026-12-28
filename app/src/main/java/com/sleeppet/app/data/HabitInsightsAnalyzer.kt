package com.sleeppet.app.data

data class HabitInsight(
    val title: String,
    val detail: String,
    val isPositive: Boolean
)

data class SleepDebtAlert(
    val consecutiveShortNights: Int,
    val recommendedMinutesEarlier: Int,
    val message: String
)

object HabitInsightsAnalyzer {

    fun analyzeHabits(
        sessions: List<SleepRecordUi>,
        checkIns: List<MorningCheckIn>
    ): List<HabitInsight> {
        if (sessions.isEmpty() || checkIns.isEmpty()) return emptyList()

        val sessionByDate = sessions.associateBy { it.date.toString() }
        val paired = checkIns.mapNotNull { c ->
            sessionByDate[c.date]?.let { s -> c to s }
        }
        if (paired.isEmpty()) return emptyList()

        val overallAvgMinutes = paired.map { it.second.totalMinutes }.average()
        val allTags = paired.flatMap { it.first.tags }.toSet()

        return allTags.mapNotNull { tag ->
            val withTag = paired.filter { it.first.tags.contains(tag) }
            if (withTag.isEmpty()) return@mapNotNull null
            val avgTagMin = withTag.map { it.second.totalMinutes }.average()
            val deltaMin = (avgTagMin - overallAvgMinutes).toInt()
            val avgDeep = withTag.map { it.second.deepMinutes }.average().toInt()
            val sampleText = if (withTag.size == 1) "1 día" else "${withTag.size} días"
            val sign = if (deltaMin >= 0) "+" else ""
            HabitInsight(
                title = "$tag ($sampleText)",
                detail = "Promedio ${(avgTagMin / 60).toInt()}h ${(avgTagMin % 60).toInt()}m (${sign}${deltaMin} min vs tu media) · Profundo: ${avgDeep} min",
                isPositive = deltaMin >= 0
            )
        }.sortedByDescending { it.isPositive }
    }

    fun detectSleepDebt(
        sessions: List<SleepRecordUi>,
        goal: UserSleepGoal
    ): SleepDebtAlert? {
        if (sessions.size < 3) return null
        val targetMinutes = (goal.targetHours * 60f).toLong()
        var shortStreak = 0
        for (s in sessions.take(7)) {
            if (s.totalMinutes < targetMinutes - 30L) {
                shortStreak++
            } else {
                break
            }
        }
        if (shortStreak < 3) return null
        val earlier = (shortStreak * 10).coerceIn(20, 45)
        return SleepDebtAlert(
            consecutiveShortNights = shortStreak,
            recommendedMinutesEarlier = earlier,
            message = "Llevás $shortStreak noches seguidas por debajo de tu meta. Hoy conviene acostarte ~$earlier min antes."
        )
    }
}
