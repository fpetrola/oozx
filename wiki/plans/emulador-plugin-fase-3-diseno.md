# Fase 3: el escritorio deja de nombrar la máquina

Diseño del 2026-12-27, sobre oozx `bc512d187` y plugins `4b649128`. Dependencias medidas en las clases compiladas (jdeps); los
métodos de `ZXSpectrumDesktopApp`, leídos. Las cantidades de líneas que quedan de cada lado son estimaciones.

## Dónde estamos

| Módulo | Clases | Tocan la máquina |
|---|---|---|
| `ui` (ventanas, pantalla) | 22 | 0 |
| `games` (fase 2) | 20 | 0 |
| `devices/kit` | 27 | 12 |
| `app` | 14 | 10 |

Aceptación, la del plan: **`app` compila sin la máquina.** La lleva solo para correr (`runtime`), hasta la fase 5.

## El nudo: `ZXSpectrumDesktopApp` es dos cosas

Son 1.249 líneas con dos trabajos:

- **El escritorio:** menús, archivos recientes, favoritos, perfiles de pantalla, aspecto, ventanas de plugins, preguntas, sesión.
- **Las máquinas que hay en él:** qué modelos hay, abrir un juego en una máquina, el equipo enganchado a cada una, cuál está
  adelante, el teclado, la casetera que viene con una cinta, guardar y cargar estados.

Se parte ahí. Ya hay un contrato para eso, `Emulator` (modelos, máquina nueva, valores de fábrica), que hoy el propio escritorio
implementa por dentro. Pasa a ser un rol que cumple quien trae las máquinas; sin nadie, `Emulator.NONE`, que ya existe.

**Lo que el escritorio le pide a `Emulator`,** además de lo de hoy: abrir un juego y avisar al terminar; la ventana de equipo de
un nombre, y el nombre de una ventana; los controles de una máquina (`coreOf`, que usan tres plugins); escribir una máquina en un archivo y traerla de vuelta; qué se perdería al salir; enterarse
de que cambiaron los plugins.

**Lo que no hace falta pedirle:** los menús de máquinas, equipo y estados. plugdesk ya junta las acciones que ofrece cualquier
plugin (`Actions`), y el escritorio ya las muestra.

**Lo que las máquinas le piden al escritorio** ya está casi todo en `Desk`: configuración, elegir archivo, elegir parte, poner una
ventana. Se suman el aviso de "cargando" y el puntero de espera, que hoy están en `Opening.Host`.

## Qué va a cada lado

**A `ui`, desde `kit`** (lo que el escritorio necesita y no nombra la máquina): `Desk`, `DeskEquipment`, `DraggedGame`,
`AboutAGame`, `WhatGameThisIs`, `Explains`, `Look`, `Emulator`, `EmulatorCore`, `MockEmulatorCore`. `ui` pasa a depender de `games`.

**A `games`, desde `core`:** `EmulatorControl` y `EmulatorListener`. No nombran nada de la máquina, y los usan los dos lados.

**`Session` se parte como los formatos en la fase 2:** en `ui`, guardar y traer cualquier ventana; en `kit`, un rol que lo hereda y
agrega la máquina (`write`, `loses`, `bringBack`). La cumple un solo plugin, `tool-mappings`.

**`MachineDesk` deja de ser un `Desk`:** queda con lo que piden las ventanas enganchadas (`show`, `openMachineFor`,
`openRecording`, `equipmentOn`). Los plugins ya lo usan así: los cuatro usos de `desk()` son esos, y todo lo demás va por
`Desk.theOne()`.

**A un módulo nuevo, `machine/spectrum`, desde `app`:** `EmulatorInternalFrame` (en su propio archivo), `SpeccyEmulatorCore`,
`Opening`, `Place`, `PlaceOfAMachine`, `WaysToStart`, `DropOverlay`, `DropZones`, `SwingKeyboard`, `RomNotShippedDialog`, la parte de
`OOSpectrumLauncher` que arma la máquina y la corre, la parte de `WhatIsPluggedIn` que es de máquinas, y la mitad de
`ZXSpectrumDesktopApp`, en una clase nueva, `MachinesOnTheDesk`, que cumple `Emulator` y `MachineDesk`.

**Queda en `app`:** `OOSpectrumLauncher` (la ventana y los argumentos), `ZXSpectrumDesktopApp`, `DeskSession` y `KeptSession`.

**Por qué un módulo nuevo:** en `kit` no puede ir, porque es la librería con la que compilan los plugins de dispositivos, y
llevaría adentro el arranque de máquinas. En la fase 5 este módulo es el que se empaqueta como plugin.

**Por qué una clase nueva:** es la mitad que sale de `ZXSpectrumDesktopApp`. En `EmulatorInternalFrame` no va: es una
máquina, y esto es el conjunto.

## Tandas

Cada una deja todo andando, con sus tests, y se puede commitear sola.

1. **Contratos.** `EmulatorControl` a `games`; los contratos del escritorio a `ui`; partir `Session`; `MachineDesk` sin `Desk`.
2. **Partir la clase, sin mudarla de módulo.** `MachinesOnTheDesk` dentro de `app`, hablando con el escritorio solo por `Emulator` y
   `Desk`. Es la tanda delicada: los tests grandes (`AGameOpenedInPlaceOfAMachineTest`, `TheDeskKeepsTheChosenGameTest`) quedan
   iguales en lo que afirman, y cambian solo a quién le hablan.
3. **La mudanza** a `machine/spectrum`, y `app` con la máquina solo en `runtime`. Un test nuevo en `app`: el escritorio se arma,
   muestra sus menús y guarda su sesión con `Emulator.NONE`.
4. **Todo junto:** todos los módulos, cerco, `oozx-translator` y `zx-lift`, y pantalla con una copia de la carpeta de Fernando:
   abrir, arrastrar encima, Replay con mapa, 256 colores, estados, favoritos, Quit y reabrir.

Los tests se quedan en `app`, que tiene los dos lados al correr.

## Costo

Se mudan unas 3.500 líneas y no se reescriben. `ZXSpectrumDesktopApp` baja de 1.249 a unas 500. El neto esperado es de 100 a 150
líneas más: el `pom.xml`, el contrato y las cabeceras.

## A quién le toca

- **Todos los plugins hay que recompilarlos,** porque `MachineDesk` y `Session` cambian de forma. El código cambia en
  `tool-mappings` (`SzxSession`) y `tool-rzx` (`RecordingTool`), que usan la sesión de una máquina.
- **Mapa:** su código no cambia: `MapFrame` usa `Desk.coreOf` y `desk().show`, que siguen igual.
- **Spec256 rápido:** no se tocan `Core` ni `generated-core`. Un test suyo (`TheColoursOfARecordingTest`) arma un `MachineDesk` y puede cambiar: se le avisa.
- **Lo instalado de Fernando:** no anda con la aplicación nueva hasta instalar también los plugins nuevos. Van juntos.

## Riesgos

- **Paquetes partidos.** `speccy.desktop`, `speccy.devices` y `speccy.peripherals` quedan con clases de los dos lados. En la
  fase 5 las carga otro cargador, y lo que no sea `public` falla al usarlo. Se controla ya en la tanda 3, buscando en lo compilado
  accesos sin `public` que crucen; `WhatIsPluggedIn` y `ToldAMachineGoes` son los primeros a mirar.
- **Memoria.** Cerrar una máquina tiene que soltarla (`letGoOfTheMachine`), o su plugin no se puede sacar. Hay test, y se corre en
  cada tanda.
- **Orden al arrancar.** Hoy el escritorio y las máquinas nacen juntos. Separados, el rol se busca cuando ya están los plugins y
  antes de traer la sesión.
