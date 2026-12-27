# WORLD DOMINION — Diseño del juego

## Concepto
Juego de estrategia en tiempo real y conquista territorial. El jugador compite contra facciones controladas por IA en un mapa circular de nodos conectados. No se utilizan países ni fronteras geopolíticas reales.

## Configuración actual
| Parámetro | Estado |
|---|---|
| Plataforma | Android |
| Tecnología | Kotlin + Jetpack Compose |
| Conectividad | Partida offline |
| Territorios iniciales | 200, 500 o 1,000 |
| Facciones | 2 a 20 en total |
| Rivales IA | 1 a 19 |
| Colores | 20 colores de facción, incluido el del jugador |
| Dificultad | Fácil, Normal, Difícil y Experta |
| Objetivo de escala | 20,000 territorios, todavía no validado |

## Bucle de juego implementado
1. Cada territorio produce unidades con el paso del tiempo.
2. El jugador selecciona uno de sus territorios.
3. Puede atacar un territorio enemigo conectado.
4. El ataque compromete una fracción de las unidades disponibles.
5. Se resuelve el combate y puede cambiar el propietario.
6. Las facciones de IA evalúan oportunidades y atacan según su dificultad.

## Mapa
El mundo se divide en siete masas de tierra de tamaños distintos, con continentes e islas separados por océanos visibles. Los territorios se distribuyen dentro de cada masa terrestre y se conectan con vecinos cercanos únicamente dentro de la misma masa. El agua bloquea los ataques terrestres: para conquistar otra isla o continente hará falta un futuro sistema de transporte y rutas navales. La generación actual es determinista.

## Facciones y colores
El máximo configurado es de 20 facciones: el jugador y hasta 19 rivales de IA. La interfaz dispone de una paleta de 19 colores para rivales y utiliza el color elegido por el jugador para su facción.

## Inteligencia artificial actual
La IA utiliza evaluación táctica de oportunidades: fuerza disponible, defensa del objetivo, exposición de sus propios territorios y valor de atacar al jugador. Mantiene memoria de la presión recibida durante la partida y ajusta su agresividad como respuesta.

Esto es adaptación basada en reglas y memoria de partida; todavía no es aprendizaje automático entrenado ni aprendizaje persistente entre partidas. Las dificultades modifican la prudencia de las decisiones y el intervalo de actuación, no los recursos disponibles.

## Equidad
Jugador e IA comparten producción y resolución de combate. La IA no recibe unidades gratuitas ni multiplicadores ocultos.

## Sistemas pendientes
- Economía de monedas y diamantes.
- Tienda y habilidades temporales equilibradas.
- Transporte marítimo y rutas navales para cruzar océanos.\n- Perfiles de personalidad diferenciados.
- Alianzas y presión colectiva con reglas claras.
- Campaña con escenarios y objetivos propios.
- Guardado, estadísticas y pruebas de balance.

## Hitos de escalado
Probar primero 200/500/1,000 territorios; después 2,000. La meta de 20,000 solo se considerará viable tras medir rendimiento, memoria y fluidez en dispositivos Android reales.
