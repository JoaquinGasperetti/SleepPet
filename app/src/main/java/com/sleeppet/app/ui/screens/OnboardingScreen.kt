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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeppet.app.data.PetMood
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserSleepGoal
import com.sleeppet.app.ui.components.SleepMascot
import com.sleeppet.app.ui.theme.DreamMint
import com.sleeppet.app.ui.theme.MoonLavender
import com.sleeppet.app.ui.theme.NightBackground
import com.sleeppet.app.ui.theme.NightSurface
import com.sleeppet.app.ui.theme.StarCyan
import com.sleeppet.app.ui.theme.TextPrimary
import com.sleeppet.app.ui.theme.TextSecondary

@Composable
fun OnboardingScreen(
    hasHealthPermission: Boolean,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestHealthPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onComplete: (
        name: String,
        age: Int,
        wakeHour: Int,
        wakeMinute: Int,
        enableBedtimeReminder: Boolean,
        enableWakeAlarm: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }
    var wakeHour by remember { mutableIntStateOf(7) }
    var wakeMinute by remember { mutableIntStateOf(0) }
    var wantBedtimeNotif by remember { mutableStateOf(false) }
    var wantWakeAlarm by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedAge = ageText.toIntOrNull()
    val recHours = if (parsedAge != null && parsedAge in 5..110) {
        UserSleepGoal.recommendedHoursForAge(parsedAge)
    } else 8.0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF141B40), NightBackground)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "¡Bienvenido a SleepPet!",
            color = TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Conocé a Lumi, tu mascota que refleja cómo dormís",
            color = TextSecondary,
            fontSize = 13.sp
        )

        SleepMascot(
            mood = PetMood.HAPPY,
            tapCount = 0,
            onTap = {},
            size = 150.dp
        )

        // 1. Perfil
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Contame sobre vos", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Tu nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = ageText,
                    onValueChange = { raw ->
                        ageText = raw.filter { it.isDigit() }.take(3)
                        errorMsg = null
                    },
                    label = { Text("Tu edad") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                if (parsedAge != null && parsedAge in 5..110) {
                    Text(
                        "Meta sugerida para $parsedAge años: ${"%.1f".format(recHours)} h de sueño por noche",
                        color = DreamMint,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Permisos
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("2. Permisos necesarios", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Compatible con cualquier reloj o app vinculada a Health Connect (Samsung, Xiaomi, Fitbit, Garmin, Google Fit, Zepp, Oura, etc.).",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                PermissionRow(
                    title = "Lectura de sueño (Health Connect)",
                    granted = hasHealthPermission,
                    buttonLabel = "Permitir",
                    onClick = onRequestHealthPermission
                )

                PermissionRow(
                    title = "Notificaciones de descanso",
                    granted = hasNotificationPermission,
                    buttonLabel = "Permitir",
                    onClick = onRequestNotificationPermission
                )

                PermissionRow(
                    title = "Alarmas exactas",
                    granted = canScheduleExactAlarms,
                    buttonLabel = "Configurar",
                    onClick = onOpenExactAlarmSettings
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Opt-in de notificaciones y alarma
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("3. Horario, avisos y alarma", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)

                Text(
                    "Hora deseada para despertar: ${SleepScoreCalculator.formatTime(wakeHour, wakeMinute)}",
                    color = StarCyan,
                    fontSize = 13.sp
                )
                Slider(
                    value = wakeHour.toFloat(),
                    onValueChange = { wakeHour = it.toInt() },
                    valueRange = 4f..11f,
                    steps = 6
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Recordatorio para ir a dormir", color = TextPrimary, fontSize = 13.sp)
                        Text("Acepto recibir avisos recomendados por Lumi", color = TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = wantBedtimeNotif,
                        onCheckedChange = { checked ->
                            wantBedtimeNotif = checked
                            if (checked && !hasNotificationPermission) {
                                onRequestNotificationPermission()
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Alarma sonora de despertar", color = TextPrimary, fontSize = 13.sp)
                        Text("Acepto que suene a las ${SleepScoreCalculator.formatTime(wakeHour, wakeMinute)}", color = TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = wantWakeAlarm,
                        onCheckedChange = { checked ->
                            wantWakeAlarm = checked
                            if (checked && !canScheduleExactAlarms) {
                                onOpenExactAlarmSettings()
                            }
                        }
                    )
                }
            }
        }

        if (errorMsg != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(errorMsg!!, color = Color(0xFFFB7185), fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = {
                val ageVal = ageText.toIntOrNull()
                when {
                    name.trim().isEmpty() -> errorMsg = "Ingresá tu nombre para continuar."
                    ageVal == null || ageVal !in 5..110 -> errorMsg = "Ingresá una edad válida (5 a 110)."
                    else -> onComplete(name.trim(), ageVal, wakeHour, wakeMinute, wantBedtimeNotif, wantWakeAlarm)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MoonLavender)
        ) {
            Text("Empezar con SleepPet", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 13.sp)
            Text(
                if (granted) "Concedido" else "Pendiente",
                color = if (granted) DreamMint else Color(0xFFFBBF24),
                fontSize = 11.sp
            )
        }
        if (!granted) {
            OutlinedButton(onClick = onClick) {
                Text(buttonLabel, fontSize = 12.sp)
            }
        }
    }
}
