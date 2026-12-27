package com.worlddominion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Gold = Color(0xFFFFC247)
private val Navy = Color(0xFF050D1B)
private val BlueLine = Color(0xFF24558A)

@Composable
fun MainMenu(onPlay: () -> Unit) {
    val background = Brush.verticalGradient(
        listOf(Color(0xFF102746), Navy, Color(0xFF020711))
    )
    Column(
        modifier = Modifier.fillMaxSize().background(background)
            .verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically) {
            Text("♛  v0.1.0", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Text("WORLD", color = Color(0xFFEAF2FF), fontSize = 38.sp,
            fontWeight = FontWeight.Black, letterSpacing = 3.sp)
        Text("DOMINION", color = Gold, fontSize = 42.sp,
            fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Text("CONQUISTA  •  ESTRATEGIA  •  PODER", color = Color(0xFFB9C8DC),
            fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp,
            textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        GlobeArtwork(Modifier.fillMaxWidth().height(230.dp))
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xCC071426), RoundedCornerShape(24.dp))
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
        ) {
            Text("●", color = Color(0xFF18D99A), fontSize = 12.sp)
            Spacer(Modifier.width(8.dp))
            Text("MODO OFFLINE", color = Color(0xFFD8E5F5), fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        }
        Spacer(Modifier.height(18.dp))
        MenuButton("▶     JUGAR", true, onPlay)
        Spacer(Modifier.height(10.dp))
        MenuButton("⚙     CONFIGURACIÓN", false) { }
        Spacer(Modifier.height(10.dp))
        MenuButton("▥     ESTADÍSTICAS", false) { }
        Spacer(Modifier.height(10.dp))
        MenuButton("?     AYUDA", false) { }
        Spacer(Modifier.height(18.dp))
        Text("UN MUNDO, UN SOLO LÍDER.", color = Color(0xFFB9C8DC),
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Text("Estrategia • Expansión • Dominio", color = Color(0xFF71849D), fontSize = 11.sp)
    }
}

@Composable
private fun MenuButton(label: String, primary: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (primary) Color(0xFF9A650C) else Color(0xFF0A1A30),
            contentColor = if (primary) Color.White else Color(0xFFE0EAF8)
        ),
        border = androidx.compose.foundation.BorderStroke(
            if (primary) 2.dp else 1.dp, if (primary) Gold else BlueLine
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = if (primary) 7.dp else 1.dp)
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}

@Composable
private fun GlobeArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val radius = size.minDimension * 0.43f
        val center = Offset(size.width * 0.58f, size.height * 0.51f)
        drawCircle(Brush.radialGradient(
            listOf(Color(0xFF174B83), Color(0xFF071B36), Color(0xFF020914)),
            center, radius * 1.2f
        ), radius * 1.12f, center)
        drawCircle(Color(0xFF4D9BFF), radius * 1.12f, center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
        val colors = listOf(Color(0xFF2478F5), Color(0xFFE64747),
            Color(0xFF6ACB48), Color(0xFFFFC533), Color(0xFFB04DE0), Color(0xFF18C7D8))
        val patches = listOf(
            Offset(-0.42f, -0.24f), Offset(0.28f, -0.34f), Offset(0.55f, 0.02f),
            Offset(-0.16f, 0.38f), Offset(0.12f, 0.12f), Offset(0.57f, 0.48f)
        )
        patches.forEachIndexed { index, p ->
            val c = Offset(center.x + p.x * radius, center.y + p.y * radius)
            drawCircle(colors[index], radius * 0.20f, c)
            drawCircle(Color.White.copy(alpha = 0.20f), radius * 0.20f, c,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()))
        }
        for (i in 0..5) {
            val y = center.y - radius * 0.72f + i * radius * 0.29f
            drawLine(Color(0xFF70B5FF).copy(alpha = 0.18f),
                Offset(center.x - radius * 0.93f, y), Offset(center.x + radius * 0.93f, y),
                strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}
