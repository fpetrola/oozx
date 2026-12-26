## Phase 5 Complete: Grabaciones y catálogo usan el juego

El juego da la grabación y la foto que trae adentro; nadie más la saca del `.rzx`. Una grabación y su foto suelta son el mismo juego, y Spec256 encuentra los colores de una grabación preguntándole al juego. Todo está en el worktree `oozx-plugins-rzx`, junto con la fase 2.

**Files created/changed:**
- libs/rzx: `RzxSession`, `RecordingStart`
- tools/rzx: `CarriedInARecording` (nueva, rol `Carrier`), `RzxFrame`
- tools/games: `TheGamesKnown` (rol `WhoTheGameIs`), `TheSameGameOnThisMachine`
- devices/spec256: `ColoursOfAGame`, `Spec256Peripheral`, `Spec256Frame`
- `pom.xml` (plugdesk 0.1.7, temporales de los tests en `target`), `libs/pom.xml`, `MakeFixtures`

**Tests created/changed:**
- `ARecordingCarriesItsStartTest`, `ARecordingIsTheGameItStartsFromTest`, `TheColoursOfARecordingTest`, `TheColoursAGameKeepsTest`

**Batería completa de plugins (2026-12-25):** 2193 tests, 53 salteados, 2 fallas.
- `aPlaceWithNoColoursSaysSo`: nuestra, corregida; después pasaron `libs/rzx`, `tools/rzx`, `devices/spec256` y `devices/all`, salvo los límites de tiempo de abajo.
- `threeWeeksInParadise` (mapa): anterior a este plan, con los mismos números.

**Velocidad:** `TagsOfARecordingTest` y `AGameFor128KPlaysInItsColoursTest` se pasan de 60 s con la máquina cargada, también con la versión commiteada. Procesador en tres corridas: 203, 241 y 337 s contra 209, 212 y 500 s; y 75, 77 y 83 s contra 74, 77 y 80 s. Sin diferencia apreciable.

**Review Status:** APPROVED los casos graves en la segunda vuelta; los últimos arreglos chicos los leyó Dodo, sin otra vuelta de la revisora

**Sin verificar:** el escritorio real con los plugins instalados, Windows, dos usuarios de la misma máquina.

**Al publicar:** necesita el núcleo nuevo; `tool-rzx`, `tool-games` y Spec256 salen juntos.

**Git Commit Message:** (la fase 2 comparte archivos de Spec256: van en un solo commit)
```
feature: grabaciones y colores salen del juego

- Spec256 le pide al juego sus colores y recuerda los elegidos
- El juego abre una grabación y da la foto que trae adentro
- Una grabación y su foto suelta son el mismo juego
- Abrir dos veces una grabación no deja archivos temporales
```
