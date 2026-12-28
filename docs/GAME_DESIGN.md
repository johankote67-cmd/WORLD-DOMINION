# WORLD DOMINION — Diseño del juego

## Concepto

Juego de estrategia en tiempo real y conquista territorial. El jugador compite contra facciones controladas por IA en un mapa circular de siete masas terrestres. No se utilizan países ni fronteras geopolíticas reales. El modo principal funciona offline.

## Configuración actual

| Parámetro | Estado |
|---|---|
| Plataforma | Android |
| Tecnología | Kotlin + Jetpack Compose |
| Conectividad | Offline |
| Tamaños disponibles | 200, 500 y 1,000 territorios |
| Facciones | 2 a 20 en total |
| Rivales | 1 a 19 IA |
| Dificultades | Fácil, Normal, Difícil y Experta |
| Masas terrestres | 7 |
| Meta futura | 20,000 territorios, sin validar |

## Bucle de juego

1. Los territorios producen unidades con el paso del tiempo.
2. El jugador selecciona un territorio propio y un objetivo enemigo conectado.
3. El ataque compromete una parte de las unidades del origen.
4. El combate determina si el objetivo cambia de propietario.
5. La IA evalúa oportunidades terrestres y posibles invasiones navales.
6. El jugador utiliza habilidades con enfriamientos para atacar, transportar o defender.

## Mapa y movimiento

El mundo se divide en siete masas terrestres de tamaños distintos. Los territorios se distribuyen dentro de ellas y se conectan con vecinos cercanos. Las conexiones terrestres no cruzan océanos. Los ataques terrestres requieren conexión; jugador e IA pueden realizar invasiones navales hacia otra masa terrestre.

La generación del mundo es determinista en la implementación actual.

## Facciones y dificultad

El máximo es de 20 facciones: jugador más 19 IA. Las dificultades modifican la prudencia y el intervalo de decisión de la IA; no deben otorgarle unidades gratuitas ni multiplicadores ocultos.

## Inteligencia artificial actual

La IA se basa en heurísticas, no en aprendizaje automático. Incluye:

- Evaluación de fuerza disponible y defensa del objetivo.
- Reservas defensivas según exposición y perfil.
- Preferencia variable por objetivos débiles, disputados o pertenecientes al jugador.
- Tres perfiles deterministas: expansionista, defensivo y oportunista.
- Memoria de amenazas durante la partida, que aumenta con la presión y decae con el tiempo.
- Invasiones navales cuando no encuentra una oportunidad terrestre adecuada.
- Apoyo aéreo limitado: reducción del 20% de tropas enemigas adyacentes y transporte de refuerzos entre territorios propios.

La memoria no persiste entre partidas y no constituye aprendizaje entrenado.

## Habilidades del jugador

La interfaz presenta cuatro espacios de habilidades: barco, avión, bomba y escudo.

| Habilidad | Regla implementada |
|---|---|
| Barco | Desembarco en otra masa terrestre; compromete 60% de las unidades del origen. |
| Avión — ataque | Reduce 25% las unidades de un territorio enemigo; no cambia su propietario. |
| Avión — transporte | Mueve hasta 35% de las unidades del origen a otro territorio propio; el destino no supera 100 unidades. |
| Bomba | Reduce 45% las unidades de un territorio enemigo; no conquista por sí sola. |
| Escudo | Protege un territorio propio durante 12 segundos. Defensa efectiva x1.6 y reducción de 35% en pérdidas defensivas. |

Los enfriamientos se gestionan desde la interfaz y avanzan solo durante la partida activa: barco 120 segundos; avión 150 segundos compartidos entre ataque y transporte; bomba 210 segundos; escudo 180 segundos.

## Producción y combate

- Producción base: 0.8 unidades por segundo y territorio.
- Límite de unidades por territorio: 100.
- Ataque terrestre del jugador: compromete 50% de las unidades del origen.
- Invasión naval del jugador: compromete 60% de las unidades del origen.

## Equidad y balance

Jugador e IA utilizan la misma resolución de combate. Las habilidades aéreas de IA tienen reglas propias limitadas y enfriamientos internos. Los porcentajes y tiempos actuales son valores de prototipo que deben validarse con partidas largas, muchas facciones y dispositivos reales.

## Sistemas pendientes

- Reglas y objetivos propios para Campaña y Personalizado.
- Guardado y carga de partidas.
- Estadísticas persistentes.
- Balance de IA con 20 facciones en partidas prolongadas.
- Evaluar alianzas, economía, tienda y progresión antes de incorporarlas al alcance definitivo.

## Escalado

Los tamaños seleccionables son 200, 500 y 1,000 territorios. La meta de 20,000 no está validada. El siguiente trabajo técnico debe medir generación, turnos de IA, renderizado, memoria y fluidez en hardware Android real.
## Evaluación de balance de IA

`AITournament` es una herramienta de desarrollo independiente de la partida. Permite ejecutar asignaciones deterministas controladas por semilla y comparar los tres perfiles mediante territorios y unidades promedio, tasa de supervivencia y primeros puestos. La facción 0 permanece pasiva; el ensayo actual no debe interpretarse como IA contra IA ni como prueba estadística basada en semillas aleatorias. Las pruebas automatizadas verifican repetibilidad y validez de los resultados, no demuestran por sí solas que los perfiles estén perfectamente equilibrados.
