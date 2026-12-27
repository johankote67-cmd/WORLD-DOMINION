# WORLD DOMINION

Juego de conquista territorial en tiempo real, desarrollado con **GDevelop**.

## Visión

Construir un juego offline para un jugador contra varias facciones controladas por IA. El mundo se representa mediante nodos circulares conectados; las unidades viajan entre territorios para atacar, defender y expandirse.

## Objetivos de diseño

- Mapa circular compuesto por territorios/nodos.
- Objetivo de escala: 20,000 territorios.
- Primera versión: offline, un jugador contra IA.
- Combate en tiempo real.
- IA experta sin ventajas artificiales: todas las facciones usan las mismas reglas de producción y combate.
- Prototipado incremental para medir rendimiento antes de escalar.
- GDevelop es el motor del juego; GitHub se utiliza para versionado.

## Estado del proyecto

**Fase 0 — documentación y estructura inicial.** Todavía no existe una versión jugable ni se ha validado el rendimiento en GDevelop.

Consulta [el diseño del juego](docs/GAME_DESIGN.md) y [la arquitectura técnica](docs/TECHNICAL_ARCHITECTURE.md).

## Desarrollo

El primer hito jugable será un prototipo pequeño con generación de nodos, selección de territorio, envío de unidades, captura y una IA básica. La escala se aumentará únicamente después de medir el rendimiento.
