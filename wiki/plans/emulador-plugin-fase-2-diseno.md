# Fase 2: los juegos, las descargas y la configuración salen de `core`

Diseño del 2026-12-27, sobre oozx `a01a05187` y plugins `61ab7db0`. Medido en las clases compiladas (jdeps), no leyendo `import`.

## Qué se mide

`core` tiene 118 clases y 10.901 líneas. Se van 19 clases y 2.560 líneas:

| Se va | Clases |
|---|---|
| `games` | los 10 |
| `speccy.media` | `Download`, `DownloadAndUnzip` |
| `plugins` | `BesideTheGame`, `TheSameGameElsewhere`, `Plugins` |
| `speccy.config` | `OOZxConfiguration` |
| `config` | `Configuration`, `Settings` |
| `oozx` | `TellsThePerson` |

**Una sola referencia impide el corte:** `DownloadAndUnzip` pregunta a los `SnapshotFormat` si un archivo es un snapshot, y
`SnapshotFormat` nombra a `Speccy` porque también lee y escribe la máquina. Por ella `Shelf`, `AGame`, `KeepsGames` y
`OOZxConfiguration` dependían de la máquina sin necesitarla.

Se quedan con la máquina: `RomFiles` y `RomsOfItsOwn` (nombran el modelo y el dispositivo), `FilesOfItsOwn` y los demás de
`peripherals`, `Extension`, `EmulatorControl`, `EmulationSession`, `Likeness` y las ROM.

`config` es el único paquete que queda partido, y no hay llamadas entre sus dos mitades.

## El nudo: un formato dice dos cosas distintas

Hoy un `SnapshotFormat` contesta sobre el archivo (`reads`, `ram`, `ramInSight`, `carried`, `label`) y mueve la máquina
(`read`, `write`, `writes`). Su documentación ya dice que lo primero se entiende "without a machine". Se separa ahí:

- `games.SnapshotOnFile` (rol nuevo): lo que se sabe del archivo sin máquina.
- `SnapshotFormat extends SnapshotOnFile`: lo que lo pone en la máquina y lo saca. Queda en `core`.

Los cinco formatos no cambian: crystal reconoce los roles heredados, al compilar y al correr (`Roles.of`, `RoleProcessor`).
Pasan a preguntar por `SnapshotOnFile`: `DownloadAndUnzip`, `CarriedInASnapshot`, `SnapshotPayload` (catálogo) y
`ColoursOfAGame` (Spec256). Así el catálogo deja de nombrar la máquina.

**Por qué un archivo nuevo:** lo natural sería dejarlo en `SnapshotFormat`, pero ese nombra `Speccy`. En `Carrier` tampoco va:
dice qué trae un archivo adentro, no si es un snapshot ni qué memoria tiene.

## El módulo

`machine/games`, artefacto `games`. Depende de plugdesk-app, guice y jackson; no de `emulator`. `core` depende de él, así que los
34 módulos que lo nombran en su pom, y los que lo heredan, lo reciben sin tocarlos. Los paquetes conservan el nombre: ningún `import` cambia.

**Por qué un módulo nuevo:** en `app` o en `kit` no puede ir, porque la máquina y varios dispositivos usan `TheGame`,
`Download` y `Configuration`, y dependerían al revés.

`application.properties` va con él. `config.json` también, entero: plugdesk lee uno solo, el primero que encuentra. Queda mezclado,
con valores de la máquina y de dispositivos, como hoy.

## Pasos, cada uno con sus tests

1. `SnapshotOnFile`, y los cuatro que preguntan. Un test nuevo: un formato que solo cumple ese rol alcanza para elegir su archivo de un zip.
2. El módulo: mover las 19 clases, los dos recursos y sus tests (`ShelfTest`, `TheSameGameElsewhereTest` y, si no usa la máquina, `ConfigurationTest`).
3. Un control de que siga así: `games` no tiene `emulator` ni `core` entre sus dependencias; si alguien los nombra, no compila.
4. Los 97 módulos, cerco, y pantalla con una copia de la carpeta de Fernando.

Neto esperado: unas 50 líneas más, casi todas del `pom.xml` nuevo. El código queda casi igual: se mueve.

## A quién le toca

- **Mapa:** nada; `tools/map` y sus tres librerías no cambian.
- **Spec256 rápido:** una línea en `ColoursOfAGame.java`. Avisarle antes.
- **oozx-translator y zx-lift:** reciben `games` a través de `core`. Verificar que compilen.

## Riesgos

- **Plugins ya empaquetados:** los nombres de las clases no cambian. Pero un plugin de formatos viejo quizás no figure como
  `SnapshotOnFile`, porque el índice de roles se escribe al compilarlo. Se comprueba con los instalados; si falla, se rearman los que
  traen formatos.
- **Fase 5:** `config.json` tiene valores que son del emulador. Cuando sea un plugin, plugdesk tendrá que juntar los de cada
  plugin, o quedan en la aplicación. No se resuelve acá.
- **Fase 6:** sin emulador no hay formatos; `SnapshotOnFile` no encuentra ninguno y quedan los tres nombres que `DownloadAndUnzip` ya conoce.
