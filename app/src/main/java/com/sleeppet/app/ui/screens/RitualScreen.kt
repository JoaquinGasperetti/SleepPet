package com.sleeppet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeppet.app.data.MorningFeeling
import com.sleeppet.app.data.PetAccessory
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserSleepGoal
import com.sleeppet.app.ui.SleepPetUiState
import com.sleeppet.app.ui.components.SleepMascot
import com.sleeppet.app.ui.theme.AmberYawn
import com.sleeppet.app.ui.theme.DreamMint
import com.sleeppet.app.ui.theme.MoonLavender
import com.sleeppet.app.ui.theme.NightBackground
import com.sleeppet.app.ui.theme.NightSurface
import com.sleeppet.app.ui.theme.StarCyan
import com.sleeppet.app.ui.theme.TextPrimary
import com.sleeppet.app.ui.theme.TextSecondary

@Composable
fun RitualScreen(
    state: SleepPetUiState,
    onSaveCheckIn: (MorningFeeling, Set<String>) -> Unit,
    onAccessoryClick: (PetAccessory) -> Unit,
    onUpdateGoal: ((UserSleepGoal) -> UserSleepGoal) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit
) {
    val g = state.gamification
    val eval = state.evaluation
    var selectedTags by remember(g.todayCheckIn?.date) { mutableStateOf(g.todayCheckIn?.tags ?: emptySet()) }
    val recBedStr = SleepScoreCalculator.formatTime(eval.recommendedBedtime.hour, eval.recommendedBedtime.minute)
    val wakeStr = SleepScoreCalculator.formatTime(state.goal.targetWakeHour, state.goal.targetWakeMinute)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Mi ritual", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Check-in, misiones y premios", color = TextSecondary, fontSize = 13.sp)
            }
            Text(
                "${g.stars}★  •  Nv. ${g.level}",
                color = AmberYawn,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // 1. Check-in de ánimo
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("¿Cómo te sentís hoy?", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MorningFeeling.entries.forEach { feeling ->
                        FilterChip(
                            selected = g.todayCheckIn?.feeling == feeling,
                            onClick = { onSaveCheckIn(feeling, selectedTags) },
                            label = { Text(feeling.label, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Café tarde", "Entrené fuerte", "Pantallas", "Siesta").forEach { tag ->
                        val active = selectedTags.contains(tag)
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = selectedTags.toMutableSet()
                                if (active) next.remove(tag) else next.add(tag)
                                selectedTags = next
                                g.todayCheckIn?.let { onSaveCheckIn(it.feeling, next) }
                            },
                            label = { Text(tag, fontSize = 11.sp) }
                        )
                    }
                }
            }
        }

        // 2. Misiones diarias
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Misiones de hoy", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                state.missions.forEach { m ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (m.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (m.completed) DreamMint else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(m.title, color = if (m.completed) DreamMint else TextPrimary, fontSize = 13.sp)
                        }
                        Text("+${m.rewardStars}★", color = AmberYawn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Vista previa + Accesorios de Lumi
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Star, null, tint = AmberYawn, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Accesorios de Lumi", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }

                SleepMascot(
                    mood = eval.mood,
                    tapCount = 0,
                    onTap = {},
                    size = 130.dp,
                    equippedAccessory = g.equippedAccessory,
                    tuckedIn = false
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PetAccessory.entries.forEach { acc ->
                        val unlocked = g.unlockedAccessories.contains(acc.id)
                        val equipped = g.equippedAccessory == acc
                        FilterChip(
                            selected = equipped,
                            onClick = { onAccessoryClick(acc) },
                            label = {
                                Text(
                                    if (unlocked) acc.label else "${acc.label} (${acc.costStars}★)",
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }
            }
        }

        // 4. Horarios rápidos (Aviso & Alarma)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Horarios de descanso", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)

                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = MoonLavender, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Aviso para dormir", color = TextPrimary, fontSize = 13.sp)
                            Text("Ideal hoy: $recBedStr", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                    Switch(
                        checked = state.goal.bedtimeReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !state.hasNotificationPermission) onRequestNotificationPermission()
                            onUpdateGoal { it.copy(bedtimeReminderEnabled = enabled) }
                        }
                    )
                }

                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Alarm, null, tint = StarCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Alarma de despertar", color = TextPrimary, fontSize = 13.sp)
                            Text("Programada: $wakeStr", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                    Switch(
                        checked = state.goal.wakeAlarmEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !state.canScheduleExactAlarms) onOpenExactAlarmSettings()
                            onUpdateGoal { it.copy(wakeAlarmEnabled = enabled) }
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}
