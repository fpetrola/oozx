# El juego: diseño de las fases 7b (varios medios) y 7c (continuar una grabación)

Solo diseño (2026-12-25). Todo sale de leer el código; no se compiló ni se corrió nada. Rutas: `core/` y `app/` son de
`oozx/machine`; `devices/`, `tools/`, `libs/` son de `oozx-plugins-rzx`.

## Resumen
- Hay dos supuestos del plan que el código no confirma: **nada escribe solo en ningún archivo** (ni en la copia extraída de
  un zip ni en el archivo de la persona), y **hoy no hay ningún botón para grabar una partida**.
- 7b vale la pena para las cintas (lado B). Para disquetes y microdrives propongo ofrecerlos, y dejar D18 para cuando se pida.
- 7c no depende de D18: el `.szx` del final ya lleva adentro el disquete escrito.

## Qué pasa hoy

| Caso | Qué pasa | Dónde |
|---|---|---|
| Zip con dos cintas (o variantes 48/128) | Pregunta "has N parts. Which one?" y abre una. La otra no se ofrece más | `ShelfHere.java:64-101`, `ZXSpectrumDesktopApp.java:995` |
| El mismo zip por arrastre interno, `Desk.open(Game)` o `loadInNewEmulator` | No pregunta, toma la mejor | `app:846,1039` |
| Zip con cinta y disco | Abre la cinta sin avisar. El disco queda extraído en `~/.oozx/downloads`, a mano solo con el selector de la disquetera | `DownloadAndUnzip.scoreOf` no puntúa discos |
| Zip local con solo un disco, o un `.dsk` suelto | "Nothing in this build knows how to open": no hay `StartsAMachineOn` para discos | `app:1069-1085` |
| Zip local, cada vez | Se extrae de nuevo y pisa la copia | `DownloadAndUnzip.brought/kept` |
| Zip de internet | No se extrae de nuevo, **salvo** que no traiga nada "cargable" (solo discos): ahí se baja otra vez y pisa | `DownloadAndUnzip.kept` (devuelve vacío) |
| Disquete (Beta128, +D, Opus...) y microdrive escritos | Cambian solo en memoria. A un archivo llegan únicamente con el botón "Save...", al que la persona elija | `Disk.java:1375`, `Microdrive.java:98`, `DriveBayFrame.java:153` |
| Al sacar el medio o cerrar la máquina | Lo escrito se pierde sin aviso | `DriveBayFrame.java:149` |
| Al cerrar el escritorio | El disco modificado va **adentro** del `.szx` de la sesión y vuelve | `Beta128Mapping.java:86`, `Interface1Mapping.java:63` |
| IDE y MMC | Los cambios quedan en memoria; se graban solo con "Save..." | `IdeChannel.java:151`, `MmcCard.java:101` |
| +3 | No hay ventana para ponerle un disco | — |
| Grabar | `RzxRecorder` existe pero solo lo usa el mapa y los tests; la ventana de grabaciones no graba | `libs/rzx`, `tools/map/LiveMap.java:110` |
| Fin de una reproducción | El botón "Loop" viene apretado: vuelve a empezar. Sin loop queda "Recording finished" y "Take over" deja seguir jugando | `RzxFrame.java:141,519,472` |

Sobre la pregunta del plan: **no se pierde nada por reabrir el zip**, porque nada se había escrito en la copia. Se pierde
antes, al cerrar la máquina. (Solo pasaría si la persona, con "Save...", guardara encima de la copia en `downloads`.)

**IDE/MMC quedan afuera:** son discos de sistema de cientos de MB, no vienen con un juego, copiarlos por juego duplica todo,
y ya tienen su "Save...".

## Diseño 7b

**Cómo recibe cada dispositivo sus medios.** El núcleo sigue sin saber extensiones: la ventana del dispositivo pide
`game.dataOf(kind)` para cada terminación que ella ya conoce (la casetera: tap, tzx, csw, pzx; la disquetera:
`shape.imageExtensions()`). Sirve `dataOf(kind)` y **no** `dataOf(regla)`: la regla trae todos los archivos de la carpeta del
elegido que la cumplan (en una carpeta con 300 cintas, las 300); `dataOf(kind)` trae todo lo de adentro del zip más, al lado,
solo lo del mismo nombre.

No alcanza sin miembros nuevos, por dos cosas:
1. La ventana no sabe de qué juego es su máquina. Solo lo sabe el escritorio (`openedOn`, `app:876`).
2. `GameData` da bytes, y `Tape.insert` recibe un `File`; además la sesión guarda la cinta por ruta. Escribir temporales
   rompería la sesión restaurada. Hace falta que un dato entregue su archivo, con el mismo mensaje que ya usa el juego.

**Cuándo se ofrece.** Nunca con un cartel nuevo. En la ventana de la casetera (y en cada ranura de la disquetera y del
microdrive) aparece una lista "Del juego" junto al botón de insertar, **solo si el juego trajo más de uno** de ese tipo o
uno que no está puesto. El de arranque queda como hoy (misma pregunta de partes). Los tipos con el mismo contenido se
muestran una vez.

**D18 (guardar lo escrito sin tocar el original), si se hace.** Sin miembros nuevos:
- `game.keep("written", "game.trd", Map.of("trd", disk.toImage()))`. `written` es un nombre convenido entre ventanas; el
  núcleo no lo entiende.
- Al poner un disco del juego: si `dataOf("written")` tiene ese nombre, se abre con `Disk.openBuffer` esa versión y se marca
  `dirty` (si no, la sesión guardaría una ruta que no existe). Si no, el original.
- "Empezar de nuevo": opción de la ranura, `keep("written", nombre, Map.of())`.
- Se guarda al sacar el disco y al cerrar la máquina (`machineClosed` de la ventana, que recuerda de qué juego lo puso).
- Solo para discos puestos desde la lista "Del juego". Uno elegido a mano se comporta como hoy.
- Descartado: que `dataOf("trd")` reemplace solo el original por lo guardado (cambia el significado para todos), o un miembro
  en `GameData` que ate versiones (no hace falta).

**El archivo suelto de la persona.** Hoy **no** se escribe directamente en él. Recomiendo no cambiar nada: no hay sorpresa
posible y "Save..." sigue siendo la única forma de tocarlo.

## Diseño 7c

- **Botón "Grabar"** en la barra de la máquina: una `MachineTool` nueva, `RecordingTool`, en `tools/rzx`. No va en `RzxFrame`
  porque esa ventana maneja una grabación ya abierta con su propia máquina, y esto graba la máquina en la que se juega.
- Al cortar: `recorder.writeTo(...)`, más `session.write(window)` (el `.szx` que ya usa el escritorio, pedido con
  `Plugins.found(Session.class)`), y `game.keep("rzx", "take-<fecha>", Map.of("rzx", ..., "szx", ...))`. Sin diálogo.
- **Seguir:** en el menú del botón, "Seguir desde el final": carga el `.szx` de la última toma en esta máquina y empieza una
  toma nueva. Empezar de nuevo es abrir el juego como siempre.
- **Cada toma es su propia grabación**, con su foto de arranque. No se pegan: el grabador saltea hasta el próximo cuadro
  (`RzxRecorder.java`, `frameBegins`), así que unir tramos da desincronización. Un solo `.rzx` con varias fotos queda aparte,
  como dice el plan.
- **Una grabación bajada:** al terminar, "Take over" (ya existe) y "Grabar". Cero código extra. Como esa máquina no la abrió
  el escritorio y no tiene juego, la toma se guarda con el diálogo "Guardar como" en lugar de `keep`.
- **El disquete como quedó:** viaja adentro del `.szx`. La prueba del plan (escribir, cortar, reabrir, leer) se cumple sin D18.
- Cerrar la máquina grabando: `MachineTool.closed` corta y guarda. Para que pase también al salir, el escritorio avisa
  `closed` a las herramientas después de guardar la sesión (una línea).

## Miembros nuevos (cerco)

Dos, los dos con `default`:

```java
// com.fpetrola.oozx.games.GameData
default <T> Optional<T> fileHandedTo(Function<Path, T> whoReadsIt)   // vacío si el dato no está en un archivo

// com.fpetrola.oozx.speccy.devices.Desk
default Optional<TheGame> gameOn(EmulatorWindow machine)             // vacío si no sabe de qué juego es
```

7c usa solo `gameOn`. D18 no suma ninguno.

## Pasos, en orden

Líneas netas estimadas, sin tests.

| # | Qué (tests primero) | Módulo | Líneas | Reusa |
|---|---|---|---|---|
| 1 | `fileHandedTo`. Test: en `ShelfTest`, un zip con dos cintas da dos datos y cada uno entrega su archivo; con cinta y disco, `dataOf` de cada tipo da el suyo | core [cerco] | +8 | `AGame.found` |
| 2 | `gameOn`. Test: el escritorio de prueba devuelve el juego de la máquina abierta | kit, app [cerco] | +8 | `openedOn` |
| 3 | Lista "Del juego" en la casetera. Test: aparece con dos cintas, no con una; elegir inserta por ruta | tools/cassette | +35 | `deck.insert` |
| 4 | La misma lista en disquetera y microdrive (la parte común en `MediaSlot`, del kit) | kit, device-disk, interface1 | +40 | `MediaSlot`, `Disk.open` |
| 5 | `RecordingTool`: grabar y cortar. Test: la toma guardada se reproduce igual y su `.szx` carga | tools/rzx | +60 | `RzxRecorder`, `Session`, `keep` |
| 6 | Seguir desde el final. Test: grabar escribiendo en un disco, cortar, reabrir desde el zip, seguir y leer lo escrito | tools/rzx, app (+1) | +30 | `Snapshots.load` |
| 7 | (opcional) D18. Test: escribir, sacar, reabrir desde el zip y leer; "empezar de nuevo" da el original | device-disk, interface1 | +50 | `keep`, `dataOf` |

Total sin D18: unas 180 líneas. Con D18: unas 230. No se borra casi nada: es funcionalidad que hoy no existe.

## Plugins publicados y datos en `~/.oozx`
- Los dos miembros tienen `default`: los plugins publicados siguen igual. Los nuevos necesitan el núcleo nuevo: subir versión
  y exigirla (como ya anota el plan para la fase 5).
- No hay migración. Aparecen carpetas nuevas `games/<clave>/rzx/` (y `written/` con D18). Las sesiones `.szx` y `downloads`
  no cambian.
- Las tomas guardadas no aparecen en ningún lado nuevo: nadie en plugins lee hoy `dataOf("rzx")`.

## Riesgos
- **Juegos con interfaz de disco:** la máquina que reproduce una grabación no enchufa la interfaz, así que una toma que pase
  por la ROM del disco puede desincronizar al reproducirse. "Seguir" no depende de eso (usa el `.szx`). El paso 5 tiene que
  probarlo con un disco; si falla, se dice al cortar o se arregla en `RzxSession`, no con un segundo reproductor.
- **No comprobado:** que cargar un `.szx` sobre una máquina ya andando deje la interfaz enchufada igual que al abrirlo
  (la trampa de enchufar después de leer, ver `saved-things-dont-know`).
- **Tras reiniciar el escritorio**, `gameOn` puede devolver el juego del `.szx` de la sesión y no el original: la lista "Del
  juego" no aparecería y la toma quedaría guardada bajo otra clave. Verificar en el paso 2 (`Desk.bringBack`, `machineFrom`).
- Juego sin reconocer: la clave es el contenido de la parte abierta, así que lado A y lado B tienen claves distintas.
- D18 con la disquetera cerrada antes de cerrar la máquina: no hay quien guarde. La sesión lo cubre al salir, no al cerrar
  solo la máquina. Aceptarlo o hacer el paso 7 con una `MachineTool` sin botón (peor: obliga a un botón invisible).
- `dataOf` calcula la identidad y puede leer el archivo entero: pedirlo fuera del hilo de Swing.

## Decisiones para Fernando

| Decisión | Recomiendo | Lo más fácil de deshacer |
|---|---|---|
| 1. ¿D18 ahora? | **No.** Hoy nadie puede ni siquiera abrir un juego que sea solo disco, el +3 no tiene ventana, y la sesión ya conserva lo escrito. Son 50 líneas para un caso que casi no se puede dar | No hacerlo; se agrega después sin miembros nuevos |
| 2. Disquetes y microdrive en la lista "Del juego" (paso 4) | Sí, después de las cintas | Hacer solo cintas |
| 3. Archivo suelto de la persona | Dejarlo como está: ya no se escribe solo | No tocar |
| 4. ¿Tomas separadas o una grabación pegada? | Separadas | Separadas: pegarlas después no rompe lo guardado |
| 5. Dónde está "Grabar" | Botón en la barra de la máquina | Sí: es un plugin, se saca |
| 6. Al cortar, ¿preguntar nombre? | No, fecha y hora | No preguntar |
| 7. Abrir juegos que son solo un disco | Fuera de estas fases; es un `StartsAMachineOn` nuevo y hay que decidirlo aparte | No hacerlo |

El plan debería corregirse en "Lugares que el inventario no tenía": la línea que dice que el disquete se graba en la copia
extraída y se pierde al reabrir no es así (ver arriba).
