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
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeppet.app.data.HealthConnectState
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

@Composable
fun SettingsScreen(
    state: SleepPetUiState,
    onRequestPermissions: () -> Unit,
    onSyncReal: () -> Unit,
    onToggleSimulator: (Boolean) -> Unit,
    onInjectTestSession: () -> Unit,
    onOpenSamsungHealth: () -> Unit,
    onOpenHealthConnect: () -> Unit,
    onUpdateTargetHours: (Float) -> Unit,
    onUpdateBedtimeHour: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Conexión & Samsung Fit2",
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        // Estado de Health Connect
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Estado de Health Connect",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                val (statusText, statusColor) = when (state.healthConnectState) {
                    HealthConnectState.AVAILABLE ->
                        if (state.hasReadPermission) "Disponible y con permisos de lectura" to DreamMint
                        else "Disponible (falta conceder permisos)" to AmberYawn
                    HealthConnectState.NEEDS_UPDATE ->
                        "Requiere actualización en Play Store" to AmberYawn
                    HealthConnectState.UNAVAILABLE ->
                        "No disponible en este dispositivo" to CoralTired
                }
                Text(statusText, color = statusColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRequestPermissions,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MoonLavender)
                ) {
                    Text(
                        if (state.hasReadPermission) "Revisar permisos" else "Conceder permisos de sueño",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenSamsungHealth,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Samsung Health", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onOpenHealthConnect,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Health Connect", fontSize = 12.sp)
                    }
                }
            }
        }

        // Modo simulador & test de escritura real
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Modo simulador",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Usar noches ficticias para probar animaciones",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = state.useSimulatorMode,
                        onCheckedChange = onToggleSimulator
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSyncReal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Sincronizar ahora desde Health Connect")
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onInjectTestSession,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Escribir sesión de prueba en Health Connect")
                }
            }
        }

        // Metas de sueño
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Metas de descanso",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "Horas objetivo: ${"%.1f".format(state.goal.targetHours)} h",
                    color = StarCyan,
                    fontSize = 13.sp
                )
                Slider(
                    value = state.goal.targetHours,
                    onValueChange = onUpdateTargetHours,
                    valueRange = 6f..10f,
                    steps = 7
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Hora ideal para dormir: ${state.goal.targetBedtimeHour.toString().padStart(2, '0')}:00",
                    color = StarCyan,
                    fontSize = 13.sp
                )
                Slider(
                    value = state.goal.targetBedtimeHour.toFloat(),
                    onValueChange = { onUpdateBedtimeHour(it.toInt()) },
                    valueRange = 20f..24f,
                    steps = 3
                )
            }
        }

        // Guía rápida para Galaxy Fit2
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Checklist Galaxy Fit2 → SleepPet",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "1. Verificá que el Galaxy Fit2 esté emparejado con Galaxy Wearable.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    "2. Abrí Samsung Health → Ajustes → Health Connect y permití escribir Sueño.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    "3. Después de dormir, abrí Samsung Health y deslizá hacia abajo para sincronizar.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    "4. Volvé a SleepPet, desactivá el modo simulador y tocá Sincronizar ahora.",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        if (state.statusMessage != null) {
            Text(
                text = state.statusMessage,
                color = StarCyan,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
