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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import com.sleeppet.app.data.HealthConnectState
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserSleepGoal
import com.sleeppet.app.ui.SleepPetUiState
import com.sleeppet.app.ui.theme.AmberYawn
import com.sleeppet.app.ui.theme.CoralTired
import com.sleeppet.app.ui.theme.DreamMint
import com.sleeppet.app.ui.theme.MoonLavender
import com.sleeppet.app.ui.theme.NightBackground
import com.sleeppet.app.ui.theme.NightSurface
import com.sleeppet.app.ui.theme.StarCyan
import com.sleeppet.app.ui.theme.TextPrimary
import com.sleeppet.app.ui.theme.TextSecondary
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(
    state: SleepPetUiState,
    onRequestHealthPermissions: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onSyncReal: () -> Unit,
    onOpenHealthApp: (String) -> Unit,
    onOpenHealthConnect: () -> Unit,
    onUpdateProfile: (String, Int) -> Unit,
    onUpdateGoal: ((UserSleepGoal) -> UserSleepGoal) -> Unit,
    onTestNotification: () -> Unit,
    onTestAlarm: () -> Unit
) {
    var editName by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    var editAge by remember(state.profile.age) { mutableStateOf(state.profile.age.toString()) }
    val timeFmt = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss").withZone(ZoneId.systemDefault())
    val diag = state.diagnostics

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Dispositivos & Ajustes", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)

        // Diagnóstico de sincronización (clave para detectar problemas en testers)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Diagnóstico de sincronización", color = StarCyan, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Estado SDK: ${diag.sdkStatusLabel}", color = TextPrimary, fontSize = 12.sp)
                Text(
                    "Permiso lectura sueño: ${if (state.hasHealthReadPermission) "CONCEDIDO" else "PENDIENTE"}",
                    color = if (state.hasHealthReadPermission) DreamMint else AmberYawn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "Sesiones leídas (30d): ${diag.totalRawRecords} crudas / ${diag.totalDisplayedRecords} únicas",
                    color = TextPrimary, fontSize = 12.sp
                )
                Text(
                    "Fuentes detectadas: ${if (diag.detectedSources.isEmpty()) "Ninguna todavía" else diag.detectedSources.joinToString(", ")}",
                    color = TextSecondary, fontSize = 12.sp
                )
                diag.latestRecordEnd?.let { latestEnd ->
                    Text(
                        "Última sesión en Health Connect: ${timeFmt.format(latestEnd)}",
                        color = DreamMint, fontSize = 12.sp
                    )
                }
                diag.lastSyncTime?.let { syncAt ->
                    Text(
                        "Última lectura de SleepPet: ${timeFmt.format(syncAt)}",
                        color = TextSecondary, fontSize = 11.sp
                    )
                }
                diag.errorDetail?.let { err ->
                    Text("Detalle: $err", color = CoralTired, fontSize = 12.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "¿Ves el sueño en Samsung Health pero acá figura 0 o desactualizado? En Samsung Health → Ajustes → Health Connect desactivá y volvé a activar el permiso de escribir Sueño, quitá el ahorro de batería en Samsung Health y volvé a tocar Sincronizar.",
                    color = AmberYawn,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onSyncReal, modifier = Modifier.weight(1f)) {
                        Text("Forzar lectura", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onOpenHealthConnect, modifier = Modifier.weight(1f)) {
                        Text("Ver Health Connect", fontSize = 12.sp)
                    }
                }
            }
        }

        // Perfil
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tu perfil", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = editName, onValueChange = { editName = it },
                    label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = editAge, onValueChange = { editAge = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Edad") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val ageVal = editAge.toIntOrNull() ?: state.profile.age
                        onUpdateProfile(editName.ifBlank { state.profile.name }, ageVal)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar perfil") }
            }
        }

        // Health Connect
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Health Connect (universal)", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                val (statusText, statusColor) = when (state.healthConnectState) {
                    HealthConnectState.AVAILABLE ->
                        if (state.hasHealthReadPermission) "Conectado con permiso de lectura de sueño" to DreamMint
                        else "Disponible (falta conceder permiso)" to AmberYawn
                    HealthConnectState.NEEDS_UPDATE -> "Requiere actualización en Play Store" to AmberYawn
                    HealthConnectState.UNAVAILABLE -> "No disponible en este dispositivo" to CoralTired
                }
                Text(statusText, color = statusColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRequestHealthPermissions,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MoonLavender)
                ) {
                    Text(if (state.hasHealthReadPermission) "Revisar permiso de sueño" else "Conceder permiso de sueño")
                }
            }
        }

        // Notificaciones y Alarma de despertar
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Notificaciones y alarma", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)

                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Recordatorio para dormir", color = TextPrimary, fontSize = 13.sp)
                        Text(
                            "Ideal hoy: ${SleepScoreCalculator.formatTime(state.evaluation.recommendedBedtime.hour, state.evaluation.recommendedBedtime.minute)} (aviso ${state.goal.reminderMinutesBefore} min antes)",
                            color = TextSecondary, fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.goal.bedtimeReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !state.hasNotificationPermission) {
                                onRequestNotificationPermission()
                            }
                            onUpdateGoal { it.copy(bedtimeReminderEnabled = enabled) }
                        }
                    )
                }

                Text("Horas objetivo de sueño: ${"%.1f".format(state.goal.targetHours)} h", color = StarCyan, fontSize = 12.sp)
                Slider(
                    value = state.goal.targetHours,
                    onValueChange = { h -> onUpdateGoal { it.copy(targetHours = h) } },
                    valueRange = 6f..10f, steps = 7
                )

                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Alarma de despertar", color = TextPrimary, fontSize = 13.sp)
                        Text(
                            "Suena a las ${SleepScoreCalculator.formatTime(state.goal.targetWakeHour, state.goal.targetWakeMinute)}",
                            color = TextSecondary, fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.goal.wakeAlarmEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !state.canScheduleExactAlarms) {
                                onOpenExactAlarmSettings()
                            }
                            onUpdateGoal { it.copy(wakeAlarmEnabled = enabled) }
                        }
                    )
                }

                Text("Hora de la alarma: ${SleepScoreCalculator.formatTime(state.goal.targetWakeHour, state.goal.targetWakeMinute)}", color = StarCyan, fontSize = 12.sp)
                Slider(
                    value = state.goal.targetWakeHour.toFloat(),
                    onValueChange = { hr -> onUpdateGoal { it.copy(targetWakeHour = hr.toInt()) } },
                    valueRange = 4f..11f, steps = 6
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onTestNotification, modifier = Modifier.weight(1f)) {
                        Text("Probar aviso", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onTestAlarm, modifier = Modifier.weight(1f)) {
                        Text("Probar alarma (5s)", fontSize = 12.sp)
                    }
                }
            }
        }

        // Apps y marcas de smartwatch compatibles
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Apps y smartwatches compatibles", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "En tu app de salud, activá la sincronización con Health Connect y permití escribir Sueño.",
                    color = TextSecondary, fontSize = 12.sp
                )
                state.supportedApps.forEach { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${app.name}${if (app.isInstalled) " • Instalada" else ""}",
                                color = if (app.isInstalled) DreamMint else TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(app.devicesHint, color = TextSecondary, fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { onOpenHealthApp(app.packageName) }) {
                            Text(if (app.isInstalled) "Abrir" else "Ver", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        if (state.statusMessage != null) {
            Text(state.statusMessage, color = StarCyan, fontSize = 12.sp)
        }

        Spacer(Modifier.height(12.dp))
    }
}
