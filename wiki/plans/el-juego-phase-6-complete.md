## Fase 6 completa: el buscador, los recientes y los favoritos entregan juegos

Cada resultado, favorito o entrada del historial arma un `TheGame` sin bajar ni leer nada, y ese mismo objeto llega hasta la máquina. Además, oozx aprende a reconocer los juegos que se bajan del buscador.

**Batería completa de los plugins:** 2246 tests, 53 salteados, 1 falla: `threeWeeksInParadise` (mapa), anterior a este plan y con los mismos números.

**Núcleo (oozx), firmas 0020 a 0025:**
- `TheGame`: `inTheCatalogue()`, `origin()`, `isHere()`, `part()`, `machine()`, `onMachine(String)`; `InTheCatalogue.of(..)`
- `Shelf.of(origen, quién elige la parte, datos del catálogo)`; `Download.isHere()`
- `Desk.open(TheGame, Runnable)`, `Desk.choosePart(..)`: cancelar no abre nada
- `KeepsGames` (`keep`, `keeps`, `forget`, `played`) y `KeptGame` (`on`, `onMachine`), en `OOZxConfiguration`
- El historial está prendido y no guarda el estado de la máquina
- Se borraron `PokModState` y `appliedPokes`

**Plugins (oozx-plugins-rzx):**
- `tools/games`: `GameSearchResult`, `GamesFrame`, `GameCard`, `FavoritesFrame`
- `tools/catalogue`: `GameLibrary.learn/askUnknown`, `LocalGames.learn`, `GameFingerprint.writeWhole`, `CatalogueBuilder aprendidos <catálogo>`

**Tests nuevos:** `OpeningHandsTheGameTest`, `LearningWhatIsBroughtDownTest`; ampliados `FavoritesTest`, `TheDeskKeepsTheChosenGameTest`, `ShelfTest`.

**Revisión:** APPROVED (paso 4 en la tercera vuelta, aprendizaje de huellas en la segunda).

**No se hizo:** el paso 5 (sacar el estático de `LocalGames`): sumaba líneas sin ganancia.

**Sin probar:** el escritorio en pantalla, Windows y Mac, y los plugins publicados 0.1.7 contra este núcleo.

**Mensaje de commit, oozx:**
```
feature: buscador, favoritos e historial entregan juegos

- Un juego sabe su título, su máquina y si ya está bajado sin tocar el archivo
- Favoritos e historial guardan origen, parte y máquina, y se reabren igual
- El historial vuelve a anotar lo que se abre, sin guardar el estado
- Cancelar la pregunta de qué parte abrir no abre nada
- Usa plugdesk 0.1.8
```

**Mensaje de commit, oozx-plugins:**
```
feature: el buscador abre juegos y aprende los que baja

- Resultados, favoritos y recientes se abren por un solo camino
- La estrella habla de su parte y confirma antes de quitar varios
- La huella de un juego bajado se guarda y reconoce otras copias
- Comando para pasar lo aprendido al catálogo que se publica
```

`GeneratedSpectrumZ80.java` va aparte: `chore: núcleo generado al día con el modelo`.
