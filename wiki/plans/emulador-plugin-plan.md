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
