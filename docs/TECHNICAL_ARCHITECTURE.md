# Arquitectura técnica — Android nativo

## Decisión tecnológica
La aplicación objetivo es Android nativo con Kotlin y Jetpack Compose. La simulación está separada de la interfaz y la primera versión funciona offline.

## Módulos actuales

### Simulación (WorldSimulation.kt)
Mantiene territorios, posiciones normalizadas, propietario, unidades y vecinos. Administra producción, ataques, resolución de batallas, turnos de IA y memoria de amenazas durante la partida.

### Renderizado (WorldScreen.kt)
Utiliza Compose Canvas para dibujar conexiones y territorios. La paleta admite el color seleccionado por el jugador y 19 colores distintos para las facciones rivales. La escala visual de nodos cambia según el tamaño del mapa.

### Configuración (GameConfig.kt / GameSetupScreen.kt)
Configura modo, tamaño de mapa, cantidad de rivales y dificultad. El límite actual es 20 facciones totales: 1 jugador y hasta 19 IA.

### Generación del mundo
Genera siete masas terrestres deterministas de tamaños distintos. Distribuye territorios dentro de cada continente/isla y conecta vecinos cercanos únicamente dentro de la misma masa. El océano bloquea ataques terrestres entre masas; el transporte naval aún no está implementado.

### Inteligencia artificial
Cada facción evalúa objetivos vecinos usando fuerza relativa, defensa, exposición y presión sobre el jugador. Conserva memoria de ataques recibidos durante la partida y ajusta su agresividad. Es IA adaptativa basada en reglas; no es un modelo de aprendizaje automático ni conserva aprendizaje entre partidas.

## Equidad y reglas
Jugador e IA comparten producción y resolución de combate. No existen bonificaciones ocultas para la IA. Las diferencias de dificultad afectan prudencia y frecuencia de decisión.

## Rendimiento y escalado
Los tamaños seleccionables actuales son 200, 500 y 1,000 territorios. El objetivo de 20,000 territorios no está validado. Riesgos pendientes: recomposición de Canvas, búsqueda de vecinos, coste de turnos de IA y densidad visual.

Plan de pruebas:
1. Compilación y jugabilidad con 200/500/1,000 territorios.
2. Pruebas con 20 facciones simultáneas.
3. Medir latencia, memoria y fluidez con 500 y 2,000 territorios.
4. Evaluar 20,000 territorios solo después de optimización y pruebas en dispositivos reales.

## Estado
Hay una primera implementación de generación de mapa, producción, combate, captura y turnos de IA. La economía, tienda, habilidades, campaña completa, guardado y aprendizaje entre partidas siguen pendientes.
