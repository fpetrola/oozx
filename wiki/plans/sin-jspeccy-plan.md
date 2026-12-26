# Sacar de oozx todo lo que viene de JSpeccy

Pedido de Fernando, 2026-12-26: quitar todo fuente de `jsanchez` y usar lo que ya hicimos para manejar archivos. Acepta
que haga falta el plugin para tratar un `.z80`. Sale de `wiki/producto-cerrado.md`; retoma el paso 9 de
`oozx-plugins-rzx/doc/plan-snapshots.md`, donde los pasos 0 a 8 ya están hechos.

**Estado: aprobado por Fernando, 2026-12-26.** Orden: instalar los tres arreglos en curso, después este plan, después el arrastre de juegos.

## Qué se va

Los 9 archivos firmados `jsanchez` (1.992 líneas) en `machine/spectrum`, `helpers/machine` y `helpers/snapshots`:
`MachineTypes`, `SnapshotZ80`, `Z80State`, `SpectrumState`, `MemoryState`, `AY8912State`, `SnapshotFactory`,
`SnapshotFile`, `SnapshotException`. Y con ellos lo nuestro que solo existe para servirlos: `SnapshotLoader`,
`SnapshotSaver`, `RestoredFromASnapshot`, `AyFromASnapshot`.

## Qué queda en su lugar

Nada nuevo en paralelo: `SnapshotFormat` (el rol, en `core`) y los formatos declarados de `devices/snapshots`, que leen y
escriben recorriendo la máquina. oozx no sabe de ningún formato; sin el plugin, un `.z80` no se abre y se dice qué plugin
lo trae (`Releases.bringing`, que ya existe).

## Fases

| Fase | Objetivo |
|---|---|
| 1 | Comprobar que lo nuevo no sea copia retocada de lo viejo ni de Fuse: `Z80Format`, `SnaFormat`, `SzxFormat`, `SpFormat`, `Nrv2e`, `libs/formats`. Informe por archivo |
| 2 | Pasar a `SnapshotFormat` a quienes usan lo viejo: `Snapshots`, el escritorio, `RzxSession`, el catálogo (`ram`, `ramInSight`), el AY |
| 3 | Modelo de máquina propio en lugar de `MachineTypes`, con otro diseño: cada máquina dice lo suyo (bancos, largo del cuadro) y el formato la nombra; y excepción propia |
| 4 | Lo que usan los juegos traducidos (`MiniZXWithEmulationBase`): fuera de oozx |
| 5 | Mudar los tests que leen `.z80` sin plugins; borrar los 9 archivos y sus sirvientes |
| 6 | `NOTICE`, `Legal.md`, `producto-cerrado.md`; revisión, y prueba en el escritorio |

## Reglas

- Quien escriba el reemplazo trabaja desde la especificación del formato y los formatos nuevos, no desde los archivos viejos.
- Lo viejo sirve de comparación en los tests hasta la fase 5, y después se borra.
- Las sesiones viejas (`.z80` empaquetado, sin la marca `szx:`) se siguen abriendo, con el plugin.
- Cambia métodos públicos que usan los plugins de máquinas: sale junto con la 0.2.0, que ya corta la compatibilidad.

## Lo que no resuelve

- El historial de git conserva los archivos: lo ya publicado sigue siendo GPL.
- `Sp0256` y xBRZ, que también impiden cerrar el producto, son otro trabajo.
- El emulador como plugin: ver abajo.

## Después: el emulador también como plugin

Fernando: el núcleo no debería traer el emulador por defecto; todo se construye desde cero con plugins. Es un plan propio,
más grande, porque `core` hoy junta el escritorio, el rol de los plugins y la máquina, y casi todos los plugins dependen
de él. Este plan lo prepara: deja a oozx sin formatos y sin una lista fija de máquinas.

## Lo que encontró la fase 1 (2026-12-26)

- **`Nrv2e`** (descompresor de los `.ezx`) sigue `n2e_d.c` de UCL paso por paso; comprobado comparando los dos. Mientras oozx sea GPL, falta nombrarlo en `NOTICE` y `Legal.md` (fase 6). Para un producto cerrado hay que rehacerlo o sacarlo. A decidir por Fernando.
- **`Z80Format.FrameCounter`**: la cuenta es la misma que en libspectrum; la define el formato. Escribirla de nuevo desde la especificación en la fase 3.
- **`oozx-translator`** compila contra `com.fpetrola:spectrum:0.0.2-alu-SNAPSHOT`, un jar que solo está en el `~/.m2` de esta máquina. Borrar lo de oozx no lo rompe; en una máquina limpia ya no compila. La fase 4 le lleva `MiniZXWithEmulationBase`.
