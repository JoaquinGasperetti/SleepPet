package com.sleeppet.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeppet.app.ui.theme.NightBackground
import com.sleeppet.app.ui.theme.SleepPetTheme
import com.sleeppet.app.ui.theme.TextPrimary
import com.sleeppet.app.ui.theme.TextSecondary

/**
 * Actividad exigida por Android Health Connect para explicar al usuario
 * cómo se usan sus datos de sueño.
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SleepPetTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NightBackground)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        "Cómo usa SleepPet tus datos de sueño",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "SleepPet lee tus sesiones de sueño (duración y fases como ligero, profundo, REM y despierto) desde Health Connect únicamente para calcular tu puntaje de descanso y actualizar el estado de ánimo de tu mascota virtual Lumi.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Todos los datos se procesan de manera local en tu teléfono y nunca se envían a servidores externos. El permiso de escritura es opcional y solo se usa para crear sesiones de prueba cuando querés testear la app.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { finish() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Entendido")
                    }
                }
            }
        }
    }
}
