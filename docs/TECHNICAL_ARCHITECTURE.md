# Arquitectura técnica — Android nativo

## Decisión tecnológica

La plataforma objetivo es Android y la implementación principal será Kotlin nativo. Se abandona GDevelop como motor. La interfaz inicial usa Jetpack Compose; la simulación se mantiene separada de la capa visual.

## Módulos

### Simulación (Kotlin)
Mantiene la fuente de verdad de cada territorio: identificador, posición normalizada, propietario, unidades y vecinos. La simulación debe avanzar con pasos de tiempo controlados y sin depender de la frecuencia de dibujo.

### Renderizado (Jetpack Compose Canvas)
Dibuja conexiones y territorios. Para escalar, se evaluará dibujado agrupado, reducción de detalle, selección espacial y evitar recomposiciones completas por cada cambio pequeño.

### Generador del mundo
Debe producir mapas reproducibles mediante semilla, distribuir nodos dentro de un límite circular y crear conexiones sin solapamientos excesivos. La topología de anillo actual solo es un prototipo visual.

### Combate
Resolverá ataques, viajes, refuerzos, defensa y captura con reglas idénticas para jugador e IA.

### IA
Evaluará expansión, defensa, amenazas y oportunidades por intervalos. Los perfiles de personalidad modificarán prioridades, no recursos ni reglas.

## Rendimiento y escalado

20,000 territorios es un objetivo de diseño, no una capacidad validada. Riesgos: recomposición excesiva, demasiadas entidades animadas, búsquedas de vecinos costosas, IA ejecutada cada fotograma y asignaciones temporales.

Plan de pruebas:
1. 100 territorios: compilación, renderizado, simulación y controles.
2. 500 territorios: estabilidad y latencia.
3. 2,000 territorios: consumo de memoria y tasa de cuadros.
4. 20,000 territorios: optimización y decisión basada en métricas de dispositivos reales.

Separar el reloj de simulación del renderizado. Considerar estructuras de datos compactas y cálculos fuera del hilo principal cuando las mediciones lo justifiquen.

## Estado actual

Existe un esqueleto Android Gradle con Kotlin, Jetpack Compose, una simulación básica de producción pasiva y un Canvas que representa 100 nodos en anillo. No se ha confirmado todavía una compilación exitosa. No hay aún movimiento de unidades, captura, IA, guardado ni multijugador.

El código JavaScript en `src/core/simulation.js` se conserva únicamente como referencia histórica y no se integra en la aplicación nativa.
