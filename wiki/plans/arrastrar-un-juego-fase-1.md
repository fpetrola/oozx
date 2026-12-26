# Arrastrar un juego a un emulador: fase 1, lo que se comprobó

Fecha: 2026-12-26. Plan: `arrastrar-un-juego-plan.md`. Todo esto sale de leer el código; no se ejecutó nada (ni maven ni la aplicación). Cada punto dice si es LEÍDO (está en el código, con archivo y línea) o DEDUCIDO (conclusión mía, sin probar).

Abreviaturas de rutas, todas bajo `/home/fernando/detodo/spectrum/versions`:

- APP = `oozx/machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java`. Otra sesión lo está editando ahora, así que las líneas son las de HEAD (6450eb597, 1458 líneas); la copia de trabajo está corrida unas pocas líneas.
- LAUNCHER = `oozx/machine/app/.../desktop/OOSpectrumLauncher.java`
- ATT = `oozx/machine/ui/src/main/java/com/fpetrola/oozx/speccy/windows/AttachedFrame.java`
- KIT = `oozx/machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/`
- P = `oozx-plugins-rzx/` (rama `rzx-el-juego`)
- S256 = `P/devices/spec256/src/main/java/com/fpetrola/oozx/speccy/devices/spec256/`
- GAMES = `P/tools/games/src/main/java/com/fpetrola/oozx/speccy/tools/games/`
- SZX = `P/tools/mappings/src/main/java/com/fpetrola/oozx/mappings/SzxSession.java`
- SHELVES = `plugdesk/desk/src/main/java/dev/plugdesk/desk/Shelves.java` (copia de trabajo, la están editando)

## Resumen en diez renglones

1. Los 256 colores se ponen solos únicamente al cargar un snapshot o al arrancar una grabación. Desde cinta, nunca, ni siquiera a mano.
2. La marca "256" que hoy muestra la tarjeta (`inColour`) no es honesta por archivo: es por tarjeta, mezcla copias, no mira si el archivo es una cinta y sale aunque el plugin no esté instalado.
3. Sin bajar nada, lo único seguro es: archivo local + es snapshot o grabación + un `BesideTheGame` instalado dice que ese archivo trae colores. Para lo que está en la red no hay forma de saberlo sin bajar.
4. El plan dice "conectado Spec256": no existe esa conexión por máquina. Spec256 es un dispositivo que está en todas las máquinas si el plugin está instalado; lo que cambia es el interruptor "sin colores", que ya es global y recordado.
5. Una máquina nueva arranca con los valores por defecto de `config.json`, no con los de la anterior. Hay que pasarle: ajustes de dispositivos, equipos enchufados, aspecto de pantalla elegido en esa máquina, zoom y tamaño, velocidad.
6. Enchufar un equipo después de cargar el juego puede reiniciar la máquina y borrar el juego. Hay que enchufar antes de cargar.
7. `attachTo(nueva, lado)` ya mueve una ventana enganchada entre dos máquinas vivas, y casi todas lo aguantan. No existe un "pasar todas".
8. No deben moverse: reproductor RZX con grabación, casetera con cinta, dock con cartucho. Hay una regla existente que las distingue sin lista: `player()` no vacío.
9. Quién dice si un archivo es snapshot, cinta o grabación ya existe por roles y solo mira el nombre, así que sirve para algo no bajado. Falta un dueño público para "el nombre sin `.zip`".
10. Mantener la máquina vieja hasta que la nueva cargó sale casi gratis: la ventana nueva solo se crea si armar la máquina no falló. Dos excepciones: la cinta (falla después y nadie avisa) y la grabación (hoy cierra la máquina de adelante antes de abrir la suya).

## 1. Colores de Spec256

### Cuándo se ponen solos (LEÍDO)

El dispositivo se entera de un juego por un solo método, `Spec256Peripheral.beside(TheGame)` (S256 `Spec256Peripheral.java`:155-160). Lo llaman dos lugares y nadie más:

- Al cargar un snapshot: `Snapshots.whateverKeepsFilesBesideIt` (`oozx/machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java`:183 y 214-218).
- Al arrancar una grabación: `RzxSession.loadTheStart` (`P/libs/rzx/src/main/java/com/fpetrola/oozx/rzx/RzxSession.java`:263-266).

La carga desde cinta (`P/devices/tapes/src/main/java/com/fpetrola/oozx/tapes/ATapeStartsAMachine.java`) no lo llama. Y elegir colores a mano exige un juego ya anunciado por `beside`: sin eso contesta "Load the game first" (`Spec256Peripheral.java`:329-332). DEDUCIDO: en una máquina nueva arrancada desde cinta no hay colores de ninguna forma.

### De dónde salen, en orden (LEÍDO, `Spec256Peripheral.lookAt` :163-193)

1. El conjunto elegido antes para ese juego (`ColoursOfAGame.chosenBefore`, S256 `ColoursOfAGame.java`:226-233), guardado por juego y encontrado desde cualquier copia.
2. Los propios: un `.gfx` dentro de lo que trajo al juego (zip, `.ezx`, `.szx`) o al lado con su nombre (`ColoursOfAGame.own` :122-132). Se ponen SIN medir si encajan.
3. Los de otra copia local del mismo juego, solo si encajan con la memoria (`bestCopyOf` :249-272, `Spec256Peripheral.ofAnotherCopy` :470-475).
4. Si nada dio, sin colores.

Los del índice remoto (`P/tools/remote-data/.../RemoteRepository.java`, 36 juegos en `spec256-games.json`) nunca se ponen solos: aparecen en la ventana como "brought when picked" (`ColoursOfAGame.Elsewhere` :101-106).

### Cómo se casa el color con la memoria (LEÍDO)

`Planes.fitNonZero(colores, memoria)` (S256 `Planes.java`:69-93): de las direcciones donde el archivo de colores dice un byte liso, qué parte coincide con el byte que tiene la memoria. Medido por quien lo escribió: la misma memoria da más de 0.79, otro juego u otra edición menos de 0.37; el corte es `FITS = 0.5` (`ColoursOfAGame.java`:62). Después `Planes.takeWhatTheMachineShows` (:148-176) ajusta los colores "de otro momento" a lo que la máquina tiene.

Necesita las dos cosas cargadas: los 384K de colores y la memoria del juego. No se puede calcular sin bajar.

### Caso por caso

| Caso | Funciona | Evidencia |
|---|---|---|
| El snapshot para el que se hicieron | Sí | propios, `lookAt` :179-183 |
| Otro snapshot del mismo juego | Solo si encaja 0.5 o más (misma edición); si no, avisa una vez y juega sin colores | `bestCopyOf` :267-271; tests `TheColoursOfTheSameGameTest` |
| Otro snapshot con un `.gfx` del mismo nombre al lado | Se pone sin medir: si no era para ese snapshot, se ve mal | `lookAt` :179-183 |
| Carga desde cinta | No | nadie llama a `beside` |
| Grabación RZX | Sí, con colores al lado de la grabación o de otra copia que encaje con el snapshot inicial | `RzxSession` :263-266; `ARecordingFindsItsColoursTest`, `TheColoursOfARecordingTest` |
| +3 en paginado todo-RAM | No, lo dice | `Spec256Peripheral.java`:207-210 |

### Qué sabe hoy la tarjeta (LEÍDO)

`GameSearchResult.inColour` (GAMES `GameSearchResult.java`:66). Se llena en un solo lugar, para copias locales: `BesideTheGame.whatIsBeside(copy.path()) != null` (GAMES `GamesFrame.java`:720), y al fundir tarjetas se hace OR (:824). Para resultados de la red nunca se llena.

Por qué no es honesta por archivo:

- Es de la tarjeta, no del archivo: fundidas varias copias, la que tiene colores puede no ser la del doble clic.
- `BesideTheGame.kindsBeside` (`oozx/machine/core/src/main/java/com/fpetrola/oozx/plugins/BesideTheGame.java`:84-90) mira archivos con el mismo nombre sin importar qué es el juego: un `.tap` con un `.gfx` al lado dice "256", y desde cinta no se ponen.
- `whatIsBeside` cae en `whoWouldSay` (:58-66), que contesta "... (not installed)" cuando el plugin no está: `inColour` queda en true igual.

### Chequeo barato y honesto, sin bajar (propuesta con piezas que ya existen)

La marca sale en una zona solo si se cumplen las tres:

1. La zona es snapshot o grabación (ver punto 4).
2. El archivo está en el disco.
3. Un `BesideTheGame` instalado contesta por ESE archivo. Ya se pregunta por archivo en el menú: `GamesFrame.besides(file)` (:103-106, usado en :527 y :534). Detrás está `Spec256Peripheral.hasColours` (:150-153).

Señales más débiles, que no alcanzan para una marca firme:

- Otra copia local con colores: la biblioteca sabe qué copias de un id tienen `gfx` al lado (`TheSameGameOnThisMachine.copiesWith`, GAMES :69-80). Dice que hay candidata; si encaja se sabe recién con la memoria cargada. Ojo: `with(game, kind)` pide el archivo (:65), así que para algo de la red lo baja; lo barato es preguntar a la biblioteca por el id de la tarjeta.
- Índice remoto: `RemoteRepository.of(id, "gfx")` contesta desde el índice que viaja con el plugin, sin red. Pero esos colores hay que elegirlos a mano.
- Elegidos antes: `TheGame.dataOf` calcula la clave por contenido (`oozx/machine/core/src/main/java/com/fpetrola/oozx/games/AGame.java`:155-157), o sea que baja el archivo. No es barato para la red.

### Corrección al plan

El plan dice "Conectado Spec256, se ponen solos; si no, la marca avisa y no lo conecta". LEÍDO: `Spec256Peripheral` es `@Singleton`, `fitsOn` devuelve true para toda máquina (:143-145) y no es `Pluggable`. No se conecta por máquina. `Spec256Frame` es solo el control. Lo que decide es si el plugin está y el interruptor "sin colores" (punto 2).

## 2. Qué pasa de la máquina vieja a la nueva

LEÍDO: la máquina nueva se arma en `OOSpectrumLauncher.createSpeccy(game, chosenMachine)` (LAUNCHER :137-152): `Speccy.create()`, `init()`, elige modelo según el juego, y `opener.start(speccy, game)` carga. No recibe nada de la anterior. Los ajustes de una máquina son suyos y `config.json` solo dice con qué arrancan las nuevas (decisión 3 del 2026-10-23).

| Cosa | Hoy | Quién la podría pasar |
|---|---|---|
| Ajustes de pantalla cambiados con `Desk.rememberScreen` | Ya pasa: es por defecto para todas, y además se aplica a las abiertas (APP :679-689) | nada |
| Aspecto ("Look") elegido con clic derecho en esa máquina | Por máquina, se pierde (`quickMenu`, APP clase `EmulatorInternalFrame`: `settings.apply(profile)` sin recordar) | `ScreenSettings.values()` y `apply(Map)`, como hace SZX :96-99 y :207-212 |
| Zoom | Por ventana, se pierde | `SpeccyScreen.getZoom/setZoom`, como SZX :98 y :212 |
| Lugar y tamaño de la ventana | Se pierde: la nueva sale en cascada y con `pack()` (APP :1356-1375) | `setBounds(vieja.getBounds())`; la imagen se escala al panel (`SpeccyScreen.paintComponent`, `oozx/machine/ui/.../screen/SpeccyScreen.java`:256) |
| Turbo por defecto | Ya pasa (`config.isTurboByDefault`, APP :1360) | nada |
| Velocidad o turbo puestos en esa máquina | Por máquina, se pierde (`TurboTool`, opción "speed") | `control.isTurboMode` y `setGeneralOption`, como SZX :107 y :204 |
| Silencio | Por máquina (`SoundTool`, opción "mute"). SZX no lo guarda. No verifiqué si hay un valor por defecto | habría que pasarlo a mano |
| Ajustes de dispositivos | Por máquina, se pierden | `Settings.Edits.copyFrom(vieja)` y `applyTo(nueva)` (`oozx/machine/core/src/main/java/com/fpetrola/oozx/config/Settings.java`:239-260); el comentario ya dice "clipping it onto another machine makes that one like the first" |
| Equipos enchufados | Por máquina (`Pluggable.isPluggedIn` en el `peripheralRegistry` de cada una), se pierden | el mismo recorrido de `SzxSession.plug` (:139-162), pero ANTES de cargar |
| Discos, cartuchos, papel impreso | Viven en el dispositivo de la máquina vieja, se quedan | nada existente fuera de guardar un SZX entero |
| Modelo de máquina | Lo decide el juego o el catálogo (APP :1047-1049) | decisión de Fernando |
| Procesador | Por máquina; SZX lo guarda (:108, :203) | mejor no pasarlo: Spec256 lo cambia solo según el juego |
| Spec256 "sin colores" | Ya pasa: la ventana lo recuerda en la configuración compartida (`Spec256Peripheral.remember` :445-449, llamado en `Spec256Frame.java`:214, 226, 248) y la máquina nueva lo lee (`Spec256Devices.java`:35, `Settings.mirror`) | nada |
| Spec256 "colores Sinclair / 256" (`inItsColours`) | Campo del dispositivo (:110), no se recuerda, se pierde | menor |
| Pokes aplicados | Son del juego viejo | no pasar |

Trampa principal (LEÍDO, la encontró el subagente): `DeviceFrame.machineChanged` (KIT `DeviceFrame.java`:91-96) desenchufa de la vieja y enchufa en la nueva, y `connect` (:98-112) hace `machine.reset(true)` si el registro lo pide. Lo piden los que tienen reinicio duro: Multiface, IDE/Div/MMC, Interface 1, Covox, SpecDrum, discos WD, Beta128, uSource, uSpeech, Fuller. DEDUCIDO: mover una de esas ventanas a una máquina que ya cargó borra el snapshot o corta la cinta. No hay reinicio si el equipo ya estaba enchufado, y por eso `SzxSession.plug` enchufa antes de recorrer la máquina.

`SzxSession` entero no sirve como pasamanos: `write` guarda también la máquina (el juego viejo) y `bringBack`/`clip` arma ventanas NUEVAS por nombre (:270-279) en vez de mover las vivas. Sirve como receta de qué se pasa y en qué orden.

## 3. Ventanas enganchadas

### La base (LEÍDO)

- `AttachedFrame.attachTo(máquina, lado)` (ATT :704) saca sus oyentes de la ventana vieja, los pone en la nueva (`setMachineWindow` :306-339) y se acomoda (`place` :359). Después de eso, cerrar la vieja ya no la toca. En un lado compartido se reparten en orden de creación (:487-536), así que el orden sobrevive.
- Si la máquina se cierra y la ventana seguía enganchada, la ventana se cierra con ella (`machineClosed` :275-283).
- `MachineFrame.machineChanged(was, now)` (KIT `MachineFrame.java`:53) se llama solo desde `attachmentChanged` (:57-65) y `machineClosed` (:68-75). Sigue a la ventana a la que está enganchada, no a la máquina activa. Un traslado directo da una sola llamada con los dos distintos de null.
- Ya existe un traslado vivo de A a B: arrastrar una ventana de herramienta cerca de otra máquina (`AttachedFrame.snapIfNear`, ATT :455-460). Es la prueba de que el caso está soportado.
- El escritorio sabe qué hay enganchado a una máquina: `Desk.equipmentOn(EmulatorWindow)` (KIT `Desk.java`:150, APP :1216).

### Ventana por ventana

| Ventana | Qué hace `machineChanged` | Veredicto |
|---|---|---|
| Mapa (`P/tools/map/.../MapFrame.java`:135-140) | Para el mapa vivo viejo y arma uno nuevo | Anda; el mapa empieza de cero, que es lo correcto para otro juego |
| Casetera (`P/tools/cassette/.../CassetteFrame.java`:145-164) | Cambia de deck; adopta la cinta nueva solo si no tenía (:159) | Con cinta NO mover: Play expulsa la cinta nueva y pone la vieja (:191-198). Vacía, anda |
| Reproductor RZX (`P/tools/rzx/.../RzxFrame.java`) | Nunca se llama: `attachmentChanged` (:225) no llama a super | NO mover: seguiría con la grabación vieja y al cerrarlo cerraría la máquina nueva |
| Grabador RZX (`RecordingTool.java`) | No es ventana: botón por máquina (:85); al cerrar la máquina corta y guarda la toma (:131) | Nada que mover |
| Depurador (`P/devices/debugger/.../DebuggerInternalFrame.java`:257-268) | Cierra el depurador y arma otro | Anda; pierde puntos de parada. Cerrar reanuda la máquina vieja |
| Sprites (:100), mapa de memoria (:67), teclado, joystick | Leen la máquina en vivo | Andan |
| Trace (:93), heatmap (:106), calls (:109), functions (:87), frames (:82), poke finder (:178) | Cierran lo viejo y arman nuevo | Andan; pierden lo acumulado, que era del juego viejo |
| IO (:78-89) | Desactiva sus puertos en la vieja y los registra en la nueva | Anda |
| Dock (:51) | Muestra el cartucho de la máquina nueva | Anda; inútil si la nueva no es Timex; con cartucho, no mover |
| Spec256Frame (:165) | `refresh()`; todo se lee del dispositivo de la máquina | Anda |
| Audio in (:115-128) | Devuelve el oído a la cinta vieja y toma el de la nueva | Mecánicamente anda. DEDUCIDO: enganchada a una máquina que está cargando una cinta, rompe la carga (`Tape.edge`, `P/devices/tape/.../Tape.java`:324-328) |
| Ventanas de dispositivo (DAC, Multiface, ULAplus, impresoras, IDE, Interface 1 y 2, uSource, discos, AY, mouse) | Desenchufa y enchufa | Peligro de reinicio (punto 2). Los medios quedan atrás |
| Ajustes (`P/tools/controls/.../SettingsInternalFrame.java`:43) | Es `AttachedFrame` pero no `MachineFrame` | No figura en `equipmentOn`: se cerraría con la máquina vieja |

### Regla para lo que no se mueve (LEÍDO, sin lista por ventana)

`ventana.player().filter(p -> !p.empty()).isPresent()` es verdadero justo para un reproductor con grabación, una casetera con cinta y un dock con cartucho (`Opens.empty`, KIT `Opens.java`:42). Esas se quedan y se cierran con la máquina vieja.

Además: para un juego de cinta el escritorio ya arma o reusa una casetera vacía debajo (`createNewEmulator` → `cassetteFor`, APP :1321-1332). Mover la vieja dejaría dos.

### Una grabación soltada sobre una máquina

LEÍDO: `whatToDo` no llega a `createNewEmulator` para una grabación. Va por `playedByAPlayer` (APP :398) → `opensFor` → un reproductor, que trae su propia máquina y pide ventana con `Desk.show(speccy, title, this)`; después `takeMachine` pone la máquina ARRIBA del reproductor.

DEDUCIDO por el subagente, sin test que lo cubra: hoy abrir un `.rzx` cierra la máquina que está adelante con todas sus herramientas, porque el reproductor nuevo se engancha a ella, `openRecording` la toma como "anterior" y la cierra (`RzxFrame.java`:380-382) antes de que exista la ventana nueva (:387). Conviene reproducirlo en pantalla antes de programar.

Para el plan: la zona Replay necesita su propio paso. Hay que mover las herramientas antes de ese cierre, o invertir el orden en `RzxFrame` (mostrar primero, cerrar después), y resolver que `takeMachine` cambia el lugar de la máquina.

Orden a respetar (LEÍDO en `RecordingTool.java`:131 y :168): si la máquina vieja está grabando, primero se corta la toma y después se mueven las ventanas; si no, la toma se guarda sin su equipo o se corta con "machine was reset".

## 4. Formas de arrancar

### Quién dice qué es un archivo (LEÍDO)

Dos roles, y los dos miran solo el nombre, así que sirven para algo no bajado:

- `StartsAMachineOn.handles(File)` (`oozx/machine/core/.../machine/StartsAMachineOn.java`:36-39): arranca una máquina con ese archivo. Lo implementan el snapshot (`Snapshots.ASnapshotStartsAMachine`, `Snapshots.java`:327-344) y la cinta (`ATapeStartsAMachine.java`:41-43, vía `Cassettes.isATape(nombre)` y `TapeFormat.reads`). Se pregunta con `WhatIsPluggedIn.whoStartsOn(file)` (`oozx/machine/app/.../desktop/WhatIsPluggedIn.java`:96).
- `Equipment.opens(File)` (KIT `Equipment.java`:41): una ventana recibe ese archivo. Casetera (`CassetteEquipment.java`:41), reproductor (`RzxEquipment.java`:51), dock (`DockEquipment.java`:42). Se pregunta con `WhatIsPluggedIn.opening(file)` (:106).

De cruzarlos sale la zona, sin lista de extensiones nueva:

| Arranca máquina | Alguna ventana lo abre | Zona |
|---|---|---|
| sí | no | Snapshot |
| sí | sí (casetera) | Cassette |
| no | sí (reproductor) | Replay |

Es el mismo cruce que ya hace `whatToDo` (APP :1024-1036) y `cassetteFor`. El nombre de la zona puede salir de `Equipment.name()`.

No verifiqué si `SnapshotFactory.getSnapshot(file)` o algún `SnapshotFormat.reads` abre el archivo en vez de mirar el nombre; si lo abre, para un nombre no bajado contesta que no.

### El problema del `.zip`

ZXDB lista `Juego.tzx.zip`. Quien sabe quitar el `.zip` es `DownloadAndUnzip.scoreOf` (`oozx/machine/core/.../media/DownloadAndUnzip.java`:252-264), que es privado. Ahí mismo hay una lista de extensiones vieja (`.rzx`, `.tzx`, `.tap`, `.csw`, snapshots) que sirve para ordenar. Para las zonas hace falta que el dueño del zip diga en público "cómo se llama lo de adentro". Un zip sin extensión interna (`Juego.zip`) no dice qué trae hasta bajarlo.

Las grabaciones de la tarjeta no dependen del nombre: vienen en su propia lista.

### Qué tiene la tarjeta (LEÍDO, `GameSearchResult.java`:36-72)

- `filename`: el mejor archivo, el del doble clic.
- `files`: todos los cargables, mejor primero.
- `recordings`: lista de `RzxOption(label, url)`.
- `available`, `id`, `title`, `machine`, `picked`, `kept`.
- `game(from)` (:88-95) arma el `TheGame` de cualquiera de esos sin bajar nada.

Doble clic: `GamesFrame.open` (:422-425): `filename`, y si no hay, la primera grabación.

### Regla que elige el mejor (LEÍDO)

`DownloadAndUnzip.preferred` (:214-226) y `byPreference` (:228-234), con `scoreOf`: grabación 40, snapshot 30, tzx 22, tap 20, csw 10; menos 50 si está en `/denied/`, menos 5 con "128", más 5 con "48", menos 25 si es alternativo o TOSEC con corchetes. `GamesFrame` ya la usa (:810, :1024, :1031).

Como `files` ya viene ordenado, el mejor de cada zona es el primero de `files` que cae en esa zona. No hace falta otra regla.

## 5. Arrastrar y soltar en Swing

### Origen: la tarjeta en `Shelves` (LEÍDO)

Cada tarjeta tiene un solo `MouseAdapter` (SHELVES :769-783): apretar y soltar muestran el menú si es el botón del menú; clic elige; doble clic abre. `listen` (:1062-1066) lo pone en la tarjeta y en todo lo de adentro con `addMouseListener`, menos en la foto (`Shot`), que tiene el suyo (:1188-1215) y le pasa al padre los clics y el menú (`handOn` :1218-1221).

Gancho mínimo (DEDUCIDO, es el modo habitual de Swing, sin probar acá):

- Agregar `mouseDragged` a ese mismo adaptador: con botón izquierdo llama a `TransferHandler.exportAsDrag`.
- `listen` agrega también `addMouseMotionListener` (una línea).
- `Shot` pasa también los arrastres al padre; si no, no se puede arrastrar desde la foto, que es casi toda la tarjeta.
- Qué viaja lo dice quien llena los estantes: un método nuevo con valor por defecto en `Shelves.Of<T>`, que devuelve un `Transferable` o null. Con null no hay arrastre y nada cambia para los demás usos.

Por qué no rompe lo que hay (DEDUCIDO): un clic sin movimiento no dispara `mouseDragged`; el menú sale al apretar o soltar el botón derecho, y el arrastre mira solo el izquierdo; la rueda no pasa por estos oyentes.

### Qué viaja

`Shelves` es de plugdesk y no conoce juegos. `GameSearchResult` es de un plugin con su propio cargador de clases, así que la aplicación no lo puede ver. Lo que sí ven los dos es `TheGame` (core de oozx). Dos opciones:

- A. Texto: los orígenes (ruta o URL), uno por renglón. No pide nada público nuevo en oozx. Pierde lo que la tarjeta sabía (id y título del catálogo, máquina elegida) y que las grabaciones son grabaciones cuando el nombre no lo dice.
- B. Un objeto local a la JVM con el título, los `TheGame` de `files` y los de `recordings`. Pide un tipo público nuevo en el kit de oozx. Conserva todo.

Recomiendo B.

### Destino: la ventana del emulador (LEÍDO)

- La pantalla es un `JPanel` común: `SpeccyScreen` pinta en `paintComponent` y se repinta con un `Timer` de 30 ms (`SpeccyScreen.java`:24-36, :235). No hay pintado activo ni por hardware.
- `EmulatorInternalFrame` está dentro de APP (:68-342) y agrega el panel al centro (:119-135).

DEDUCIDO: las zonas se pueden pintar con el panel de vidrio del `JInternalFrame` (o un `JLayer` sobre la pantalla) mientras dura el arrastre. El `TransferHandler` de la ventana recibe `canImport` con el punto, que sirve para resaltar la zona; para borrar al salir hace falta además un `DropTargetListener`.

### El soltar archivos que ya existe (LEÍDO)

`DeskWindow.dropping(desk, handed)` (`plugdesk/desk/.../DeskWindow.java`, método `dropping`) pone un `TransferHandler` en el escritorio que entrega cada archivo a un `Consumer<File>`, sin decir dónde cayó. Lo usa `OOSpectrumLauncher.inItsWindow` (LAUNCHER :99-106): `arrivingAt` (:85-90) abre una máquina nueva o lo que lo reproduzca.

DEDUCIDO: Swing entrega lo soltado al componente más profundo que tenga destino propio. Si la ventana del emulador tiene su `TransferHandler`, lo que cae sobre ella va a ella y el resto sigue yendo al escritorio. Así "soltar en el escritorio vacío abre uno nuevo" queda como está, y un archivo del explorador sobre un emulador entra por el mismo camino que la tarjeta: `Shelf.create().of(ruta)` da el `TheGame` y es una tarjeta de un solo archivo.

## 6. Si falla

LEÍDO: `load` (APP :996-1018) corre `whatToDo` en segundo plano. Ahí se baja el juego y se arma la máquina (`mockCore.apply`, APP :1049, que llega a `createSpeccy` y carga el snapshot). Si algo falla, la excepción sale en `done()` como diálogo "Load failed" y la ventana nueva no se creó. La ventana se crea solo en el `Runnable` final (:1051-1055), en el hilo de Swing, cuando todo anduvo.

Entonces la máquina vieja no se toca hasta ese punto. Forma de hacerlo sin cambiar `load` ni `whatToDo`: `Desk.open(game, whenDone)` ya existe; `whenDone` corre tanto si anduvo como si no, y ahí se mira si hay una máquina con ese juego (`gameOn`, APP :848, sobre `openedOn`). Si la hay, toma el lugar de la vieja; si no, la vieja queda.

Lo que esto no cubre:

- Cinta: la máquina se crea y la carga sigue después. Si falla, solo se escribe "Auto load failed" en la salida de error (LAUNCHER :236-238). La vieja ya se habría cerrado.
- Grabación: no pasa por ese `Runnable` (punto 3).
- `whatToDo` puede terminar en una pregunta (falta un plugin, APP :1037-1043) y volver a llamar a `load`: `whenDone` viaja por esas vueltas, hay que comprobar que corre una sola vez.

## Implementación recomendada

| Paso | Qué | Archivos |
|---|---|---|
| 2 | Tarjetas arrastrables (plugdesk 0.1.9) | `Shelves.java` (adaptador de la tarjeta, `listen`, `Shot`, método nuevo en `Of`), `ShelvesTest.java` |
| 3a | La máquina nueva toma el lugar: lugar y tamaño, zoom, aspecto, velocidad; mueve las ventanas de `equipmentOn(vieja)` con `attachTo(nueva, dockedTo())` menos las de `player()` no vacío; corta la toma si grababa; cierra la vieja. Solo snapshot | APP (`EmulatorInternalFrame`), test en `oozx/machine/app/src/test` |
| 3b | Ajustes de dispositivos y equipos enchufados puestos antes de cargar | LAUNCHER (`createSpeccy`), `Settings.Edits`, el recorrido de enchufados |
| 4a | La tarjeta entrega sus formas de arrancar; la ventana del emulador las recibe, también archivos del explorador | GAMES `GamesFrame.java`, APP, tipo nuevo en KIT |
| 4b | Zonas pintadas sobre la pantalla, resaltado, "Siguen conectados: ..." (nombres de `equipmentOn`), marca 256, "Elegir otra versión..." | APP, `DownloadAndUnzip.java`, `BesideTheGame` |
| 4c | Zona Cassette: una sola casetera, qué pasa si la carga falla | APP (`cassetteFor`), `CassetteFrame.java` |
| 4d | Zona Replay: orden en `RzxFrame.openRecording`, lugar de la máquina | `RzxFrame.java`, APP (`show`) |
| 5 | Revisión y prueba en pantalla (receta Xephyr) | — |

3a sola ya da valor y se prueba sin arrastre: cargar desde el menú "en lugar de esta".

### Miembros públicos nuevos

En oozx (piden propuesta firmada):

1. KIT: el tipo de lo que se arrastra (opción B). Por qué no va en una clase existente: `TheGame` es un archivo de un juego y `GameSearchResult` vive en el plugin; no hay en oozx quien represente "las formas de arrancar de una tarjeta".
2. `DownloadAndUnzip`: el nombre de lo de adentro de un `.zip`, hecho público y usado también por `scoreOf`.
3. Solo si 3b lo necesita: una forma de armar una máquina "como esta otra" en el lanzador, y eventualmente un punto público para el recorrido de enchufados que hoy es privado de `SzxSession`.
4. Solo si se quiere reemplazar desde un plugin (menú de la tarjeta): una variante de `Desk.open` con la máquina a reemplazar. Para el arrastre no hace falta, porque el destino está en la aplicación.

En plugdesk: un método con valor por defecto en `Shelves.Of<T>` para lo que viaja al arrastrar.

Los jars de plugins publicados llaman a métodos públicos de `machine/*`: solo se agrega, no se quita ni se cambia una firma.

### Riesgos

- cerco ya está en rojo en APP por largo de archivo (1462 líneas contra un techo de 1457, por cambios de otra sesión; también `OOZxConfiguration.java` y un `KeptWindows.java` nuevo). El código de 3a no puede entrar ahí sumando. `EmulatorInternalFrame` ocupa 275 líneas de ese archivo y es donde pertenece "tomar el lugar de otra"; sacarla a su archivo es un movimiento que cerco puede no reconocer.
- `Shelves.java`, `DeskWindow.java`, `GamesFrame.java` y `GameSearchResult.java` tienen cambios sin commitear de las otras tres tareas.
- Reinicio al enchufar (punto 2): si 3a sale antes que 3b, las ventanas de dispositivo con reinicio duro no se pueden mover todavía.
- Lo DEDUCIDO de Swing (arrastre sin romper el clic, vidrio sobre la pantalla, destino más profundo) no se probó. Va primero una prueba chica en pantalla.
- El cierre de la máquina de adelante al abrir un `.rzx` es deducido y sin test.
- La ventana de Ajustes no figura en `equipmentOn`.
- Audio in enganchado a una máquina que carga cinta.
- Una máquina cerrada retiene plugins si algo la sigue apuntando (`letGoOfTheMachine`): las ventanas movidas no deben quedar con referencias a la vieja. Interface 1 y Mouse dejan oyentes en la vieja.

### Decisiones que son de Fernando

1. La marca 256: solo el caso seguro (local, snapshot o grabación, colores propios), o también una marca más débil ("puede haber colores") para otra copia local o el índice remoto.
2. Los 256 con Spec256 en "sin colores": no marcar, o marcar avisando. Hoy el rol `BesideTheGame` no deja ver ese interruptor.
3. El modelo de máquina: lo decide el juego nuevo (como hoy) o se conserva el de la máquina vieja.
4. Equipos con medios (disco, cartucho, microdrive): se pierden con la máquina vieja, o no se reemplaza si hay medios puestos, o se pregunta.
5. Casetera con la cinta vieja: se cierra con la máquina vieja (lo que da la regla de `player()`), o se queda y toma la cinta nueva.
6. Cinta que falla después de cerrar la vieja: aceptar que se pierde, o mantener la vieja oculta hasta que termine la carga.
7. Qué viaja al arrastrar: opción A (texto, nada público nuevo) u opción B (objeto con `TheGame`, un tipo público nuevo).
8. "Elegir otra versión...": menú armado por la ventana del emulador con los nombres de los archivos (pierde la elección de máquina por versión del menú de la tarjeta), o buscar cómo reusar el menú de la tarjeta, que hoy siempre abre una máquina nueva.
9. Si la máquina vieja estaba grabando un RZX: cortar y guardar la toma sin preguntar, o preguntar.
10. Dónde va el código de 3a, dado el techo de cerco en APP.
