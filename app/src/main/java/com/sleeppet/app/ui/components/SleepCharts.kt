package com.sleeppet.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleeppet.app.data.SleepRecordUi
import com.sleeppet.app.data.SleepStageKind
import com.sleeppet.app.ui.theme.AmberYawn
import com.sleeppet.app.ui.theme.CoralTired
import com.sleeppet.app.ui.theme.DreamMint
import com.sleeppet.app.ui.theme.MoonLavender
import com.sleeppet.app.ui.theme.NightSurfaceElevated
import com.sleeppet.app.ui.theme.StarCyan
import com.sleeppet.app.ui.theme.TextPrimary
import com.sleeppet.app.ui.theme.TextSecondary
import java.time.format.TextStyle
import java.util.Locale

fun stageColor(kind: SleepStageKind): Color = when (kind) {
    SleepStageKind.AWAKE -> CoralTired
    SleepStageKind.LIGHT, SleepStageKind.SLEEPING -> StarCyan
    SleepStageKind.DEEP -> Color(0xFF6366F1)
    SleepStageKind.REM -> MoonLavender
    SleepStageKind.UNKNOWN -> TextSecondary
}

@Composable
fun SleepStageTimeline(
    record: SleepRecordUi,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (record.stages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(StarCyan.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Sesión total sin desglose de fases",
                    color = TextPrimary,
                    fontSize = 11.sp
                )
            }
        } else {
            val totalMins = record.stages.sumOf { it.durationMinutes }.coerceAtLeast(1L)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NightSurfaceElevated)
            ) {
                var x = 0f
                record.stages.forEach { block ->
                    val frac = block.durationMinutes.toFloat() / totalMins.toFloat()
                    val bw = (size.width * frac).coerceAtLeast(2f)
                    drawRect(
                        color = stageColor(block.kind),
                        topLeft = Offset(x, 0f),
                        size = Size(bw, size.height)
                    )
                    x += bw
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendChip("Despierto", "${record.awakeMinutes}m", stageColor(SleepStageKind.AWAKE))
                LegendChip("Ligero", "${record.lightMinutes}m", stageColor(SleepStageKind.LIGHT))
                LegendChip("Profundo", "${record.deepMinutes}m", stageColor(SleepStageKind.DEEP))
                LegendChip("REM", "${record.remMinutes}m", stageColor(SleepStageKind.REM))
            }
        }
    }
}

@Composable
private fun LegendChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, color = TextSecondary, fontSize = 11.sp)
        }
        Text(value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun WeeklySleepBarChart(
    sessions: List<SleepRecordUi>,
    targetHours: Float,
    modifier: Modifier = Modifier
) {
    val week = sessions.take(7).reversed()
    val maxHours = maxOf(targetHours + 1.5f, (week.maxOfOrNull { it.totalMinutes } ?: 480L) / 60f + 0.5f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val targetY = size.height * (1f - (targetHours / maxHours).coerceIn(0f, 1f))
            // Línea de objetivo
            drawLine(
                color = DreamMint.copy(alpha = 0.5f),
                start = Offset(0f, targetY),
                end = Offset(size.width, targetY),
                strokeWidth = 3f
            )

            if (week.isEmpty()) return@Canvas
            val slot = size.width / week.size
            val barWidth = slot * 0.55f

            week.forEachIndexed { idx, rec ->
                val hrs = rec.totalMinutes / 60f
                val frac = (hrs / maxHours).coerceIn(0.05f, 1f)
                val barH = size.height * frac
                val barColor = when {
                    hrs >= targetHours -> DreamMint
                    hrs >= targetHours - 1.2f -> MoonLavender
                    hrs >= 5.5f -> AmberYawn
                    else -> CoralTired
                }
                val x = idx * slot + (slot - barWidth) / 2f
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            week.forEach { rec ->
                val day = rec.date.dayOfWeek
                    .getDisplayName(TextStyle.SHORT, Locale("es", "AR"))
                    .take(3)
                    .replaceFirstChar { it.uppercase() }
                Text(
                    text = day,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}
