package com.worlddominion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.min

@Composable
fun WorldScreen(
    playerColor: Color = Color(0xFF3B82F6),
    config: GameConfig = GameConfig(),
    onBack: () -> Unit = {}
) {
    val simulation = remember(config) {
        WorldSimulation(
            territoryCount = config.territoryCount,
            factionCount = config.factionCount
        )
    }
    var elapsed by remember { mutableFloatStateOf(0f) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running) {
            delay(100L)
            simulation.advance(0.1f)
            elapsed = simulation.elapsedSeconds
        }
    }

    val factionColors = listOf(
        playerColor, Color(0xFFEF4444), Color(0xFF22C55E), Color(0xFFEAB308),
        Color(0xFFA855F7), Color(0xFFF97316), Color(0xFF00BCD4), Color(0xFFFF69B4)
    )
    val playerTerritories = simulation.territories.count { it.owner == 0 }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF101827)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("WORLD DOMINION", color = Color.White, fontSize = 20.sp)
            Button(onClick = { running = false; onBack() }) { Text("VOLVER") }
        }
        Text(config.mode, color = Color(0xFFFFC247), fontSize = 13.sp)
        Text(
            "${config.mapLabel} · ${config.territoryCount} territorios · ${config.factionCount} facciones",
            color = Color.LightGray,
            fontSize = 12.sp
        )
        Text(
            "IA: ${config.difficulty} · Tus territorios: $playerTerritories · %.1f s".format(elapsed),
            color = Color.LightGray,
            fontSize = 11.sp
        )
        Canvas(
            Modifier.weight(1f).fillMaxWidth()
                .background(Color(0xFF172235))
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = min(size.width, size.height) * 0.39f
            val points = simulation.territories.map { territory ->
                Offset(
                    center.x + territory.x * radius,
                    center.y + territory.y * radius
                )
            }
            simulation.territories.forEach { territory ->
                val start = points[territory.id]
                territory.neighbors.forEach { neighborId ->
                    if (neighborId > territory.id) {
                        drawLine(Color(0xFF536174), start, points[neighborId], strokeWidth = 1.2f)
                    }
                }
            }
            simulation.territories.forEach { territory ->
                drawCircle(
                    factionColors[territory.owner % factionColors.size],
                    if (territory.owner == 0) 6.5f else 5.5f,
                    points[territory.id]
                )
            }
        }
        Button(
            onClick = { running = !running },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (running) "PAUSAR SIMULACIÓN" else "INICIAR SIMULACIÓN")
        }
        Text(
            "El tamaño y número de facciones ya se aplican. Combate, IA por dificultad y reglas especiales de campaña siguen en desarrollo.",
            color = Color(0xFF9FB2CC),
            fontSize = 10.sp
        )
    }
}
