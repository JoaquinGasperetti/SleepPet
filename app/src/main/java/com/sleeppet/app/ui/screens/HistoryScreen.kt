package com.sleeppet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeppet.app.data.HabitInsightsAnalyzer
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.StressLevel
import com.sleeppet.app.ui.SleepPetUiState
import com.sleeppet.app.ui.components.SleepStageTimeline
import com.sleeppet.app.ui.components.WeeklySleepBarChart
import com.sleeppet.app.ui.theme.AmberYawn
import com.sleeppet.app.ui.theme.CoralTired
import com.sleeppet.app.ui.theme.DreamMint
import com.sleeppet.app.ui.theme.MoonLavender
import com.sleeppet.app.ui.theme.NightBackground
import com.sleeppet.app.ui.theme.NightSurface
import com.sleeppet.app.ui.theme.StarCyan
import com.sleeppet.app.ui.theme.TextPrimary
import com.sleeppet.app.ui.theme.TextSecondary
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(state: SleepPetUiState) {
    val latest = state.sessions.firstOrNull()
    val w = state.wellness
    val dateFmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale("es", "AR"))
    val insights = HabitInsightsAnalyzer.analyzeHabits(state.sessions, state.gamification.checkInHistory)
    val debtAlert = HabitInsightsAnalyzer.detectSleepDebt(state.sessions, state.goal)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBackground)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Progreso", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Sueño, pulsaciones, estrés y actividad", color = TextSecondary, fontSize = 13.sp)
        }


        // Alerta de deuda de sueño (3+ noches cortas seguidas)
        if (debtAlert != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1F2B)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Alerta de deuda de sueño", color = CoralTired, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(debtAlert.message, color = TextPrimary, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
            }
        }

        // Correlaciones con etiquetas del check-in
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = NightSurface),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Insights de tus hábitos", color = StarCyan, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (insights.isEmpty()) {
                        Text(
                            "Completá algunos check-ins matutinos en Ritual para ver cómo influyen el café, las pantallas o el ejercicio en tu sueño.",
                            color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp
                        )
                    } else {
                        insights.forEach { insight ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    insight.title,
                                    color = if (insight.isPositive) DreamMint else AmberYawn,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(insight.detail, color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Vitalidad de hoy completa
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = NightSurface),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Vitalidad de hoy", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatCell("Pulsaciones", w.latestHeartRateBpm?.let { "$it bpm" } ?: "—", CoralTired)
                        StatCell("FC reposo", w.restingHeartRateBpm?.let { "$it bpm" } ?: "—", Color(0xFFFDA4AF))
                        StatCell("VFC (RMSSD)", w.hrvRmssdMs?.let { "${it.toInt()} ms" } ?: "—", MoonLavender)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val sColor = when (w.stressLevel) {
                            StressLevel.CALM -> DreamMint
                            StressLevel.NORMAL -> StarCyan
                            StressLevel.ELEVATED -> AmberYawn
                            StressLevel.HIGH -> CoralTired
                            StressLevel.UNKNOWN -> TextSecondary
                        }
                        StatCell("Estrés est.", w.stressLevel.label, sColor)
                        StatCell("Pasos", w.stepsToday?.toString() ?: "—", Color(0xFF4ADE80))
                        StatCell("Ejercicio", if (w.exerciseMinutesToday > 0L) "${w.exerciseMinutesToday} min" else "—", StarCyan)
                    }
                }
            }
        }

        if (latest != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = NightSurface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Última noche (${latest.shortSourceName()})", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(latest.formattedDuration(), color = StarCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(10.dp))
                        SleepStageTimeline(record = latest)
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ScorePill("Duración", "${state.evaluation.durationPoints}/40")
                            ScorePill("Fases", "${state.evaluation.qualityPoints}/25")
                            ScorePill("Eficiencia", "${state.evaluation.efficiencyPoints}/15")
                            ScorePill("Horario", "${state.evaluation.consistencyPoints}/20")
                        }
                    }
                }
            }
        }

        if (state.sessions.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = NightSurface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Últimos 7 días (meta: ${"%.1f".format(state.goal.targetHours)} h)",
                            color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                        )
                        if (state.evaluation.weeklyDebtMinutes > 0L) {
                            Text("Deuda acumulada: ${state.evaluation.weeklyDebtMinutes} min", color = AmberYawn, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(12.dp))
                        WeeklySleepBarChart(sessions = state.sessions, targetHours = state.goal.targetHours)
                    }
                }
            }
        }

        item {
            Text("Historial (${state.sessions.size})", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        if (state.sessions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = NightSurface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        "Todavía no hay registros en Health Connect. Revisá la pestaña Ajustes → Diagnóstico para vincular tu reloj.",
                        color = TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.sessions, key = { it.id }) { rec ->
                val eval = SleepScoreCalculator.evaluate(rec, state.sessions, state.goal, state.profile.name, state.wellness)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = NightSurface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(rec.date.format(dateFmt).replaceFirstChar { it.uppercase() }, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("${rec.formattedRange()} • ${rec.shortSourceName()}", color = TextSecondary, fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(rec.formattedDuration(), color = DreamMint, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("${eval.score} pts • ${eval.mood.displayName}", color = MoonLavender, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
    }
}

@Composable
private fun StatCell(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        Text(value, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ScorePill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        Text(value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
