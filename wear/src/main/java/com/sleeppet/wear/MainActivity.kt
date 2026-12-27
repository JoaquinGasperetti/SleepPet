package com.sleeppet.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var state by remember { mutableStateOf(WearLumiStore.load(this)) }
                WearLumiScreen(
                    state = state,
                    onRefresh = { state = WearLumiStore.load(this) }
                )
            }
        }
    }
}

@Composable
private fun WearLumiScreen(
    state: WearLumiState,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1120))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = state.moodEmoji, fontSize = 36.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Lumi · ${state.moodDisplay}",
                color = Color(0xFFF8FAFC),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (state.score > 0) "${state.score} pts · ${state.sleepLabel}" else "Esperando datos",
                color = Color(0xFF67E8F9),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Racha ${state.streakDays}d",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp
            )
            Spacer(Modifier.height(8.dp))
            Chip(
                onClick = onRefresh,
                label = { Text("Actualizar", fontSize = 11.sp) },
                colors = ChipDefaults.primaryChipColors(backgroundColor = Color(0xFF312E81))
            )
        }
    }
}
