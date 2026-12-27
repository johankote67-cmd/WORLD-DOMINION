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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.min

private val FactionPalette = listOf(
    Color(0xFF2478F5), Color(0xFFE32636), Color(0xFF32A852), Color(0xFFFFD000),
    Color(0xFF8E44AD), Color(0xFF00BCD4), Color(0xFFFF7A1A), Color(0xFFFFFFFF),
    Color(0xFF000000), Color(0xFFFF69B4), Color(0xFF795548), Color(0xFF808080),
    Color(0xFF00A86B), Color(0xFF00BFFF), Color(0xFFB22222), Color(0xFFB7D43A),
    Color(0xFFFFDAB9), Color(0xFF7FFFD4), Color(0xFF6F42C1), Color(0xFFFFD700)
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

    val factionColors = listOf(playerColor) + FactionPalette.filterNot { it == playerColor }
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
                        val hitRadius = (size.width * (if (config.territoryCount <= 200) 0.026f else if (config.territoryCount <= 500) 0.016f else 0.010f)).coerceAtLeast(5f)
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
            // Siluetas suaves de continentes: el espacio azul representa océano.
            simulation.landmasses.forEach { land ->
                val landCenter = Offset(center.x + land.centerX * radius, center.y + land.centerY * radius)
                val landSize = Size(land.radiusX * radius * 2.05f, land.radiusY * radius * 2.05f)
                drawOval(
                    color = Color(0xFF47765B).copy(alpha = 0.34f),
                    topLeft = Offset(landCenter.x - landSize.width / 2f, landCenter.y - landSize.height / 2f),
                    size = landSize
                )
                drawOval(
                    color = Color(0xFF83A987).copy(alpha = 0.48f),
                    topLeft = Offset(landCenter.x - landSize.width / 2f, landCenter.y - landSize.height / 2f),
                    size = landSize,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f)
                )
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
                val nodeRadius = if (config.territoryCount <= 200) 5f else if (config.territoryCount <= 500) 3.5f else 2.4f
                drawCircle(factionColors[territory.owner], nodeRadius, point)
            }
        }
        Text(status, color = Color(0xFFFFD27A), fontSize = 12.sp)
        Text("Continentes e islas · Océanos · Rutas navales pendientes · IA adaptativa", color = Color.LightGray, fontSize = 10.sp)
        Button(onClick = { running = !running }, modifier = Modifier.fillMaxWidth()) {
            Text(if (running) "PAUSAR PARTIDA" else "INICIAR PARTIDA")
        }
    }
}
