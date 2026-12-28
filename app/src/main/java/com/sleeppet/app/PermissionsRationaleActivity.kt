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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeppet.app.ui.theme.NightBackground
import com.sleeppet.app.ui.theme.SleepPetTheme
import com.sleeppet.app.ui.theme.StarCyan
import com.sleeppet.app.ui.theme.TextPrimary
import com.sleeppet.app.ui.theme.TextSecondary

class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SleepPetTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NightBackground)
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Política de privacidad y uso de datos de salud",
                        color = TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Última actualización: Diciembre 2026", color = StarCyan, fontSize = 12.sp)

                    Text("1. Qué datos lee SleepPet", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Con tu autorización expresa mediante Health Connect, SleepPet lee exclusivamente sesiones de sueño (duración, eficiencia y fases), pulsaciones, FC en reposo, variabilidad cardíaca (VFC RMSSD), pasos, calorías activas y sesiones de ejercicio. Nunca escribe ni borra registros de salud.",
                        color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp
                    )

                    Text("2. Para qué se usan", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Estos datos se utilizan únicamente dentro de tu dispositivo para calcular el estado de ánimo de tu mascota Lumi, mostrar gráficos e insights de hábitos, actualizar el widget / reloj Wear OS y sugerirte cuándo ir a dormir. SleepPet no ofrece diagnóstico ni consejo médico.",
                        color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp
                    )

                    Text("3. Almacenamiento y terceros", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Tus métricas, perfil, racha y check-ins se guardan localmente en tu teléfono. No se venden, no se usan para publicidad y no se envían a servidores externos.",
                        color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp
                    )

                    Text("4. Control del usuario", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Podés revocar permisos en cualquier momento desde Ajustes → Health Connect, desactivar la sincronización en segundo plano o exportar/borrar tus datos de progreso.",
                        color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))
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
