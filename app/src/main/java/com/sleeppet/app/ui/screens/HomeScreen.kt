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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.ui.SleepPetUiState
import com.sleeppet.app.ui.components.SleepMascot
import com.sleeppet.app.ui.components.moodAccentColor
import com.sleeppet.app.ui.theme.DreamMint
import com.sleeppet.app.ui.theme.MoonLavender
import com.sleeppet.app.ui.theme.NightBackground
import com.sleeppet.app.ui.theme.NightSurface
import com.sleeppet.app.ui.theme.NightSurfaceElevated
import com.sleeppet.app.ui.theme.StarCyan
import com.sleeppet.app.ui.theme.TextPrimary
import com.sleeppet.app.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    state: SleepPetUiState,
    onPetTap: () -> Unit,
    onSyncClick: () -> Unit,
    onGoToSettings: () -> Unit
) {
    val latest = state.sessions.firstOrNull()
    val eval = state.evaluation
    val accent = moodAccentColor(eval.mood)
    val userName = state.profile.name.ifBlank { "amigo" }
    val recBedtimeStr = SleepScoreCalculator.formatTime(eval.recommendedBedtime.hour, eval.recommendedBedtime.minute)
    val wakeStr = SleepScoreCalculator.formatTime(state.goal.targetWakeHour, state.goal.targetWakeMinute)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF12183A), NightBackground)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Cabecera personalizada
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Hola, $userName",
                    color = TextPrimary,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    latest?.let { "Fuente: ${it.shortSourceName()}" } ?: "Health Connect (universal)",
                    color = if (latest != null) DreamMint else TextSecondary,
                    fontSize = 12.sp
                )
            }
            IconButton(
                onClick = {
                    if (state.hasHealthReadPermission) onSyncClick() else onGoToSettings()
                }
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MoonLavender)
                } else {
                    Icon(
                        imageVector = if (state.hasHealthReadPermission) Icons.Rounded.Refresh else Icons.Rounded.Watch,
                        contentDescription = "Sincronizar",
                        tint = TextPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Badge del estado de ánimo (12 posibles)
        Surface(
            color = accent.copy(alpha = 0.16f),
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = "Lumi está ${eval.mood.displayName}  •  Energía ${eval.mood.energyLabel}",
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
            )
        }

        SleepMascot(
            mood = eval.mood,
            tapCount = state.petTapCount,
            onTap = onPetTap,
            size = 215.dp
        )

        // Diálogo + motivo exacto del estado
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(eval.headline, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(eval.petDialogue, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(eval.reasonSummary, color = TextSecondary, fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Próximo descanso recomendado y alarma
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = NightSurfaceElevated),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = MoonLavender, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dormir ideal", color = TextSecondary, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(recBedtimeStr, color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (state.goal.bedtimeReminderEnabled) "Aviso activo" else "Aviso apagado",
                        color = if (state.goal.bedtimeReminderEnabled) DreamMint else TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = NightSurfaceElevated),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Alarm, null, tint = StarCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Alarma", color = TextSecondary, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(wakeStr, color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (state.goal.wakeAlarmEnabled) "Alarma activa" else "Alarma apagada",
                        color = if (state.goal.wakeAlarmEnabled) DreamMint else TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Métricas de la última noche
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard("Puntaje", if (latest != null) "${eval.score}" else "—", "/ 100 pts", accent, Modifier.weight(1f))
            MetricCard("Duración", latest?.formattedDuration() ?: "—", latest?.formattedRange() ?: "Sin datos", StarCyan, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                "Profundo",
                if (latest != null && latest.deepMinutes > 0) "${latest.deepMinutes}m" else "—",
                if (latest != null && latest.hasDetailedStages) "${latest.deepPercent}%" else "Recuperación",
                Color(0xFF818CF8),
                Modifier.weight(1f)
            )
            MetricCard(
                "REM",
                if (latest != null && latest.remMinutes > 0) "${latest.remMinutes}m" else "—",
                if (latest != null && latest.hasDetailedStages) "${latest.remPercent}%" else "Memoria",
                MoonLavender,
                Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.Bedtime, null, tint = MoonLavender, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(eval.tip, color = TextSecondary, fontSize = 13.sp, lineHeight = 18.sp)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Button(
            onClick = if (state.hasHealthReadPermission) onSyncClick else onGoToSettings,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MoonLavender)
        ) {
            Text(
                if (state.hasHealthReadPermission) "Sincronizar datos de sueño" else "Conectar reloj / app de salud",
                fontWeight = FontWeight.SemiBold
            )
        }

        if (state.statusMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(state.statusMessage, color = StarCyan, fontSize = 12.sp, textAlign = TextAlign.Center)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun MetricCard(
    title: String, value: String, subtitle: String, accent: Color, modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = NightSurface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = TextSecondary, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, color = accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = TextSecondary, fontSize = 11.sp)
        }
    }
}
