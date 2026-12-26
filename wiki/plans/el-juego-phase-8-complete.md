## Phase 8 Complete: Lo que el mapa calcula, guardado con el juego

Las cajas por color que calcula la ventana del mapa se guardan como datos de ese juego, en lugar de en una carpeta propia. Guardar la X, la Y y las salas por juego pasó al plan del mapa por decisión de Fernando.

**Files created/changed:** `tools/map`: `ColourCache`, `ByColour`, `LiveMap` (3 líneas), `MapFrame`

**Tests created/changed:** `TheColoursAreOneMoreSourceTest` (otro snapshot inicial no usa las cajas; sin juego no falla) y otros 4 adaptados. 29 de 29 en los cortos; los largos del mapa no se corrieron.

**Neto:** 16 líneas menos de producción. Se reusó `TheGame.keep`/`dataOf` y `Desk.gameOn`.

**Review Status:** leída por Dodo; la revisora la mira junto con la fase 9.

**Queda sin cubrir:**
- Lo guardado antes en `~/.oozx/map/colours` no se usa más: se vuelve a calcular una vez. Se puede borrar.
- Al reabrir oozx con la sesión, la máquina no sabe su juego y no guarda (límite de la 7b).
- `ByColour` sigue usando un `.rzx` temporal, porque `ColouredBoxes` y `RzxSession` piden un archivo.
- No se vio en el escritorio real.

**Git Commit Message (oozx-plugins):**
```
refactor: el mapa guarda sus colores con el juego

- ColourCache usa los datos del juego
- Sale su carpeta propia y la escritura a mano
```
