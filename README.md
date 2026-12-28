# WORLD DOMINION

Juego de estrategia y conquista territorial en tiempo real para **Android**, desarrollado con **Kotlin y Jetpack Compose**. La partida principal funciona sin conexión.

## Estado actual

La versión de desarrollo ya incluye:

- Menú principal y configuración de partida.
- Mapas de 200, 500 y 1,000 territorios.
- Siete masas terrestres separadas por océanos.
- Hasta 20 facciones: jugador y hasta 19 rivales IA.
- Cuatro dificultades: Fácil, Normal, Difícil y Experta.
- Producción de unidades, ataques terrestres y resolución de combates.
- Invasiones navales entre masas terrestres.
- IA con selección de objetivos, reservas defensivas, perfiles heurísticos y memoria temporal de amenazas.
- Apoyo aéreo de IA: ataques y transporte limitado de refuerzos.
- Cuatro espacios de habilidades: barco, avión (ataque/transporte), bomba y escudo.
- Pausa, reanudación y resumen de partida.

## Habilidades implementadas

| Habilidad | Función |
|---|---|
| Barco | Desembarco entre masas terrestres; compromete 60% de las unidades del origen. |
| Avión — ataque | Reduce 25% las unidades del territorio enemigo. |
| Avión — transporte | Mueve hasta 35% de las unidades a otro territorio propio, con límite de 100 en destino. |
| Bomba | Reduce 45% las unidades enemigas del objetivo. |
| Escudo | Protege un territorio propio durante 12 segundos; mejora su defensa y reduce pérdidas. |

Recargas actuales de interfaz: barco 120 s; avión 150 s compartidos entre ataque y transporte; bomba 210 s; escudo 180 s. Los valores de combate y enfriamientos son parámetros de balance sujetos a pruebas.

## Tecnología y estructura

- Android nativo con Kotlin.
- Interfaz y renderizado con Jetpack Compose Canvas.
- WorldSimulation.kt: generación del mundo, producción, combate, habilidades e IA.
- WorldScreen.kt: interfaz de partida, mapa, controles y habilidades.
- GameConfig.kt y GameSetupScreen.kt: configuración.
- app/src/test/: pruebas automatizadas de simulación.
- .github/workflows/: compilación y pruebas Android mediante GitHub Actions.

## Validación y límites

La compilación y las pruebas automatizadas se ejecutan en GitHub Actions. Esto no garantiza FPS, consumo de batería ni memoria adecuados en todos los teléfonos.

La meta de 20,000 territorios es una aspiración futura, **no una capacidad validada**. Antes de aumentarla se requieren mediciones, optimización y pruebas en dispositivos físicos.

## Sistemas pendientes

- Diferenciar mecánicamente Campaña y Personalizado.
- Guardado y carga de partidas.
- Estadísticas persistentes.
- Pruebas de balance con partidas largas y múltiples configuraciones.
- Medición de FPS, memoria y consumo en dispositivos Android.
- Decidir el alcance de economía, tienda, alianzas y progresión.
## Torneo de balance de IA (herramienta de desarrollo)

Existe un evaluador determinista separado del bucle de juego (`AITournament.kt`). Ejecuta varias asignaciones de perfiles controladas por semilla en el mapa inicial y resume territorios medios, unidades, supervivencia y primeros puestos para los perfiles expansionista, defensivo y oportunista. Configura tamaño, número de facciones, dificultad, turnos y rotaciones mediante `AITournamentConfig`. La facción 0 permanece pasiva para representar al jugador; por tanto, este ensayo compara rivales IA contra un jugador pasivo y **no** es todavía un torneo de IA contra IA. Las semillas modifican la asignación de perfiles a las posiciones iniciales, no la geometría ni la propiedad territorial inicial del mapa; por tanto, no equivalen a mapas generados aleatoriamente ni a un análisis estadístico completo.
