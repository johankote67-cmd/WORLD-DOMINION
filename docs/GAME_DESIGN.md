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

## Diseño de habilidades — propuesta aprobada en sus elementos principales
La barra tendrá cuatro espacios visibles. El barco ya cuenta con una implementación inicial; las habilidades nuevas descritas aquí son diseño y todavía no deben considerarse implementadas.

| Espacio | Habilidad | Función definida |
|---|---|---|
| 1 | Barco 🚢 | Transporte y desembarco entre masas terrestres separadas por océano. |
| 2 | Avión ✈️ | Dos modos: ataque aéreo y transporte de tropas. |
| 3 | Bomba 💣 | Reduce en 45% las unidades enemigas de un territorio objetivo; no conquista ni transporta tropas. |
| 4 | Escudo 🛡️ | Protección temporal de un territorio propio; no debe hacerlo invulnerable. |

### Reglas de diseño propuestas para balance
- **Avión — ataque aéreo:** reduce temporalmente las tropas del territorio objetivo en un 25% como valor inicial de prueba. No cambia su propietario.
- **Avión — transporte:** mueve hasta el 35% de las unidades de un territorio propio a otro territorio propio, incluso si están en masas terrestres distintas. No puede aterrizar en territorio enemigo ni conquistar por sí solo.
- Los dos modos del avión comparten una recarga inicial de 150 segundos. Esto evita que se convierta en dos habilidades completas sin coste de oportunidad.
- **Bomba:** elimina el 45% de las unidades que tenga el territorio enemigo al momento del impacto, redondeando hacia abajo. Afecta a un solo territorio, no a toda una facción, y no conquista. Recarga inicial propuesta: 210 segundos.
- **Escudo:** aumenta temporalmente la resistencia defensiva de un territorio propio durante 15 segundos; como punto de partida, el territorio recibe un 50% menos de pérdida de unidades durante un ataque. Recarga inicial propuesta: 180 segundos.
- **Barco:** conserva su función naval y su recarga actual de 120 segundos. El transporte aéreo no debe reemplazar la utilidad naval: el barco puede mover una proporción mayor de tropas, mientras que el avión ofrece una alternativa rápida pero limitada.
- Las recargas se medirán con el tiempo de partida, no con el reloj del dispositivo. Al pausar la partida, también se pausan las recargas.
- Las cifras de ataque, transporte, protección y recarga son valores iniciales para pruebas de balance; se ajustarán con partidas reales y no son garantías de equilibrio definitivo.

## Sistemas pendientes
- Economía de monedas y diamantes.
- Tienda y desbloqueo/selección de habilidades.
- Implementación completa de habilidades aéreas, bomba y escudo.
- Mejoras del transporte marítimo y rutas navales.
- Perfiles de personalidad diferenciados.
- Alianzas y presión colectiva con reglas claras.
- Campaña con escenarios y objetivos propios.
- Guardado, estadísticas y pruebas de balance.

## Hitos de escalado
Probar primero 200/500/1,000 territorios; después 2,000. La meta de 20,000 solo se considerará viable tras medir rendimiento, memoria y fluidez en dispositivos Android reales.
