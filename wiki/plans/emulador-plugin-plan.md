# El emulador como plugin

**Estado: aprobado por Fernando (2026-12-27), con las tres propuestas.**

Idea de Fernando: el núcleo no trae ningún emulador; todo se arma con plugins, y el emulador es uno más.

## Qué tiene que quedar

- **oozx solo** es el escritorio: ventanas, buscador, catálogo, juegos, descargas, configuración y plugins. Abre y anda sin
  ningún emulador; al querer jugar dice que falta uno y ofrece instalarlo.
- **El emulador** es un plugin que viene incluido en la descarga: quien baja oozx juega igual que hoy.
- **Los dispositivos y máquinas** (128K, casetera, Spec256...) dependen de ese plugin, no de oozx.

## Lo medido

| Módulo | Líneas | Qué es |
|---|---|---|
| `emulator` | 16.869 | El Z80. Ya está aparte |
| `machine/core` | 10.926 | Unas 7.700 son la máquina; el resto, juegos, descargas y configuración |
| `machine/generated` | 30.361 | El procesador rápido generado |
| `machines`, `ula`, `media/snapshot`, `host/*` | 2.773 | Máquina |
| `machine/devices/kit` | 2.063 | Mezcla: 10 de 23 archivos usan la máquina |
| `machine/app` | 3.292 | 8 de 14 clases usan la máquina |
| `machine/ui` | 3.701 | Nada de la máquina |

- Los juegos (`games`), las descargas y la configuración no necesitan la máquina. El corte dentro de `core` es limpio.
- Los contratos del escritorio nombran la máquina en cuatro métodos: `Desk.show(Speccy)`, `EmulatorWindow.machine()`,
  `Session.loses(Speccy)`, `Equipment.usedBy(Speccy)`. Es el nudo del plan, y es chico.
- Por la ventana llegan a la máquina una docena de clases de plugins; varias solo buscan `.control` (pausa, archivo, opciones).
- 48 de los 49 dispositivos dependen de la máquina. No la necesitan `curvature`, `help`, `looks`, `controls`, `games`,
  `remote-data`, `coloured-boxes`, `zxinfo` ni `view` (salvo `.control`).
- Hoy, para saber qué modelos existen, el escritorio construye una máquina entera. Sin emulador, falla al arrancar.

## Lo que el sistema de plugins ya da, y lo que le falta

- Ya da: un plugin ve las clases de otro del que depende, y esa dependencia se deduce sola al compilar. Los que vienen
  incluidos se instalan sin internet en el primer arranque. Si falta la dependencia, se rechaza solo lo que depende de ella.
- Le falta (en crystal):
  1. Los roles, es decir, las interfaces que un plugin puede cumplir, se buscan solo en la aplicación. `Extension` y
     otros pasarían a estar en el plugin del emulador, y no los vería.
  2. Un plugin comparte objetos con el que depende solo si depende de uno. Al sumar el emulador, `beta128` (que depende
     del disco) o `divide` (de IDE) pasarían a tener dos.
  3. Los módulos del mismo grupo se dan por incluidos en la aplicación: hay que decirle cuáles lleva el plugin.

## Fases

Las fases 1 a 4 no cambian nada a la vista, y dejan oozx mejor aunque se parara ahí.

| Fase | Qué se hace | Cómo se sabe que está |
|---|---|---|
| 0 | **Ensayo en una copia:** el emulador como plugin con un solo dispositivo (la casetera). Descartable | Se abre un juego de cinta; se mide el arranque y la velocidad, y se listan los accesos entre paquetes partidos que fallen |
| 1 | **Un contrato entre el escritorio y el emulador.** `EmulatorCore` se achica a lo que se usa (hoy unos 36 métodos, 14 sin quien los llame) y reemplaza a `Speccy` en los cuatro métodos. Un rol dice qué modelos y procesadores hay y arma uno nuevo; sin nadie que lo cumpla, la lista está vacía | Los contratos no importan nada de la máquina; pasan los tests |
| 2 | **Partir `core`:** juegos, descargas y configuración van a un módulo del escritorio. Los paquetes conservan el nombre, así que los `import` no cambian | El módulo nuevo compila sin `emulator` |
| 3 | **Partir `kit` y `app`:** los marcos de dispositivos, `SpeccyEmulatorCore`, el teclado y el bucle que hoy está en el lanzador van con el emulador | `app` compila sin la máquina |
| 4 | **Arreglar crystal** (los tres puntos), con sus tests, y publicarlo | Un plugin define un rol y otro lo cumple |
| 5 | **El emulador pasa a plugin,** incluido en la descarga. Se rearman los 72 | Se ve igual que hoy, con una copia de la carpeta de Fernando y con una instalación nueva |
| 6 | **oozx sin emulador:** arranca, busca juegos y muestra la configuración; al jugar ofrece instalarlo; las máquinas guardadas esperan | Probado en pantalla sin el plugin y volviéndolo a poner |

Orden: 0 decide si se sigue y qué hace falta en la 4. Después 1 → 2 → 3, y la 4 puede ir en paralelo. 5 y 6 al final.

## Resultado del ensayo (fase 0, 2026-12-27): va, con cambios

Sin ventanas, un 48K y un juego de cinta: el emulador como plugin da la misma imagen que en la aplicación. Informe:
`wiki/plans/emulador-plugin-fase-0.md`. Arranque del proceso 1,28 s contra 1,39; memoria 87 MB contra 91. En los 72 plugins no
hay ningún acceso entre paquetes partidos que falle. **Velocidad sin resolver:** mediana 4 a 9 % menor, con más dispersión que
diferencia; se repite con la máquina quieta antes de la fase 5.

Se suma al plan:
- Fase 2: `Shelf`, `ShelfHere` y `AGame` van juntas, igual que `Download` y `DownloadAndUnzip`. `application.properties` y
  `config.json` de `core` van al escritorio; las ROM, con la máquina.
- Fase 4: al empaquetar, fundir en el plugin los datos de las librerías que lleva; no volver a copiarlas en cada arranque.
- Fase 5: los 7 módulos de la máquina llevan en su manifest a qué plugin pertenecen, o no se deduce la dependencia; el plugin
  no lleva lo que la aplicación ya tiene (hoy serían 31 MB repetidos).
- Fase 6: probar instalar el emulador con el escritorio abierto.

## Riesgos

- **Velocidad.** Las clases cargadas por un plugin no deberían andar más lento, pero se mide en la fase 0 y otra vez en la 5.
- **Paquetes partidos.** Una clase que usa algo sin `public` de otra del mismo paquete falla si quedan en plugins distintos.
  Falla recién al usarla, así que se busca en el código compilado, no a mano.
- **Plugins ya instalados.** Los viejos no declaran que dependen del emulador y no van a cargar. Los incluidos se
  reemplazan solos solo si la versión sube: esta vez hay que subirla.
- **Consumidores de afuera.** `oozx-translator` y `zx-lift` usan estos módulos como librerías. Siguen publicándose con el
  mismo nombre; el plugin solo los empaqueta.
- **La rama del mapa** toca `generated` y `rzx`: conviene unirla antes de la fase 2.

## Fuera de este plan

- Un segundo emulador. `machine/bridge` ya habla con Fuse y sería el candidato natural para comprobar que el contrato sirve.
- Partir el emulador en más plugins (procesador, 48K, sonido).

## Decisiones de Fernando (aprobadas las tres propuestas, 2026-12-27)

1. **¿Un plugin o varios?** Propuesto: uno solo, con Z80, 48K, ULA y procesador rápido.
2. **¿Antes o después de publicar la 0.2.0?** Propuesto: publicar la 0.2.0 con lo que ya está y hacer esto para la 0.3.0. En contra:
   los plugins de otras personas se rompen dos veces.
3. **¿Unir la rama del mapa antes de la fase 2?** Propuesto: sí.

## Fase 1, a decidir por Fernando (2026-12-27)

Lo aprobado decía que `EmulatorCore` reemplaza a `Speccy` en los cuatro métodos. En `loses` y `usedBy` no se puede sin un cast: quien
los cumple necesita los dispositivos de la máquina. Propuesto (`emulador-plugin-fase-1-diseno.md`, paso 4): esos contratos
quedan del lado del emulador con `Speccy`, y del escritorio se separa un `Desk` que no lo nombra. Los pasos 1 a 3 valen
igual con las dos formas y se hacen ya.

- **Aprobado por Fernando (2026-12-27):** el paso 4 de la fase 1 divide el contrato por lado (`Desk` no nombra `Speccy`; `MachineDesk` y lo de los aparatos quedan del lado del emulador), en vez de reemplazar `Speccy` por `EmulatorCore` en los cuatro métodos.

## Fase 4, resultado (2026-12-27; copia `crystal-roles`, rama `roles-en-plugins`, sin commitear)

- 130 tests (eran 124), sin fallas. Neto: +23 líneas de código, sin clases nuevas.
- `PluginService.definedRoles()`; un plugin con varias dependencias recibe los mismos objetos que sus padres, no copias;
  lo que dicen de sí los módulos que un plugin lleva se funde al empaquetar; las bibliotecas se extraen una vez (`libs/<crc>-<tamaño>.jar`).
- **Para la fase 5:** las dependencias de los módulos que lleva un plugin no se deducen de su código, solo de `@Needs` y `@OnlyWith`.
  Los plugins ya empaquetados hay que recompilarlos.
- **Para la fase 6:** un inyector ya creado no ve los roles de un plugin instalado después, y retiene las clases de roles
  de un plugin desinstalado mientras viva. No bloquea la desinstalación. El segundo punto se leyó, no se midió.
- Sin probar: compilar oozx y los plugins contra este crystal; el empaquetado real por maven; Windows.
- **Fase 1, paso 4 (2026-12-27):** `keep`/`bringBack` quedan en `Desk`, y solo la parte de la máquina se le pide a `MachineDesk`: en la fase 6 las otras ventanas tienen que volver sin emulador.
- **plugdesk 0.1.10 (2026-12-27):** `Desk.window(String)` deja de prometer `null` y devuelve `Optional`; la fase 1 lo necesita. Copia `plugdesk-ventana`, rama `ventana-opcional`. Hay que publicarla antes de subir oozx: preguntarle a Fernando.
- Tests de la fase 1 (2026-12-27): 3.581, con un solo fallo, `AGameFor128KPlaysInItsColoursTest`, por su límite de 60 s; solo pasa en 43-50 s, igual que el 26/12 (44 s). Sin correr: mapas, trazas, spec256 completo, generated y bridge.
- **Fase 1 vista en pantalla (2026-12-27), con copia de la sesión de Fernando:** vuelven máquina, mapa, RZX, Game Browser y Catálogo; menú de modelos, máquina nueva, arrastre a Cassette y a Replay, y cierre por File > Quit, bien y sin errores.
- **Error anterior a la fase 1, igual en la versión instalada:** una máquina guardada, abierta y vuelta a guardar pierde el juego (vuelve en "© 1982"). Evidencia en `~/.cache/guardada/`; ramas `maquina-guardada`.
- **Caché pisada:** compilar oozx sin `-Dcrystal.bundleGroupId=` (IntelliJ, `mvn install`, las auditorías) mete en `target/classes` los plugins 0.1.7 viejos de `~/.m2`; al correrlo pisan los de `~/.oozx/plugin-cache`, porque la versión es la misma. Lo resuelve pasar a 0.2.0.
- Instalado en `~/.oozx` el 2026-12-27, con copia en `/home/fernando/.oozx-antes-de-la-fase-1` (incluye el jar anterior). Fernando: "seguí sola".
- **Fase 4 con oozx (2026-12-27):** oozx y los 82 jars de plugins compilan contra `crystal-roles` y quedan iguales por dentro; en pantalla arrancan los 72, vuelve la sesión, arrastre a Replay, máquina nueva y Quit, sin errores. No se midió la memoria retenida al quitar un plugin.
- **Partida que se perdía, corregida (2026-12-27, oozx `a01a05187`, plugins `4af3f98b`, jar de la terminal cambiado):** un `HALT` restaurado con la máquina ya detenida avanzaba el PC; `Halt.execute()` ahora queda siempre en su dirección (-8 líneas contando el núcleo generado). Test en `ASessionIsKeptAsAnSzxTest` (plugins, rama `maquina-guardada`). Cuatro vueltas de abrir y cerrar en pantalla con la partida real, bien. cerco en verde. Sin corregir: el SZX no guarda el último valor del puerto FE (`chFe`).
- **Aprobado por Fernando (2026-12-27): todo lo de plugins a `main`, sin subirlo hasta la 0.2.0** (un push a ese `main` publica todos los plugins). Orden: (1) la sesión del mapa commitea la unión en `mapas-con-el-juego`; (2) sumar los dos commits de `main` (`bc8fa2a8`, `23f47716`), tests y pantalla; (3) mover `main` y avisar a las otras sesiones; (4) borrar copias viejas ya incluidas en `main` y sin nada pendiente.
- **Reglas para las sesiones:** cada una en una rama de `main`, tocando solo su plugin; cada librería de `libs/` con una sesión dueña y aviso antes de tocarla; ramas cortas, actualizadas de `main` al empezar y devueltas al terminar cada parte con sus tests bien; las fases 2 y 3 del emulador, en tandas cortas.
- **A revisar a futuro: Better sound, dos voces de pulsos (Trantor).** Sumado a `main` de los plugins sin medir, por decisión de Fernando (2026-12-27). Falta: oírlo con `trantor.rzx` y ver que no empeore Equinox ni otros juegos, porque duplica la tolerancia del período para las voces separadas (`Runs.ofAVoice`). Original en la rama `better-sound-pendiente`.
- **`main` de los plugins movido a `61ab7db0` (2026-12-27), sin subir:** el juego, el mapa con las fichas (`ae20d506`), las grabaciones de SPIN y las largas, y Better sound. 97 módulos; tests de grabaciones, mapa y mappings bien, salvo dos conocidos del mapa; visto en pantalla. Quedan aparte `ocho-planos`, `mapas-intervencion` y el `31b60bff` del mapa, que llegan por ramas. **La fase 2 parte de ahí.**
- **Fase 2 aprobada por Fernando (2026-12-27)** según `emulador-plugin-fase-2-diseno.md`; ramas `emulador-juegos` en `oozx-guardada` y `oozx-plugins-contrato`.
- **Spec256 rápido (`ocho-planos`, 2026-12-27):** toma su máquina del núcleo generado (`Core`, `OptionalBinder<Core>`, `generated-core`). Avisarle a esa sesión antes de cambiar algo de eso, y cuando `SnapshotOnFile` entre a `main`. En la fase 5, `generated-core` tiene que quedar visible para ese plugin.
- **Fase 2, resultado (2026-12-27):** `machine/games` con 19 clases, sin máquina; rol `SnapshotOnFile`; `CatalogueBuilder` también pregunta por él. 98 módulos compilan, unos 1.060 tests sin fallos, plugins ya empaquetados compatibles, pantalla bien (vuelve la sesión, Replay con mapa, Quit y reabrir). Neto: +24 código, +49 pom, +30 tests. Sin verificar: oozx-translator y zx-lift.
- **Fase 3 aprobada por Fernando (2026-12-27)** según `emulador-plugin-fase-3-diseno.md`; ramas `emulador-maquinas` en `oozx-guardada` y `oozx-plugins-contrato`. Se le muestra el resultado antes de commitear.
- **Fase 3, tanda 1 (2026-12-27), revisada, sin commitear:** `EmulatorControl` en `games`; contratos del escritorio en `ui`; `Session` partida, la mitad de máquina es `MachineSession` (en `kit`); `MachineDesk` ya no es un `Desk`. Neto +63 código. La copia de trabajo pasó a `oozx-maquinas` (rama `emulador-maquinas-2`), porque una auditoría intermedia achicó el registro de cerco en `oozx-guardada`; ese registro no se tocó. Las auditorías intermedias van en un clon descartable. Parches: `~/.cache/guardada/fase3-tanda*.patch`.
- **Fase 3, tanda 2 (2026-12-27):** el escritorio quedó separado y no nombra nada de la máquina, tests sin fallas. No se cierra: cerco da 88 hallazgos además de los de superficie (58 son métodos entre las clases ayudantes nuevas; el resto, casi todo deuda vieja que cambió de archivo) y el código creció unas 600 líneas contra 100 a 150 estimadas. Parches: `~/.cache/guardada/fase3-tanda2*.patch`. A decidir por Fernando.
- **Aprobado por Fernando (2026-12-27): opción A.** La ventana de cada máquina es dueña de lo suyo: qué juego tiene, cómo se guarda y se escribe, qué se pierde al cerrarla y qué equipo ya se le abrió. Desaparecen `GamesOnTheMachines` y `MachineFiles`; los problemas viejos que reaparecen se arreglan, sin excepciones de cerco. La separación del escritorio y sus tests quedan. En las copias aparte, sin commitear.
- **Tanda 2, opción A (2026-12-27):** cada ventana ya es dueña de lo suyo y sobran los dos ayudantes; tests sin fallas. cerco bajó de 88 a 49 hallazgos fuera de los de superficie y el código sigue en +587 líneas. Última vuelta en curso: el teclado vuelve al escritorio, el equipo cumple `MachineDesk` en vez de pasar por reenvíos y un solo contrato para el conjunto de máquinas. Parches `fase3-tanda2b*.patch`.
- **Aprobado por Fernando (2026-12-28): instalar los 72 plugins de `main` en `~/.oozx`, después de que pruebe el emulador con el mapa nuevo que le arma la sesión del mapa.** Compilados en `~/.cache/plugins-c7a970f0`; ensayar con copia de su sesión y hacer copia de seguridad.
- La tarjeta de carga entró a `main` (oozx `105260cf8`, plugins `c7a970f0`): la fase 3 tiene que sumarla al terminar la tanda 2 (`Opening`, `Place`, `PlaceOfAMachine`, `DropOverlay`, `ZXSpectrumDesktopApp`, `WhatGameThisIs`).
- **Fernando (2026-12-28): "seguí sola".** Incluye commitear y subir el arreglo de `Sound.setCard` si cerco da bien, e instalarlo con los 72 plugins (con respaldo, y oozx cerrado). La fase 3 se le muestra antes de commitear, como pidió.
- **Hecho (2026-12-28):** arreglo de `Sound.setCard` en `main` (`dfdfb7b58`, subido) e instalada la app con los 72 plugins de `main` (`fe511a55`). Respaldo: `~/.oozx-antes-de-los-72` (con `app-anterior.jar`). La fase 3 tiene que sumar `dfdfb7b58` a sus copias.
- A revisar: `StackTest.testPUSH_IX_IY` dio un índice 65536 una vez en la corrida de la sesión del mapa (sin repetir).
- **Revisión de la tanda 2 (2026-12-28):** sin errores de comportamiento. A corregir: un test que dejó de probar que una máquina que no pudo volver conserva su archivo, y 75-100 líneas de más. Con eso, unas +200 a +230 de código: la estimación de +100 a +150 era baja. En la prueba de pantalla hay que ver que `Plugins.found(Emulator.class)` encuentre las máquinas: los tests las arman a mano.
- **Tanda 2 en pantalla (2026-12-28), sobre `dfdfb7b58`, escritorio vacío y sin los plugins recompilados:** arranca sin errores, encuentra las máquinas (`Plugins.found(Emulator.class)`) y New Machine crea un 48K que llega al cartel de Sinclair. En la tanda 4, con los 72 plugins recompilados: comparar los botones de la ventana de la máquina con la versión instalada, abrir un juego, arrastrar, sesión.
- **Regla para cerrar cerco (2026-12-28):** 0 avisos que no sean de superficie, sin excepciones; revertidos dos pedidos de la revisión que ahorraban ~40 líneas y subían los avisos de 8 a 27.
- **Tanda 2, cierre con cerco (2026-12-28):** de 27 avisos quedan 5. Decidido: `MachineCore.machine()` deja de ser opcional (solo faltaba en dobles de test); `Opens.open` pierde `entry`, que ya lo dice el juego; el bucle de `Speccy.emulation` pasa a ser privado de quien lo usa; el constructor de `MachinesOnTheDesk` va en la propuesta; `emptied` se intenta sin `instanceof`, y si no hay forma honesta se le muestra a Fernando. Parches previos: `~/.cache/guardada/fase3-tanda2d*.patch`.
- **Tanda 3 hecha, en revisión (2026-12-28):** las máquinas están en `machine/spectrum`; `app` la ve solo al ejecutar. Tests en verde en 12 módulos y compilan los 99. Parches: `~/.cache/guardada/fase3-tanda3*.patch`. El bucle de la máquina pasa a `Speccy implements Runnable`. Código neto: +604 en oozx, contra +100/+150 estimados: se revisa qué achicar.
- **Revisión de la tanda 3 (2026-12-28):** sin errores en el uso normal. En corrección: dos tests flojos, no perder máquinas guardadas si no hay emulador, y unas 65 líneas repetidas.
- **Anotado para la fase 5:** sin emulador, File/Open no hace nada ni avisa. **Para mirar en pantalla:** el orden de los menús. **Al publicar 0.2.0:** `oozx:spectrum` reusa el nombre del módulo de JSpeccy borrado; no publicarlo como 0.1.7.
- **Prueba en pantalla de la fase 3 (2026-12-28), bien:** 72 plugins y copia de la sesión de Fernando. Volvió la sesión entera, los menús, arrastrar Head over Heels sobre la máquina (zonas, tarjeta, grabación, mapa y RZX enganchados), salir por File/Quit y volver a la misma habitación. Sin excepciones. Paquetes: `~/.cache/plugins-fase3`.
- Queda antes de mostrarla: un contrato para `run` y `later` de la máquina (17 lugares le pedían trabajo por su bucle interno), nombre `spectrum-machine` para el módulo, y traer `bb8fa6d2` de plugins.
- **Fase 3, cierre (2026-12-28):** `RunsOnItsThread` en `core`; módulo publicado como `spectrum-machine`; plugins sobre bb8fa6d2. Cerco en clon: 129 de superficie y el constructor de `MachinesOnTheDesk`; 9 autopsias. Paquetes en `~/.cache/plugins-fase3b`, parches `fase3-final*.patch`. Ensayo final en pantalla: 72 plugins cargados y sesión completa.
- **Ya pasaba antes de la fase 3:** el primer arranque con `plugin-cache` vacía gasta en el hilo de la pantalla ~70 s (los plugins se enchufan ahí, con la ventana en negro); con la cache llena, ~7 s. Medido igual en la versión instalada. Para mejorar después.
- **Aprobado por Fernando (2026-12-28, "dale"):** commitear la fase 3 (oozx con push, plugins en `main` local sin push), firmar su propuesta por la cola e instalar la app y los 72 plugins en `~/.oozx` con respaldo.
- **Instalada (2026-12-28):** app + 72 plugins de la fase 3 en `~/.oozx`; respaldo con el jar anterior en `~/.oozx-antes-de-la-fase-3`. Parches aplicados y staged en los dos `main`; 9 autopsias archivadas; propuesta completa esperando la firma 0038.
- **Fase 3 cerrada (2026-12-28):** cerco en verde con la propuesta 0038 firmada; commiteada en oozx y en el `main` local de plugins (sin push).
- **Aprobado por Fernando (2026-12-28):** empezar el diseño de la fase 5, sin tocar código, y repetir la medición de velocidad.
- **Aprobado por Fernando (2026-12-28):** programar la fase 5 según `emulador-plugin-fase-5-diseno.md`, en copias aparte y mostrándole el resultado antes de commitear; una sola 0.2.0, después de las fases 5 y 6 (reemplaza la decisión 2).
- **Fase 5, paso 1 (2026-12-28), hecho en copias:** 66 de los 72 plugins declaran solos la dependencia (los 6 restantes no usan la máquina); sin la máquina en el jar cargan los 73, arma un 48K con 47 dispositivos; con el classpath de IntelliJ, lo mismo, `Speccy` sale de `target/classes` y ninguna extensión se repite. El `.jar` sin plugins baja de 36 a 11 MB; el plugin pesa 22 MB. Crystal: +18 líneas, sin clases nuevas.
- **Velocidad, repetida (2026-12-28), con el ensayo de la fase 0:** 9 pares, plugin/aplicación mediana 1,007. En los 4 pares con la máquina tranquila: 1,007, 1,025, 1,132 y 0,996. Los pares por debajo de 0,85 fueron con más carga en la corrida del plugin. No hay diferencia medible.
- **Ojo al publicar:** `package` solo, sin `install` antes, arma la descarga sin el emulador y no avisa; `release.yml` hace `install` primero.
- **Fase 5, pasos 2 y 3 (2026-12-28), en copias (`oozx-maquinas` y `oozx-plugins-contrato`, rama `emulador-en-plugin`; `crystal-roles`, rama `parte-de-un-plugin`; `plugdesk-ventana`, rama `crystal-019`), sin commitear:** íconos en `ui`; fuera jaxb, activation, colt, commons-io, y gson y jna de `app`. Tests sin fallas propias; `aFullHistoryKeepsNoState` falla solo con una JVM por clase. En pantalla, con copia de la carpeta de Fernando, carpeta vacía y classpath de IntelliJ: bien. Capturas en `~/.cache/fase5/shots`. Sin probar en pantalla: RZX reproduciendo, mapa, insertar cartucho, sonido.
- **Errores anteriores a esta fase:** File > Load State no hace nada (`loadState` cae en `MockEmulatorCore`; File > Open del mismo `.szx` sí anda). Por lectura: los íconos propios de algunos plugins (Multiface, impresora) no se ven y queda el texto.
- **Aprobado por Fernando (2026-12-28):** publicar crystal 0.1.9 y plugdesk 0.1.11, commitear la fase 5 (oozx con push, plugins sin push), instalarla en `~/.oozx`, y arreglar File > Load State como cambio aparte.
- **Pedido por Fernando (2026-12-28):** sumar a la fase 6 la mudanza del código del emulador fuera de `versions/oozx`; planificada en `emulador-plugin-fase-6-diseno.md`, se hace otro día.
- **Fase 5, última prueba en pantalla (2026-12-28):** RZX por el reproductor y por arrastre, y mapa dibujándose: bien. Spec256 salía sin colores porque la configuración de Fernando tiene `spec256.colourless`. Anteriores a esta fase, igual en la instalada: cada juego abierto en lugar de otro deja tres hilos de sonido más; un File > Open que falla deja en negro la máquina que reproducía. Se arreglan aparte con Load State.
- **Fernando (2026-12-28):** no esperar más el candado de compilación.
- **Medido el 2026-12-28:** abrir un juego tardaba 60–120 s con los 73 plugins (62–92 s ya antes de la fase 5), porque `answering` y `available` releían enteros todos los jars. Con crystal 0.1.10 (la ficha al principio del jar) y plugdesk 0.1.12 (un jar sin cambios no se relee) tarda 1,5–2,4 s. Hecho en `crystal-roles` (rama `ficha-directa`) y `plugdesk-ventana`; falta el OK para publicar.
- **Corrección de la medición (2026-12-28):** los 60–120 s eran sin red y con la máquina cargada. Con red y la máquina casi libre: instalada 23,0 y 21,0 s; arreglada 1,9 y 1,5 s. En reposo con todo en pausa: 113 % de CPU contra 10 %. Causas: jars releídos enteros (crystal 0.1.10 y plugdesk 0.1.12), catálogo pedido sin fin cuando no contesta (plugdesk 0.1.12, `Releases.publishedIfKnown`), y una máquina en pausa girando sin descanso y sin poder terminar (`MachineLoop`, `SpeccyEmulatorCore.finishEmulation`, rama `cargar-estado`). Todo sin commitear ni publicar; falta el OK.
- **Aprobado por Fernando (2026-12-28):** publicar crystal 0.1.10 y plugdesk 0.1.12, commitear los arreglos (oozx con push, plugins sin push) y reinstalar en `~/.oozx`.
- **Decidido por Fernando (2026-12-29):** publicar la 0.2.0 sin esperar a la fase 6. oozx publicado (`9e50aa5a6`, etiqueta 0.2.0). Plugins: `main` subido (`ec95a32a`), pero sin publicar: JitPack falló al compilar la etiqueta porque no pudo bajar Maven de archive.apache.org. Con esa compilación rehecha, subir el commit local de `oozx-plugins` (cambia un test de `tools/map`) dispara la publicación.
- **Fernando (2026-12-29):** empezar ya la mudanza del emulador (fase 6, parte B) mientras se publican los plugins. Copia: `oozx-mudanza`, rama `app-sin-maquina`. Se le muestra antes de commitear en `main`.
- **0.2.0 publicada entera (2026-12-29):** JitPack recompiló sola la etiqueta; plugins `7c7103e1`, 71 en el catálogo. No tienen publicación propia `oozx-emulator` ni `coloured-boxes` (`plugins.yml` solo publica `device-*` y `tool-*`): van adentro de la descarga. Resolverlo en la fase 6: sin eso, quien quite el emulador no puede volver a ponerlo desde la ventana Plugins.
- **Aprobado por Fernando (2026-12-29):** el emulador se muda a `oozx-plugins`, y cerco lo sigue vigilando ahí, solo sobre los módulos mudados.
- **Mudanza, paso 1 (2026-12-29):** hecho en `oozx-mudanza`, sin commitear: 190 tests antes y después, neto +7 líneas, la descarga idéntica. Las fotos de las ventanas usaban la máquina que `app` arrastraba: nombrarla en `tools/pom.xml`. Ensayo del paso 2 en `~/.cache/mudanza/ens`. Destino: en `oozx` quedan `app/`, `ui/`, `games/` arriba, sin carpeta `machine`; en `oozx-plugins`, `emulator/` y `machine/` con su historia.
- **Ensayo de la mudanza terminado (2026-12-29):** clones en `~/.cache/mudanza/ens` (oozx `2ab9b2e24`, rama `mudanza`; oozx-plugins `cea49fc0`). Mismos tests, 73 plugins con la misma lista de archivos y fotos, historia conservada (`.git` de plugins de 45 a 90 MB). cerco: en `oozx`, los 216 miembros de `games` y `ui` cambian de carpeta y hay que firmarlos de nuevo (una propuesta, por la cola); en `oozx-plugins` adopta solo lo que hay (2210 hallazgos congelados, contra 2204 que se van de `oozx`) y Fernando firma una vez la configuración con `mvn cerco:approve`. No subir plugins contra la etiqueta 0.2.0: hace falta versión nueva. Falta el OK para pasarlo a los `main`.
- **Mudanza hecha (2026-12-29), aprobada por Fernando:** oozx `39bf0d806` y `ced89d330` (subidos, firma 0039), oozx-plugins hasta la versión 0.2.1 (local, sin subir ni publicar). Pendiente: en `oozx`, quitar la excepción 1 (cubría `MachineFrame`, que se fue); en `oozx-plugins`, firmar la configuración de cerco y recién entonces commitear `machine/pom.xml` y `.cerco`.
- **cerco en `oozx-plugins` (2026-12-29):** firmado por Fernando y en verde (423 archivos, 2210 aceptados). Las revisiones enteras se corren desde la raíz con `-pl machine/emulator-plugin,machine/bridge -am`; nunca con `-N` desde `machine`: no ve código y vacía la lista. `firma.sh` solo firma en `oozx`.
- **Pausa posible por límite de uso (2026-12-29):** la parte A está sin commitear en `oozx-sin-emulador` y `oozx-plugins-sin-emulador` (rama `sin-emulador`), sin revisar. En `oozx-plugins` queda sin commitear Java 18 → 21 en 6 `pom.xml`, a la espera de que Fernando confirme IntelliJ. Para seguir: mirar `git diff` de esas copias, correr los tests, probar en pantalla, mostrar y commitear.
- **Parte A programada (2026-12-29), sin revisar ni commitear.** Copias `oozx-sin-emulador`, `oozx-plugins-sin-emulador` y `plugdesk-ventana` (pide publicar plugdesk 0.1.13). Capturas en `~/.cache/sin-emulador/shots`. Código +208 líneas netas, una clase nueva (`EmulatorOfTheDesk`).
  Anda en pantalla: abrir sin emulador, ofrecerlo al querer jugar, sacarlo y ponerlo con oozx abierto, y las máquinas vuelven. Antes de pasarlo a los `main`:
  1. sacar el emulador puede perder una máquina si nada puede escribirla (falta `tool-mappings`): tiene que preguntar o no sacarlo;
  2. el panel Plugins deja filas "failed" viejas al volver a ponerlo; ver que `tool-mappings`, `tool-rzx` y `tool-map` funcionen;
  3. si se cancela la baja, el panel puede decir "removed on next start";
  4. falla `ShelvesTest.itsOwnerIsToldWhichAreGoingToBeSeenBeforeTheirCardsAreAskedFor` en plugdesk: ver si ya fallaba;
  5. sin probar: File > Open, Recent Files, doble clic en el buscador, arrastre;
  6. revisar si las líneas netas se pueden bajar.
- **Parte A commiteada en los dos `main` (2026-12-29), sin subir.** Fernando: "trata de terminar, si tenés que sacar algo sacá los tests visuales". cerco verde en los dos; tests: oozx 170, plugins tocados sin fallas. Punto 1 resuelto (`MachineSession.NONE.loses` avisa); punto 4: `ShelvesTest` pasa 3 de 3, falló por carga. Quedan para después: filas "failed" viejas y "removed on next start" en el panel Plugins, y probar en pantalla File > Open, Recent Files, doble clic y arrastre sin emulador.
- **Orden para subir:** plugdesk 0.1.13 (commit y etiqueta desde `plugdesk-ventana`) y recién después `git push` de oozx. Plugins no se sube hasta la 0.2.1.
- **IntelliJ:** para usar oozx con sus plugins, `OOSpectrumLauncher` del proyecto `oozx`; la de `oozx-plugins` corre sin carga de plugins, para depurar.
- **Administrador de plugins (2026-12-29, lo reportó Fernando):** sacar todos tardaba, volvían al enfocar la ventana y al reiniciar, y traer el emulador reponía todo. Causas: la carpeta se releía entera, se sacaban de a uno, y `WentWithIt` (parte A) los reponía. Arreglado en crystal 0.1.11, plugdesk 0.1.14 y oozx: 73 plugins en 0,35 s y siguen afuera al reiniciar. Falta publicar las dos bibliotecas antes de subir oozx.
