# WORLD DOMINION

Juego de conquista territorial en tiempo real para **Android**, desarrollado en **Kotlin nativo**.

## Visión

Construir un juego offline para un jugador contra varias facciones controladas por IA. El mundo se representa mediante nodos circulares conectados; las unidades viajan entre territorios para atacar, defender y expandirse.

## Objetivos de diseño

- Plataforma principal: Android.
- Aplicación nativa Kotlin; interfaz inicial con Jetpack Compose.
- Mapa circular compuesto por territorios/nodos.
- Objetivo de escala: 20,000 territorios, sujeto a pruebas de rendimiento.
- Primera versión: offline, un jugador contra IA.
- Combate en tiempo real.
- IA experta sin ventajas artificiales: todas las facciones usan las mismas reglas.
- Escalado de pruebas: 100, 500, 2,000 y después 20,000 territorios.

## Estado del proyecto

**Fase 1 — esqueleto Android nativo y prototipo visual inicial.** Ya existe la estructura Gradle, una Activity en Kotlin, una simulación básica de territorios y una pantalla Compose que dibuja 100 nodos en anillo. Todavía no se ha compilado ni probado en un dispositivo; no es una versión jugable completa.

## Arquitectura

- `app/`: aplicación Android nativa Kotlin.
- `WorldSimulation.kt`: estado y avance inicial de la simulación.
- `WorldScreen.kt`: representación inicial con Canvas de Jetpack Compose.
- `docs/`: diseño y decisiones técnicas.
- `src/core/simulation.js`: prototipo JavaScript legado, conservado como referencia; no forma parte de la aplicación Android.

## Desarrollo

Abrir el repositorio en Android Studio y sincronizar Gradle. El siguiente hito es compilar, ejecutar en emulador/dispositivo y validar la interacción y el rendimiento con 100 territorios antes de implementar combate e IA.
