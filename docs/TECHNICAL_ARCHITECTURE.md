# Arquitectura técnica inicial

## Principio
Separar el estado lógico de los territorios de su representación visual. Evitar crear miles de objetos visuales innecesarios.

## Sistemas

### WorldGenerator
Genera posiciones dentro de un límite circular, reduce solapamientos, crea conexiones entre nodos cercanos y permite reproducir mapas mediante una semilla.

### TerritoryManager
Mantiene la fuente de verdad:
- identificador estable;
- posición;
- propietario;
- unidades actuales y capacidad;
- tasa de producción;
- vecinos.

### BattleManager
Resuelve enfrentamientos y actualiza unidades y propietario mediante reglas documentadas, iguales para jugador e IA.

### AIController
Evalúa expansión, defensa, amenazas y oportunidades. Usa perfiles de personalidad como ponderaciones y toma decisiones por intervalos, no necesariamente cada fotograma.

### Renderer
Dibuja nodos, enlaces y unidades en movimiento. La visualización puede reducir detalle cuando aumenta la carga.

## Rendimiento
Riesgos: demasiados objetos activos, IA por fotograma, búsquedas de vecinos costosas, animaciones simultáneas y datos duplicados.

Medidas a evaluar: actualizaciones lógicas por intervalos, estructuras espaciales, simulación simplificada fuera de pantalla, agrupación de dibujo y perfiles de rendimiento en equipos modestos.

## Primer prototipo
Validar con 100 territorios:
1. generación y distribución;
2. selección;
3. producción;
4. envío y movimiento;
5. combate y captura;
6. una IA;
7. estabilidad y rendimiento.

Aumentar después a 500 y 2,000. No asumir que 20,000 ya están soportados.

## Integración GDevelop
La implementación jugable se realizará en GDevelop. Estos documentos no sustituyen un proyecto nativo de GDevelop ni prueban que el juego se ejecute en el editor.
