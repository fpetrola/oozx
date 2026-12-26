## Phase 4 Complete: Los reproductores y los roles reciben el juego

Quien abre un archivo (casetera, grabaciones, cartuchos) recibe el juego elegido y no un archivo suelto. Los plugins publicados siguen andando: lo nuevo llama a lo viejo por defecto.

**Files created/changed:**
- machine/core: `TheGame`, `AGame`, `Shelf`, `ShelfHere`, `Download`, `DownloadAndUnzip`, `BesideTheGame`, `TheSameGameElsewhere`
- machine/devices/kit: `Opens`, `WhatGameThisIs`, `MachineFrame`
- machine/app: `ZXSpectrumDesktopApp`, `pom.xml` (`mockito-core`, solo para tests)

**Functions created/changed (firma cerco 0019):**
- `TheGame.offeredTo`, `BesideTheGame.isBeside(TheGame)`, `TheSameGameElsewhere.with(TheGame, String)`, `Download.onThisDisk`, `Opens.open(TheGame, File, String, String)`, `WhatGameThisIs.gameIn(TheGame)`

**Tests created/changed:**
- `TheDeskKeepsTheChosenGameTest` corre sin pantalla (antes 0 tests): 16, 1 salteado
- `ShelfTest`: 61, con direcciones `file:` y archivos ilegibles
- Batería completa (`machine/app`, `machine/bridge` y lo que usan): BUILD SUCCESS, 0 fallas

**Review Status:** APPROVED en la tercera vuelta, con dos menores anotados en el plan para la fase 5

**Sin verificar:** abrir a mano en la ventana real, los plugins publicados reales, Windows.

**Git Commit Message:** (comparte archivos con las fases 1 y 3; si van juntas, sumar estos puntos a ese commit)
```
feature: los reproductores reciben el juego

- Opens y los roles de los plugins reciben TheGame, con puente a lo anterior
- Download decide si una dirección es un archivo de este disco
- El origen elegido llega al reproductor, también desde favoritos
- Los tests del escritorio corren sin pantalla
```
