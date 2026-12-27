# WORLD DOMINION — Diseño inicial

## Concepto
Juego de estrategia en tiempo real de conquista territorial. El jugador y varias facciones de IA compiten por controlar un mapa circular de nodos. La identidad visual conserva círculos, colores de facción, conexiones y pequeñas unidades que viajan entre territorios. No habrá países ni fronteras geopolíticas.

## Parámetros acordados

| Parámetro | Decisión |
|---|---|
| Mundo | Circular |
| Escala objetivo | 20,000 territorios |
| IA | Experta, sin ventajas artificiales |
| Primera versión | Offline, un jugador contra IA |
| Combate | Tiempo real |
| Motor | GDevelop |
| Resolución de referencia | 1920 × 1080 |

20,000 territorios es una meta por validar, no rendimiento demostrado.

## Bucle principal
1. Los territorios producen unidades.
2. El jugador selecciona un territorio propio.
3. Elige un destino permitido.
4. Envía una fracción de sus unidades.
5. Las unidades viajan y al llegar se resuelve el combate.
6. Si el defensor pierde, cambia el propietario.
7. Las facciones continúan expandiéndose y defendiéndose.

## Equidad
Jugador e IA comparten reglas de producción, movimiento y combate. La IA no recibe unidades gratuitas ni multiplicadores ocultos. La dificultad experta depende de la calidad de sus decisiones; puede equivocarse y perder.

## Perfiles de IA
- Roja: agresiva.
- Verde: estratégica.
- Amarilla: defensiva.
- Morada: expansionista.
- Naranja: oportunista.

Los perfiles ponderan decisiones, pero no deben forzar acciones irracionales.

## Equilibrio dinámico
Si una facción se vuelve dominante, las demás pueden reconocer el riesgo y coordinar presión limitada contra ella. La reacción se basa en el estado del mapa, no en ventajas artificiales.

## Hitos
1. Prototipo de 100 nodos: selección, producción y envío.
2. Combate y captura.
3. IA básica y partida completa.
4. Pruebas con 500 y 2,000 nodos.
5. Optimización y evaluación de la meta de 20,000 nodos.
