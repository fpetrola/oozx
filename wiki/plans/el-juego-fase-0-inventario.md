# El juego, fase 0: inventario

Plan: `wiki/plans/el-juego-plan.md`. Relevado el 2026-12-21 sobre el núcleo (`~/detodo/spectrum/versions/oozx`, rama main) y `oozx-plugins-analisis` (rama mapas-analisis, con los cambios sin commitear de Spec256). Abreviaturas: **N** = `oozx/machine`, **P** = `oozx-plugins`. Los números de línea son los de hoy.

## 1. Consumidores

| Consumidor | Dónde | Qué recibe hoy | Qué vuelve a averiguar | Qué le pediría al juego | Fase |
|---|---|---|---|---|---|
| Abrir archivo (menú) | N `app/.../ZXSpectrumDesktopApp.java:378` openFile, `:395` open(String) | String ruta | zip por extensión (`:400`), quién lo abre (`has.opening`) | el juego armado; "abrite" | 3 |
| Abrir un juego del buscador | N `ZXSpectrumDesktopApp.java:816` open(Desk.Game) → `:1095` load | Desk.Game (usa `file()`) | URL o no (`startsWith("http")` `:1101`/`:1103`), baja con `new DownloadAndUnzip().unzip`, compañeros con `BesideTheGame.kindsBeside` (`:1108`, `:1154`) | archivo real ya bajado; sus compañeros | 3 |
| Grabaciones | N `ZXSpectrumDesktopApp.java:885` playRecording, `:1033` chooseRecording, `:1055` openableRecording | String URL / File | zip por extensión (`:1058`), `DownloadAndUnzip.fetchAll` (`:887`, `:1061`), elegir parte | el juego con la grabación como compañero | 3 |
| Recientes | N `ZXSpectrumDesktopApp.java:383`, `:598-604`; `core/.../config/OOZxConfiguration.java:124` addRecentFile, `:264` getRecentFiles | List<String> rutas | todo al reabrir (pasa por open(String)) | lo necesario para rearmar el juego | 6 |
| Favoritos | N `ZXSpectrumDesktopApp.java:731` keepAsFavorite, `:995`; `OOZxConfiguration.java:246` addFavorite, `:260` isFavorite(source), `:443` Favorite(source,title,kind,gameId,entry) | Desk.Game + ruta; identidad = texto `source` | zip/entrada adentro (`entry`) | guardar origen + identidad | 6 |
| Sesión | N `OOZxConfiguration.java:530` WindowState.filePath / snapshotName; `ZXSpectrumDesktopApp.java:82,113,122` (la ventana guarda Desk.Game) | String | — (reabre por ruta) | rearmar el juego | 6 |
| Lanzador | N `app/.../OOSpectrumLauncher.java:102` `new Desk.Game(file.getPath(), null, null, null)` | File | — | armar el juego | 3 |
| Cargar snapshot y avisar a dispositivos | N `media/snapshot/.../Snapshots.java:207` whateverKeepsFilesBesideIt → `FilesOfItsOwn.beside(url)` | String | — | entregar el juego a `FilesOfItsOwn` | 4 |
| Descargas | N `core/.../media/DownloadAndUnzip.java` (todo estático salvo `unzip`); caché `~/.oozx/downloads/<host>/…` (`:108-123`); `RomFiles.java:342` usa `downloadFile` | String URL | zip (`:104`), qué es cargable (`:225`, `scoreOf` `:232-262`) | pasa a colaborador del armador | 1 |
| Buscador | P `tools/games/.../GamesFrame.java` `:98` whatIsBeside, `:111` asAGame→`new Desk.Game(filename, machine, id, title)`, `:295` copia por `path().equals`, `:314-315,479-481,878,977` `DownloadAndUnzip.available/nameOf`, `:664` anythingBeside, `:754,947-980` loadable/byPreference/preferred, `:583-618` LocalGames estático | resultados con URL suelta | disponibilidad, nombre, preferencia de archivo, compañeros | volcar cada resultado en un juego | 6 |
| Ficha del juego | P `tools/games/.../GameCard.java:124,216,220,301` arma Desk.Game a mano; `:292-293,505-507` DownloadAndUnzip | Desk.Game | id/título, bajar | el juego | 6 |
| Historial | P `tools/games/.../HistoryFrame.java:165` `new Desk.Game(null,null,null,título)` | texto | — | — (busca por título) | 6 |
| Qué juego es | P `tools/games/.../TheGamesKnown.java:53` gameIn(String); `:55-56` zip/rzx por extensión; `:62` gameInside (fetchAll); `:72-90` gameRecorded (vuelve a parsear el rzx y escribe un temporal `recorded-*`); `:109-139` show/lookUp | String | zip, rzx, identidad | identidad del juego (es quien la calcula) | 5 |
| Copias del mismo juego | P `tools/games/.../TheSameGameOnThisMachine.java:44-60` (idOf vía TheGamesKnown o `library.identify`), `:91,115,122` LocalGames estático | String, String | identidad por id del catálogo | comparar juegos | 5 |
| Detalles de la ventana | P `tools/games/.../GameDetailsTool.java:48-50` `new Desk.Game(control.getFilename(), …)` | ruta de la máquina | — | `EmulatorWindow.game()` ya trae el juego | 6 |
| Biblioteca | P `tools/catalogue/.../media/LocalGames.java:42-80` singleton estático, `:57-58` loadable sin rzx, `:98-106` beside/carried, `:108` whoIs(Path); `api/GameLibrary.java:105` Copy(path,…), `:160` identify | Path | extensión, compañeros, identidad | — (es parte del armador vía rol) | 5/6 |
| Catálogo | P `tools/catalogue/.../CatalogueBuilder.java:115-127`, `api/Zxdb.java:332,355`, `api/ZxInfoApiHandler.java:213` (DownloadAndUnzip estático) | URL | cargable, disponible | colaborador de descargas sin estáticos | 6/9 |
| Pokes | P `tools/pokes/.../PokesOfAGame.java:48,53,90` (por `game.id()`), `:95-99` busca la ventana comparando `game.file()` con `control.getFilename()`; `PokesTool.java:67-70` gameIn + quita extensión con regex `(tap|tzx|z80|sna|szx)` | Desk.Game / ruta | identidad por ruta, extensión | `EmulatorWindow.game()`; "¿sos el mismo?" | 6 |
| RZX | P `libs/rzx/.../RzxSession.java:144` isRecording por extensión, `:174` y `:331-343` snapshotFileOf (temporal `rzx-snapshot`), `:228-246` beside/besideOf → FilesOfItsOwn; `RecordingStart.java:62`; `SnapshotBeside.java:45-54` (foto fuera del rzx, mismo nombre al lado); `RzxRecording.java:55` zip; `RzxRecorder.java:133` temporal | File/String | zip, rzx, foto | la foto como archivo real | 5 |
| Ventana RZX | P `tools/rzx/.../RzxEquipment.java:51` opens(File) por extensión; `RzxFrame.java:649` | File | rzx | `KindOfFile` | 9 |
| Spec256 | P `devices/spec256/.../Spec256Peripheral.java:60` FilesOfItsOwn, `:149` beside(url), `:164` y `:352` carriedBy, `:110` `chosen` (en memoria), `:330-335` guarda solo `spec256.colourless`, `:452` aRecording por extensión, `:615-631` rom0.gfx en la carpeta; `Spec256Colours.java:25` BesideTheGame `@Answers("gfx")`; `Spec256Frame.java` (combo) | String url | rzx, carried, mismo nombre, otras copias | sus datos para este juego con origen | 2 |
| ColoursOfAGame (sin commit) | P `devices/spec256/.../ColoursOfAGame.java:84` of(game, chosen), `:108` bestCopyOf, `:137` carries (carriedBy), `:141` byName, `:146` otherCopies (TheSameGameElsewhere.with), `:169-175` besideOf, `:188` withTheSameName | String + File | mismo nombre, carried, copias | es el lado Spec256 del mecanismo | 2 |
| Mapeos de sesión de dispositivos | P `tools/mappings/.../TapeMapping.java:45,54`, `Beta128Mapping.java:86,100`, `Interface1Mapping.java:63,71`, `SzxMapping.java:95` (FilesOfItsOwn::files) | `Medium.inFile(ruta)` | **nada de extensiones**: guardan y reponen el medio puesto | — | 7 (ver correcciones) |
| IDE / MMC | P `devices/ide/.../IdeChannel.java:59,73,88-93,152`, `MmcCard.java:45,67,83,102` | String filename | valida el formato por contenido ("not an HDF") | archivo real | 7 |
| Formatos de cinta | P `devices/tapes/.../TapFormat.java:40`, `TzxFormat.java:115`, `PzxFormat.java:61`, `CswFormat.java:43`; `devices/timex/.../DockCartridge.java:57` | File | extensión (es su trabajo: `reads(File)`) | nada: son la regla de reconocimiento | — |
| Mapa | P `tools/map/` no guarda nada por juego hoy (solo `MapFrame.java:109` guarda una sesión rzx elegida a mano); `libs/zx-map-techniques/.../RoomCell.java`, `WaysOut.java`, `PlayerAndRoom.java` calculan cada vez | la máquina | — | sus datos por juego | 8 |
| xy-dadas.tsv | `~/detodo/spectrum/investigacion/tools/mapas/sala/xy-dadas.tsv` (35 filas: slug, X, Y, ruta rzx relativa al home); lo leen solo scripts de investigación (`sala/volcar.sh:8`, `sala/tras.sh:2`, `sondas-flujo/draconus-teclas/*.sh:4`, `sondas-flujo/renegade/impl/medir3.sh:10`); ningún código Java | slug | — | migrar a datos del plugin del mapa | 8 |

## 2. Duplicaciones

| # | Qué | Dónde | Fase |
|---|---|---|---|
| 1 | Mismo nombre al lado (son 4, no 3) | N `BesideTheGame.java:80` kindsBeside (y su uso P `LocalGames.java:98`); P `ColoursOfAGame.java:188` withTheSameName; P `SnapshotBeside.java:45` (foto del rzx); P `Spec256Peripheral.java:625` anyRomIn (`rom0.gfx` en la carpeta, no por nombre) | 4 (los tres primeros); 2 decide si rom0 es un dato de Spec256 |
| 2 | Extensión con texto | N `ZXSpectrumDesktopApp.java:400,1058`, `DownloadAndUnzip.java:104,225,240-252`; P `TheGamesKnown.java:55-56`, `LocalGames.java:58`, `RzxSession.java:145`, `RzxRecording.java:55`, `RzxEquipment.java:52`, `Spec256Peripheral.java:453`, `PokesTool.java:70` (regex), filtros de diálogo N `ZXSpectrumDesktopApp.java:372-373,1033` | 3 (núcleo), 5 (rzx, TheGamesKnown, LocalGames), 6 (PokesTool), 9 (lo que quede) |
| 3 | ¿Es zip? (5, no 4) | N `ZXSpectrumDesktopApp.java:400`, `:1058`, `DownloadAndUnzip.java:104`; P `TheGamesKnown.java:55`, `RzxRecording.java:55` | 1 (armador), 3, 5 |
| 4 | Foto del rzx sacada dos veces (más un temporal) | P `RzxSession.java:331-343`, P `TheGamesKnown.java:72-90`; ¿es rzx? además en `RzxSession.java:144`, `Spec256Peripheral.java:452`, `LocalGames.java:58`. El núcleo no saca la foto: eso es del plugin rzx | 5 |
| 5 | Identidad | por ruta: P `PokesOfAGame.java:95-99`, `GamesFrame.java:295`, `LocalGames.whoIs(Path)`, N recientes/sesión; por texto origen: N `OOZxConfiguration.isFavorite(source)` `:260`; por id: P `PokesOfAGame.java:90`, `TheSameGameOnThisMachine.java:44-60`, `GameCard.java:220`; por huella: P `GameLibrary.java:160` identify / `GameFingerprint` | 5 (huella e identidad), 6 (recientes, favoritos, pokes, buscador) |

Estáticos y globales:

| Qué | Dónde | Fase |
|---|---|---|
| `LocalGames` singleton (`library`, `file()`, `whoIs`, `forget`, `CERTAINTY`) | P `LocalGames.java:42-80` | 6 |
| `DownloadAndUnzip` estáticos (`fetchAll`, `fetch`, `available`, `nameOf`, `loadable`, `byPreference`, `preferred`, `chooseLoadable`, `placeFor`, `downloadFile`) | N `DownloadAndUnzip.java`; están en la baseline `no-static-method.txt:59-70` | 1 (colaborador) y 9 (retirar, con puentes, ver §3) |
| `BesideTheGame` estáticos + `WHO_WOULD_SAY` | N `BesideTheGame.java:42-90` | 4 |
| `SnapshotFormat.carriedBy` | N `SnapshotFormat.java:94` | 3 / 9 |
| `RzxSession.isRecording`, `snapshotFileOf`; `SnapshotBeside.of`; `ColoursOfAGame.byName/carries/besideOf/withTheSameName` | P | 5, 2 |
| `Configuration.shared()` | 6 usos en N core+app; Spec256 lo usa para `colourless` (`Spec256Peripheral.java:333`) | se mantiene como forma de conseguir servicios (D10) |

## 3. Firmas públicas que usan plugins publicados

Plugins instalados (`~/.oozx/plugin-cache/installed.tsv`) y lo que llaman, sacado con `javap` de los jar:

| Plugin publicado | Usa |
|---|---|
| tool-games 0.1.7 | `Desk$Game.<init>` (10), `file` (12), `id` (8), `machine` (4), `title` (6); `BesideTheGame.whatIsBeside`, `anythingBeside` (estáticos); implementa `WhatGameThisIs` (TheGamesKnown) y `TheSameGameElsewhere` (TheSameGameOnThisMachine); `AboutAGame`; `Desk.open/keep/showDetails/play/…`; `DownloadAndUnzip.available, byPreference, fetchAll, loadable, nameOf, placeFor, preferred` |
| tool-catalogue 0.1.7 | `SnapshotFormat.carriedBy`, `reads`; `BesideTheGame.kindsBeside`; `DownloadAndUnzip.available, byPreference, chooseLoadable, downloadFile, fetch, loadable` |
| tool-pokes 0.1.7 | `Desk$Game.file, id, title`; `WhatGameThisIs.gameIn`; implementa `AboutAGame` |
| device-spec256 0.1.7 | `SnapshotFormat.carriedBy` (4), `reads`; `TheSameGameElsewhere.with`; implementa `BesideTheGame` (Spec256Colours) y `FilesOfItsOwn` (Spec256Peripheral). No trae `ColoursOfAGame` |
| lib rzx (dentro de tool-rzx y otros) | llama `FilesOfItsOwn.beside`, `files` |
| tool-mappings 0.1.7 | `FilesOfItsOwn::files` (SzxMapping); `Desk.*` sin Game |

Superficie sellada por cerco (`.cerco/sealed/surface/*.yaml`): **solo interfaces** (148 `kind: interface`, ninguna clase). Afectadas:
- `machine.devices.kit.yaml`: `AboutAGame.howMany(Desk.Game)`, `page(Desk.Game)`; `Desk.open(Game, Runnable)`, `keep(Game)`, `showDetails(Game)`, `open(String)`, `play(String,String[,String])`, `openSaved(String,String)`, `keepRecording(String,String,String)`; `EmulatorWindow.game(): Desk.Game`; `WhatGameThisIs.gameIn(String)`, `show(Desk.Game)`.
- `machine.core.yaml`: `SnapshotFormat.carriedBy(File)` (`:85`); `BesideTheGame` `anythingBeside`, `isBeside`, `kindsBeside`, `what`, `whatIsBeside` (`:94-100`); `TheSameGameElsewhere.with(String,String)` (`:102-105`); `FilesOfItsOwn.beside(String)`, `bySomeoneReplayingIt`, `files` (`:251-256`).
- No sellados (clases): el record `Desk.Game` y sus componentes, `DownloadAndUnzip`, `OOZxConfiguration`. Cerco no los vigila, pero los jar publicados los llaman igual: romperlos rompe tool-games, tool-catalogue y tool-pokes.

Necesitan puente con default (o quedarse hasta la fase 9):
- `Desk.Game` (constructor y los 4 componentes) — tool-games, tool-pokes.
- `WhatGameThisIs.gameIn(String)` / `show(Desk.Game)`, `AboutAGame.*(Desk.Game)`, `EmulatorWindow.game()` — tool-games, tool-pokes.
- `TheSameGameElsewhere.with(String,String)` — tool-games (implementa), device-spec256 (llama).
- `FilesOfItsOwn.beside(String)` — device-spec256 (implementa), lib rzx (llama).
- `BesideTheGame.isBeside` (spec256 implementa) y los estáticos `whatIsBeside`, `anythingBeside`, `kindsBeside` (tool-games, tool-catalogue llaman).
- `SnapshotFormat.carriedBy` — tool-catalogue, device-spec256.
- `DownloadAndUnzip` estáticos — tool-games, tool-catalogue. **El plan no los cuenta como superficie pública y lo son.**

## 4. Dónde se guardan hoy los datos por juego y qué migrar

| Dato | Hoy | Propuesto | Migración |
|---|---|---|---|
| gfx elegido de Spec256 | **No se guarda**: `Spec256Peripheral.chosen` (`:110`) vive en memoria y vale para "este juego y todos los que siguen" hasta que se lo borra. Lo único persistido es `config.json` → `spec256.colourless` (hoy `false`) | `~/.oozx/games/<clave>/spec256/` con origen "elegido" | No hay gfx global guardado que migrar. Lo que cambia es el comportamiento: el elegido deja de seguir a los juegos siguientes |
| Lo que hay al lado / adentro | `~/.oozx/library.json` (6332 copias): cada una `path, size, modified, game{id,title}, score, stamp, beside[], carried[]` | lo dan las fuentes "al lado de una copia" y "adentro del archivo" | `beside`/`carried` se pueden seguir leyendo como índice de la fuente "al lado"; no hace falta moverlos |
| Descargas | `~/.oozx/downloads/<host>/<ruta>` (zip = carpeta con sus entradas) | igual, del armador | sin cambios (riesgo ya anotado en el plan) |
| Recientes, favoritos | `config.json` → `desktop.recentFiles` (rutas), `desktop.favorites` (hoy `[]`), `desktop.openWindows[].filePath` | origen + identidad | leer las listas viejas como juegos armados desde la ruta |
| Datos del mapa | ninguno en el emulador; `xy-dadas.tsv` en investigación, clave slug + rzx | `~/.oozx/games/<clave>/map/` | fase 8: por cada fila, armar el juego desde el rzx y guardar X/Y |
| Pokes | `findPokesForEntry(game.id())`, del catálogo empaquetado | sin cambios (es del catálogo) | — |
| Sesión | `~/.oozx/session/*.szx` | sin cambios | — |

## 5. Correcciones al plan

1. **La huella no puede ser la clave de un directorio.** `GameFingerprint` (P `tools/catalogue/.../api/GameFingerprint.java:59`) es un conjunto de trozos con `containment` (parecido difuso), no un hash: dos copias del mismo juego dan huellas distintas y se reconocen por parecido contra el índice. Además vive en el plugin `tool-catalogue`, no en el núcleo. Propuesta: la clave de `~/.oozx/games/<clave>/` es **el id del catálogo** cuando la huella lo reconoce (`GameLibrary.identify`), y si no, el **hash del contenido** (como dice la aprobación); se muda al id cuando aparece. D4 queda: la huella *decide* quién es; el id es la clave guardada. Corregir D4, D5, D6, la fase 1 y el riesgo "si la huella cambia".
2. **El núcleo no sabe calcular la identidad.** La fase 1 necesita que el armador le pregunte la identidad a un rol (ya existe `WhatGameThisIs`, en el kit) y los tests de la fase 1 ("el mismo dato como rzx, como z80 y desde otra carpeta") usan un rol de prueba. La identidad real llega en la fase 5. Igual pasa con la foto del rzx: el núcleo no lee rzx; sacar la foto tiene que ser un rol que responde el plugin rzx (`RzxSession.snapshotFileOf`). El test de fase 1 "un .rzx da la foto" va con un rol falso.
3. **No hay "gfx elegido global" guardado.** Hoy `chosen` está solo en memoria; la "migración del global" de la fase 2 y del riesgo no tiene nada que leer. Sacar esa migración y anotar el cambio de comportamiento (el elegido ya no pasa al juego siguiente).
4. **La fase 7 no tiene chequeos de extensión que borrar.** TapeMapping, Beta128Mapping e Interface1Mapping guardan y reponen el medio de la sesión (`Medium.inFile`); IdeChannel y MmcCard validan por contenido. Las extensiones de dispositivos están en los formatos (`TapFormat.reads`, etc.) y ahí tienen que quedar (formats-over-visitable-machine). `KindOfFile` debería preguntar a los formatos enchufados (como ya hace `DownloadAndUnzip.aSnapshot`, `:223-227`) en vez de repetir extensiones. La fase 7 se reduce a "entregar el archivo real del juego al abrir" y se puede juntar con la 3; corregir el criterio de la fase 9 para que los `reads(File)` de formatos no cuenten.
5. **Cerco sella solo interfaces.** `Desk.Game`, `DownloadAndUnzip` y `OOZxConfiguration` son clases y no están en la superficie; la fase 6 no necesita firma por `OOZxConfiguration`. Pero `DownloadAndUnzip` estático lo usan tool-games y tool-catalogue publicados: agregarlo a D9 (puentes) y a la fase 9.
6. **Más duplicaciones que las anotadas:** "mismo nombre al lado" son 4 lugares y "¿es zip?" son 5 (§2).
7. **Spec256 publicado no trae `ColoursOfAGame`**; usa `TheSameGameElsewhere.with` desde `Spec256Peripheral`. Cuando la fase 2 publique Spec256 nuevo, el puente de `with` puede seguir hasta la fase 9.
8. **Nombre del entregable**: el plan dice `el-juego-inventario.md`; este archivo es `el-juego-fase-0-inventario.md`.
9. Orden de fases: se mantiene. La 7 se achica y puede ir junto con la 3.

## Pendiente para fase 1

- Decidir la forma del rol de identidad (¿`WhatGameThisIs` con el juego o uno nuevo?) dentro de la misma propuesta cerco.
- Decidir si el rol "sacar la foto de lo que trae" es genérico (rzx, zip) o si zip lo resuelve el armador y rzx el plugin.
