package com.sleeppet.app.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.sleeppet.app.ui.theme.DreamMint
import com.sleeppet.app.ui.theme.MoonLavender
import com.sleeppet.app.ui.theme.NightSurface
import com.sleeppet.app.ui.theme.StarCyan
import com.sleeppet.app.ui.theme.TextPrimary
import com.sleeppet.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun BreathingDialog(
    onDismiss: () -> Unit,
    onCompleted: () -> Unit
) {
    val context = LocalContext.current
    var cycle by remember { mutableIntStateOf(1) }
    var phaseText by remember { mutableStateOf("Inhalá") }
    var secondsLeft by remember { mutableIntStateOf(4) }
    var targetScale by remember { mutableStateOf(0.55f) }
    var finished by remember { mutableStateOf(false) }

    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 1200),
        label = "breath_circle"
    )

    LaunchedEffect(Unit) {
        val phases = listOf(
            Triple("Inhalá suave", 4, 1.0f),
            Triple("Sostené", 4, 1.0f),
            Triple("Exhalá despacio", 6, 0.50f)
        )
        for (c in 1..3) {
            cycle = c
            for ((label, secs, scale) in phases) {
                phaseText = label
                targetScale = scale
                pulseHaptic(context)
                for (s in secs downTo 1) {
                    secondsLeft = s
                    delay(1000L)
                }
            }
        }
        finished = true
        phaseText = "¡Bien hecho!"
        onCompleted()
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(NightSurface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "Respirar con Lumi",
                color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold
            )
            Text(
                if (finished) "Ganaste estrellas de calma" else "Ciclo $cycle de 3  •  4-4-6",
                color = TextSecondary, fontSize = 12.sp
            )

            Spacer(Modifier.height(20.dp))

            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(180.dp)) {
                    val r = (size.minDimension / 2f) * animScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                (if (finished) DreamMint else MoonLavender).copy(alpha = 0.7f),
                                StarCyan.copy(alpha = 0.15f)
                            )
                        ),
                        radius = r
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        phaseText,
                        color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold
                    )
                    if (!finished) {
                        Text(
                            "$secondsLeft s",
                            color = StarCyan, fontSize = 22.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (finished) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = DreamMint)
                ) {
                    Text("Volver con Lumi", color = Color(0xFF06231C), fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Salir", color = TextSecondary)
                }
            }
        }
    }
}

private fun pulseHaptic(context: Context) {
    runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
