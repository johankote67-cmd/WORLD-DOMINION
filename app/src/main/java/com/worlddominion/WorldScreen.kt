package com.worlddominion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.min

private val FactionPalette = listOf(
    Color(0xFFEF4444), Color(0xFF22C55E), Color(0xFFEAB308), Color(0xFFA855F7),
    Color(0xFFF97316), Color(0xFF00BCD4), Color(0xFFFF69B4), Color(0xFF8B5CF6),
    Color(0xFF84CC16), Color(0xFF06B6D4), Color(0xFFFB7185), Color(0xFFA3A3A3),
    Color(0xFF92400E), Color(0xFF14B8A6), Color(0xFF6366F1), Color(0xFFF43F5E),
    Color(0xFF65A30D), Color(0xFF0EA5E9), Color(0xFFCBD5E1)
)

@Composable
fun WorldScreen(
    playerColor: Color = Color(0xFF3B82F6),
    config: GameConfig = GameConfig(),
    onBack: () -> Unit = {}
) {
    val simulation = remember(config) {
        WorldSimulation(territoryCount = config.territoryCount, factionCount = config.factionCount)
    }
    var elapsed by remember { mutableFloatStateOf(0f) }
    var running by remember { mutableStateOf(false) }
    var selectedTerritory by remember { mutableStateOf<Int?>(null) }
    var status by remember { mutableStateOf("Selecciona uno de tus territorios y después un vecino enemigo.") }
    var aiClock by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(running) {
        while (running) {
            delay(100L)
            simulation.advance(0.1f)
            aiClock += 0.1f
            val aiInterval = when (config.difficulty.lowercase()) {
                "fácil" -> 3f
                "normal" -> 2f
                "difícil" -> 1.5f
                else -> 1f
            }
            if (aiClock >= aiInterval) {
                simulation.aiTurn(config.difficulty)
                aiClock = 0f
            }
            elapsed = simulation.elapsedSeconds
        }
    }

    val factionColors = listOf(playerColor) + FactionPalette
    val playerTerritories = simulation.territories.count { it.owner == 0 }
    val aliveFactions = simulation.territories.map { it.owner }.distinct().size

    Column(
        Modifier.fillMaxSize().background(Color(0xFF101827)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("WORLD DOMINION", color = Color.White, fontSize = 20.sp)
            Button(onClick = { running = false; onBack() }) { Text("VOLVER") }
        }
        Text(config.mode, color = Color(0xFFFFC247), fontSize = 13.sp)
        Text(
            "${config.mapLabel} · ${config.territoryCount} territorios · ${config.factionCount} facciones",
            color = Color.LightGray, fontSize = 12.sp
        )
        Text(
            "IA: ${config.difficulty} · Facciones activas: $aliveFactions · Tus territorios: $playerTerritories · %.1f s".format(elapsed),
            color = Color.LightGray, fontSize = 11.sp
        )
        Canvas(
            Modifier.weight(1f).fillMaxWidth().background(Color(0xFF172235))
                .pointerInput(running, selectedTerritory, elapsed) {
                    detectTapGestures { tap ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = min(size.width, size.height) * 0.46f
                        val tapped = simulation.territories.minByOrNull { territory ->
                            val px = center.x + territory.x * radius
                            val py = center.y + territory.y * radius
                            (tap.x - px) * (tap.x - px) + (tap.y - py) * (tap.y - py)
                        } ?: return@detectTapGestures
                        val px = center.x + tapped.x * radius
                        val py = center.y + tapped.y * radius
                        val hitRadius = (size.width * (if (config.territoryCount <= 60) 0.045f else if (config.territoryCount <= 100) 0.032f else 0.023f)).coerceAtLeast(9f)
                        val distance = (tap.x - px) * (tap.x - px) + (tap.y - py) * (tap.y - py)
                        if (distance > hitRadius * hitRadius) return@detectTapGestures

                        if (selectedTerritory == null) {
                            if (tapped.owner == 0) {
                                selectedTerritory = tapped.id
                                status = "Territorio ${tapped.id + 1} seleccionado. Elige un vecino enemigo."
                            } else status = "Primero selecciona un territorio tuyo."
                        } else {
                            val sourceId = selectedTerritory!!
                            if (tapped.id == sourceId) {
                                selectedTerritory = null
                                status = "Selección cancelada."
                            } else {
                                val result = simulation.attack(sourceId, tapped.id)
                                status = result.message
                                selectedTerritory = null
                            }
                        }
                    }
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = min(size.width, size.height) * 0.46f
            val screenPoints = simulation.territories.map { territory ->
                Offset(center.x + territory.x * radius, center.y + territory.y * radius)
            }
            simulation.territories.forEach { territory ->
                val start = screenPoints[territory.id]
                territory.neighbors.forEach { neighborId ->
                    if (neighborId > territory.id) {
                        drawLine(Color(0xFF536174).copy(alpha = 0.55f), start, screenPoints[neighborId], strokeWidth = 1f)
                    }
                }
            }
            simulation.territories.forEach { territory ->
                val point = screenPoints[territory.id]
                if (selectedTerritory == territory.id) drawCircle(Color.White, 10f, point)
                val nodeRadius = if (config.territoryCount <= 60) 6f else if (config.territoryCount <= 100) 5f else 3.5f
                drawCircle(factionColors[territory.owner], nodeRadius, point)
            }
        }
        Text(status, color = Color(0xFFFFD27A), fontSize = 12.sp)
        Text("20 colores · IA adaptativa · Ataques conectados · Sin bonificaciones ocultas", color = Color.LightGray, fontSize = 10.sp)
        Button(onClick = { running = !running }, modifier = Modifier.fillMaxWidth()) {
            Text(if (running) "PAUSAR PARTIDA" else "INICIAR PARTIDA")
        }
    }
}
