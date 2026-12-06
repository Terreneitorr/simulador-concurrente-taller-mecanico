# Simulador concurrente: taller mecánico

Proyecto final de Programación concurrente (UP Chiapas). Simula un taller donde **clientes**, **mecánicos** y un **proveedor**
corren cada uno en su propio hilo y compiten por recursos de capacidad limitada. Java 25 (LTS) + FXGL, arquitectura MVVM con patrón Observer.

## Requisitos
- JDK 25 (LTS) y Maven 3.9+ (`java -version`, `mvn -v`).

## Compilar, probar y ejecutar
```
mvn test            # pruebas JUnit 5 (sin interfaz gráfica)
mvn javafx:run      # abre el simulador
```

## Cómo se usa
1. En la pantalla de configuración se fijan los parámetros (se validan al pulsar **Iniciar simulación**).
2. Con la simulación en curso: **Pausar/Reanudar**, **Detener** y velocidad 0.5x, 1x, 2x o 4x en vivo.
3. Al terminar aparece el resumen con las métricas y el botón **Nueva simulación**.

| Parámetro | Rango | Por defecto |
|---|---|---|
| Clientes | 1–30 | 8 |
| Mecánicos | 1–8 | 4 |
| Proveedores | 1–3 | 1 |
| Elevadores | 1–3 | 2 |
| Capacidad de la sala | 1–8 | 4 |
| Capacidad del almacén | 1–12 | 6 |
| Stock inicial | 0–capacidad | 3 |
| Llegada de clientes (ms) | 50–10000 | 1500 |
| Reparación (ms) | 50–20000 | 3000 |
| Reposición (ms) | 50–20000 | 4000 |

Estadísticas finales: clientes atendidos y perdidos, espera promedio en sala, en elevador y de refacción, uso de los elevadores y duración.
Los tiempos se miden sin contar las pausas.

## Concurrencia
| Recurso | Mecanismo | Problema |
|---|---|---|
| Elevadores | `Semaphore(N, true)`, `release` en `finally` | Recurso con N unidades; el modo justo evita inanición |
| Sala de espera | `synchronized` + `wait()` en ciclo `while` + `notifyAll()` | Barbero dormilón: el mecánico duerme sin clientes |
| Almacén | `ReentrantLock` + `Condition` `hayStock`/`hayEspacio` | Productor-consumidor con buffer acotado |
| Pausa | `ReentrantLock` + `Condition` (puntos seguros) | Pausar sin `Thread.suspend()` |

- Sin interbloqueo: el orden de adquisición es siempre sala, elevador, almacén, y el proveedor nunca toma elevadores.
- Cierre ordenado: bandera `volatile` + `interrupt()` (`shutdownNow`); cada hilo libera lo que tiene en `finally`.
- Un hilo de plataforma por actor (daemon), creados por un `ExecutorService`.

## Arquitectura (MVVM + Observer)
```
taller.app        arranque (Launcher, TallerApp)
taller.view       FXGL: escena, sprites, controles           -> solo lee el ViewModel
taller.viewmodel  propiedades de JavaFX y comandos           -> no importa FXGL ni javafx.scene
taller.model      actores, recursos, semáforos, monitores    -> no importa JavaFX
```
El modelo publica `EventoSimulacion` a sus `SimulacionListener`; el ViewModel los traduce a propiedades y los aplica con
`Platform.runLater` (un `Executor` inyectado). `ArquitecturaTest` verifica las reglas de dependencia.

## Animación
- Los actores se mueven con suavidad, con sombra y etiqueta (id y estado). Los autos rebotan y dejan humo al avanzar; los mecánicos
  caminan con saltitos, respiran en reposo y se voltean según la dirección.
- Mecánico dormido: "z" flotantes. Reparando: chispas y el auto vibra en su elevador.
- Camión: al descargar, las cajas vuelan en arco hasta el estante y el estante hace un pequeño pulso al cambiar su stock.
- Los actores aparecen y desaparecen con fundido; al pausar, las animaciones se congelan.

## Sprites (diseñados en Figma)
Archivo: https://www.figma.com/design/LYOFAOYCQVDeWTWrrOUw26 (página con la "Hoja de sprites - Taller").
Cada componente ya trae su exportación PNG a 2x. Para usarlos:
1. En Figma, selecciona todos los componentes de la hoja (o la hoja completa, y luego sus componentes en el panel de capas).
2. En el panel derecho pulsa **Export N layers** y descomprime el resultado dentro de `src/main/resources/assets/textures/`.
   Se aceptan carpetas (`auto/rojo.png`) o nombres planos (`auto-rojo.png`).
3. Si falta algún PNG, el simulador dibuja una figura de color del mismo tamaño y sigue funcionando.

Lista: `auto-{rojo,azul,verde,amarillo}`, `mecanico-{dormido,esperando,tomando-cliente,reparando-1,reparando-2,entregando}`,
`proveedor-{en-ruta,descargando}`, `elevador-{libre,ocupado}`, `almacen-stock-0` a `almacen-stock-6`, `sala-silla`, `fondo-taller`.
