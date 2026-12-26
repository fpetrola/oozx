# El juego: estado

Plan: `wiki/plans/el-juego-plan.md`

## Tabla de estado

| Fase | Objetivo | Estado |
|------|----------|--------|
| 0 | Inventario de consumidores, duplicaciones y firmas públicas usadas por plugins | ✅ Hecho (b0f7e9a en oozx-plugins-analisis) |
| 1 | `TheGame`, armador y datos de cada plugin por juego con fuentes enchufables (al lado, adentro, guardado) [cerco] | ✅ Aprobada en la tercera revisión, sin commitear (falta: datos al lado de otra copia) |
| 2 | Spec256: `ColoursOfAGame` sobre los datos por juego, combo con origen y gfx elegido por juego [plugins] | ✅ Aprobada, tests completos, sin commitear — falta probar el combo en el emulador real |
| 3 | Abrir/cargar/openRecording pasan por el juego [cerco] | ✅ Aprobada e instalada, sin commitear — `app` espera el cambio de una palabra en plugdesk; queda `MakeFixtures` en plugins |
| 4 | Puentes con default para los roles con String; `BesideTheGame` sin estáticos [cerco] | ✅ Aprobada, firmada (0019) e instalada; plugdesk 0.1.7 publicado y en uso |
| 5 | RzxSession, TheGamesKnown y la huella usan el juego [plugins] | ✅ Aprobada; batería de plugins corrida, sin commitear |
| 6 | Buscador, recientes y favoritos guardan y entregan juegos | ✅ Aprobada; batería completa corrida, sin commitear — falta probarla en pantalla |
| 7 | (juntada con la 3) | — |
| 7b | Varios medios por juego (depende de 3) | ✅ Aprobada para cintas; disquetes y microdrive postergados |
| 7c | Continuar una grabación, con los medios como quedaron (D18; depende de 5 y 7b) | ✅ Aprobada |
| 8 | tools/map guarda y lee su JSON como datos por juego [plugins] | ✅ Hecha y corregida (los colores del mapa) |
| 9 | Retirar firmas con String, `Desk.Game` viejo y estáticos [cerco] | ✅ Hecha y corregida; firmada 0029 |
| 10 | Fuente remota: repo de GitHub con los gfx de Spec256 [plugins] | ✅ Aprobada; publicarla espera a hablar con el autor del repo |

## Revisión (2026-12-24)
Lo hecho de las fases 1, 3 y 4 se revisó después de escrito: NEEDS_REVISION. Las propuestas 0012, 0013 y 0014 están firmadas y no queda ninguna pendiente (lo que sigue más abajo sobre la firma de `Shelf#create()` es viejo).

Confirmado leyendo el código (los tres primeros los reprodujo además la revisora):
1. `ShelfHere.brought` toma "la carpeta existe" como "ya se bajó", y `fetchAll` la crea antes de bajar: una descarga fallida de un zip no se reintenta nunca.
2. La lectura de lo ya bajado mira un solo nivel y no filtra como `fetchAll`: un zip con subcarpetas falla la segunda vez.
3. `placeFor` ignora lo que va después de `?`: `get.php?id=2` devuelve lo de `id=1`.
4. `AGame.dataOf` falla con una ruta relativa sin carpeta.
5. `AGame.movedTo` deja sin encontrar lo guardado por contenido si la carpeta del id ya existe.
6. `Snapshots` arma otro juego desde la ruta ya extraída: se pierde qué se eligió.
7. "Adentro" y "al lado" solo encuentran lo que se llama igual; `companions` de `ShelfHere.of` se llena y no se usa.
8. `keep` acepta nombres con `../`.

Falta de la fase 1: los datos al lado de cualquier otra copia conocida del juego.

## Retomado (2026-12-24)
Plan movido de oozx-plugins-analisis a `oozx/wiki/plans`. Fernando aprobó todas las correcciones del §5 del inventario (ya aplicadas en el plan) y decidió: identidad por `WhatGameThisIs` con el juego; lo que un archivo trae adentro es un rol genérico (D6b).

**Last Action:** las 10 fases terminadas y el cierre escrito en `el-juego-complete.md` (2026-12-25).

**Antes:** Fase 1 (2026-12-24): paquete `com.fpetrola.oozx.games` en machine/core. Superficie firmada en la propuesta 0012: `TheGame` (fileHandedTo, isTheSameAs, dataOf, keep), `GameData`, `Shelf` (el armador: of(String)), y tres roles para plugins: `WhoTheGameIs` (identidad, clave = id del catálogo), `Carrier` (lo que un archivo trae adentro, D6b) y `GameDataSource` (fuentes como la remota). Implementación sin superficie: `ShelfHere`, `AGame`, `ZipCarrier` (zip del núcleo, reusa `DownloadAndUnzip.fetchAll`), `DataFound`. `ShelfTest` 11/11 verde, auditoría verde. Sin commitear.

**Decisiones tomadas en la fase 1:**
- Los nombres `GamesAtHand`/`WhatAFileCarries` los rechazó cerco (plural-name): quedaron `Shelf` y `Carrier`.
- Un plugin pide datos por tipo (`dataOf("gfx")`, la terminación del archivo), como ya hace `TheSameGameElsewhere`; el núcleo no sabe qué es un gfx.
- La fuente "adentro" es lo que quedó al lado del archivo real después de sacarlo del zip; "al lado" es lo que está al lado del archivo elegido.
- `ShelfHere` no tiene constructor público: cerco no deja proponer entradas al módulo con el sello por interfaces. Cómo consigue la app el armador (probablemente por el injector de Guice) se decide en la fase 3, que es la primera que lo usa.
- `KindOfFile` se mueve a la fase 3: en la fase 1 nadie lo usaba, y el armador eligió el archivo con `DownloadAndUnzip.chooseLoadable`, que ya existía.

**Fase 3, primer paso (2026-12-24):** `ZXSpectrumDesktopApp.load` (l.1103) pide el juego con `Shelf.create().of(path)` en lugar de `new DownloadAndUnzip().unzip(path)`; una dirección ya bajada no se vuelve a bajar. Se borraron `DownloadAndUnzip.unzip` y su `main` (ningún plugin publicado en ~/.oozx/plugin-cache los usa; autopsia unpromised-member completa). `DownloadChoiceTest` usa el armador. ShelfTest 12/12 y DownloadChoiceTest 9/9 verdes. La propuesta `Shelf#create()` está completa en `.cerco/surface/pending/proposal.md`: falta la firma (el clasificador de auto mode bloqueó la escritura en la fifo). Hasta la firma, `mvn install` de core falla por el check de cerco.

Falta en la fase 3: `open(String)` con zip (l.400) y `openRecording` (l.1061) y `playRecording` (l.887) siguen sacando partes de zips por su cuenta, porque le preguntan a la persona qué parte abrir y el armador todavía no sabe preguntar; `SnapshotFormat.carriedBy`; `KindOfFile`.

**Relevado para la fase 4 (2026-12-24):** los plugins publicados (~/.oozx/plugin-cache) llaman a los estáticos de `BesideTheGame` (`whatIsBeside`, `anythingBeside`, `kindsBeside`) y a `isBeside`: no se pueden sacar hasta la fase 9, solo deprecar y delegar. El único que avisa a los dispositivos es `Snapshots.java:209` (`device.beside(url)`), y le llega una ruta suelta: para que `FilesOfItsOwn` reciba el juego, el juego tiene que viajar por la carga (`mockCore.apply(local, machine)` en `ZXSpectrumDesktopApp.load`) hasta `Snapshots`. Ese recorrido es el próximo paso real de 3+4; agregar las versiones con juego de los roles antes de eso deja métodos sin nadie que los llame.

**Fase 4, primer paso (2026-12-24):** en lugar de pasar el juego por toda la carga, `Snapshots.whateverKeepsFilesBesideIt` le pide el juego al armador con la ruta que carga y se lo da al dispositivo: `FilesOfItsOwn#beside(TheGame)`, que por defecto le pasa la ruta real a los dispositivos publicados (propuesta 0014 firmada). Batería de oozx verde (core, host/input, machines, media/snapshot, devices/kit, app: 245 tests, 3 salteados).

**Hecho después de la revisión (2026-12-24):** los 8 hallazgos corregidos; D14 (`GameData#with`), D15 (`dataOf("rzx")`) y D16 (`StartsAMachineOn#start(Speccy, TheGame)`) implementados; propuesta 0015 firmada por la fifo, con autorización de Fernando.

**Espera a Fernando:** una auditoría de cerco corrida con el código a medio hacer borró de la línea base el ciclo de paquetes que ya estaba en HEAD. El ciclo es el mismo; la línea hay que reponerla en `.cerco/sealed/baseline/no-package-cycles.txt`, y eso no lo puede hacer un agente.

**Segunda revisión (NEEDS_REVISION, batería 263 tests verdes):** abrir un zip local desde el menú pierde el zip y con él los colores; una descarga mala queda guardada para siempre; `movedTo` mezcla conjuntos; `CarriedInASnapshot` falla con dos cargas a la vez. Pendiente para después: elegir una parte de un zip con varias y no perder el zip; el juego se arma dos veces por carga; datos al lado de otra copia conocida.

**Tercera revisión: APPROVED.** Cerrados además cuatro detalles menores; núcleo instalado en ~/.m2 (279 tests, 3 salteados). Resumen y mensajes de commit en `el-juego-phase-1-complete.md`.

**Next Action:** de Fernando: commitear y publicar (ver `el-juego-complete.md`).

Antes decía: Fase 2 en oozx-plugins: Spec256 sobreescribe `beside(TheGame)` y pide `game.dataOf("gfx")` (necesita core 0014 instalado en ~/.m2, ya está; `ColoursOfAGame` está commiteado en oozx-plugins-analisis rama mapas-analisis, no en main: decidir dónde se hace). Después, en la fase 3, abrir zips y grabaciones con elección de parte, y en la 4, `isBeside`/`with` con el juego y deprecar los estáticos de `BesideTheGame`.

**Antes de publicar Spec256:** el paquete `games` no está en el core 0.1.7 publicado. Hay que subir la versión del núcleo y exigirla en el plugin; si no, falla en la app instalada.
