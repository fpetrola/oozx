# El juego: un objeto que viaja en lugar de un texto con la ruta

## Para qué

Hoy por oozx viaja un `String` con la ruta. Cada parte que lo recibe vuelve a averiguar lo mismo: si es zip, si es rzx (y saca la foto de adentro otra vez), si hay que bajarlo, qué extensión tiene, qué hay al lado, qué juego es. Elegimos la opción A: **un objeto "el juego"** que se arma en un solo lugar del núcleo y que después reciben todos: el buscador de juegos, abrir, recientes y favoritos, la sesión del emulador, los dispositivos, los plugins de análisis (mapas) y Spec256.

El juego sabe:
- **su archivo real**: ya descomprimido, ya sacado del rzx, ya bajado;
- **sus compañeros**: lo que está al lado y lo que trae adentro (un rzx trae su foto; un zip trae varios archivos), todo junto;
- **quién es**: huella (fingerprint por la RAM), id del catálogo, título, máquina;
- **sus otras copias**: el mismo juego en otro lado (TheSameGameElsewhere);
- **lo que cada plugin tiene de él**: datos que el núcleo guarda y lista sin entenderlos (el gfx de Spec256, el JSON del mapa).

## Lo que hay hoy (verificado)

Núcleo (`/home/fernando/detodo/spectrum/versions/oozx/machine`):
- `devices/kit/.../Desk.java:53`: `record Game(String file, String machine, String id, String title)`. Ya existe un "juego", pero es un registro de textos.
- `core/.../plugins/BesideTheGame.java:34`: rol más métodos estáticos (`whatIsBeside`, `whoWouldSay`, `kindsBeside`, `anythingBeside`) y una caché estática.
- `core/.../peripherals/FilesOfItsOwn.java:29`: `beside(String url)`.
- `core/.../media/DownloadAndUnzip.java`: estático; baja, descomprime, guarda en caché en `~/.oozx/downloads` y decide por extensión.
- `ZXSpectrumDesktopApp`: open/load/openRecording (l.395, 1095, 982, 816) deciden zip/rzx por su cuenta.
- `SnapshotFormat.carriedBy` (estático), `TheSameGameElsewhere.with(String,String)`, `WhatGameThisIs.gameIn(String)`.
- cerco sella la superficie pública: cualquier miembro público nuevo o cambiado necesita una propuesta en `.cerco/surface/pending/proposal.md` que Fernando firma con `mvn cerco:approve`. No se permiten métodos estáticos.

Plugins (`oozx-plugins`): `tools/catalogue` (LocalGames singleton estático, GameLibrary, GameFingerprint), `tools/games` (TheGamesKnown vuelve a leer el rzx y usa temporales; TheSameGameOnThisMachine), el buscador (GamesFrame, API, Zxdb), `libs/rzx` RzxSession.snapshotFileOf, `devices/spec256` (Spec256Peripheral, `ColoursOfAGame` nuevo y sin commitear), `tools/map` (lo que se sabe por juego: X/Y conocidas, celda de sala; ver `~/detodo/spectrum/investigacion/tools/mapas/sala/xy-dadas.tsv`), y dispositivos que abren archivos por su cuenta (TapeMapping, Beta128Mapping, Interface1Mapping, IdeChannel, MmcCard).

Cosas duplicadas que esto tiene que sacar:
1. tres búsquedas distintas de "mismo nombre al lado";
2. chequeos de extensión con texto en más de 10 lugares;
3. la decisión de si es zip en 4 lugares;
4. la foto del rzx sacada dos veces (núcleo y RzxSession/TheGamesKnown);
5. la identidad, que a veces es la ruta, a veces el id del catálogo y a veces la huella.

## Decisiones de diseño (aprobadas por Fernando)

**D1. Nombre `TheGame`; `Desk.Game` evoluciona de a poco.** (`Game` ya existe en translation.) `Desk.Game` es un `record` público del que dependen plugins publicados: (a) aparece `TheGame` en el núcleo y `Desk.Game` pasa a ser la ficha que el juego da cuando se la piden; (b) cuando ningún plugin publicado use los componentes del record, se retira. Nunca se rompe un plugin publicado.

**D2. Los objetos se piden cosas, no se pasan ids.** El juego no expone `file()` para que cada uno decida. Ofrece mensajes como "abrite en esta máquina", "¿sos el mismo que este otro?", "entregá tu archivo real a quien lo pida como archivo". Los tipos de archivo son value objects (`KindOfFile`: snapshot, cinta, disco, rzx, zip…) con su regla de reconocimiento; reemplazan los `endsWith(".z80")` sueltos. El núcleo no tiene un `KindOfFile` "gfx": eso es de Spec256.

**D3. Un solo lugar arma el juego.** Un armador en el núcleo (por ejemplo `GamesAtHand`) recibe lo elegido (ruta, URL o entrada del catálogo) y devuelve el juego; adentro baja, descomprime, saca la foto del rzx y usa la caché. `DownloadAndUnzip` pasa a ser colaborador del armador, sin estáticos.

**D4. Identidad.** Un rzx **nunca** es otro juego que su foto: la grabación es un compañero del juego. El juego tiene una sola identidad. La huella de la RAM *decide* quién es (la compara `GameLibrary.identify` contra el índice, porque es un parecido difuso y no un hash); lo que se guarda como **clave** es el id del catálogo, y si el juego no se reconoce, el hash del contenido del archivo, que se muda al id cuando aparece. El núcleo no calcula la identidad: se la pregunta a un rol de core que recibe el juego y devuelve su clave (responde `TheGamesKnown`, fase 5). Por eso los datos de un plugin para un juego valen igual para la cinta, el .z80 y el rzx de ese juego.

**D5. Un solo mecanismo: lo que cada plugin tiene de un juego.** No hay "tipos de archivo al lado" ni "cajón de plugin" por separado. El núcleo solo **guarda, encuentra y lista los datos de un plugin para un juego**, con la clave del juego (D4) como clave; no entiende el contenido.
- El `.gfx` de Spec256 (con sus gf0-7/cfg/b00) es la configuración de Spec256 para ese juego.
- El JSON precalculado del mapa (X/Y, celda de sala, salidas) son los datos del plugin de mapas para ese juego.
- Cada dato lleva su **origen** como metadato: al lado de una copia, adentro del archivo (zip), guardado por el plugin, remoto. El origen es solo una etiqueta para mostrarle a la persona (el combo de Spec256 dice de dónde sale cada gfx): ningún plugin decide nada según el origen (D5b).
- Pueden convivir varios datos del mismo plugin para el mismo juego (el de al lado, el elegido, uno remoto); elige el plugin o la persona.
- Spec256 guarda **el gfx elegido para cada juego** con este mecanismo. Hoy el elegido vive solo en memoria y pasa al juego siguiente; eso deja de pasar (cambio de comportamiento, no hay nada guardado que migrar).

**D5b. Un servicio esconde cómo se resuelve; los plugins ven una pregunta simple.** (Fernando, 2026-12-21: "un servicio que sepa encontrar esos archivos de colores, que esconda todas esas problemáticas y se encargue de devolver qué archivos de colores hay para un determinado juego identificado".) Un plugin solo pide "los datos de P para este juego" y "guardá este dato para este juego". Dónde se buscan (al lado de cada copia, adentro del zip, guardados, remotos), cómo se reconoce el juego (huella, id del catálogo, hash), la caché, las descargas y los duplicados quedan adentro del servicio y no los ve ningún plugin. Ningún plugin recorre carpetas ni calcula identidades por su cuenta para encontrar lo suyo.

**D6. Los orígenes son enchufables.** El núcleo solo pregunta "¿quién tiene datos del plugin P para el juego G?" a todos los que responden ese rol (una fuente). Fuentes de hoy, en el núcleo: **al lado de una copia** (lo encuentra el recorrido de la biblioteca), **adentro del archivo**, **guardado por el plugin** (en `~/.oozx/games/<clave>/<plugin>/`). Fuente futura: **el repo de GitHub con todos los gfx de Spec256**, la implementa Spec256 (o un plugin aparte de "colores de la comunidad"); baja a pedido a la caché y desde ahí se comporta como local y sin red. Para reconocer el juego en el repo: (1) un índice huella → archivos del repo, armado una vez; o (2) nombre/catálogo más el chequeo que ya existe de que el gfx calce con la memoria.

**D6b. Lo que un archivo trae adentro es un rol genérico.** "¿Qué traés adentro?" lo responde quien entiende el envase: el núcleo responde zip, el plugin rzx responde rzx (la foto, hoy `RzxSession.snapshotFileOf`). El armador no tiene ningún `if` por envase. `KindOfFile` no repite extensiones: le pregunta a los formatos enchufados (como ya hace `DownloadAndUnzip.aSnapshot`).

**D7. Preguntas entre plugins.** Si un plugin necesita algo calculado de otro (el buscador pregunta "¿tiene 256 colores?"), es un rol que responde el plugin dueño leyendo sus propios datos. Solo cuando hace falta algo calculado; si no, alcanza con listar datos.

**D8. El núcleo solo recibe mecanismos genéricos.** Ningún saber nuevo de un plugin obliga a cambiar el núcleo ni a firmar cerco de nuevo: no hay firmas por tipo de dato.

**D9. Puentes para los roles con `String`.** `FilesOfItsOwn.beside(String)`, `BesideTheGame.isBeside`, `TheSameGameElsewhere.with(String,String)` y `WhatGameThisIs.gameIn(String)` reciben una versión con el juego, con `default` cruzados (la nueva llama a la vieja con la ruta real y al revés), `@Deprecated`, y se retiran en la última fase. `BesideTheGame` queda como el lado viejo de la fuente "al lado de una copia". `DownloadAndUnzip` estático lo usan tool-games y tool-catalogue publicados: queda como puente que delega en el armador. Cerco sella solo interfaces: `Desk.Game`, `DownloadAndUnzip` y `OOZxConfiguration` son clases y no piden firma, pero sí cuidado de no romper plugins publicados.

**D10. Sin estáticos.** Armador, cachés (incluida `WHO_WOULD_SAY`), el almacén de datos por juego y `LocalGames` se consiguen por `Configuration.shared()` / Plugins.

**D11. Recientes y favoritos** pueden cambiar de formato, con migración automática de las listas viejas.

**D12. Varios medios por juego** (cinta más disco, varias cintas en un zip): sí, en una fase posterior (fase 7b).

## Fases

Leyenda de firma: **[cerco]** = cambia la superficie pública del núcleo, hace falta la propuesta firmada por Fernando con `mvn cerco:approve`. **[plugins]** = solo `oozx-plugins`.

### Fase 0: inventario (sin código) [plugins + lectura del núcleo] ✅
Objetivo: la lista completa de quién podría usar el juego y de qué firmas públicas dependen los plugins publicados.
- Recorrer los dos repos y anotar cada consumidor: buscador (GamesFrame, API, Zxdb), abrir/cargar/openRecording, recientes y favoritos (OOZxConfiguration, `getRecentFiles`), sesión del emulador, cada dispositivo que abre archivos, RzxSession, TheGamesKnown, TheSameGameOnThisMachine, tools/map, Spec256Peripheral, ColoursOfAGame.
- Por cada uno: qué recibe hoy (String, File, Desk.Game), qué vuelve a averiguar (zip, rzx, extensión, identidad) y qué le pediría al juego.
- Lista de firmas públicas del núcleo que usan plugins publicados (`Desk.Game` y sus componentes, los cuatro roles con String, `DownloadAndUnzip`, `SnapshotFormat.carriedBy`).
- Los cinco lugares duplicados con archivo:línea.
Entregable: tabla en `wiki/plans/el-juego-fase-0-inventario.md`. Criterio de listo: cada duplicación de la lista tiene a qué fase le toca sacarla.

### Fase 1: el juego, `KindOfFile` y los datos de cada plugin por juego [cerco]
- TDD del armador: una ruta a `.z80` da un juego cuyo archivo real es ese; un `.zip` con un `.tap` da el `.tap` descomprimido en la caché; un `.rzx` da la foto como archivo real y la grabación como compañero, con la misma identidad que la foto suelta (la foto la da un rol "lo que trae adentro" de prueba; el real es del plugin rzx, fase 5); una URL se baja una sola vez; `KindOfFile` reconoce sin importar mayúsculas.
- TDD de los datos por juego: un plugin guarda un dato para un juego y lo vuelve a encontrar con el mismo juego abierto como rzx, como z80 y desde otra carpeta (con un rol de identidad de prueba; la identidad real llega en la fase 5); sin identidad, la clave es el hash del contenido y se muda al id cuando aparece; listar devuelve todos los datos del plugin con su origen; la fuente "al lado de una copia" encuentra un archivo al lado de cualquier copia conocida del juego; la fuente "adentro del archivo" encuentra lo que trae el zip; la fuente "guardado por el plugin" escribe y lee en `~/.oozx/games/<clave>/<plugin>/`; un plugin de prueba agrega una fuente propia y aparece en la lista sin tocar el núcleo.
- Implementar `KindOfFile` (pregunta a los formatos enchufados), `TheGame`, el armador, el rol de identidad (D4), el rol "lo que trae adentro" (D6b) con su respuesta zip en el núcleo, el rol de fuente de datos (la pregunta "quién tiene datos de P para G") y las tres fuentes locales. `DownloadAndUnzip` queda como colaborador interno sin estáticos.
- Una sola propuesta cerco (Need/Considered/Removes/Contract tests) con todos los miembros nuevos; después de esta firma, los saberes nuevos de plugins no piden firma (D8).
- Todavía nadie lo usa: se puede mergear sin riesgo.

### Fase 2: Spec256 usa los datos por juego [plugins, depende de 1]
- `ColoursOfAGame` (lo está escribiendo otro agente en `devices/spec256`, sin commitear) pasa a ser **el lado de Spec256** de este mecanismo: le pide al juego los datos de Spec256 y decide cuáles son gfx válidos (incluido el chequeo de que calcen con la memoria). Esta fase empieza cuando ese trabajo esté commiteado.
- El combo de Spec256 lista los gfx del juego con su origen ("al lado", "en el zip", "elegido antes"); una sola opción "sin colores" en el mismo combo, no dos checks. Apagar los colores nunca impide volver a elegirlos.
- El gfx elegido se guarda **por juego** con la fuente "guardado por el plugin". No hay global guardado que migrar: el elegido en memoria deja de pasar al juego siguiente.
- Spec256 publicado no trae `ColoursOfAGame` y usa `TheSameGameElsewhere.with` desde `Spec256Peripheral`: ese puente sigue hasta la fase 9.
- Spec256 responde el rol "¿tiene 256 colores?" (D7) leyendo sus datos, para el buscador.
- TDD: `WhichColoursAGameHasTest` y `TheColoursBackOnTest` arman el juego con el armador; casos nuevos: gfx dentro del mismo zip; rzx cuya foto tiene gfx al lado; el mismo juego en otra carpeta; elegido para un juego no aparece elegido en otro.
- Criterio: cargar un rzx con gfx, apagar los colores y volver a elegirlos desde el combo funciona en el emulador de verdad.

### Fase 3: abrir pasa por el juego, y los dispositivos reciben su archivo [cerco, depende de 1; absorbe la vieja fase 7]
- `ZXSpectrumDesktopApp` open/load/openRecording (l.395, 1095, 982, 816) piden el juego al armador y lo cargan. Se borran los chequeos de zip y rzx de ahí.
- `SnapshotFormat.carriedBy` estático se reemplaza por lo que el juego sabe de lo que trae.
- TapeMapping, Beta128Mapping, Interface1Mapping, IdeChannel y MmcCard no tienen chequeos de extensión que borrar (reponen `Medium.inFile` o validan por contenido; las extensiones viven en los formatos y ahí quedan, [formats-over-visitable-machine]): solo reciben el archivo real del juego al abrir.
- TDD: tests de las tres entradas (snapshot, zip, rzx) contra la app sin ventana, si ya existe un arnés; si no, contra el armador más el cargador.

### Fase 4: puentes para los roles con String [cerco, puede ir en paralelo con 3]
- Versiones que reciben el juego de `FilesOfItsOwn.beside`, `BesideTheGame.isBeside`, `TheSameGameElsewhere.with`, `WhatGameThisIs.gameIn`, con defaults cruzados (D6).
- `BesideTheGame` pierde sus estáticos y su caché estática (pasa a un objeto y queda como el lado viejo de la fuente "al lado de una copia").
- Las cuatro búsquedas de "mismo nombre al lado" quedan en una: la de los compañeros del juego.
- TDD: un plugin de prueba que implementa solo la versión vieja sigue respondiendo; uno que implementa solo la nueva también.

### Fase 5: rzx y catálogo en plugins usan el juego [plugins, depende de 3 y 4]
- El plugin rzx responde el rol "lo que trae adentro" (D6b) con la foto; `RzxSession.snapshotFileOf` y `TheGamesKnown` dejan de sacarla por su cuenta y de crear temporales: se la piden al juego.
- `TheGamesKnown` responde el rol de identidad de core.
- Identidad: `TheGamesKnown` usa `GameFingerprint` + `GameLibrary.identify` para decidir quién es y devuelve el id del catálogo como clave (D4); `TheSameGameOnThisMachine` compara juegos, no rutas.
- TDD: el mismo rzx abierto dos veces no crea temporales nuevos; un rzx y su foto suelta son "el mismo juego".

### Fase 6: buscador, recientes y favoritos [cerco por D17, y plugins; depende de 1]
- El buscador (GamesFrame/API/Zxdb) vuelca cada resultado en un juego (id de catálogo, título, máquina, de dónde bajarlo) y lo entrega abierto; ya no pasa la URL suelta.
- Recientes y favoritos guardan lo necesario para rearmar el juego (de dónde vino más su identidad), así un favorito bajado no se vuelve a bajar y un juego movido de carpeta se reconoce por su clave.
- Migración: las listas viejas de rutas se leen como juegos armados desde esa ruta.
- `LocalGames` deja de ser singleton estático.
- Puede ir en paralelo con 5.

### Fase 7: (juntada con la 3)

### Fase 7b: varios medios por juego [cerco si cambia lo que da el juego; depende de 3]
- El juego entrega "todos los de este tipo" (cinta más disco, varias cintas en un zip) y el dispositivo elige.
- TDD: un zip con dos cintas da dos medios; un juego con cinta y disco entrega cada uno a su dispositivo.

### Fase 8: el mapa guarda y lee su JSON por juego [plugins; depende de 2 y 5]
- Sin cambios en el núcleo (D8): `tools/map` guarda su JSON precalculado (X/Y conocidas, celda de sala, salidas) con la fuente "guardado por el plugin" y lo lee de los datos del juego. Mirar antes lo que ya existe en sala (RoomCell/WaysOut) para no rehacerlo.
- Pasar lo que hoy está en `xy-dadas.tsv` a datos del plugin por clave.
- TDD: el análisis de mapas de un juego abierto como rzx y como z80 recibe el mismo JSON; si no hay JSON, calcula y guarda; si hay, no recalcula.

### Fase 9: retirar lo viejo [cerco]
- Con el inventario actualizado: borrar las versiones con String de los roles, los componentes de texto de `Desk.Game` (o el record entero, D1), los estáticos que queden de `DownloadAndUnzip`/`SnapshotFormat`, y el puente `TheSameGameElsewhere.with`.
- La propuesta cerco va con la sección Removes completa.
- Criterio: `grep` de `endsWith(".` sobre extensiones de juego y de `.zip`/`.rzx` en los dos repos da solo `KindOfFile` y los `reads(File)` de los módulos de formato.

### Fase 10: el servicio de origen remoto, con el repo de GitHub de gfx como primer repo [plugins; después de 2]
- Fuera del primer entregable. Un plugin propio (D13), como una fuente más del rol de la fase 1; ni el núcleo ni Spec256 cambian.
- Baja a pedido a la caché (`~/.oozx/games/<clave>/spec256/` con origen "remoto") y desde ahí funciona sin red.
- Reconocer el juego: (1) índice huella → archivos del repo armado una vez (y guardado), o (2) nombre/catálogo más el chequeo de que el gfx calce con la memoria. Empezar por (2) si el índice es caro; medirlo.
- TDD con un repo falso local: un juego sin gfx local ve uno remoto en el combo; al elegirlo se baja una vez; sin red sigue apareciendo lo ya bajado.

## Qué puede ir en paralelo

- 0 primero (es barata y define el resto).
- 1 sola (es la base; una sola firma cerco que incluye el mecanismo de datos por juego).
- Después de 1: 2, 3, 4 y 6 son independientes. 3 y 4 tocan el núcleo: juntarlas en una sola propuesta cerco.
- 5 espera a 3 y 4; 7b espera a 3; 8 espera a 2 (para que el mecanismo ya tenga un usuario real) y a 5; 10 espera a 2; 9 va al final.
- Necesitan firma cerco: 1, 3+4, 6 (por D17), 7b si cambia lo que entrega el juego, 9. No necesitan: 0, 2, 5, 8, 10.

## Riesgos

- **Plugins publicados que usan `Desk.Game` o los roles con String**: puentes con default (D9) y retiro recién en la fase 9.
- **Choque con `ColoursOfAGame`** (sin commitear): la fase 2 empieza después de ese commit y lo adopta como el lado de Spec256.
- **Dónde se guardan los datos**: `~/.oozx/games/<clave>/<plugin>/`, con el id del catálogo como clave (D4), así un cambio en cómo se calcula la huella no deja datos huérfanos. Los guardados por hash del contenido se mudan al id cuando aparece. Los datos bajados (remotos) y los guardados por el plugin van separados para poder limpiar la caché sin perder elecciones.
- **El gfx elegido deja de pasar al juego siguiente**: cambio de comportamiento visible, avisarlo en las notas de la versión.
- **Conflictos entre orígenes**: el mismo gfx al lado y en el repo remoto, o dos distintos. Regla: se listan todos con su origen; el elegido por la persona manda; si no hay elegido, el servicio ordena (local antes que remoto) y el plugin solo descarta los que no sirven (Spec256: los que no calzan con la memoria). Archivos idénticos por contenido se muestran una vez.
- **La caché de descargas cambia de dueño**: lo ya bajado en `~/.oozx/downloads` tiene que seguir encontrándose. Test con una caché existente.
- **Huella cara de calcular**: calcularla tarde, cuando alguien la pide, y guardarla en el juego.
- **El juego se vuelve un objeto dios**: el juego delega; los datos los entienden los plugins, los formatos sus módulos, el almacén solo guarda.

## Preguntas abiertas

1. **Clave de los datos cuando no hay huella** (un juego que no se pudo cargar para leer la RAM): ¿se guardan por id de catálogo / contenido y se mudan a la huella cuando aparezca, o no se guarda nada hasta tener huella?
2. **GitHub (fase 10)**: ¿en Spec256 mismo o en un plugin aparte de "colores de la comunidad"?

## Aprobación (Fernando, 2026-12-21)

Plan aprobado con estos cambios:

- **D13 — Origen remoto genérico.** Bajar datos de un repo remoto (p. ej. GitHub) no es de Spec256: es un servicio genérico, en un plugin propio (no en el núcleo, para que el núcleo no dependa de la red), que responde el rol de origen de la fase 1. Hace lo común: bajar, cachear y andar sin red, actualizar, reconocer a qué juego va cada archivo (índice por huella, o nombre/catálogo), limpiar la caché sin tocar lo elegido. Los repos remotos (cuál repo, qué archivos tiene, para qué tipo de dato son) son **configuración del servicio**, no de los plugins (corregido 2026-12-24, D5b): Spec256 no sabe que existe GitHub, solo pide sus gfx. Un plugin puede aportar una verificación propia de que un dato sirve (Spec256: encaje contra la memoria), que no es de dónde sale sino si sirve. Cualquier plugin puede usarlo (p. ej. el mapa con JSON precalculados). No pide firma cerco.
- **Fase 10** pasa a ser: el servicio de origen remoto, con el repo de gfx de Spec256 como primer repo configurado.
- **Pregunta abierta 1 resuelta:** sin identidad todavía, la clave es el contenido del archivo; los datos se migran al id del catálogo cuando se lo conoce (corregido 2026-12-24 por el §5 del inventario: la huella no sirve de clave).
- **Pregunta abierta 2 resuelta** por D13.

## Correcciones de la fase 0 (Fernando, 2026-12-24)

Aprobadas todas las del §5 de `wiki/plans/el-juego-fase-0-inventario.md`, ya aplicadas arriba. Decididas además: la identidad la da un rol chico de core que recibe el juego y devuelve su clave (no `WhatGameThisIs`, que vive en el kit, encima de core, y usa `Desk.Game`; sigue para mostrar la ficha y su `gameIn(String)` se retira en la fase 9); lo que un archivo trae adentro es un rol genérico (D6b).

## Ajustes de diseño después de la revisión (aprobados por Fernando, 2026-12-24)

Tres huecos encontrados al revisar las fases 1, 3 y 4. Van antes de la fase 2. Suman dos miembros a la superficie.

**D14. Un dato viene con lo que lo acompaña.** Un gfx de Spec256 puede venir con `gf0` a `gf7`, `cfg` y `b00`. `dataOf("gfx")` sigue devolviendo una lista, pero cada `GameData` es un conjunto: suma `with(String kind)`, que da el contenido del acompañante de ese tipo que estaba en el mismo lugar y con el mismo nombre, o vacío. Es la función `beside` que `ColoursOfAGame.Copy` ya usa por dentro, así que ahí se borra código.
- Descartado: `dataOf` de cada tipo por separado. Con dos juegos de colores, el plugin tendría que juntarlos por origen y nombre.
- "Adentro" pasa a ser todo lo de ese tipo que traía el envase, se llame como se llame (`game.tap` con `colours.gfx`), y también lo que el propio archivo lleva (`SnapshotFormat.carriedBy`: un EZX lleva su gfx).
- "Al lado" se busca por el nombre del archivo elegido y también por el del archivo real, porque `exolon.tap.zip` tiene al lado `exolon.gfx`.
- [cerco] un miembro: `GameData#with(String)`.

**D15. La grabación es un dato más del juego: `dataOf("rzx")`.** El envase que se abrió para llegar al archivo real cuenta como compañero, así que un `.rzx` elegido, o las partes de un zip, aparecen en la lista con su nombre. El que pregunta a la persona qué parte quiere sigue siendo el escritorio.
- Descartado: un método propio para la grabación. El núcleo tendría que saber qué es una grabación (contra D8).
- Costo: el lector de rzx recibe hoy un nombre de archivo (`RzxParser.parseFile(String)`); en la fase 5 tiene que aceptar el contenido.
- Sin miembros nuevos.

**D16. El juego elegido viaja hasta los dispositivos.** Hoy se corta en `ZXSpectrumDesktopApp.load`, que lo convierte en ruta, y `Snapshots` arma otro sin saber qué se eligió. El recorrido es escritorio → `OOSpectrumLauncher.createSpeccy` → `StartsAMachineOn.start` → `Snapshots.load` → `FilesOfItsOwn.beside`.
- `StartsAMachineOn` suma `start(Speccy, TheGame)`, que por defecto llama a la versión con `File`: los plugins publicados siguen igual. `ASnapshotStartsAMachine` la sobreescribe y le pasa el juego a `Snapshots.load(TheGame)`.
- `Snapshots.load(String)` queda para los demás, y arma el juego desde la ruta.
- Descartado: que el armador recuerde qué juego corresponde a cada archivo extraído. Es estado global escondido.
- Descartado: que la máquina guarde "su" juego. Queda viejo al cargar otro snapshot en la misma máquina.
- [cerco] un miembro: `StartsAMachineOn#start(Speccy, TheGame)`.

Orden: D16, D14, D15 (con un envase de prueba; el real es de la fase 5).

**D17. Un solo juego, que baja el archivo recién cuando hace falta (Fernando, 2026-12-24).** El buscador arma un `TheGame` por resultado, y ese mismo objeto llega hasta los dispositivos: no queda una ficha aparte para la lista.
- Armar un juego no baja, no descomprime ni lee nada. Eso pasa la primera vez que se pide algo del archivo (`fileHandedTo`, `dataOf`, `keep`, la clave cuando no hay id del catálogo) y se recuerda en el juego.
- Si falla, no se recuerda: el próximo pedido vuelve a intentar. El error sale en quien pide el archivo y no al armar el juego.
- El juego sabe decir su título, su máquina y su id cuando vino del catálogo, sin tocar el archivo. Con id del catálogo, `isTheSameAs` tampoco lo toca.
- Preguntar "¿ya está bajado?" y "¿tiene 256 colores?" desde la lista no puede disparar una descarga.
- Descartado: una ficha liviana que al abrirse se convierte en `TheGame`; quedan dos "juegos" conviviendo.
- De paso se resuelve que hoy el juego se arma dos veces por carga: se pasa el mismo objeto.
- Se implementa al empezar la fase 6. [cerco] suma miembros a `TheGame` y una entrada a `Shelf` para lo que viene del catálogo; los nombres salen en la propuesta.
- Tests: una lista de 200 resultados no hace ningún pedido a la red; abrir uno hace uno solo; una descarga que falla se reintenta.

## Lugares que el inventario no tenía (2026-12-24)

Barrido de los dos repos (main y `mapas-analisis`) buscando descargas, zips, temporales y recorridos de carpetas:

| Lugar | Qué hace por su cuenta | Fase |
|---|---|---|
| Rol `Opens.open(File)` (kit; lo implementan `RzxFrame`, `CassetteFrame`, `DockFrame`) | recibe un archivo suelto: el reproductor no sabe de qué juego es | 4: versión con el juego, por defecto llama a la de `File` [cerco] |
| `DownloadViewer` (tools/games) | baja por su cuenta pantallas, mapas e instrucciones de un juego, sin la caché | 6 |
| `ByColour`, `ColourCache` (tools/map) | escriben la grabación en un temporal y guardan resultados en una caché propia | 8: datos del plugin para el juego |
| `Spec256ColouredBoxes`, `TaggedRun` (devices/spec256/tags) | reciben la ruta de los colores (`besideOf`) y trabajan en carpetas temporales | 2 pide los colores al juego; los temporales de trabajo quedan |

Quedan afuera a propósito, porque no son de un juego: ROMs (`RomFiles`), la base de ZXDB y el armado del catálogo, íconos y fotos de máquinas, los "Guardar como", y los formatos, que leen el contenido.

Aprobados por Fernando (2026-12-24):
- **Fase 3:** el lector viejo de `.z80` y `.sna` (`SnapshotLoader`, `SnapshotZ80`, `SnapshotFactory`) abre el archivo por su nombre; que reciba el contenido, como los demás formatos.
- **Fase 7b:** un disquete o microdrive que vino adentro de un zip se graba en la copia extraída, y al volver a abrir el zip se extrae otra vez y se puede perder lo grabado. **(Corregido 2026-12-25: no es así. Lo escrito queda solo en memoria hasta "Save..."; se pierde al sacar el disco o cerrar la máquina, y la sesión del escritorio lo conserva.)** La copia modificada se guarda como dato del juego (`keep`).

**D18. El plugin devuelve lo que cambió, y el juego decide dónde guardarlo (idea de Fernando, 2026-12-24; los detalles son propuesta).** Un disquete grabado y una grabación que se quiere continuar son el mismo caso: algo que el juego entregó y vuelve modificado.
- El plugin dice "este dato que me diste ahora es así". No sabe de dónde había salido ni dónde queda.
- Lo que vino de un zip, de internet o del disco de la persona no se toca nunca: la versión modificada se guarda con las cosas del juego (`~/.oozx/games/<clave>/`), con sus acompañantes. Escribir en el archivo de la persona pasa solo si ella elige "Guardar como".
- Al volver a pedir ese dato, el juego entrega la última versión; la original sigue estando para volver a empezar.
- Falta para eso (hoy `keep` guarda un archivo suelto y no sabe que es la continuación de otro): que la versión nueva quede unida a la que reemplaza. [cerco] probablemente un miembro en `GameData`.
- Continuar una grabación: al cortar, el plugin rzx devuelve la grabación y, como acompañante, un `.szx` del final con los medios adentro (por contenido, no por ruta).

### Fase 7c: continuar una grabación [plugins; cerco por D18; después de 5 y 7b]
- Grabar, cortar, reabrir y seguir desde el final, con el disquete como quedó.
- Exportar todo en un solo `.rzx` con varias fotos: aparte, porque el lector y el grabador hoy manejan una sola.
- TDD: grabar una partida que escribe en el disquete, cortar, reabrir desde el zip original y leer lo escrito; "empezar de nuevo" da el disquete original.

**D19 (aprobada por Fernando, 2026-12-24). Lo que la fase 2 mostró que le falta al núcleo.** Hoy Spec256 lo suple con unas 65 líneas propias:
1. Guardar, reemplazar y borrar un conjunto (dato más acompañantes) como unidad. Hoy guarda un zip armado a mano y, para olvidar, un archivo vacío. Es la base de D18.
2. Que un dato diga qué acompañantes trae. Hoy prueba tipo por tipo.
3. Pedir los archivos que vienen con el juego con una regla del plugin, para nombres como `rom0.gfx`. Hoy recorre la carpeta, y al lado de un zip no lo encuentra.

Forma de D19 [cerco]:
- `TheGame.keep(kind, name, Map<ending, bytes>)` reemplaza a `keep(kind, name, bytes)`: guarda el conjunto entero en lugar del anterior de ese nombre; un mapa vacío lo borra.
- `GameData.companions()`: las terminaciones de lo que viene con el dato, las que acepta `with`.
- `TheGame.dataOf(Predicate<String>)`: lo que viene con el juego y cumple la regla del plugin sobre el nombre. `dataOf(kind)` queda como el caso común.

**D20 (aprobada por Fernando, 2026-12-24). El zip tiene un solo dueño, `DownloadAndUnzip`.** Hoy `ShelfHere` también abre zips con `ZipFile`. Va en la fase 3.

**Fase 3, cómo queda (2026-12-24):** `new DownloadAndUnzip(url).everythingBrought()` da todo lo que salió de un zip y es su único dueño; `Shelf.of(elegido, parte)` arma el juego de una parte de un zip; el escritorio le pasa el `TheGame` entero al launcher, así se arma una sola vez; `SnapshotFile.load(contenido)` para el lector viejo. En plugins falta el `Carrier` de `.rzx`: con él, el archivo real pasa a ser la foto, y al reproductor hay que darle la grabación con `dataOf("rzx")`.

**Menores del cierre de la fase 2 (2026-12-24):**
- Spec256, al terminar la batería: `chosenBefore` filtra lo que no trae `gfx`; `rom0.gfx` vuelve a ser el último recurso, detrás del `.gfb` propio del juego; "Its own" no se habilita hasta tener la lista del juego nuevo.
- Núcleo, con la fase 3: las partes de un dato guardado se leen junto con el dato, bajo el mismo candado.
- Fase 5, con el primer `WhoTheGameIs`: si al mudar quedan dos elecciones, olvidar una hace reaparecer la otra.

**El `Carrier` de .rzx va con las fases 4 y 5, no con la 3 (2026-12-25).** Está hecho en el worktree `oozx-plugins-rzx` (rama `rzx-el-juego`): `CarriedInARecording`, 7 tests, falta revisarlo. No se puede instalar solo: `ZXSpectrumDesktopApp.chosen` pregunta quién abre (`opensFor`) por el archivo real, que pasaría a ser la foto, y el reproductor dejaría de recibir la grabación. Orden:
1. Fase 4: `Opens` recibe el juego, y quién abre se decide con el juego y no con el archivo real.
2. Fase 5: el reproductor lee la grabación de `dataOf("rzx")`; para eso `RzxParser` acepta contenido.
3. Recién ahí entra el `Carrier`, con un test que abra un .rzx, y uno dentro de un zip, y compruebe que llega al reproductor.
- Temporales: cada foto que se saca crea un `rzx-snapshot*` que solo se borra al cerrar; se resuelve en la fase 5.
- De la fase 3 queda en plugins solo `MakeFixtures` -> `load` y borrar `loadFromBytes`.

**Fase 4, decisiones (2026-12-25, tomadas por Dodo; se revierten fácil):**
- `TheGame.offeredTo(quienLoToma)` recorre lo elegido y lo que se fue sacando de adentro, de afuera hacia adentro, y devuelve lo que dice el primero que lo toma. Con eso se decide quién abre.
- `Opens.open(juego, archivo reconocido, de dónde, parte)`; por defecto llama a la versión con archivo.
- `BesideTheGame`, `TheSameGameElsewhere` y `WhatGameThisIs`: la versión con el juego llama a la vieja, y la vieja sola da la respuesta vacía.
- Los estáticos de `BesideTheGame`, su caché y la búsqueda repetida de `kindsBeside` quedan como puentes hasta la fase 9, porque los usan `GamesFrame` y `LocalGames` ya publicados.
- **Trampa para las fases 5, 6 y 9:** hoy nadie llama en producción a la versión con el juego de `BesideTheGame`, `TheSameGameElsewhere` ni parte de `WhatGameThisIs`. Un plugin tiene que implementar las dos hasta que cambien los que preguntan (`GamesFrame`, `ColoursOfAGame`, `PokesTool`); si deja solo la nueva, no aparece.
- `GameData.content()` lee recién cuando se lo piden y puede fallar si el archivo desapareció. `ColoursOfAGame` tiene que leerlo adentro de `data(..)`, que es donde avisa: líneas 114-117, 126, 133 y 152 del worktree `oozx-plugins-spec256`. Va al compilar los plugins contra la fase 4.

**Menores de la fase 4, para el próximo cambio del núcleo (fase 5):**
- `openSaved` (`ZXSpectrumDesktopApp` ~788): sin estado guardado y con un zip que ya no existe, `Shelf.of` tira la excepción fuera del `try` y no aparece nada; HEAD abría una máquina en BASIC y lo avisaba. Es una regresión de la fase 3; lo llama `HistoryFrame` publicado.
- `Download#onThisDisk()` tira `IllegalArgumentException` con un `file:` sin codificar que ya no existe, o con `file://servidor/...`; en `load` pasa en el hilo de Swing y se pierde el mensaje.

**De la fase 5, para anotar o resolver después:**
- `CarriedInASnapshot` (núcleo) crea una carpeta temporal en cada apertura cuando la foto trae cosas adentro (EZX): falta para que abrir dos veces no deje archivos.
- El catálogo reconoce una grabación solo si `tool-rzx` está instalado; antes `tool-games` lo hacía solo.
- `~/.oozx/recording-starts` no se limpia nunca.
- Estos plugins necesitan el núcleo nuevo: sobre la 0.1.7 publicada `TheGamesKnown` no carga (`WhoTheGameIs` no existe ahí). Subir versión y exigirla al publicar.

**Ramas de plugins (2026-12-25):** la fase 2 (`oozx-plugins-spec256`) y la 5 se juntan en el worktree `oozx-plugins-rzx`, porque la grabación con colores depende de las dos. `oozx-plugins-spec256` queda como estaba y no se sigue ahí.
- "Associate Colours" con un `.gfx` suelto sobre una grabación toma ese `.gfx` como el juego: el selector arranca en su carpeta y apagar y prender colores no pone los planos al día. HEAD tampoco los ponía. Queda para cuando se toque ese selector.
- Publicar juntos `tool-rzx`, `tool-games` y Spec256, después del núcleo: un Spec256 viejo con el rzx nuevo pierde los colores que están al lado de una grabación.

## Fase 6, diseño (2026-12-25; métodos mostrados a Fernando y aprobados)

Dos premisas ya no valen: el juego no se arma dos veces por carga (lo resolvió la fase 3) y `DownloadViewer` ya usa la caché (`GameCard.kept`).

**D21. Métodos nuevos.** Los nombres pueden ajustarse en la propuesta.

| Dónde | Método | Qué dice |
|---|---|---|
| `TheGame` | `Optional<InTheCatalogue> inTheCatalogue()` | id, título y máquina, sin tocar el archivo. Un registro y no tres métodos sueltos |
| `TheGame` | `String origin()` | la dirección o ruta de la que salió: lo que guardan favoritos y recientes para rearmarlo |
| `TheGame` | `boolean isHere()` | si abrirlo no necesita bajar nada |
| `Shelf` | `TheGame of(String origin, Function<List<String>, String> which, InTheCatalogue known)` | el juego de un resultado; no baja ni lee nada |
| `Download` | `boolean isHere()` (confirmado por Fernando, firma 0020) | si ya está bajado: solo su dueño lo sabe, por lo de los zips a medio extraer |
| `Desk` | `open(TheGame, Runnable whenDone)` | default hacia `open(Desk.Game)`; sirve también para grabaciones, porque el escritorio ya decide quién lo toma |

- Elegir otra versión arma otro juego con el mismo id: `isTheSameAs` da verdadero sin tocar archivos y los datos guardados se comparten.
- `Desk.Game` es API publicada (`tool-games` y `tool-pokes` 0.1.7): queda como puente hasta la fase 9.
- Pantallas, mapas e instrucciones son material del catálogo y no datos del juego: siguen en `GameCard`, con `Download.of(url).brought()`.

**Pasos:**
1. Núcleo, sin métodos nuevos: `AGame` pide el archivo recién cuando hace falta (recuerda solo si salió bien), `recognised()` se recuerda, y se corrigen `chosen` (la parte elegida se leería antes de tiempo) y `openSaved` (la excepción saldría fuera del `try`).
2. Núcleo [cerco]: D21.
3. Lo guardado: campos opcionales en favoritos (máquina, parte) e historial (id, título, máquina, parte), sin renombrar nada; las listas viejas se leen igual.
4. Plugins: `GamesFrame`, `GameCard`, `FavoritesFrame` e `HistoryFrame` entregan juegos. De paso: `GF:387` y `:464` pasan el id del catálogo donde va la parte del zip; la estrella de favorito se pierde al elegir otra versión.
5. `LocalGames` deja de ser estático, con puentes para lo publicado.

**De la revisión del paso 1, para los pasos 2 y 4:**
- La pregunta por la parte (`which`) sale en el primer pedido, en el hilo que pide y con el juego tomado: el hilo de Swing no puede pedirle nada del archivo a un juego que se está trayendo. Decirlo en el javadoc de `Shelf.of`.
- `id()` retiene el juego mientras trae el archivo y consulta el catálogo: otro `dataOf` o `keep` del mismo juego espera. Con el id del catálogo ya sabido no pasa.
- El id recordado no se revisa si el archivo se sobrescribe: lo ve el próximo juego. Aceptado.

**Para el paso 4 de la fase 6:**
- **Juegos que el reconocedor no conoce.** El buscador muestra todo ZXDB, y el reconocedor solo los 4922 del índice de huellas. Lo guardado desde un resultado va bajo el id; el mismo archivo abierto suelto va bajo su contenido, y no se ven entre sí. Propuesta a decidir: al traer el archivo de un juego del catálogo, recordar "este contenido es este id".
- Un favorito sin `gameId` usa hoy `entry` (la parte del zip) como id (`GamesFrame` ~298): no armar un `InTheCatalogue` con eso.
- La huella puede dar otra entrada de ZXDB que la elegida (reedición o compilación): manda la elegida.
- `Desk.Game` lo leen todavía la ventana de la máquina, guardar favorito, `showDetails`, la máquina elegida y `WhatGameThisIs`: se da vuelta en la fase 9.
- Paso 3: guardar siempre origen y parte unifica `chosen`, `partOf` y el caso de `open(Chosen)` que hoy recuerda la ruta extraída cuando se eligió parte.
- `WhatIsMissing.offer` de plugdesk no avisa si la instalación falla: `whenDone` no corre en la oferta de "al lado hay más del juego". Va con el próximo cambio de plugdesk.
- Lo que ya quedó truncado en `~/.oozx/downloads` antes del arreglo se sigue tomando por bueno.

**Paso 3, lo que apareció (2026-12-25; a decidir por Fernando):**
- El historial no se escribe nunca: `stateCapture` en `createNewEmulator` no tiene `start()`. Con el historial apagado, sus campos nuevos no tienen uso.
- Los campos nuevos necesitan firma. Para escribir, una interfaz de la configuración: `keep(TheGame, título)` y, solo si vuelve el historial, `played(TheGame, título, estado)`. Para leer, una interfaz del favorito y de la entrada del historial: `TheGame on(Shelf, Function<List<String>, String>)`.
- Paso 4: sacar de `GamesFrame` ~308 el uso de `entry` como id; los favoritos de juegos ahora llevan ahí la parte del zip.
- Para la fase 10: con el núcleo nuevo y `tool-games` 0.1.7, un favorito de una parte elegida vuelve a preguntar cuál y, si el juego no se reconoce, usa el nombre de la parte como id. Los plugins instalados no se actualizan solos: resolver en el paso 4 y decidir el orden de publicación.
- Correcciones de favoritos aplicadas (`f6p3b`): origen y parte distinguen un favorito, la parte es solo lo elegido entre varias, siempre `origin()`. `isFavorite`/`removeFavorite(source)` valen para todas las partes del zip: quitar una quita las otras, hasta que la ventana de favoritos (paso 4) quite por parte.
- `partOf` arma el juego por segunda vez para saber si hubo elección, y al entregar a un reproductor lo hace en el hilo de Swing. Lo sabe el juego: propuesta a decidir, `Optional<String> TheGame.part()`, que reemplaza a `partOf` y lo necesita `keep`.
- **Aprobado por Fernando (2026-12-25):** prender el historial, y firmar `TheGame.part()`, `keep`, `on` y `played`.

**Revisión del historial (2026-12-25, NEEDS_REVISION; núcleo sin instalar):**
- El estado se empaqueta con la máquina corriendo: 11 de 400 salieron mezclados en una prueba armada; 0 de 400 dentro del hilo de la máquina (`loop.later`). "Save State" y la sesión al cerrar empaquetan igual: error anterior a este plan, a corregir aparte.
- Reabrir con estado trae el archivo en el hilo de Swing; antes no.
- Con una cinta, el estado de los 500 ms es de antes de terminar de cargar (leído, no probado).
- **Aprobado por Fernando (2026-12-25):** el historial no guarda estado, reabrir vuelve a cargar el juego con `on`. Se van los tres problemas, el empaquetado y los 520-790 KB de `config.json`. `played(TheGame, String, String)` pasa a `played(TheGame, String)`, con firma.
- `Configuration.save()` de plugdesk no es atómico y `read()` de un archivo cortado devuelve vacío: temporal y `ATOMIC_MOVE`, con el próximo cambio de plugdesk.
- Paso 4: `GamesFrame` ~294 muestra como archivo local una entrada del historial que es una dirección.
- Segunda revisión (historial sin estado): la pregunta por la parte sale fuera de Swing, archivo nulo, tests flojos: corrigiendo. `Configuration.save()` de plugdesk falla si otro hilo agrega una sección: corregido en plugdesk 0.1.8, publicada el 2026-12-25 con el guardado atómico. Queda sin cubrir: una colección que cambia mientras se guarda.
- Paso 4, prueba obligatoria: abrir desde el buscador con máquina elegida (128K), reabrir del historial, y que vuelva la misma máquina e id. Con `Desk.Game` se pierden.
- Fase 9: `packedState`, `addToSnapshotHistory` y `saveSnapshot` quedaron sin llamadores.
- Paso 3 cerrado el 2026-12-25 (`f6p3e`, plugdesk 0.1.8, núcleo instalado). Las últimas correcciones las leyó Dodo, sin otra vuelta de la revisora: entran en la revisión del paso 4. Sin probar en pantalla real. Queda: `chooseRecording` abre su selector fuera del hilo de Swing (anterior a este plan).

**D22. Aprender la huella de lo que se baja (2026-12-25; idea de Fernando, aprobada). Después del paso 4.**
- Al traer un juego del buscador se calcula su huella (`GameFingerprint.of`, la misma que ya usa `GameLibrary`) y se guarda junto al id del catálogo, si el que viene con oozx no lo conoce. Reemplaza a "recordar el contenido exacto".
- En el momento va a una lista de aprendidos aparte (otro `GameFingerprint.Index`, con sus `save`/`load`), consultada solo si el catálogo no reconoce. Cambiar el catálogo mueve `stamp()` y obliga a pedir de nuevo toda la biblioteca.
- En segundo plano, con la máquina ociosa, un proceso incorpora los aprendidos al catálogo de esta máquina y vuelve a preguntar por la biblioteca, de a poco y sin frenar a quien carga. Uno a la vez, y se puede cortar y retomar.
- El catálogo que viene con oozx no se pisa: el de la máquina es ese más lo aprendido, y una versión nueva de oozx no pierde lo aprendido. Si trae el mismo id, manda el que viene.
- No se aprenden compilaciones, ni lo que ya se reconoce como otro juego (se avisa en el log, no se pisa). `Index.add` con un id que ya está deja votos viejos: no llamarlo dos veces.
- **Comando para pasar lo aprendido al catálogo que se publica (aprobado por Fernando, 2026-12-25):** en Java, dentro de `CatalogueBuilder`, reusando `GameFingerprint.Index` (`load`, `knows`, `identify`, `add`, `save`) y `named`. Lee los aprendidos de `~/.oozx`, separa nuevos, los que ya estaban y dudosos (se parecen a otro juego por encima de `LocalGames.CERTAINTY`), los muestra y pregunta antes de escribir `catalogue.json`. Los dudosos no se agregan. Solo id, título y huella: ni rutas ni fechas.
- Paso 4 escrito (2026-12-25), en revisión. Pide al núcleo quién pregunta la parte: propuesta a decidir por Fernando, `default String Desk.choosePart(String etiqueta, List<String> partes)`, que ya existe privado en el escritorio. Con él, grabaciones, favoritos e historial la preguntan igual y las grabaciones del buscador pasan a `Desk.open(TheGame)`.
- `Desk.choosePart(String, List<String>)` aprobado por Fernando (2026-12-25), en curso.
- Revisión del paso 4 (2026-12-25): NEEDS_REVISION. La estrella y la máquina elegida confunden la parte de la tarjeta con todas las del zip; corrigiendo. Propuestas al núcleo, a decidir por Fernando: `KeepsGames.forget(KeptGame)` (quitar solo ese favorito, sin volver a agregar los otros) y `static InTheCatalogue.of(id, title, machine)` (hoy hay dos registros iguales). Sin firma, en el núcleo: `keep` sobre un favorito que ya está actualiza su máquina.
- Un juego sin id con máquina elegida a mano la pierde en el historial: aceptado, hasta D22.
- `KeepsGames.forget(KeptGame)` e `InTheCatalogue.of(id, title, machine)` aprobados por Fernando (2026-12-25): van con `choosePart` en la misma propuesta.
- Paso 4, primera tanda de correcciones hecha (`tools/games` 24 en verde; neto de producción sigue en +47). Falta la estrella de una tarjeta de "Played lately": la entrada no dice de qué parte es, así que quitarla borra todas las partes del zip. Propuesta a decidir por Fernando, en `KeepsGames` junto a `forget(KeptGame)`: `boolean keeps(KeptGame)` (si ese origen y parte es favorito) y `boolean keep(KeptGame)` (guardarlo como favorito con su parte y su máquina, sin abrirlo). Así la comparación queda en un solo dueño, la configuración.
- `KeepsGames.keeps(KeptGame)` y `keep(KeptGame)` aprobados por Fernando (2026-12-25): misma propuesta, cinco miembros en total.

**Autorización de Fernando (2026-12-25, se va):** seguir sola y firmar por la fifo las propuestas de superficie que este plan necesite, sin preguntar antes. Cada método firmado se anota acá con su motivo, para que lo revise a la vuelta. No incluye excepciones de cerco, commit, push ni publicar.
Orden: paso 4 y su revisión; D22 con su comando; paso 5; batería completa de plugins y cierre de la fase 6; después 7b, 7c, 8 y 9. La 10 solo se prepara.
- **Firma 0023 (2026-12-25):** `Desk.choosePart`, `KeepsGames.keeps/keep/forget(KeptGame)`, `TheGame.InTheCatalogue.of`. Núcleo probado e instalado.
- **Para que revise Fernando:** se borraron `PokModState` y `WindowState.appliedPokes` de `OOZxConfiguration` (130 líneas). `doc/plan-guardado-estado.md` los dejaba hasta que ningún `tool-pokes` publicado los nombrara: se buscaron en los 1267 jars de `~/.oozx` y `~/.m2` (0.1.0 a 0.1.7) y solo aparecen en los de oozx que los definen. Hacía falta lugar: el archivo estaba en su techo de líneas.
- Decidido por Dodo (2026-12-25): abrir un juego del buscador cuyo zip trae varios archivos toma el mejor sin preguntar, como siempre; preguntan las grabaciones y los favoritos o entradas sin parte anotada. Y un miembro más en el núcleo, `KeptGame.onMachine(String)`: lo mismo guardado para otra máquina, para no perder la parte al elegirla.

**D22, primera parte hecha (2026-12-25), en `tools/catalogue`; falta engancharla en `tools/games` y revisarla.**
- Lo aprendido es una capa en `~/.oozx/learnt.json`, consultada solo si el catálogo que viene no está seguro. No hay segunda copia del catálogo ni cambia `stamp()`.
- Aprender uno: 0,5 a 4 ms. Una pasada del fondo sobre 1000 copias desconocidas: 0,37 s.
- Prueba con archivos reales (10 tandas de 30 juegos sacados del índice): aprendió 212 de 300; por otro archivo reconoció bien 146 de 264 (estando en el catálogo serían 183). Confundió 2 de 842 ajenos: una compilación y un pariente. Ninguno de los aprendidos mal por lo aprendido.
- No distingue una compilación que no esté en el ZXDB de la máquina.
- `LocalGames.learn(Path, id, título)`: fuera del hilo de Swing, con el archivo ya descomprimido.
- Neto: +194 de producción, sin clases nuevas.
- **Firma 0024: `KeptGame.onMachine(String)`** (con la autorización general): elegir otra máquina para un favorito o entrada sin perder su parte. De paso `OOZxConfiguration` perdió un constructor vacío y un `@JsonPropertyOrder` puesto en la clase equivocada.
- **D22, revisión (2026-12-25): NEEDS_REVISION, corrigiéndose.** Graves: dos oozx abiertos se pisaban `learnt.json` y `library.json`; un nombre mal aprendido no se podía sacar. Medias: casi no reconocía compilaciones (se va a usar el dato que trae la búsqueda); un catálogo nuevo podía quitar un nombre. Decidido por Dodo: lo aprendido no se descarta por id; el catálogo que viene manda porque se consulta primero.
- **Paso 4, segunda revisión (2026-12-25): NEEDS_REVISION.** Resueltos los tres graves de favoritos. Decidido por Dodo para lo que queda:
  - La máquina elegida es del juego, no del catálogo: `TheGame.machine()` y `TheGame.onMachine(String)`. Con eso un juego sin id la conserva, y en el plugin se va el puente por `Desk.Game`.
  - Cancelar "¿qué parte?" no abre nada (antes abría la primera).
  - La estrella de una tarjeta de búsqueda que quitaría varios favoritos pide confirmación diciendo cuántos.
  - La tarjeta de "Played lately" abre como las de favoritos y no por `openSaved`; la ventana del historial sigue igual y es la única que recupera estados viejos de archivos borrados.
  - No se toca que `opensTheSameAs` ignore la clase: un mismo origen y parte no es a la vez grabación y juego.
- **D22 corregido (2026-12-25), en segunda revisión.** `LocalGames.learn(archivo, id, título, genreType)`; comprobado que el servicio de búsqueda propio responde `Compilation`. Neto en `tools/catalogue`: +187. Límite aceptado: dos oozx que aprenden en el mismo instante pueden perder uno de los dos, sin romper el archivo.
- **Firma 0025 (2026-12-25), con la autorización general:** `TheGame.machine()` y `TheGame.onMachine(String)`. La máquina elegida es del juego y no exige número de catálogo. Cancelar `Desk.choosePart` lanza `CancellationException` y no abre nada. Neto del núcleo: +32.
- **D22: APPROVED en segunda revisión (2026-12-25).** Un arreglo menor en curso: no volver a listar la carpeta por cada archivo desconocido. Conocido y aceptado: si oozx se cierra a mitad de un guardado puede quedar un `library.json.*.writing` suelto.
- Núcleo con 0025 probado e instalado.
- **Paso 4, última corrección hecha (2026-12-25):** todo se abre con `Desk.open(TheGame)`; la máquina elegida va con `onMachine`; confirmar antes de quitar varios favoritos; el doble clic no abre dos veces. Buscador: unas +25 líneas netas, más unas 31 del aprendizaje. Tests: games 42, catalogue 41, rzx 23, colores 39, 0 fallas. La revisión final va junto con el paso 5.
- **Paso 5: no se hace (decidido por Dodo, 2026-12-25; para que lo mire Fernando).** Sacar el estático de `LocalGames` sumaba de 7 a 13 líneas sin que nadie gane: la biblioteca con archivos propios ya existe (`GameLibrary`), `Configuration.shared()` pide una sección que se guarde en `config.json`, y los puentes tienen que quedar por los plugins publicados. En D10, `LocalGames` queda como excepción. De paso se arreglaron el doble clic en tarjetas de solo grabación y el "Opening..." que quedaba en la ventana de favoritos.
- **Paso 4: APPROVED en revisión final (2026-12-25).** Salvedad anterior, en plugdesk: si falla instalar lo que falta, `WhatIsMissing.bring` no avisa y el buscador queda en "loading" hasta cerrarlo.

## Fases 7b y 7c: diseño y decisiones (2026-12-25)

Diseño en `el-juego-7b-7c-diseno.md`. Decidido por Dodo con la autorización general, para que lo mire Fernando:
- 7b: una lista "Del juego" en la casetera, y después en disquetera y microdrive, sin carteles nuevos. Miembros: `GameData.fileHandedTo`, `Desk.gameOn`.
- 7c: botón "Grabar" en la barra de la máquina (hoy no hay forma de grabar una partida); cada toma es su propia grabación, con un `.szx` del final, y "Seguir desde el final".
- **D18 se posterga** (guardar solo lo escrito en un disquete): el motivo que tenía no era cierto, son unas 50 líneas y se puede agregar después sin miembros nuevos.
- Afuera: IDE y MMC; abrir juegos que son solo un disco.
- **Firma 0026 (2026-12-25), con la autorización general:** `GameData.fileHandedTo(Function<Path,T>)` y `Desk.gameOn(EmulatorWindow)`. Un dato guardado con `keep`, o sacado de adentro de un snapshot, no entrega archivo porque el suyo no dura.
- **Límite conocido de 7b:** al reabrir oozx con la sesión, las máquinas vuelven sin su juego (`gameOn` vacío), así que ahí la lista "Del juego" no aparece. Arreglarlo son unas 15 líneas en el escritorio, que está en su techo: se decide al terminar 7b.
- **7b hecha para cintas (2026-12-25):** botón "From the game" en la casetera (`FromTheGame`, en `tools/cassette`), solo si el juego trajo una cinta que no está puesta. Elegir la carga en la ventana, como el selector; para que entre en la máquina hay que apretar Play. Neto: +116.
- **Disquetes y microdrive, postergados (decidido por Dodo, para que lo mire Fernando):** la parte común tendría que ir al kit como clase con miembros públicos, y cerco solo firma miembros de interfaz. Hacerlo pide elegir entre una interfaz nueva en el kit o copiar la clase en tres plugins, que CLAUDE.md prohíbe. El disco de un zip se sigue poniendo a mano con el selector.
- **7c, primera versión (2026-12-25):** botón "Record" en la barra de la máquina (`RecordingTool`, `tools/rzx`), con "Continue from the end" en el clic derecho. Comprobado: volver al final sobre una máquina andando deja la interfaz enchufada y el disco escrito. En corrección: una toma que usa disquete no se reproducía igual (la máquina que reproduce no tenía la interfaz ni su ROM), el estado se podía tomar con la máquina andando, y salir del escritorio grabando perdía la toma.
- **Fase 8, en espera (2026-12-25):** la sesión "plan flujo completo" tiene cambios sin commitear en `LiveMap`, `MapFound`, `KeysFollowed` y `MapSettings` (worktree `oozx-plugins-analisis`), y todavía está decidiendo cómo se obtiene la X y la Y. Lo que se guardaría por juego es justamente eso. Se retoma cuando commitee.

## Fase 9: qué se puede retirar (inventario del 2026-12-25, sobre 983 jars publicados)

- **Ya, sin usuarios (unas 140 líneas, en curso):** `KeepsItsPlace`; de `WindowState`, `zOrder`, `snapshotName`, `searchQuery`, `turboMode`, `muted`, `paused`; `Desk.nameOf`; `DownloadAndUnzip.fetch(String)`; `isFavorite`, `addToSnapshotHistory`, `saveSnapshot`, `packedState`.
- **Se queda mientras se soporten los plugins 0.1.x (de 150 a 200 líneas):** `Desk.Game` y lo que lo recibe, `Desk.play`, `openSaved`, `WhatGameThisIs.gameIn(String)`, `FilesOfItsOwn.beside(String)`, `BesideTheGame` por String, `TheSameGameElsewhere.with`, `StartsAMachineOn` por archivo, `Opens.open(File,..)`, `removeFavorite`. Los llaman tool-games, tool-pokes, tool-rzx, device-spec256 y device-tapes publicados: sacarlos rompería el programa de quien los tiene.
- **Antes de ese retiro** faltan versiones con `TheGame` de `Desk.keep(Game)`, `showDetails`, `WhatGameThisIs.show` y `StartsAMachineOn.machineFor`.
- **Criterio de cierre, corregido:** no cuentan imágenes, ROMs, la base de ZXDB ni los temporales propios de un formato.
- Decisión de Fernando, cuando toque: desde qué versión se dejan de soportar los plugins 0.1.x.
- **Fase 9, primera parte aplicada (2026-12-25):** 117 líneas menos (127 menos en el código principal), sin nada nuevo. Comprobado en 1265 jars que nadie llama a `Desk.nameOf(JInternalFrame)` ni a `KeepsItsPlace`, aunque un comentario decía lo contrario. Un `config.json` viejo con los campos borrados se sigue leyendo (test). Se quedó `Snapshots.packed()`, que usa un test de los plugins.
- **7c, corregida (2026-12-25):** la foto inicial de una toma es la que escribe la sesión (`.szx`), y con eso una partida que escribe en un disquete se reproduce cuadro a cuadro igual (test; libspectrum también lee el archivo). El estado se toma siempre en el hilo de la máquina; si en 5 s no responde, se avisa. En oozx: las herramientas se enteran de que una máquina se va antes de que se desarme (`EmulatorInternalFrame.dispose`) y también al salir del escritorio (`keepTheSession`), por `WhatIsPluggedIn.closed`, con un rol interno del escritorio (`ToldAMachineGoes`). Sin firma.
- **Para que lo mire Fernando:** (1) una grabación hecha con oozx lleva adentro rutas de su disco (las ROMs elegidas y el archivo de origen), así que al compartirla se ven; (2) `RecordingTool` quedó en 182 líneas de código, el doble de lo estimado.
- **Por confirmar:** reabrir un juego de un zip justo mientras se guarda una toma podría guardarla con otra clave (un test falló una vez por eso; se corrigió el test).
- **Revisión de 7b, 7c y 9 (2026-12-25):** 7b y la primera parte de la 9, aprobadas. 7c con dos problemas leídos en el código, todavía sin reproducir: (1) un zip local se reescribe en el lugar cada vez que se abre, y una toma que se guarda en ese momento puede quedar con otra clave; (2) cargar un estado mientras se graba rompe la toma sin avisar. En corrección. La herramienta casi no se puede achicar (10 a 20 líneas).
- **Dos tests que fallaron una vez con la máquina muy cargada (2026-12-25):** `CostRegressionTest` (12 bytes por acceso contra 8; después 0 en la batería y 3 de 3 solo) y `TheDeskKeepsTheChosenGameTest.whenNothingOpensAGame...` (el diálogo falso del test no se aplicó y Java rechazó el real por no haber pantalla; el reemplazo vale solo para el hilo de la ventana de ese momento, y se supone que ese hilo cambió, sin confirmar). Ninguno se corrigió. El segundo conviene hacerlo independiente del hilo.
- **Fase 10, en diseño (2026-12-25):** el repo es `mvvproject/Spec256-Games`, público y de un tercero, clonado en `~/detodo/spectrum/Spec256-Games` (37 carpetas). Primero se mide cuántas se reconocen y cuándo haría falta la red.
- **Fase 10, diseñada y frenada (2026-12-25):** detalle en `el-juego-fase-10-diseno.md`. De las 37 carpetas, oozx reconoce bien 29, no reconoce 6 y confunde 2. Como está hoy Spec256, un origen remoto se bajaría al abrir el juego, en el hilo de la máquina, y se aplicaría solo. Para bajar recién al elegir hace falta `GameData.isHere()` en el núcleo (con firma) y unas 35 líneas en Spec256, contra lo aprobado en la fase 10 ("ni el núcleo ni Spec256 cambian"). El repo no tiene licencia. Decide Fernando:
  1. ¿Se cambian el núcleo y Spec256? (recomendado: sí)
  2. ¿Se publica con un repo sin licencia, bajando del original y mostrando el crédito? (recomendado: avisarle antes al autor; lo contacta Fernando)
- **Defecto aparte del catálogo:** la ficha "Spectral Invaders" tiene solo 3 trozos de huella y se confunde con Game Over 2 y Three Weeks in Paradise. No es la única: 226 de las 4922 fichas tienen 9 trozos o menos (47 tienen 3 o menos, 6 ninguno). `Index.identify` divide por la huella más chica, así que con 3 trozos una sola coincidencia ya da 0,33, sobre el umbral de 0,2. `GameLibrary.TOO_SMALL` (10) existe; falta ver si conviene aplicarlo también a las fichas que vienen con oozx, midiendo qué juegos chicos dejarían de reconocerse. Sin tocar.
- **Firma 0027 (2026-12-25):** `MachineChangeListener.aboutToChange()`, vacío por defecto. La máquina avisa, todavía entera y en su hilo, antes de un reset o de elegir modelo. Motivo: medido, una toma con un reset en el medio se reproduce distinta desde el cuadro 31, con otro modelo desde el 51, y nadie avisaba.
- **Un zip local ya no se reescribe si no cambió,** y lo que cambió se reemplaza de una vez (`DownloadAndUnzip.replaceIfChanged`). Sin probar en Windows, donde puede fallar si otro programa tiene el archivo abierto.
- **Queda sin cubrir en 7c:** aplicar pokes o cambiar de procesador mientras se graba también hace que la toma se reproduzca distinta, sin aviso. Una RZX no puede llevar un poke. "Continue from the end" sí queda bien, porque la foto del final es la real.
- **Defecto aparte, anterior al plan:** "File > Load State" (Ctrl+L) pide un archivo y no hace nada: `SpeccyEmulatorCore` no implementa `loadState` y queda el de `MockEmulatorCore`, que solo imprime una línea. Sin tocar; abrir el archivo con "Open..." sí funciona.
- **7c, segunda revisión: aprobada (2026-12-25).** En arreglo un caso de milisegundos: salir mientras se corta por un reset podía perder la toma. **Queda anotado, sin tocar:** al cambiar un cartucho (Interface 2, Dock) o enchufar un equipo mientras se graba, el aviso llega con el cambio ya hecho, así que "Continue from the end" de esa toma puede arrancar mal (leído, no reproducido).
- **Último arreglo de 7c hecho (2026-12-25):** la escritura de la toma se anota antes de soltar el grabador, así que salir siempre la espera (test en rojo primero). Corre la batería completa de los plugins.
- **Fase 10, aprobada por Fernando (2026-12-25):** se cambian el núcleo (`GameData.isHere()`) y Spec256 para que los colores se bajen recién al elegirlos. Esto reemplaza "ni el núcleo ni Spec256 cambian". Publicar el plugin sigue sin decidir: el repo no tiene licencia y falta escribirle al autor.
- **Firma 0028 (2026-12-25):** `GameData.isHere()`, sí por defecto: quien lista los datos de un juego sabe, sin leerlos, cuáles habría que bajar. Sin instalar hasta que termine la batería de los plugins (las tres fases comparten `~/.m2`).
- **Aprobado por Fernando (2026-12-25):** sumar al catálogo que se publica las huellas de los juegos del repo de colores que oozx no reconoce, con `CatalogueBuilder`.
- **Fase 10, parte A hecha (2026-12-25):** `tools/remote-data` con `RemoteRepository` y el índice de 36 carpetas (la 37 era un `readme.txt`), con `sha256` por archivo; 8 ids puestos a mano con ZXDB (evidencia en el informe: Bubbler 0009318, Gun Runner 0002181, Jilly's Farm 0032200, Page/Pharaoh 0030190, los dos Sink 0030415, Game Over 2 0001958, Three Weeks 0005239). Para mirar: ZXDB llama "Game Over 2" a Phantis; por memoria el del repo es la segunda carga de Game Over.
- **Condición para publicar:** el plugin exige una versión exacta de `device-spec256`; el Spec256 con el cambio tiene que salir como 0.1.8 o más, porque un 0.1.7 sin el cambio ya está publicado y pasaría el control.
- **7c cerrada (2026-12-25):** batería corta de los plugins, 2204 tests, 52 salteados, 0 fallas, 16 minutos. Sin los 14 tests largos del mapa, las trazas y Spec256, por pedido de Fernando (los prueban otras sesiones). La larga, cortada antes, había pasado los módulos anteriores a Spec256 (51 de 87) sin fallas, incluidas las trazas.
- **Fase 10, parte B hecha (2026-12-25), en revisión:** Spec256 lista los colores remotos con su autor y los baja al elegirlos; solo se ponen solos los que vienen con el juego. El caso "remoto más un gfx local" tiene test. Catálogo: 3 fichas nuevas (0032200, 0030190, 0030415) y 4 con dos huellas unidas (0009318, 0002181, 0001958, 0005239); sobre 5194 imágenes locales cambió una sola respuesta, un recopilatorio que estaba empatado. Para mirar: en Bruce Lee y Silk Worm se baja también el snapshot (son 128K y Spec256 lee de ahí un banco), y en las 7 carpetas con `.ezx` viene todo junto.
- **Revisión de la fase 10 (2026-12-25): NEEDS_REVISION.** Bien: cero red al abrir y listar, un remoto nunca se pone solo, los locales igual, huellas seguras. Reproducido: con dos elecciones seguidas gana la bajada más lenta, y una bajada vieja deshace "No colours". Además no se ve que está bajando. En corrección.
- **Probado en el escritorio real (2026-12-25), en `~/detodo/spectrum/prueba-el-juego`:** elegir la parte de un zip y favorito (con los plugins publicados: andan con el núcleo nuevo); historial, colores del disco y del repo en la misma lista, bajar y poner los del repo, grabar una toma y "jugados recientemente" (con los nuevos). Encontrado: el nombre largo del remoto ensancha la lista y tapa los botones de al lado. Sin probar en pantalla: continuar una grabación, otras cintas en la casetera, abrir desde el buscador.
- `CatalogueBuilder` puede pisar las huellas agregadas a mano si se regenera desde un directorio con el catálogo viejo: antes, copiar ahí el publicado.
- **Fase 8 partida en dos (2026-12-25):** A, `ColourCache` pasa a datos del juego: no choca con la otra sesión, en curso. B, X/Y y sala por juego: sigue esperando a que commitee.
- **Segunda revisión de la 10:** las carreras anteriores, bien. Queda: en pausa, "No colours" y después un remoto, el remoto no se pone; en corrección con tres detalles.
- **Aprobado por Fernando (2026-12-25):** sacar de oozx el soporte de los plugins 0.1.x; la próxima versión de oozx y de los plugins es 0.2.0, publicadas juntas. Antes de cerrar se comprueba qué ve quien tenga plugins 0.1.x instalados aparte. Las versiones se cambian al publicar, que sigue siendo decisión suya.
- **Decidido por Fernando (2026-12-25): la parte B de la fase 8 sale de este plan** y pasa al del mapa. La fase 8 se cierra con la parte A.
  Lo que se pasa: guardar por juego la X, la Y, la celda de sala y las salidas ya encontradas (`TheGame.keep`/`dataOf`), para no buscarlas de nuevo; y pasar a datos del plugin lo de `xy-dadas.tsv`. Condición: hacerlo cuando la búsqueda en vivo sea confiable, para no guardar un error, y dejar siempre cómo volver a buscar. TDD: el mismo juego abierto como rzx y como z80 usa lo mismo; si hay dato, no recalcula.
- **Firma 0029 (2026-12-25, fase 9):** `StartsAMachineOn.machineFor(TheGame)`, `AboutAGame.howMany(InTheCatalogue)` y `page(InTheCatalogue, Optional<TheGame>)`, `Desk.keep(EmulatorWindow)`, `Desk.openSaved(entrada)`, `WhatGameThisIs.gameIn(TheGame)` con Optional y `show(TheGame)`. Motivo: reemplazan a los que recibían `Desk.Game`, una ruta o un `File`, que se retiran con el soporte de los plugins 0.1.x.

**Revisión de las fases 8 A y 9 (2026-12-25): NEEDS_REVISION.** Se corrigen: un juego que no se puede leer hacía fallar toda la respuesta por color; la estrella perdía el título que solo sabía el historial; dos tests que faltaban y restos de nombres. Quedan anotados, sin corregir:
- Las cajas por color se guardan por el estado con que empieza la grabación en vivo, así que casi cada sesión suma un conjunto nuevo que nadie borra, y cada consulta lee todos los del juego. La caché vieja también crecía, pero leía solo el archivo pedido. Es para el plan del mapa.
- Un mapa sobre una máquina que mueve una grabación no tiene juego, y entonces no guarda las cajas. Antes las guardaba, aunque casi nunca se reusaban.
- Plugins 0.1.x que oozx 0.2.0 no trae adentro: cargan y fallan con `NoSuchMethodError` al usarlos, sin aviso previo. Decidir antes de publicar.
