## Phase 9 Complete: Se retira lo viejo

oozx deja de tener las formas de antes del objeto juego: `Desk.Game`, una ruta o un `File` suelto. Todos piden y reciben `TheGame`, o lo que el catálogo sabe de él. Con esto se termina el soporte de los plugins 0.1.x: oozx y los plugins salen juntos como 0.2.0.

La primera parte (lo que nadie llamaba) está en `el-juego-phase-9a-complete.md`.

**Archivos cambiados, oozx:** `ZXSpectrumDesktopApp`, `OOSpectrumLauncher`, `Desk`, `WhatGameThisIs`, `AboutAGame`, `Opens`, `EmulatorWindow`, `StartsAMachineOn`, `BesideTheGame`, `TheSameGameElsewhere`, `FilesOfItsOwn`, `DownloadAndUnzip`, `OOZxConfiguration`, `Snapshots`, `doc/plan-escritorio.md`.

**Archivos cambiados, plugins:** los que usaban esas formas (juegos, pokes, cintas, Spec256).

**Se fue:** `Desk.Game` y lo que lo recibía, los dos `play`, `openSaved(String, String)`, `gameIn(String)`, `beside(String)`, `isBeside`, `anythingBeside`, `with(String, …)`, `machineFor(File)`, `start(…, File)`, `Opens.open(File, String, String)`, `removeFavorite`, `fetchAll`.

**Nuevo (firma 0029):** `Desk.keep(EmulatorWindow)`, `Desk.openSaved(entrada)`, `WhatGameThisIs.gameIn(TheGame)` y `show(TheGame)`, `AboutAGame.howMany` y `page` por catálogo, `StartsAMachineOn.machineFor(TheGame)`.

**Tests agregados:** en `TheDeskKeepsTheChosenGameTest`, la estrella conserva el título del historial (también con el archivo borrado) y guarda la grabación que mueve la máquina; en `TheOldAndTheNewWaysAnswerTest`, quien arranca una máquina sin opinión.

**Revisión:** la revisora pidió corregir dos errores, uno de la fase 8 y uno de la 9. Se corrigieron con su test en rojo primero. Las correcciones las leyó Dodo; no volvieron a la revisora.

**Resultados:** oozx 3883 tests, 0 fallas, 36 salteados. Plugins, batería corta en dos tandas: la primera (módulos 1 a 80) se cortó por falta de espacio en `/tmp`, con todos esos módulos sin fallas; la segunda (81 a 88 más el arreglo del mapa) 521, 0 fallas. Los largos de mapa, trazas y Spec256 no se corrieron, por decisión de Fernando.

**Queda sin cubrir:**
- Un plugin 0.1.x que oozx no trae adentro (de otra persona, o retirado) carga y falla con `NoSuchMethodError` al usarlo, sin aviso previo.
- `TheOldAndTheNewWaysAnswerTest` conserva un nombre que ya no dice lo que prueba: cuatro propuestas firmadas lo nombran.
- Exención 1 de cerco (puente para `Opens` en `MachineFrame`): ya no cubre nada. Sacarla es de Fernando.

**Mensaje de commit, oozx:**
```
refactor!: el escritorio solo habla de juegos

- Salen Desk.Game y las formas por ruta o File
- La estrella guarda el juego de la ventana, con su título
- Deja de soportar los plugins 0.1.x
```
**Mensaje de commit, plugins:**
```
refactor!: los plugins reciben el juego y nada más

- Usan las formas nuevas del escritorio; piden oozx 0.2.0
- El mapa busca por color aunque el archivo ya no esté
```
