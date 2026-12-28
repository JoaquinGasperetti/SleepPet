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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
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
import com.sleeppet.app.watch.WatchWallpaperFormat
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
    onTestAlarm: () -> Unit,
    onSendWatchPreview: () -> Unit,
    onExportWatchWallpaper: (WatchWallpaperFormat) -> Unit,
    onToggleBackgroundSync: (Boolean) -> Unit,
    onShareBackup: () -> Unit,
    onRestoreBackup: (String) -> Unit
) {
    var editName by remember(state.profile.name) { mutableStateOf(state.profile.name) }
    var editAge by remember(state.profile.age) { mutableStateOf(state.profile.age.toString()) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreJsonText by remember { mutableStateOf("") }
    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restaurar respaldo JSON") },
            text = {
                OutlinedTextField(
                    value = restoreJsonText,
                    onValueChange = { restoreJsonText = it },
                    label = { Text("Pegá tu JSON de SleepPet") },
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRestoreBackup(restoreJsonText)
                    showRestoreDialog = false
                    restoreJsonText = ""
                }) { Text("Restaurar") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("Cancelar") }
            }
        )
    }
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

        // Diagnóstico de sincronización
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Diagnóstico de sincronización", color = StarCyan, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Estado SDK: ${diag.sdkStatusLabel}", color = TextPrimary, fontSize = 12.sp)
                Text(
                    "Permisos activos: ${if (diag.grantedMetricLabels.isEmpty()) "Ninguno" else diag.grantedMetricLabels.joinToString(", ")}",
                    color = if (state.hasHealthReadPermission) DreamMint else AmberYawn,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "Sesiones sueño (30d): ${diag.totalRawRecords} crudas / ${diag.totalDisplayedRecords} únicas",
                    color = TextPrimary, fontSize = 12.sp
                )
                Text(
                    "Fuentes detectadas: ${if (diag.detectedSources.isEmpty()) "Ninguna todavía" else diag.detectedSources.joinToString(", ")}",
                    color = TextSecondary, fontSize = 12.sp
                )
                diag.latestRecordEnd?.let { latestEnd ->
                    Text("Última sesión en Health Connect: ${timeFmt.format(latestEnd)}", color = DreamMint, fontSize = 12.sp)
                }
                diag.lastSyncTime?.let { syncAt ->
                    Text("Última lectura de SleepPet: ${timeFmt.format(syncAt)}", color = TextSecondary, fontSize = 11.sp)
                }
                diag.errorDetail?.let { err ->
                    Text("Detalle: $err", color = CoralTired, fontSize = 12.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Nota: El estrés se estima de forma orientativa a partir de la VFC (HRV RMSSD) y la frecuencia cardíaca registradas por tu reloj.",
                    color = TextSecondary, fontSize = 11.sp, lineHeight = 15.sp
                )
                Text(
                    "Si Samsung Health no aparece, en Samsung Health → Ajustes → Health Connect desactivá y volvé a activar el permiso de escribir datos y quitá el ahorro de batería.",
                    color = AmberYawn, fontSize = 11.sp, lineHeight = 15.sp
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

        // Health Connect permisos
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Permisos de Health Connect", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                val (statusText, statusColor) = when (state.healthConnectState) {
                    HealthConnectState.AVAILABLE ->
                        if (state.hasHealthReadPermission) "Conectado (sueño + métricas opcionales)" to DreamMint
                        else "Disponible (falta conceder permisos)" to AmberYawn
                    HealthConnectState.NEEDS_UPDATE -> "Requiere actualización en Play Store" to AmberYawn
                    HealthConnectState.UNAVAILABLE -> "No disponible en este dispositivo" to CoralTired
                }
                Text(statusText, color = statusColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(
                    "Sueño, pulsaciones, FC en reposo, VFC (estrés), pasos, calorías activas y ejercicio.",
                    color = TextSecondary, fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onRequestHealthPermissions,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MoonLavender)
                ) {
                    Text(if (state.hasHealthReadPermission) "Revisar permisos" else "Conceder permisos de salud")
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



        // Sync en segundo plano y respaldo para testers
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Segundo plano y respaldo", color = StarCyan, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Sincronización automática (cada 6 h)", color = TextPrimary, fontSize = 13.sp)
                        Text("Mantiene al día el widget, notificaciones y Wear OS.", color = TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = state.backgroundSyncEnabled,
                        onCheckedChange = onToggleBackgroundSync
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onShareBackup, modifier = Modifier.weight(1f)) {
                        Text("Exportar JSON", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = { showRestoreDialog = true }, modifier = Modifier.weight(1f)) {
                        Text("Restaurar JSON", fontSize = 12.sp)
                    }
                }
                Text(
                    "Guía rápida Samsung: Samsung Health → ⋮ → Ajustes → Health Connect → activar escritura de Sueño, FC y Actividad, y desactivar optimización de batería.",
                    color = AmberYawn, fontSize = 11.sp, lineHeight = 15.sp
                )
            }
        }

        // Relojes y Bandas (multi-ecosistema)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Lumi en tu reloj o banda", color = StarCyan, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "• Bandas cerradas (Galaxy Fit2/Fit3, Huawei, Garmin, Fitbit): reciben notificaciones cortas con imagen de Lumi (BigPictureStyle) y podés guardar un fondo para la esfera Foto.\n" +
                        "• Wear OS (Galaxy Watch 4+, Pixel Watch, etc.): incluye app, Tile y Complication con sincronización en vivo.\n" +
                        "• Amazfit (Zepp OS) y Xiaomi Smart Band (Vela): plantillas incluidas en /watch_companions.",
                    color = TextSecondary, fontSize = 11.sp, lineHeight = 16.sp
                )
                Button(
                    onClick = onSendWatchPreview,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MoonLavender)
                ) {
                    Text("Enviar vista previa al reloj/banda")
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onExportWatchWallpaper(WatchWallpaperFormat.BAND_PORTRAIT) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Fondo Banda", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onExportWatchWallpaper(WatchWallpaperFormat.WATCH_SQUARE) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Fondo Reloj", fontSize = 12.sp)
                    }
                }
            }
        }

        // Apps y marcas compatibles
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Apps y smartwatches compatibles", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "En tu app de salud, activá la sincronización con Health Connect y permití escribir Sueño, FC y Actividad.",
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
