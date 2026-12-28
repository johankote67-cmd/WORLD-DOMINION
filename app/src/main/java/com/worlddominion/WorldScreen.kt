package com.worlddominion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
fun WorldScreen(playerColor: Color = Color(0xFF3B82F6), config: GameConfig = GameConfig(), onBack: () -> Unit = {}) {
    val simulation = remember(config) { WorldSimulation(territoryCount = config.territoryCount, factionCount = config.factionCount) }
    var elapsed by remember { mutableFloatStateOf(0f) }
    var running by remember { mutableStateOf(false) }
    var selectedTerritory by remember { mutableStateOf<Int?>(null) }
    var boatMode by remember { mutableStateOf(false) }
    var boatSource by remember { mutableStateOf<Int?>(null) }
    var lastBoatUse by remember { mutableFloatStateOf(-120f) }
    var status by remember { mutableStateOf("Selecciona uno de tus territorios y después un vecino enemigo.") }
    var aiClock by remember { mutableFloatStateOf(0f) }
    val boatCooldown = (120f - (elapsed - lastBoatUse)).coerceAtLeast(0f)
    val boatReady = boatCooldown <= 0f

    LaunchedEffect(running) {
        while (running) {
            delay(100L); simulation.advance(0.1f); aiClock += 0.1f
            val aiInterval = when (config.difficulty.lowercase()) { "fácil" -> 3f; "normal" -> 2f; "difícil" -> 1.5f; else -> 1f }
            if (aiClock >= aiInterval) { simulation.aiTurn(config.difficulty); aiClock = 0f }
            elapsed = simulation.elapsedSeconds
        }
    }
    val factionColors = listOf(playerColor) + FactionPalette.filterNot { it == playerColor }
    val playerTerritories = simulation.territories.count { it.owner == 0 }
    val aliveFactions = simulation.territories.map { it.owner }.distinct().size

    Column(Modifier.fillMaxSize().background(Color(0xFF101827)).padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("WORLD DOMINION", color = Color.White, fontSize = 18.sp)
            Button(onClick = { running = false; onBack() }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)) { Text("VOLVER", fontSize = 11.sp) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(config.mode, color = Color(0xFFFFC247), fontSize = 11.sp)
            Text("\${config.mapLabel} · \${config.territoryCount} territorios", color = Color.LightGray, fontSize = 10.sp)
        }
        Text("IA \${config.difficulty} · Facciones: $aliveFactions · Tus territorios: $playerTerritories · %.0f s".format(elapsed), color = Color.LightGray, fontSize = 10.sp)

        Canvas(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF172235), RoundedCornerShape(9.dp))
            .pointerInput(running, selectedTerritory, boatMode, boatSource, elapsed) {
                detectTapGestures { tap ->
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = min(size.width, size.height) * 0.46f
                    val tapped = simulation.territories.minByOrNull { t ->
                        val x = center.x + t.x * radius; val y = center.y + t.y * radius
                        (tap.x - x) * (tap.x - x) + (tap.y - y) * (tap.y - y)
                    } ?: return@detectTapGestures
                    val px = center.x + tapped.x * radius; val py = center.y + tapped.y * radius
                    val hitRadius = (size.width * (if (config.territoryCount <= 200) 0.026f else if (config.territoryCount <= 500) 0.016f else 0.010f)).coerceAtLeast(5f)
                    val distance = (tap.x - px) * (tap.x - px) + (tap.y - py) * (tap.y - py)
                    if (distance > hitRadius * hitRadius) return@detectTapGestures
                    if (boatMode) {
                        if (boatSource == null) {
                            if (tapped.owner == 0) { boatSource = tapped.id; status = "Salida: territorio \${tapped.id + 1}. Marca el territorio al otro lado del agua." }
                            else status = "El barco debe salir de un territorio tuyo."
                        } else {
                            val result = simulation.navalAttack(boatSource!!, tapped.id)
                            status = result.message
                            if (result.success) lastBoatUse = elapsed
                            boatMode = false; boatSource = null
                        }
                    } else if (selectedTerritory == null) {
                        if (tapped.owner == 0) { selectedTerritory = tapped.id; status = "Territorio \${tapped.id + 1} seleccionado. Elige un vecino enemigo." }
                        else status = "Primero selecciona un territorio tuyo."
                    } else {
                        val source = selectedTerritory!!
                        if (tapped.id == source) { selectedTerritory = null; status = "Selección cancelada." }
                        else { status = simulation.attack(source, tapped.id).message; selectedTerritory = null }
                    }
                }
            }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = min(size.width, size.height) * 0.46f
            val points = simulation.territories.map { Offset(center.x + it.x * radius, center.y + it.y * radius) }
            simulation.landmasses.forEach { land ->
                val c = Offset(center.x + land.centerX * radius, center.y + land.centerY * radius)
                val s = Size(land.radiusX * radius * 2.05f, land.radiusY * radius * 2.05f)
                drawOval(Color(0xFF47765B).copy(alpha = 0.34f), Offset(c.x - s.width / 2f, c.y - s.height / 2f), s)
                drawOval(Color(0xFF83A987).copy(alpha = 0.48f), Offset(c.x - s.width / 2f, c.y - s.height / 2f), s, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f))
            }
            simulation.territories.forEach { t -> t.neighbors.forEach { n -> if (n > t.id) drawLine(Color(0xFF536174).copy(alpha = 0.55f), points[t.id], points[n], strokeWidth = 1f) } }
            simulation.territories.forEach { t ->
                if (selectedTerritory == t.id || boatSource == t.id) drawCircle(Color.White, 9f, points[t.id])
                drawCircle(factionColors[t.owner], if (config.territoryCount <= 200) 5f else if (config.territoryCount <= 500) 3.5f else 2.4f, points[t.id])
            }
        }

        Text(status, color = Color(0xFFFFD27A), fontSize = 10.sp, maxLines = 2)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(54.dp).background(if (boatMode) Color(0xFF315C85) else Color(0xFF1D2A3D), RoundedCornerShape(8.dp))
                .border(1.dp, if (boatReady) Color(0xFFFFC247) else Color(0xFF526174), RoundedCornerShape(8.dp))
                .clickable(enabled = boatReady || boatMode) {
                    if (boatMode) { boatMode = false; boatSource = null; status = "Habilidad naval cancelada." }
                    else { boatMode = true; boatSource = null; selectedTerritory = null; status = "Habilidad naval: marca tu territorio de salida." }
                }, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("🚢", fontSize = 20.sp)
                    Text(if (boatReady) "LISTO" else "\${boatCooldown.toInt() / 60}:\${(boatCooldown.toInt() % 60).toString().padStart(2, '0')}", color = if (boatReady) Color(0xFFFFD27A) else Color.LightGray, fontSize = 9.sp)
                }
            }
            repeat(3) { Box(Modifier.size(54.dp).background(Color(0xFF182334), RoundedCornerShape(8.dp)).border(1.dp, Color(0xFF34445A), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { Text("＋", color = Color(0xFF65758A), fontSize = 19.sp) } }
            Column(Modifier.weight(1f)) {
                Text("HABILIDADES", color = Color.White, fontSize = 10.sp)
                Text(if (boatMode) "BARCO · elige salida y destino" else "BARCO · recarga 2:00", color = Color.LightGray, fontSize = 9.sp)
            }
        }
        Button(onClick = { running = !running }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 7.dp)) { Text(if (running) "PAUSAR PARTIDA" else "INICIAR PARTIDA", fontSize = 12.sp) }
    }
}
