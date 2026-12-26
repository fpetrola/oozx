# Fase 10: colores de Spec256 desde un repositorio remoto (diseño, 2026-12-25)

## Lo medido (clon en `~/detodo/spectrum/Spec256-Games`, commit `918b349`, 2020-06-02)

**Qué trae.** 37 carpetas, un juego por carpeta, todos los archivos de datos con el mismo nombre base.
- 30 carpetas con `.gfx` suelto (393216 bytes) y `.sna` (3 son 128K). Acompañantes según la carpeta: `cfg`, `b00`..`b06`, `gfa`, `gfb`, `gf0`..`gf7`.
- 7 carpetas con solo un `.ezx` (Dizzy 2, Exolon, Gun Runner, Head Over Heels, Highway Encounter, Mad Mix 2, Pac Mania). El gfx está adentro y `SnapshotFormat.carriedBy` ya lo saca.
- 4 carpetas tienen las dos cosas (Bruce Lee, Chuckie Egg, Cybernoid 2, Renegade) y el `gfx` **no es igual** byte a byte.
- Ningún `.z80`. Ningún `.ezx` es un zip. 3 carpetas traen `ROM0.GFX` (colores de la ROM).
- `Sink Feel` y `That Sink Filling` tienen el mismo `.sna`: son un juego con dos coloreados.

**Tamaño por juego.** Suelto: de 430 a 1280 KB (384 KB de `gfx` más 48 de `sna` más extras). `.ezx`: de 110 a 150 KB.

**Entran en la forma de `GameData`:** las 37. Nombre = carpeta, contenido = `gfx`, acompañantes = el resto. `ROM0.GFX` no tiene el nombre base: se entrega como `gfb` cuando no hay `gfb` propio.

**Identificación** (catálogo que viene con oozx, 4922 juegos, sobre el `.sna` o el `.ezx`, umbral 0.2): **29 de 37 con id y título correctos**.
- Sin identificar (6): Bubbler, Gun Runner, Jilly's Farm, Page and the curse of the Pharaoh, Sink Feel, That Sink Filling.
- **Identificadas mal (2):** Game Over 2 y Three Weeks in Paradise dan "Spectral Invaders" (0004707, 0.33). Esa ficha tiene una huella de solo 3 trozos y roba identificaciones. Es un defecto del catálogo, aparte de esta fase.
- Justo sobre el umbral: Silk Worm (0.21, correcto), Lode Runner (0.31), Army Moves (0.34).
- A mano: Bubbler 0009318, Gun Runner 0002181 y Three Weeks 0005239 están en el catálogo. Los otros hay que buscarlos en ZXDB (no los adiviné).

**Permisos.** El repo no tiene licencia (la API de GitHub dice `license: null`) ni README general. Los `readme.txt` dicen "Recolouring by: X" (Spec256, Jao Paulo, Armando Quaranta, MatGubbins, Ville Torren, Anthony Lycett), autor y editor del juego. No redistribuimos: cada persona baja del original. El índice lleva carpeta, ids, nombres y tamaños de archivo, y quién coloreó.

## Cómo funciona

**Índice adentro del plugin**, un JSON por repositorio. Con 37 entradas alcanza.
```
{ "kind": "gfx",
  "base": "https://raw.githubusercontent.com/mvvproject/Spec256-Games/918b349fe735.../",
  "games": [ {"folder": "Atic Atac", "keys": ["0009305"], "by": "...",
              "files": {"gfx": ["AticAtac.GFX", 393216], "sna": [...]}} ] }
```
- `keys`: id de ZXDB. Para los que el catálogo no conoce, además `sha256-...` del `.sna` del repo (sirve solo a quien tenga esa copia exacta).
- La URL lleva el commit fijo: lo bajado no cambia nunca y el índice siempre coincide.
- **Quién lo arma:** un programa en los tests del plugin, corrido a mano sobre un clon: identifica con `GameFingerprint`, conserva los ids ya puestos a mano y lista lo dudoso. Se revisa el diff y sale con una versión nueva del plugin.
- Si hay `.gfx` suelto se usa ese juego de archivos; `.ezx` solo en las 7 que no tienen otra cosa.

**La clase del origen** (`GameDataSource.of(key, kind)`): busca en el índice y devuelve un `GameData` por entrada. No toca la red. `name()`, `origin()` = "remote" y `companions()` salen del índice. `content()` y `with()` bajan el archivo pedido.

**Se reusa:** `Download.of(url).brought()` baja y guarda en `~/.oozx/downloads/raw.githubusercontent.com/...`, con el mensaje claro si no hay red; `isHere()` sabe si ya está. No hace falta otra caché. No uso `~/.oozx/games/<clave>/` (el plan lo decía): ahí va lo que la persona elige, y Spec256 ya copia allí el juego elegido con `keep`. Así, borrar `downloads` no pierde elecciones. `fileHandedTo` puede entregar el archivo bajado porque dura; lo sacado de un `.ezx` no tiene archivo (queda vacío).

## Cuándo se usa la red: hoy Spec256 bajaría al abrir

Con un origen remoto y Spec256 sin cambios, cada juego del índice se bajaría **al abrirlo** y además se pondría solo:
- `Spec256Peripheral.beside` (línea 163) llama `lookAt` (171), que llama `ColoursOfAGame.own` (113), salvo con colores apagados.
- `own` lee `content()` para filtrar por largo (línea 115) y lee todos los acompañantes (118).
- `tellWhatIsNoGamesColours` también lee `content()` (155).
- Si no hay elegido, `lookAt` aplica `own.get(0)`: el remoto quedaría puesto sin que nadie lo pida, y sin la verificación de encaje (que solo se hace con "otra copia").
- El hilo: al abrir es el `SwingWorker` de `load` (queda el cartel "Loading..."; 20 s de conexión y 60 de lectura por archivo). La ventana Spec256 pregunta en su hilo "Spec256 colour sets". `colouredWith` llama `own` en **el hilo de la máquina**: una bajada ahí congela la emulación.

**Cambio necesario:**
1. Núcleo [cerco, un miembro]: `default boolean GameData.isHere() { return true; }`, el mismo nombre que en `TheGame` y `Download`. +3 líneas. No es decidir por origen.
2. Spec256, unas 35 líneas:
   - `own` y `tellWhatIsNoGamesColours` miran solo lo que `isHere()`.
   - El combo suma, después de los conjuntos, los que no están: "remote: Atic Atac.gfx (se baja al elegirlo)".
   - Al elegir uno: en un hilo aparte se bajan `gfx` y acompañantes; si sale bien, en el hilo de la máquina se **elige** (`choose`, así queda para el juego y los planos se ponen al día). Si encaja menos que `FITS`, se avisa y se aplica igual.
   - Si falla, se avisa y no cambia nada.

**Sin red o con error:** `of` nunca falla (solo lee el índice). La lista se arma igual; el error aparece solo al elegir. Lo ya bajado se comporta como local. Si el tamaño no es el del índice (bajada cortada), se borra y se cuenta como no bajado. La lectura de un remoto ausente nunca pasa por `own`, así un error suyo no vacía los conjuntos locales.

Sin la ventana Spec256 abierta nadie se entera de que hay colores remotos. Aceptado para la primera versión.

## Clases y tamaño

Plugin nuevo `tools/remote-data` en `oozx-plugins-rzx`. No va en una clase existente: el núcleo no puede depender de la red (D13) y Spec256 no debe saber de GitHub.
- `RemoteRepository implements GameDataSource` (lee su índice; el `GameData` va anónimo adentro): unas 110 líneas.
- `spec256-games.json`: 37 entradas.
- El armador del índice, en los tests: unas 60 líneas.
- Spec256: +35. Núcleo: +3.

**Más de un repositorio:** otro JSON y una línea en la lista de índices que arma el plugin. Sin interfaz nueva, sin ajustes, sin descubrimiento. Otro tipo de dato (mapa) es otro `kind` en su JSON.

## Tests

Repo falso servido por `HttpServer` del JDK en localhost (con `file:` no sirve: `isHere` daría siempre sí).
1. `of` devuelve lo del índice para su clave y tipo, con cero pedidos.
2. `content` y `with` bajan una vez; la segunda no pide nada.
3. Con el servidor apagado: lo bajado se lee; lo no bajado falla con mensaje.
4. Archivo cortado: no cuenta como bajado.
5. Entrada `.ezx`: entrega `gfx` y acompañantes.
6. Spec256: abrir un juego con solo remoto hace cero pedidos y no pone colores.
7. Spec256: el combo lo lista; al elegir se baja, queda elegido y se ve al reabrir sin red.
8. Índice: claves sin repetir entre juegos distintos; `gfx` siempre presente.

## Pasos

1. Núcleo: `isHere` (test y firma).
2. Plugin e índice, con tests 1 a 5 y 8.
3. Spec256, tests 6 y 7.
4. Prueba en el escritorio real con el repo de verdad.
5. Publicar: núcleo, Spec256 y después el plugin.

## Riesgos

- **Spec256 viejo más plugin nuevo:** bajaría al abrir y aplicaría solo (los plugins instalados no se actualizan solos). El plugin tiene que exigir la versión de Spec256 con el cambio.
- La copia de la persona puede ser otra edición: por eso el aviso de encaje. No medí el encaje entre ediciones.
- Depende de `tool-games` para tener id; sin él no aparece nada.
- El repo puede desaparecer: lo bajado sigue; lo demás avisa.
- Un remoto ya bajado pero después "olvidado" vuelve a comportarse como conjunto propio (sin el ajuste de "otro momento"), igual que un `gfx` al lado.

## Decisiones para Fernando

1. **`GameData.isHere()` en el núcleo y el cambio en Spec256** (contradice "sin tocar núcleo ni Spec256"). Recomiendo: sí. La alternativa sin tocarlos es un botón propio del plugin para bajar antes: es otra ventana, la lista no se actualiza hasta recargar y lo bajado se aplica solo sin verificar.
2. **Permisos:** sin licencia. Recomiendo: bajar solo del original, mostrar "de mvvproject/Spec256-Games, coloreado por X" y avisarle al autor del repo antes de publicar.
3. **Suelto o `.ezx` cuando hay los dos:** recomiendo suelto. No sé cuál es la revisión más nueva.
4. **Nombre del plugin:** recomiendo "colores de la comunidad" como nombre visible y `tool-remote-data` como módulo.
5. **La ficha "Spectral Invaders" de 3 trozos:** recomiendo arreglarla aparte (no aceptar huellas tan chicas en el catálogo que se publica).
