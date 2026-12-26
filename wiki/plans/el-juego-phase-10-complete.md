## Phase 10 Complete: Los colores de un repositorio, bajados al elegirlos

Spec256 ofrece en su lista los colores que hay en `mvvproject/Spec256-Games` para el juego abierto, con el nombre de quien los hizo. Abrir un juego y ver la lista no usa la red; se bajan al elegirlos, se comprueban con su sha256 y quedan recordados para ese juego. Nunca se ponen solos.

**Files created/changed:**
- oozx: `GameData.isHere()` (firma 0028), test en `ShelfTest`
- oozx-plugins: `tools/remote-data` (plugin nuevo: `RemoteRepository`, `spec256-games.json` con 36 juegos), `tools/pom.xml`
- oozx-plugins: `devices/spec256` (`ColoursOfAGame`, `Spec256Peripheral`, `Spec256Frame`)
- oozx-plugins: `tools/catalogue/.../catalogue.json` (3 huellas nuevas, 4 con dos copias unidas)

**Tests created/changed:**
- `RemoteRepositoryTest`, `TheColoursThatAreElsewhereTest`, `TheNarrowWindowTest`
- Módulos: spec256 223 (sin los tres largos), remote-data 9, catalogue 41 (1 salteado), 0 fallas

**Review Status:** dos revisiones. La segunda dejó un error (elegir en pausa) y tres detalles, corregidos con test en rojo y leídos por Dodo; la revisora no volvió a mirar esa última vuelta.

**Probado en el escritorio real:** Atic Atac con los colores del disco y los del repo en la misma lista; elegir los del repo los bajó (4 archivos, sin el juego), los puso y los recordó. Lo corregido después (pausa, ancho de la lista) no se volvió a ver en pantalla.

**Antes de publicar:**
- El repo no tiene licencia: escribirle al autor. El plugin no copia nada suyo, lleva nombres, sha256 y créditos.
- Tiene que salir junto con un Spec256 más nuevo que el 0.1.7 publicado, que no conoce `isHere()` y bajaría los colores solo.
- Confirmar el número de Game Over 2 (0001958): ZXDB le da ese nombre a Phantis.
- Si se regenera el catálogo, copiar antes el publicado al directorio de trabajo, o se pierden las huellas agregadas.

**Git Commit Message (oozx):**
```
feature: saber si un dato del juego ya está acá

- GameData.isHere() lo dice sin bajar ni leer nada
```

**Git Commit Message (oozx-plugins):**
```
feature: colores de Spec256 desde un repositorio

- La lista ofrece los del repo, con su autor
- Se bajan al elegirlos y quedan recordados
- Gana siempre lo último que se eligió
- Suma huellas de juegos que no se reconocían
```
