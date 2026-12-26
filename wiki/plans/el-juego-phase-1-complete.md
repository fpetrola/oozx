## Phase 1 Complete: El juego como objeto, con sus datos

Abrir y cargar pasan por `TheGame`, que llega entero hasta los dispositivos. Incluye los primeros pasos de las fases 3 y 4 y los ajustes D14 a D16. Falta de la fase 1: los datos al lado de otra copia conocida.

**Files created/changed:**
- `machine/core`: `games/` (`TheGame`, `GameData`, `GameDataSource`, `Carrier`, `WhoTheGameIs`, `Shelf`, `ShelfHere`, `AGame`), `DownloadAndUnzip`, `StartsAMachineOn`, `FilesOfItsOwn`
- `machine/media/snapshot`: `Snapshots` (con `ASnapshotStartsAMachine` adentro), `CarriedInASnapshot`
- `machine/app`: `ZXSpectrumDesktopApp`, `OOSpectrumLauncher`

**Functions created/changed:**
- `TheGame#dataOf`, `#keep`, `#isTheSameAs`, `#fileHandedTo`; `GameData#with`; `StartsAMachineOn#start(Speccy, TheGame)`; `FilesOfItsOwn#beside(TheGame)`
- `DownloadAndUnzip.fetchAll(String)` reusa lo bajado de internet; `downloadFile` rechaza páginas web

**Tests created/changed:**
- `ShelfTest`, `WhatASnapshotCarriesTest`, `TheChosenGameReachesTheDevicesTest`, `TheDeskKeepsTheChosenGameTest`, `FilesOfItsOwnTest`, `DownloadChoiceTest`

**Review Status:** APPROVED en la tercera revisión. Los cuatro detalles menores que siguieron pasaron la batería y la auditoría, sin otra revisión.

**Git Commit Message:**
```
feature: el juego elegido llega a los dispositivos

- TheGame reúne el archivo real y los datos de cada plugin
- Abrir y cargar arman el juego en un solo lugar, Shelf
- Un dato viene con sus acompañantes, sin mezclar conjuntos
- Lo bajado se reusa; un zip roto o una página web no quedan
```

Aparte, `GeneratedSpectrumZ80.java`:
```
chore: núcleo generado al día con el modelo
```
