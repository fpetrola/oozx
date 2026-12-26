## Phase 2 Complete: Spec256 le pide sus colores al juego

Spec256 ya no busca archivos: le pide al juego los conjuntos de colores, vengan de al lado, de adentro, de lo guardado o de otra copia. El combo dice de dónde sale cada uno y la elección se recuerda por juego.

Está sin commitear en el worktree `oozx-plugins-spec256` (rama `spec256-el-juego`). Necesita el núcleo con el paquete `games`, que no está en el 0.1.7 publicado.

**Files created/changed:**
- devices/spec256: `ColoursOfAGame`, `Spec256Peripheral`, `Spec256Frame` (+357 / -330, neto +27)
- tools/mappings: solo el test `WhatIsPluggedInComesBackTest`

**Functions created/changed:**
- Los colores elegidos se guardan con `game.keep("spec256", "chosen", archivos)`; un guardado sin `gfx` se ignora.
- `rom0.gfx` es el último recurso, detrás del `.gfb` del juego, como antes.
- "Its own" vale para el juego cargado, aunque la lista todavía no esté.

**Tests created/changed:**
- Nuevos: `TheColoursAGameKeepsTest`, con `AHomeOfItsOwn` y `AGameThatCountsWhatItIsAsked`
- Modificados: siete clases de spec256 y una de mappings

**Verificación (2026-12-24):**
- Batería completa de dispositivos, antes de los tres detalles finales: 981 tests, 1 error, `TagsOfARecordingTest` por el límite de 60 s.
- Después de los detalles: Spec256, mappings y el módulo que junta todos los dispositivos, BUILD SUCCESS sin el límite de tiempo. `TagsOfARecordingTest`: 3 tests bien en 165 s, con la máquina cargada.
- tool-map: `threeWeeksInParadise` falla igual en HEAD; no es de esta fase.
- **Sin hacer:** probar el combo en el emulador real.

**Review Status:** APPROVED. Los tres detalles posteriores tienen test, pero no pasaron por otra revisión.

**Git Commit Message:**
```
feature: Spec256 le pide sus colores al juego

- Los conjuntos salen del juego: al lado, adentro, guardados o de otra copia
- El combo muestra el origen y la eleccion se recuerda por juego
- rom0.gfx sigue siendo el ultimo recurso, detras del gfb del juego
```
