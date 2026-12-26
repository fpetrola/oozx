## Fase 7 completa: varias cintas por juego, y grabar y continuar una partida

La casetera ofrece las otras cintas del juego (7b). La barra de la máquina tiene un botón que graba lo que se juega y, con el clic derecho, sigue desde donde terminó la última grabación, con los medios como quedaron (7c).

**Núcleo (oozx), firmas 0026 y 0027:**
- `Desk.gameOn(EmulatorWindow)`, `GameData.fileHandedTo(..)`
- `MachineChangeListener.aboutToChange()`: la máquina avisa, todavía entera, antes de un reset o de elegir modelo
- `EmulatorInternalFrame.dispose` y `keepTheSession`: las herramientas se enteran antes de que la máquina se desarme, y también al salir (`WhatIsPluggedIn.closed`, `ToldAMachineGoes`)
- `DownloadAndUnzip.replaceIfChanged`: un zip local no se reescribe si no cambió

**Plugins (`oozx-plugins-rzx`):**
- `tools/cassette`: `FromTheGame` (nueva), `CassetteFrame`; `devices/tape`: `Cassettes.endings()`
- `tools/rzx`: `RecordingTool` (nueva), icono `record.svg`; `libs/rzx`: `RzxRecorder` acepta la foto inicial que le den

**Tests:** `TheOtherTapesOfTheGameTest`, `ATakeOfTheGameTest`, `ADiskMachine` (ayuda), `TheToolsAreToldTheMachineGoesTest`, `SavingBringsTheMachineBackTest`, `ShelfTest`.

**Revisión:** 7b aprobada; 7c aprobada en la segunda vuelta. El último arreglo (salir mientras se corta una toma) lo leyó Dodo, no la revisora.

**Batería de los plugins (corta, sin los 14 tests largos de mapa, trazas y Spec256):** 2204 tests, 52 salteados, 0 fallas.

**Queda sin cubrir:**
- Disquetes y microdrive no ofrecen los otros medios del juego.
- Pokes y cambio de procesador durante una toma: se reproduce distinta, sin aviso.
- Cambiar un cartucho o enchufar un equipo durante una toma: "Continue" puede arrancar mal (leído, no reproducido).
- Máquina sin juego, cortada por un reset justo al salir: se pierde la toma.
- Una grabación hecha con oozx lleva adentro rutas del disco de quien la hizo.
- Nada se vio en el escritorio real, ni en Windows o Mac.

**Mensaje de commit, oozx:**
```
feature: la máquina avisa antes de cambiar o irse

- Un oyente de la máquina se entera antes de un reset o de otro modelo
- Las herramientas se enteran antes de que la máquina se desarme, y al salir
- El escritorio dice qué juego hay en una máquina
- Un zip local ya no se reescribe si no cambió
```

**Mensaje de commit, plugins:**
```
feature: grabar y continuar una partida

- Un botón graba lo que se juega y lo guarda con el juego
- Se puede seguir desde el final, con el disco como quedó
- La toma se corta y se guarda ante un reset o cambio de modelo
- La casetera ofrece las otras cintas del juego
```
