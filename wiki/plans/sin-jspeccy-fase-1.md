# Sin JSpeccy, fase 1: ¿lo nuevo es copia retocada de lo viejo o de Fuse?

Fecha: 2026-12-26. Comparación solo por lectura: no se compiló ni se corrió nada. Describe evidencia; no es opinión legal.

Claves: (a) diseño propio; (b) mismos datos del formato (offsets, tablas, constantes) o mismo comportamiento;
(c) estructura y orden pegados a una fuente como para considerarlo derivado.
Rutas: `S` = `oozx-plugins-rzx/devices/snapshots/src/main/java/com/fpetrola/oozx/snapshots`,
`M` = `.../tools/mappings/src/main/java/com/fpetrola/oozx/mappings`, `ls` = `oozx/libspectrum`.

## Tabla

| Archivo | Veredicto | Evidencia |
|---|---|---|
| `S/Nrv2e.java` | **(c) derivado de UCL (GPL v2 o posterior)** | 57-87 sigue `n2e_d.c` paso por paso (abajo) |
| `S/Z80Format.java` | (a) + (b); 3 líneas dudosas | contador de cuadro 252 y 259: misma expresión que `ls/z80.c` 311-315 y 1460-1465 |
| `S/SnaFormat.java` | (a) + (b) | condiciones de SP 113 y 122: las de `ls/sna.c` y del lector viejo |
| `S/SpFormat.java` | (a) + (b), comportamiento heredado | 71-106 rechaza lo mismo que rechazaba el lector de JSpeccy |
| `S/SzxFormat.java` | (a) + (b) | tabla de máquinas 62-68 = enum de `ls/szx.c`; valores por defecto 71-76 tomados de libspectrum, dicho en el comentario |
| `S/SzxBlocks.java` | (a) + (b) | `swapsAf` 96-104: la misma regla que `ls/szx.c` 623-655, dicha en el comentario, escrita distinto (regex) |
| `S/EzxFormat.java` | (a) hasta donde se puede ver | sin fuente con qué comparar |
| `S/Z80Rle.java`, `Z80Pages.java`, `Z80PackedMemory.java`, `Quiet.java` | (a) + (b) | control de flujo distinto de `ls/z80.c` 1734-1870 y del viejo `SnapshotZ80` |
| `libs/formats` (23 archivos) | (a) | tablas declarativas; no hay nada parecido en JSpeccy ni en libspectrum |
| `M/*` | (a) + (b) | bloques y bits de SZX; algunos comportamientos tomados de Fuse o libspectrum, casi siempre dichos |

## Lo que hay que decidir

### 1. Nrv2e es el descompresor de UCL pasado a Java
Comparado contra `src/n2e_d.c` de UCL (copia de `github.com/korczis/ucl`, bajada para leer; encabezado GPL v2 o posterior,
Markus Oberhumer). Coinciden, en el mismo orden:

| `Nrv2e.java` | `n2e_d.c` |
|---|---|
| 57 `lastOffset = 1` | 46 `last_m_off = 1` |
| 59 literales mientras el bit es 1 | 62-72 |
| 60-65 bucle del offset, con `(offset - 1) * 2` | 73-81 |
| 67-69 caso `offset == 2` | 82-86 |
| 71-75 `(offset - 3) * 256`, fin en `0xffffffff`, `~far & 1` | 89-95 |
| 77-83 las tres formas del largo, con `length += 3` | 97-110 |
| 84 `if (offset > 0x500) length++` | 111 |
| 86 copia de `length + 1` bytes | 118-123 |

El algoritmo fija buena parte de esto: cualquier descompresor correcto lee los mismos bits en el mismo orden. Pero acá
también coincide la forma de escribirlo, y el comentario de la clase dice "NRV2E from UCL". Si el producto va a ser
cerrado, tratarlo como GPL de terceros: reescribirlo desde una descripción del flujo de bits (quien lo haga sin haber
visto UCL ni este archivo) o dejar el `.ezx` comprimido en un plugin GPL aparte. `producto-cerrado.md` debería listarlo.

### 2. Cosas menores, dudosas
- **Contador de cuadro del `.z80`** (`Z80Format` 252, 259): idéntico a libspectrum y a `tstatesFrom`/`tstatesInto` del
  viejo `SnapshotZ80` (629, 634). La especificación casi no deja otra fórmula. La copia más vieja que tenemos de
  JSpeccy (`oozx-lift/pipeline/integration/src/main/java/snapshots`) no la tiene.
- **Comentario heredado** (`Z80Rle` 33, "Lazy Jones"): viene del viejo `SnapshotZ80`; el caso tampoco está en la copia
  vieja, así que parece nuestro.
- **Reglas del SP** (`SpFormat` 71-106): solo 16K o 48K desde 0x4000. libspectrum acepta otros largos e inicios; la
  restricción es la del lector de JSpeccy (mismas líneas en la copia de `oozx-lift`). Es comportamiento, con otro código.
- **`sp < 0x4002`** (`SnaFormat` 122): ya estaba en el SNA de JSpeccy. Es un límite que sale de la cuenta.
- **Multiface** (`M/MultifaceMapping` 48-57): la relación J2 / stealth / lockout es la de Fuse
  (`fuse-emulator-fuse/peripherals/multiface.c` 744-753), en otra forma.
- **Largos de ROM** (`M/SzxMapping` 68): la tabla de `read_rom_chunk` de `ls/szx.c`; el comentario lo dice.
- **Hardware del `.z80`** (`Z80Format` 218-242): la agrupación al escribir es la de `write_extended_header`; dicho.

## Contra los lectores viejos (JSpeccy)

Ningún formato nuevo conserva la estructura de `SnapshotZ80` ni de los `SnapshotSNA`/`SP`/`SZX` borrados: aquellos leen
a mano con `setRegX(header[n])` en cadena; estos son tablas. No hay nombres ni constantes `ZXSTBID_*` heredados.
Coinciden datos del formato y algunas decisiones de comportamiento, porque `plan-snapshots.md` usó el comportamiento
viejo y libspectrum como oráculo. Ningún archivo nuevo menciona JSpeccy.

**Todavía dependen de un archivo de `jsanchez`:** `Z80Format`, `SnaFormat`, `SzxFormat`, `SpFormat`, `EzxFormat`,
`SzxMapping` y `libs/formats` (`Shape`, `DeclaredFormat`) usan `MachineTypes`. Es la fase 3.

## Fase 4: quién usa `MiniZXWithEmulationBase` y `SnapshotLoader` fuera de oozx

Se saltearon `old2`, `target`, `.claude` y los worktrees (salvo `oozx-plugins-rzx`, pedido).

| Checkout | Quién | ¿Contra qué compila? |
|---|---|---|
| `oozx-translator` | `MiniZX`, `EmulatedMiniZX`, `RemoteZ80Translator`; tests `GameBytecodeCreationTests`, `RecordedProgramTests` | jar `com.fpetrola:spectrum:0.0.2-alu-SNAPSHOT` de `~/.m2` (del 17 de noviembre) |
| `oozx-lift` | `zx-minizx`, `zx-trace`, `zx-emu-oozx` | copia propia en `pipeline/integration`; no usa artefactos de oozx |
| `old-oozx` | traductor viejo y `core/.../Z80.java` | copia propia |
| `oozx-plugins-rzx` | `libs/rzx/.../RzxSession.java` 258 (`SnapshotLoader`) | el `spectrum` de oozx: lo cubre la fase 2 |

- `oozx-translator` no se rompe hoy al borrar: oozx ahora publica `com.github.fpetrola.oozx:spectrum` (0.1.7) y el
  traductor sigue atado al jar viejo, que ya nadie regenera desde oozx. En una máquina limpia no compilaría. La fase 4
  tiene que darle una copia propia (sin lo de `jsanchez`, o asumiendo que el traductor es GPL).
- `oozx-lift` tiene los archivos de JSpeccy copiados adentro: sacarlos de oozx no los saca de ahí.

## Lo que no se pudo comprobar

- El JSpeccy original de upstream: no está acá. Se comparó con lo que hubo en oozx y con la copia de `oozx-lift`, que
  puede estar retocada. `git blame` no separa autores: los archivos entraron en un solo commit (`b80790b40`).
- `EzxFormat`: no hay código ni especificación de EmuZWin para comparar, ni se sabe de dónde salió el conocimiento.
- UPX: no se miró; la comparación de Nrv2e es solo contra UCL, y contra un espejo, no contra el paquete oficial.
- `M/*` se comparó contra Fuse y libspectrum por muestreo (SZX, Multiface), no bloque por bloque.
- `libs/formats`: se leyeron `Layout`, `SnapshotFile` y parte de `DeclaredFormat`; el resto solo por búsqueda de nombres,
  números y menciones a las fuentes.
- El núcleo al que llaman los mappings (periféricos, discos, microdrives) puede tener código portado de Fuse: está
  fuera de esta fase y no se miró.
