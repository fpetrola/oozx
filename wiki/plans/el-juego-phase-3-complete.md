## Phase 3 Complete: Abrir y cargar pasan por el juego

El escritorio y el lanzador arman el juego una sola vez, en `Shelf`, y ese mismo objeto llega hasta quien arranca la máquina. Bajar y descomprimir tiene un solo dueño, `DownloadAndUnzip`, que anota qué trajo cada zip y no toca los archivos de la persona.

Sin commitear. Comparte archivos con la fase 1, así que van en el mismo commit.

**Files created/changed:**
- core: `games/{AGame,TheGame,GameData,Shelf,ShelfHere,Carrier}`, `speccy/media/{Download,DownloadAndUnzip}`
- app: `ZXSpectrumDesktopApp`, `OOSpectrumLauncher`; se borra `Chosen`
- spectrum: `SnapshotFile`, `SnapshotZ80`, `SnapshotSaver`

**Functions created/changed:**
- `Download.of(direccion).brought()`: todo lo que trajo una dirección (firma 0018)
- `Shelf#of(String, Function)`: el juego de una parte elegida de un zip (firma 0017)
- `SnapshotFile#load(byte[])`: el lector viejo recibe el contenido (firma 0017)

**Tests created/changed:**
- `ShelfTest` (55), `TheOldReaderTakesTheContentTest`, `TheDeskKeepsTheChosenGameTest`, `DownloadChoiceTest`

**Verificación (2026-12-25):**
- Batería completa del núcleo, app, bridge y núcleo generado: BUILD SUCCESS, pero `TheDeskKeepsTheChosenGameTest` corrió 0 tests por no haber pantalla; se arregla en la fase 4. Después entró `Download`; se repitieron los ocho módulos que lo usan, sin fallas.
- Instalado en `~/.m2`: todo menos `app`.

**Pendiente:**
- cerco: `no-cast` en `ZXSpectrumDesktopApp.java:527`. Se va si `Mdi.area()` de plugdesk devuelve `JDesktopPane`; espera permiso de Fernando para publicar. Hasta entonces `app` no se instala.
- plugins: pasar `MakeFixtures` a `load` y borrar `SnapshotZ80.loadFromBytes`; va con la rama `rzx-el-juego`.
- Sin probar en la ventana real: menús, recientes y favoritos.

**Review Status:** APPROVED

**Git Commit Message:** (junto con la fase 1)
```
feature: el juego elegido llega a los dispositivos

- TheGame reune el archivo real y los datos de cada plugin
- Abrir y cargar arman el juego en un solo lugar, Shelf
- Un dato viene con sus acompanantes, sin mezclar conjuntos
- Un solo dueno de los zips, que recuerda que trajo cada uno
```
