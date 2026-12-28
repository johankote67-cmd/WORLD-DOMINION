# Arquitectura técnica — WORLD DOMINION

## Plataforma

Aplicación Android nativa desarrollada en Kotlin. Jetpack Compose gestiona la interfaz y Canvas representa el mapa. La partida principal está diseñada para funcionar offline.

## Componentes

### Simulación — WorldSimulation.kt

Mantiene masas terrestres, territorios, propietarios, unidades, conexiones, producción, combates, habilidades y estado de IA. La generación actual distribuye territorios en siete masas terrestres y crea conexiones entre vecinos de la misma masa.

### Interfaz — WorldScreen.kt

Dibuja el mapa mediante Compose Canvas, presenta controles de selección y ataque, administra modos de habilidad y muestra pausa y resumen de partida.

### Configuración — GameConfig.kt y GameSetupScreen.kt

Gestiona modo, cantidad de territorios, rivales y dificultad. La simulación acepta entre 2 y 20 facciones totales.

### IA

La IA usa evaluación heurística de objetivos, reservas, perfiles deterministas, memoria temporal de amenazas, apoyo aéreo y capacidad de invasión naval. No usa machine learning ni guarda aprendizaje entre partidas.

## Parámetros principales

- Producción: 0.8 unidades por segundo y territorio.
- Límite de unidades: 100 por territorio.
- Ataque terrestre del jugador: 50% de las unidades del origen.
- Invasión naval del jugador: 60% de las unidades del origen.
- Ataque aéreo del jugador: reducción de 25% de tropas enemigas.
- Bomba: reducción de 45%.
- Transporte aéreo del jugador: hasta 35% de tropas propias, con límite de 100 en destino.
- Escudo: 12 segundos, defensa efectiva x1.6 y reducción de 35% en pérdidas defensivas.

Recargas de interfaz: barco 120 s; avión 150 s compartidos entre ataque y transporte; bomba 210 s; escudo 180 s. Se detienen al pausar la partida.

## Pruebas automatizadas

Las pruebas unitarias cubren reglas de combate, comportamiento de IA, invasiones navales, apoyo aéreo, transporte, escudo y configuraciones de mapas de 200, 500 y 1,000 territorios con 20 facciones.

GitHub Actions compila el APK y ejecuta las pruebas del proyecto. Una ejecución exitosa verifica el entorno de CI; no equivale a una prueba de rendimiento en un teléfono físico.

## Riesgos de rendimiento

- Generación de conexiones por proximidad.
- Recorridos repetidos de territorios durante los turnos de IA.
- Evaluación de invasiones navales entre masas terrestres.
- Densidad y coste de dibujado de nodos y conexiones en Canvas.
- Consumo de memoria, batería y fluidez en dispositivos de distintas capacidades.

## Plan de validación

1. Ejecutar pruebas funcionales para 200, 500 y 1,000 territorios con 20 facciones.
2. Medir duración de generación y turnos de IA con benchmarks reproducibles.
3. Medir FPS, memoria y consumo en teléfonos Android de gama baja, media y alta.
4. Optimizar los cuellos de botella observados.
5. Considerar 2,000 territorios y después escalas mayores solo con evidencia de rendimiento.

## Pendientes de producto

- Diferenciar Campaña y Personalizado en reglas y objetivos.
- Guardado/carga y estadísticas persistentes.
- Pruebas de balance con sesiones largas.
- Validación integral de interfaz y controles en dispositivos físicos.