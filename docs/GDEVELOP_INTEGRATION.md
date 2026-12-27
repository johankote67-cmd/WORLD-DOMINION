# Integración con GDevelop

## Estado
El repositorio contiene un núcleo de simulación JavaScript independiente y pruebas automatizadas para sus reglas. Esto todavía no es un proyecto nativo completo de GDevelop (.json/.gdg) ni una versión jugable.

## Integración prevista
1. Crear el proyecto en GDevelop con resolución de referencia 1920 × 1080.
2. Crear una escena de partida y objetos visuales para nodos, conexiones y fuerzas.
3. Mantener los datos de territorios en estructuras de JavaScript; los objetos de escena solo representan esos datos.
4. Desde eventos JavaScript de GDevelop, llamar a las funciones del núcleo o adaptar el módulo a la forma de inclusión admitida por la versión instalada de GDevelop.
5. Sincronizar la posición y apariencia de los objetos visuales con el estado lógico.
6. Probar primero con 100 nodos y medir FPS, memoria y tiempo de actualización.

## Precaución de compatibilidad
El núcleo usa módulos ES (export). Antes de integrarlo, hay que confirmar el mecanismo de importación/compilación admitido por la versión concreta de GDevelop. Si los eventos JavaScript no admiten importar este archivo directamente, se empaquetará o se copiará como código auxiliar compatible, sin cambiar el motor.

## Controles mínimos del primer prototipo
- Clic en territorio propio: seleccionarlo.
- Clic en territorio enemigo conectado: lanzar ataque.
- Indicador de unidades en cada nodo.
- Animación de fuerzas en tránsito.
- Cambio de color al capturar.
- Botón para reiniciar una partida de prueba.
