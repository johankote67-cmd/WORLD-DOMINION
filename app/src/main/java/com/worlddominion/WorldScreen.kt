package com.worlddominion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

@Composable
private fun AbilitySlot(icon: String, timer: String, active: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(54.dp).background(if (active) Color(0xFF315C85) else Color(0xFF1D2A3D), RoundedCornerShape(8.dp))
        .border(1.dp, if (enabled) Color(0xFFFFC247) else Color(0xFF526174), RoundedCornerShape(8.dp))
        .clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(icon, fontSize = 20.sp)
            Text(timer, color = if (timer == "LISTO") Color(0xFFFFD27A) else Color.LightGray, fontSize = 9.sp)
        }
    }
}

private val FactionPalette = listOf(
    Color(0xFF2478F5), Color(0xFFE32636), Color(0xFF32A852), Color(0xFFFFD000),
    Color(0xFF8E44AD), Color(0xFF00BCD4), Color(0xFFFF7A1A), Color(0xFFFFFFFF),
    Color(0xFF000000), Color(0xFFFF69B4), Color(0xFF795548), Color(0xFF808080),
    Color(0xFF00A86B), Color(0xFF00BFFF), Color(0xFFB22222), Color(0xFFB7D43A),
    Color(0xFFFFDAB9), Color(0xFF7FFFD4), Color(0xFF6F42C1), Color(0xFFFFD700)
)

private data class GameSummary(
    val victory: Boolean,
    val durationSeconds: Int,
    val territoriesOwned: Int,
    val totalTerritories: Int,
    val remainingTroops: Int,
    val factionsRemaining: Int,
    val factionsEliminated: Int
)

@Composable
fun WorldScreen(playerColor: Color = Color(0xFF3B82F6), config: GameConfig = GameConfig(), onBack: () -> Unit = {}) {
    var gameGeneration by remember { mutableIntStateOf(0) }
    val simulation = remember(config, gameGeneration) { WorldSimulation(territoryCount = config.territoryCount, factionCount = config.factionCount) }
    var gameSummary by remember(gameGeneration) { mutableStateOf<GameSummary?>(null) }
    var elapsed by remember { mutableFloatStateOf(0f) }
    var running by remember { mutableStateOf(false) }
    var hasStarted by remember { mutableStateOf(false) }
    var pauseDialog by remember { mutableStateOf(false) }
    var exitConfirmation by remember { mutableStateOf(false) }
    var selectedTerritory by remember { mutableStateOf<Int?>(null) }
    var boatMode by remember { mutableStateOf(false) }
    var boatSource by remember { mutableStateOf<Int?>(null) }
    var abilityMode by remember { mutableStateOf("") }
    var abilitySource by remember { mutableStateOf<Int?>(null) }
    var lastAirUse by remember { mutableFloatStateOf(-150f) }
    var lastBombUse by remember { mutableFloatStateOf(-210f) }
    var lastShieldUse by remember { mutableFloatStateOf(-180f) }
    var lastBoatUse by remember { mutableFloatStateOf(-120f) }
    var status by remember { mutableStateOf("Selecciona uno de tus territorios y después un vecino enemigo.") }
    var aiClock by remember { mutableFloatStateOf(0f) }
    val boatCooldown = (120f - (elapsed - lastBoatUse)).coerceAtLeast(0f)
    val boatReady = boatCooldown <= 0f
    val airCooldown = (150f - (elapsed - lastAirUse)).coerceAtLeast(0f)
    val bombCooldown = (210f - (elapsed - lastBombUse)).coerceAtLeast(0f)
    val shieldCooldown = (180f - (elapsed - lastShieldUse)).coerceAtLeast(0f)

    LaunchedEffect(running) {
        while (running) {
            delay(100L); simulation.advance(0.1f); aiClock += 0.1f
            val aiInterval = when (config.difficulty.lowercase()) { "fácil" -> 3f; "normal" -> 2f; "difícil" -> 1.5f; else -> 1f }
            if (aiClock >= aiInterval) { simulation.aiTurn(config.difficulty); aiClock = 0f }
            elapsed = simulation.elapsedSeconds
            val owned = simulation.territories.filter { it.owner == 0 }
            if (owned.isEmpty() || owned.size == simulation.territories.size) {
                val remainingFactions = simulation.territories.map { it.owner }.distinct().size
                gameSummary = GameSummary(
                    victory = owned.size == simulation.territories.size,
                    durationSeconds = simulation.elapsedSeconds.toInt(),
                    territoriesOwned = owned.size,
                    totalTerritories = simulation.territories.size,
                    remainingTroops = owned.sumOf { it.units.toInt() },
                    factionsRemaining = remainingFactions,
                    factionsEliminated = config.factionCount - remainingFactions
                )
                running = false
            }
        }
    }
    val factionColors = listOf(playerColor) + FactionPalette.filterNot { it == playerColor }
    val playerTerritories = simulation.territories.count { it.owner == 0 }
    val aliveFactions = simulation.territories.map { it.owner }.distinct().size

    Column(Modifier.fillMaxSize().background(Color(0xFF101827)).padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("WORLD DOMINION", color = Color.White, fontSize = 18.sp)
            Button(onClick = { running = false; pauseDialog = true }, enabled = hasStarted && gameSummary == null, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)) { Text("Ⅱ  PAUSA", fontSize = 11.sp) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(config.mode, color = Color(0xFFFFC247), fontSize = 11.sp)
            Text("${config.mapLabel} · ${config.territoryCount} territorios", color = Color.LightGray, fontSize = 10.sp)
        }
        Text("IA ${config.difficulty} · Facciones: $aliveFactions · Tus territorios: $playerTerritories · %.0f s".format(elapsed), color = Color.LightGray, fontSize = 10.sp)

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
                            if (tapped.owner == 0) { boatSource = tapped.id; status = "Salida: territorio ${tapped.id + 1}. Marca el territorio al otro lado del agua." }
                            else status = "El barco debe salir de un territorio tuyo."
                        } else {
                            val result = simulation.navalAttack(boatSource!!, tapped.id)
                            status = result.message
                            if (result.success) lastBoatUse = elapsed
                            boatMode = false; boatSource = null
                        }
                    } else if (abilityMode.isNotEmpty()) {
                        val result = when (abilityMode) {
                            "airStrike" -> simulation.airStrike(tapped.id)
                            "airTransport" -> {
                                if (abilitySource == null) {
                                    if (tapped.owner == 0) { abilitySource = tapped.id; status = "Origen aéreo seleccionado. Elige otro territorio tuyo."; null }
                                    else { status = "El transporte debe salir de un territorio tuyo."; null }
                                } else simulation.airTransport(abilitySource!!, tapped.id)
                            }
                            "bomb" -> simulation.bombard(tapped.id)
                            "shield" -> simulation.activateShield(tapped.id)
                            else -> null
                        }
                        if (result != null) {
                            status = result.message
                            if (result.success) when (abilityMode) {
                                "airStrike", "airTransport" -> lastAirUse = elapsed
                                "bomb" -> lastBombUse = elapsed
                                "shield" -> lastShieldUse = elapsed
                            }
                            abilityMode = ""; abilitySource = null
                        }
                    } else if (selectedTerritory == null) {
                        if (tapped.owner == 0) { selectedTerritory = tapped.id; status = "Territorio ${tapped.id + 1} seleccionado. Elige un vecino enemigo." }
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
                    Text(if (boatReady) "LISTO" else "${boatCooldown.toInt() / 60}:${(boatCooldown.toInt() % 60).toString().padStart(2, '0')}", color = if (boatReady) Color(0xFFFFD27A) else Color.LightGray, fontSize = 9.sp)
                }
            }
            AbilitySlot("✈️", if (airCooldown <= 0f) "LISTO" else "${airCooldown.toInt() / 60}:${(airCooldown.toInt() % 60).toString().padStart(2, '0')}", abilityMode.startsWith("air"), airCooldown <= 0f || abilityMode.startsWith("air")) {
                if (abilityMode == "airStrike") { abilityMode = "airTransport"; abilitySource = null; status = "AVIÓN · TRANSPORTE: elige origen y destino propios." }
                else if (abilityMode == "airTransport") { abilityMode = ""; abilitySource = null; status = "Modo avión cancelado." }
                else if (airCooldown <= 0f) { abilityMode = "airStrike"; boatMode = false; selectedTerritory = null; status = "AVIÓN · ATAQUE: selecciona un enemigo. Toca el avión otra vez para transporte." }
            }
            AbilitySlot("💣", if (bombCooldown <= 0f) "LISTO" else "${bombCooldown.toInt() / 60}:${(bombCooldown.toInt() % 60).toString().padStart(2, '0')}", abilityMode == "bomb", bombCooldown <= 0f || abilityMode == "bomb") {
                abilityMode = if (abilityMode == "bomb") "" else "bomb"; abilitySource = null; boatMode = false; selectedTerritory = null
                status = if (abilityMode == "bomb") "BOMBA · selecciona un territorio enemigo." else "Bomba cancelada."
            }
            AbilitySlot("🛡️", if (shieldCooldown <= 0f) "LISTO" else "${shieldCooldown.toInt() / 60}:${(shieldCooldown.toInt() % 60).toString().padStart(2, '0')}", abilityMode == "shield", shieldCooldown <= 0f || abilityMode == "shield") {
                abilityMode = if (abilityMode == "shield") "" else "shield"; abilitySource = null; boatMode = false; selectedTerritory = null
                status = if (abilityMode == "shield") "ESCUDO · selecciona un territorio propio." else "Escudo cancelado."
            }
            Column(Modifier.weight(1f)) {
                Text("HABILIDADES", color = Color.White, fontSize = 10.sp)
                Text(when { boatMode -> "BARCO · desembarco"; abilityMode == "airTransport" -> "AVIÓN · transporte"; abilityMode == "airStrike" -> "AVIÓN · ataque"; abilityMode == "bomb" -> "BOMBA · 45%"; abilityMode == "shield" -> "ESCUDO · 15 s"; else -> "4 habilidades activas" }, color = Color.LightGray, fontSize = 9.sp)
            }
        }
        Button(
            onClick = {
                running = !running
                if (running) hasStarted = true
            },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 7.dp)
        ) {
            Text(
                when { running -> "PAUSAR PARTIDA"; hasStarted -> "CONTINUAR PARTIDA"; else -> "INICIAR PARTIDA" },
                fontSize = 12.sp
            )
        }
    }

    if (pauseDialog && gameSummary == null) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("PARTIDA EN PAUSA", color = Color(0xFFFFD27A)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("La simulación y los tiempos de recarga están detenidos.", color = Color.White)
                    Text("Tiempo jugado: \${elapsed.toInt() / 60} min \${elapsed.toInt() % 60} s", color = Color.LightGray)
                }
            },
            confirmButton = { TextButton(onClick = { pauseDialog = false; running = true }) { Text("CONTINUAR") } },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        pauseDialog = false; running = false; hasStarted = false
                        elapsed = 0f; aiClock = 0f; selectedTerritory = null
                        boatMode = false; boatSource = null; abilityMode = ""; abilitySource = null
                        lastAirUse = -150f; lastBombUse = -210f; lastShieldUse = -180f; lastBoatUse = -120f
                        status = "Nueva partida. Selecciona uno de tus territorios."
                        gameGeneration++
                    }) { Text("REINICIAR") }
                    TextButton(onClick = { exitConfirmation = true }) { Text("SALIR") }
                }
            }
        )
    }

    if (exitConfirmation && pauseDialog) {
        AlertDialog(
            onDismissRequest = { exitConfirmation = false },
            title = { Text("¿Salir de la partida?") },
            text = { Text("Perderás el progreso de esta partida. Esta acción no se puede deshacer.") },
            confirmButton = { TextButton(onClick = { exitConfirmation = false; pauseDialog = false; running = false; onBack() }) { Text("SÍ, SALIR") } },
            dismissButton = { TextButton(onClick = { exitConfirmation = false }) { Text("CANCELAR") } }
        )
    }
    gameSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { },
            title = {
                Text(
                    if (summary.victory) "¡VICTORIA!" else "DERROTA",
                    color = if (summary.victory) Color(0xFFFFD27A) else Color(0xFFE57373)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (summary.victory) "Has conquistado todos los territorios." else "Has perdido todos tus territorios.")
                    Text("Duración: ${summary.durationSeconds / 60} min ${summary.durationSeconds % 60} s")
                    Text("Territorios: ${summary.territoriesOwned} / ${summary.totalTerritories}")
                    Text("Tropas restantes: ${summary.remainingTroops}")
                    Text("Facciones activas: ${summary.factionsRemaining}")
                    Text("Facciones eliminadas: ${summary.factionsEliminated}")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    gameSummary = null
                    pauseDialog = false
                    exitConfirmation = false
                    running = false
                    hasStarted = false
                    elapsed = 0f
                    aiClock = 0f
                    selectedTerritory = null
                    boatMode = false
                    boatSource = null
                    abilityMode = ""
                    abilitySource = null
                    lastAirUse = -150f
                    lastBombUse = -210f
                    lastShieldUse = -180f
                    lastBoatUse = -120f
                    status = "Nueva partida. Selecciona uno de tus territorios."
                    gameGeneration++
                }) { Text("REINICIAR") }
            },
            dismissButton = {
                TextButton(onClick = onBack) { Text("VOLVER AL MENÚ") }
            }
        )
    }
}
