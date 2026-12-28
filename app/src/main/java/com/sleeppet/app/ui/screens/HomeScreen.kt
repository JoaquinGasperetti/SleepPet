package com.sleeppet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.StressLevel
import com.sleeppet.app.ui.SleepPetUiState
import com.sleeppet.app.ui.components.BreathingDialog
import com.sleeppet.app.ui.components.SleepMascot
import com.sleeppet.app.ui.components.moodAccentColor
import com.sleeppet.app.ui.theme.AmberYawn
import com.sleeppet.app.ui.theme.CoralTired
import com.sleeppet.app.ui.theme.DreamMint
import com.sleeppet.app.ui.theme.MoonLavender
import com.sleeppet.app.ui.theme.NightBackground
import com.sleeppet.app.ui.theme.NightSurface
import com.sleeppet.app.ui.theme.StarCyan
import com.sleeppet.app.ui.theme.TextPrimary
import com.sleeppet.app.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    state: SleepPetUiState,
    onPetTap: () -> Unit,
    onSyncClick: () -> Unit,
    onGoToProgress: () -> Unit,
    onGoToRitual: () -> Unit,
    onGoToSettings: () -> Unit,
    onBreathingCompleted: () -> Unit,
    onToggleTuckIn: () -> Unit
) {
    val latest = state.sessions.firstOrNull()
    val eval = state.evaluation
    val wellness = state.wellness
    val g = state.gamification
    val accent = moodAccentColor(eval.mood)
    val userName = state.profile.name.ifBlank { "amigo" }
    val recBedStr = SleepScoreCalculator.formatTime(eval.recommendedBedtime.hour, eval.recommendedBedtime.minute)

    var showBreathing by remember { mutableStateOf(false) }

    if (showBreathing) {
        BreathingDialog(
            onDismiss = { showBreathing = false },
            onCompleted = onBreathingCompleted
        )
    }

    val bgTop = if (g.isTuckedInVisual) Color(0xFF070A18) else Color(g.equippedScene.topHex)
    val bgBottom = if (g.isTuckedInVisual) NightBackground else Color(g.equippedScene.bottomHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Header simple y limpio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Hola, $userName",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Nv. ${g.level}  •  Racha ${g.streakDays}d  •  ${g.stars}★",
                    color = AmberYawn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(
                onClick = { if (state.hasHealthReadPermission) onSyncClick() else onGoToSettings() }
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

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Estado actual de Lumi
        Surface(color = accent.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
            Text(
                text = if (g.isTuckedInVisual) "Lumi está arropada • Buenas noches"
                else "Lumi está ${eval.mood.displayName}  •  Energía ${eval.mood.energyLabel}",
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 3. Mascota protagonista (tocable)
        SleepMascot(
            mood = eval.mood,
            tapCount = state.petTapCount,
            onTap = onPetTap,
            size = 240.dp,
            equippedAccessory = g.equippedAccessory,
            tuckedIn = g.isTuckedInVisual
        )

        // 4. Dos acciones principales claras
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { showBreathing = true },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MoonLavender)
            ) {
                Icon(Icons.Rounded.Air, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Respirar", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onToggleTuckIn,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Bedtime, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (g.isTuckedInVisual) "Despertar" else "Arropar", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 5. Mensaje breve de Lumi
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(eval.headline, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    state.tapReaction ?: eval.petDialogue,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Ideal para dormir hoy: $recBedStr",
                    color = StarCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 6. Resumen rápido (4 datos en 1 tarjeta — toca para ir a Progreso)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onGoToProgress),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Resumen de hoy", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Ver detalle →", color = StarCyan, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStat(Icons.Rounded.NightsStay, "Sueño", latest?.formattedDuration() ?: "—", StarCyan)
                    MiniStat(
                        Icons.Rounded.Favorite,
                        "Pulsos",
                        wellness.latestHeartRateBpm?.let { "$it bpm" }
                            ?: wellness.restingHeartRateBpm?.let { "$it bpm" } ?: "—",
                        CoralTired
                    )
                    val sColor = when (wellness.stressLevel) {
                        StressLevel.CALM -> DreamMint
                        StressLevel.NORMAL -> StarCyan
                        StressLevel.ELEVATED -> AmberYawn
                        StressLevel.HIGH -> CoralTired
                        StressLevel.UNKNOWN -> TextSecondary
                    }
                    MiniStat(Icons.Rounded.SelfImprovement, "Estrés", wellness.stressLevel.label, sColor)
                    MiniStat(
                        Icons.Rounded.DirectionsRun,
                        "Pasos",
                        wellness.stepsToday?.let {
                            if (it >= 1000L) "${"%.1f".format(it / 1000f)}k" else "$it"
                        } ?: "—",
                        Color(0xFF4ADE80)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // CTA contextual limpio
        if (!state.hasHealthReadPermission) {
            Button(
                onClick = onGoToSettings,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = StarCyan)
            ) {
                Text("Conectar reloj / Health Connect", color = Color(0xFF042233), fontWeight = FontWeight.Bold)
            }
        } else if (g.todayCheckIn == null) {
            OutlinedButton(
                onClick = onGoToRitual,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Hacer mi check-in de hoy (+10★) →")
            }
        }

        if (state.statusMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(state.statusMessage, color = StarCyan, fontSize = 12.sp, textAlign = TextAlign.Center)
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun MiniStat(icon: ImageVector, label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(label, color = TextSecondary, fontSize = 10.sp)
    }
}
