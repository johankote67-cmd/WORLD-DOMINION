package com.worlddominion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SetupGold = Color(0xFFFFC247)
private val SetupBg = Color(0xFF050D1B)
private val SetupPanel = Color(0xFF0B1B30)
private val SetupMuted = Color(0xFF9FB2CC)

private data class MatchMode(val title: String, val subtitle: String, val icon: String)

@Composable
fun GameSetupScreen(
    playerColor: Color,
    onBack: () -> Unit,
    onStart: (GameConfig) -> Unit
) {
    val modes = listOf(
        MatchMode("CONQUISTA INDIVIDUAL", "Enfréntate a las facciones controladas por la IA.", "♟"),
        MatchMode("BATALLA PERSONALIZADA", "Ajusta el enfrentamiento y crea tus propias reglas.", "⚔"),
        MatchMode("CAMPAÑA", "Avanza por una serie de escenarios y objetivos.", "♛")
    )
    var selectedMode by remember { mutableStateOf(modes[0].title) }
    var mapSize by remember { mutableStateOf("Mediano · 500") }
    var opponents by remember { mutableStateOf("5") }
    var difficulty by remember { mutableStateOf("Experta") }
    val territoryCount = when (mapSize) { "Pequeño · 200" -> 200; "Grande · 1000" -> 1000; else -> 500 }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF102746), SetupBg, Color(0xFF020711))))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("WORLD DOMINION", color = SetupGold, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                Text("PREPARACIÓN DE PARTIDA", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = SetupPanel)) {
                Text("← MENÚ", color = Color.White)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = SetupPanel), border = BorderStroke(1.dp, SetupGold.copy(alpha = 0.65f))) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("TU FACCIÓN", color = SetupMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Comandante · Color seleccionado", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(Modifier.size(34.dp).background(playerColor, RoundedCornerShape(9.dp))
                    .then(Modifier.padding(2.dp).background(playerColor, RoundedCornerShape(7.dp))))
            }
        }

        SectionTitle("1. ELIGE EL MODO DE JUEGO")
        modes.forEach { mode ->
            val selected = selectedMode == mode.title
            Card(
                modifier = Modifier.fillMaxWidth().clickable { selectedMode = mode.title },
                colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFF263B54) else SetupPanel),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) SetupGold else Color(0xFF294563)),
                shape = RoundedCornerShape(13.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(mode.icon, color = SetupGold, fontSize = 28.sp)
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(mode.title, color = if (selected) SetupGold else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(mode.subtitle, color = SetupMuted, fontSize = 11.sp)
                    }
                    Text(if (selected) "✓" else "○", color = SetupGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        SectionTitle("2. CONFIGURA EL MUNDO")
        Card(colors = CardDefaults.cardColors(containerColor = SetupPanel), border = BorderStroke(1.dp, Color(0xFF294563))) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tamaño del mundo", color = Color.White, fontWeight = FontWeight.SemiBold)
                ChoiceRow(listOf("Pequeño · 200", "Mediano · 500", "Grande · 1000"), mapSize) { mapSize = it }
                Text("Facciones rivales · hasta 19 IA", color = Color.White, fontWeight = FontWeight.SemiBold)
                ChoiceRow(listOf("2", "3", "5", "7", "11", "15", "19"), opponents) { opponents = it }
                Text("Dificultad de la IA", color = Color.White, fontWeight = FontWeight.SemiBold)
                ChoiceRow(listOf("Fácil", "Normal", "Difícil", "Experta"), difficulty) { difficulty = it }
            }
        }

        SectionTitle("3. RESUMEN DE LA CONQUISTA")
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111F31)), border = BorderStroke(1.dp, SetupGold.copy(alpha = 0.45f))) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SummaryLine("Modo", selectedMode)
                SummaryLine("Mapa", mapSize)
                SummaryLine("Rivales controlados por IA", opponents)
                SummaryLine("Facciones totales", (opponents.toInt() + 1).toString() + " / 20")
                SummaryLine("Dificultad", difficulty)
                SummaryLine("Territorios", territoryCount.toString())
                Text("La partida admite hasta 20 facciones: tú y hasta 19 rivales IA. La IA adapta sus decisiones a la presión recibida. Campaña y personalizado aún comparten reglas básicas.", color = SetupMuted, fontSize = 10.sp)
            }
        }

        Button(
            onClick = { onStart(GameConfig(selectedMode, territoryCount, opponents.toInt(), difficulty)) },
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9A650C), contentColor = Color.White),
            border = BorderStroke(2.dp, SetupGold)
        ) {
            Text("▶   INICIAR CONQUISTA", fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        }
        Text("Puedes volver al menú antes de iniciar.", color = SetupMuted, fontSize = 10.sp,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, color = SetupGold, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
}

@Composable
private fun ChoiceRow(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            val active = option == selected
            Box(
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 38.dp)
                    .background(if (active) Color(0xFF80530D) else Color(0xFF132943), RoundedCornerShape(8.dp))
                    .border(1.dp, if (active) SetupGold else Color(0xFF294563), RoundedCornerShape(8.dp))
                    .clickable { onSelect(option) }.padding(horizontal = 4.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(option, color = Color.White, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = SetupMuted, fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
