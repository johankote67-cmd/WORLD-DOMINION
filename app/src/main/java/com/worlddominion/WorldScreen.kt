package com.worlddominion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.sqrt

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

private data class MapAttackArrow(val sourceId: Int, val targetId: Int, val createdAt: Float)
private data class MovingUnitWave(
    val sourceId: Int,
    val targetId: Int,
    val createdAt: Float,
    val duration: Float,
    val dotCount: Int,
    val color: Color
)

private fun buildTerritoryCells(simulation: WorldSimulation): List<List<Offset>> {
    // Voronoi: cada territorio ocupa una región continua hasta la frontera
    // media con el territorio vecino más cercano de su misma masa terrestre.
    return simulation.territories.map { territory ->
        val land = simulation.landmasses[territory.landmassId]
        var polygon = (0 until 40).map { index ->
            val angle = index * (2.0 * Math.PI / 40.0)
            Offset(
                land.centerX + kotlin.math.cos(angle).toFloat() * land.radiusX * 1.04f,
                land.centerY + kotlin.math.sin(angle).toFloat() * land.radiusY * 1.04f
            )
        }
        val competitors = simulation.territories.filter {
            it.landmassId == territory.landmassId && it.id != territory.id
        }
        competitors.forEach { other ->
            if (polygon.isEmpty()) return@forEach
            val nx = other.x - territory.x
            val ny = other.y - territory.y
            val limit = (other.x * other.x + other.y * other.y -
                territory.x * territory.x - territory.y * territory.y) * 0.5f
            val clipped = ArrayList<Offset>(polygon.size + 2)
            var previous = polygon.last()
            var previousInside = previous.x * nx + previous.y * ny <= limit + 0.000001f
            polygon.forEach { current ->
                val currentInside = current.x * nx + current.y * ny <= limit + 0.000001f
                if (currentInside != previousInside) {
                    val dx = current.x - previous.x
                    val dy = current.y - previous.y
                    val denominator = dx * nx + dy * ny
                    if (kotlin.math.abs(denominator) > 0.000001f) {
                        val t = ((limit - previous.x * nx - previous.y * ny) / denominator)
                            .coerceIn(0f, 1f)
                        clipped += Offset(previous.x + dx * t, previous.y + dy * t)
                    }
                }
                if (currentInside) clipped += current
                previous = current
                previousInside = currentInside
            }
            polygon = clipped
        }
        polygon
    }
}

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
    val territoryCells = remember(simulation) { buildTerritoryCells(simulation) }
    var gameSummary by remember(gameGeneration) { mutableStateOf<GameSummary?>(null) }
    var elapsed by remember { mutableFloatStateOf(0f) }
    var running by remember { mutableStateOf(false) }
    var hasStarted by remember { mutableStateOf(false) }
    var pauseDialog by remember { mutableStateOf(false) }
    var exitConfirmation by remember { mutableStateOf(false) }
    var selectedTerritory by remember { mutableStateOf<Int?>(null) }
    var mapZoom by remember { mutableFloatStateOf(1f) }
    var mapPan by remember { mutableStateOf(Offset.Zero) }
    val attackArrows = remember { mutableStateListOf<MapAttackArrow>() }
    val movingWaves = remember { mutableStateListOf<MovingUnitWave>() }
    LaunchedEffect(elapsed) {
        attackArrows.removeAll { elapsed - it.createdAt > 5f }
        movingWaves.removeAll { elapsed - it.createdAt > it.duration + 0.25f }
    }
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

        Canvas(
            Modifier.weight(1f).fillMaxWidth()
                .background(Color(0xFF172235), RoundedCornerShape(9.dp))
                .clip(RoundedCornerShape(9.dp))
                .pointerInput(mapZoom) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        mapZoom = (mapZoom * zoomChange).coerceIn(1f, 8f)
                        mapPan = Offset(
                            (mapPan.x + pan.x).coerceIn(-size.width * 3f, size.width * 3f),
                            (mapPan.y + pan.y).coerceIn(-size.height * 3f, size.height * 3f)
                        )
                    }
                }
                .pointerInput(running, selectedTerritory, boatMode, boatSource, abilityMode, abilitySource, mapZoom, mapPan) {
                    detectTapGestures { tap ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = min(size.width, size.height) * 0.46f * mapZoom
                        val worldX = (tap.x - center.x - mapPan.x) / radius
                        val worldY = (tap.y - center.y - mapPan.y) / radius
                        // En una teselación Voronoi el territorio tocado es el centro más cercano.
                        val tapped = simulation.territories.minByOrNull { t ->
                            val dx = worldX - t.x
                            val dy = worldY - t.y
                            dx * dx + dy * dy
                        } ?: return@detectTapGestures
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
                            if (tapped.owner == 0) { selectedTerritory = tapped.id; status = "Territorio ${tapped.id + 1} seleccionado. Elige una región enemiga." }
                            else status = "Primero selecciona un territorio tuyo."
                        } else {
                            val source = selectedTerritory!!
                            if (tapped.id == source) { selectedTerritory = null; status = "Selección cancelada." }
                            else {
                                attackArrows.add(MapAttackArrow(source, tapped.id, elapsed))
                                while (attackArrows.size > 8) attackArrows.removeAt(0)
                                val sourceUnitsBefore = simulation.territories[source].units
                                val attackResult = simulation.attack(source, tapped.id)
                                status = attackResult.message
                                if (attackResult.success || attackResult.message.startsWith("Ataque rechazado")) {
                                    val from = simulation.territories[source]
                                    val to = simulation.territories[tapped.id]
                                    val dx = to.x - from.x
                                    val dy = to.y - from.y
                                    val distance = sqrt(dx * dx + dy * dy)
                                    movingWaves.add(
                                        MovingUnitWave(
                                            source, tapped.id, elapsed,
                                            (0.65f + distance * 0.75f).coerceIn(0.75f, 2.2f),
                                            (sourceUnitsBefore * 0.5f / 5f).toInt().coerceIn(4, 12),
                                            factionColors[0]
                                        )
                                    )
                                    while (movingWaves.size > 24) movingWaves.removeAt(0)
                                }
                                selectedTerritory = null
                            }
                        }
                    }
                }
        ) {
            val center = Offset(size.width / 2f + mapPan.x, size.height / 2f + mapPan.y)
            val radius = min(size.width, size.height) * 0.46f * mapZoom
            fun screen(point: Offset) = Offset(center.x + point.x * radius, center.y + point.y * radius)

            // Mapa territorial: polígonos Voronoi continuos, como en la referencia.
            // Cada región pertenece a una facción; los centros solo alojan sus cifras.
            territoryCells.forEachIndexed { index, polygon ->
                if (polygon.size >= 3) {
                    val territory = simulation.territories[index]
                    val cellPath = Path().apply {
                        val first = screen(polygon.first())
                        moveTo(first.x, first.y)
                        polygon.drop(1).forEach { vertex ->
                            val point = screen(vertex)
                            lineTo(point.x, point.y)
                        }
                        close()
                    }
                    val factionColor = factionColors[territory.owner]
                    drawPath(cellPath, factionColor.copy(alpha = 0.94f))
                    drawPath(
                        cellPath,
                        Color(0xFF142235),
                        style = Stroke(width = (1.15f / mapZoom).coerceIn(0.45f, 1.4f))
                    )
                    if (selectedTerritory == territory.id) {
                        drawPath(cellPath, Color.White, style = Stroke(width = (3.2f / mapZoom).coerceIn(1.2f, 3.2f)))
                    }
                }
            }

            // El contador acompaña al territorio; se oculta a escala global cuando
            // no cabría legiblemente y aparece al acercar el mapa.
            simulation.territories.forEach { territory ->
                val point = screen(Offset(territory.x, territory.y))
                if (mapZoom >= 1.65f || simulation.territories.size <= 200) {
                    drawContext.canvas.nativeCanvas.drawText(
                        territory.units.toInt().toString(),
                        point.x,
                        point.y + 4f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.WHITE
                            textSize = (7.5f + mapZoom * 1.35f).coerceIn(9f, 17f)
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                            setShadowLayer(2.5f, 0f, 1f, android.graphics.Color.BLACK)
                        }
                    )
                }
            }

            // Bolitas de tropas en movimiento desde el origen hasta el objetivo.
            movingWaves.forEach { wave ->
                val from = simulation.territories[wave.sourceId]
                val to = simulation.territories[wave.targetId]
                val startPoint = screen(Offset(from.x, from.y))
                val endPoint = screen(Offset(to.x, to.y))
                val progress = ((elapsed - wave.createdAt) / wave.duration).coerceIn(0f, 1f)
                repeat(wave.dotCount) { dot ->
                    val dotProgress = (progress - dot * 0.065f).coerceIn(0f, 1f)
                    if (progress >= dot * 0.065f) {
                        val p = Offset(
                            startPoint.x + (endPoint.x - startPoint.x) * dotProgress,
                            startPoint.y + (endPoint.y - startPoint.y) * dotProgress
                        )
                        drawCircle(Color.Black.copy(alpha = 0.55f), 4.3f, Offset(p.x + 1f, p.y + 1f))
                        drawCircle(wave.color, 3.4f, p)
                        drawCircle(Color.White, 1.15f, p)
                    }
                }
            }

            // Flechas persistentes de las últimas órdenes de ataque.
            attackArrows.forEach { arrow ->
                val from = simulation.territories[arrow.sourceId]
                val to = simulation.territories[arrow.targetId]
                val startPoint = screen(Offset(from.x, from.y))
                val endPoint = screen(Offset(to.x, to.y))
                val dx = endPoint.x - startPoint.x
                val dy = endPoint.y - startPoint.y
                val length = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                val ux = dx / length
                val uy = dy / length
                val tip = Offset(endPoint.x - ux * 8f, endPoint.y - uy * 8f)
                drawLine(Color.White, startPoint, tip, strokeWidth = 3f, alpha = 0.95f)
                val head = Path().apply {
                    moveTo(endPoint.x, endPoint.y)
                    lineTo(endPoint.x - ux * 13f - uy * 6f, endPoint.y - uy * 13f + ux * 6f)
                    lineTo(endPoint.x - ux * 13f + uy * 6f, endPoint.y - uy * 13f - ux * 6f)
                    close()
                }
                drawPath(head, Color.White)
            }

            selectedTerritory?.let { id ->
                val t = simulation.territories[id]
                drawCircle(Color.White, 7f, screen(Offset(t.x, t.y)), style = Stroke(width = 2.5f))
            }
            boatSource?.let { id ->
                val t = simulation.territories[id]
                drawCircle(Color(0xFF55D6FF), 9f, screen(Offset(t.x, t.y)), style = Stroke(width = 3f))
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
                Text(when { boatMode -> "BARCO · desembarco"; abilityMode == "airTransport" -> "AVIÓN · transporte"; abilityMode == "airStrike" -> "AVIÓN · ataque"; abilityMode == "bomb" -> "BOMBA · 45%"; abilityMode == "shield" -> "ESCUDO · 12 s"; else -> "4 habilidades activas" }, color = Color.LightGray, fontSize = 9.sp)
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
                    Text("Tiempo jugado: ${elapsed.toInt() / 60} min ${elapsed.toInt() % 60} s", color = Color.LightGray)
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
