# Fase 1: contrato escritorio / emulador (diseño, nada implementado)

Rutas: `K` = oozx-contrato/machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy,
`A` = .../machine/app/src/main/java/com/fpetrola/oozx/speccy, `P` = oozx-plugins-contrato.

## Idea en una linea

No se reemplaza `Speccy` por `EmulatorCore` en todos lados: se separa lo que es del escritorio (sin `Speccy`)
de lo que es entre el emulador y sus aparatos (con `Speccy`, se muda con el emulador en la fase 3).

## 1. Metodos de EmulatorControl (34) y EmulatorCore (7)

Sin ningun llamador, se borran (8):
`startEmulation`, `stopEmulation`, `loadFile`, `setVideoOption` (core/EmulatorControl.java:30,32,40,48),
`setInputOption`, `setStorageOption`, `setPeripheralOption`, `getTapeStatus` (:52,:54,:56,:105).
Con ellos caen `onTapeStatusChanged`, y tambien `onError` y `onEmulationStateChanged` de EmulatorListener
(nadie avisa errores; los que escuchan el estado estan vacios: A/peripherals/SpeccyEmulatorCore.java:289-333).
`setVideoOption` tiene un override en DefaultsCore.java:136 que tampoco llama nadie.

`loadState`: lo llama el menu File/Load State (A/desktop/ZXSpectrumDesktopApp.java:385,539) pero SpeccyEmulatorCore
no lo redefine: cae en MockEmulatorCore.java:82, que solo imprime. **El menu no hace nada hoy.** Se deja.

| Metodo | Quien llama |
|---|---|
| pause / reset | herramientas controls (PauseTool:59, ResetTool:43) |
| resume | 1: rzx RecordingTool:251. Se puede borrar usando setGeneralOption("pause", false) |
| saveState | escritorio (app:373), view SnapshotTool:55 |
| setMachineModel | escritorio (app:201, ajustes de EmulatorCore:67) |
| setAudioOption | SoundTool (3) |
| setGeneralOption | escritorio (app:1199), Turbo, Sound, Border, SzxSession, AyPlayer |
| addEmulatorListener | escritorio (app:106), PauseTool, TurboTool |
| getEmulationSpeed, isMuted, getVolume | TurboTool, SoundTool, handOverTo |
| notifySpeed | solo lado emulador (Speccy.java:140) |
| getCurrentModel, getMachineModels | escritorio (app:196-201), ventana de ajustes |
| get/setProcessor(s), get/set RomSet(s) | ownSettings; SzxSession (procesador); tests |
| isPaused, isTurboMode | Pause, Turbo, SzxSession |
| get/setFilename | escritorio, launcher, SzxSession, GameDetailsTool, SnapshotTool, pokes |
| finishEmulation | escritorio (app:1182, Opening:138) |
| getPanel, getKeyListener, deviceSettings, ownSettings | escritorio, MapFrame, SettingsPanel |
| machine() | app (3), DeviceFrame.java:92, SpeccyEmulatorCore:163: lado emulador |
| handOverTo, wear | PlaceOfAMachine:108 y un test: lado emulador |

No hay llamadas por reflexion ni por nombre: los ajustes van por lambdas (EmulatorCore.java:67-75).
Opciones por texto usadas: turbo, speed, mute, pause, border. tv/scanlines/smoothing solo entraban por
setVideoOption (MockEmulatorCore.java:118-127).

## 2. Como llega a la maquina el que la necesita

Quien llega por una ventana o un core:

- (a) Solo control: controls (TheMachine.java:27 y sus 4 botones, ScreenSettingsTool, Settings*), view (BorderTool:75,
  SnapshotTool:46), games (GameDetailsTool:53, AyPlayer:133-167, FavoriteTool), map (MapFrame:248, usa coreOf),
  pokes (PokesOfAGame:101, solo nombre de archivo).
- (b) Maquina: rzx (RecordingTool:140-276, RzxFrame:385), PokesTool:67, SzxSession (:96,:108,:215), JoystickEquipment:58,
  PicturesOfTheMachines:100 (implementa EmulatorWindow), las 30 subclases de MachineFrame/DeviceFrame, y en app
  EmulatorInternalFrame, PlaceOfAMachine:63,84, KeptSession:157.

### Opciones

| | Que es | Costo | Juicio |
|---|---|---|---|
| A | `EmulatorCore` reemplaza a `Speccy` en los cuatro metodos (lo que dice el plan) | unos 50 archivos | De un core neutro a `Speccy` solo se vuelve con cast, mapa o `Class<T>`. Ademas SzxSession.loses y Joystick.usedBy necesitan los perifericos. Descartada |
| B | Genericos `EmulatorWindow<M>`, `MachineFrame<M>`, `Equipment<M>` | unos 110 (30 ventanas, 60 equipos, tests) | El escritorio une cualquier ventana con cualquier marco: tipos crudos o casts. Descartada |
| **C** | **Separar por lado.** `EmulatorWindow.machine()`, MachineFrame, Equipment, Session quedan como estan, del lado emulador. El escritorio tiene `Desk` sin `Speccy` | unos 10 main + 12 tests | **Elegida** |

En C las clases (b) no cambian: siguen recibiendo `EmulatorWindow` y pidiendole `machine()`.
Para el unico paso de core a maquina (app y DeviceFrame) hay un subtipo del lado emulador, `MachineCore`.
No se agrega ningun instanceof ni cast (el de MachineFrame.java:58 ya esta).

## 3. El rol del emulador

Hoy el escritorio construye una maquina en: app `models()` :298-300 (usado en :555 menu New Machine, :750
`machines()`, vaciado en :811) y DefaultsCore.java:777-782 (modelos, ROMs, procesadores, ajustes), creado por
P/tools/controls/SettingsInternalFrame.java:62.

Ninguno de los existentes sirve tal cual: `Machines` (OOSpectrumLauncher) es de paquete y lleva `Consumer<Speccy>`;
`StartsAMachineOn` nombra `Speccy`; `Extension` es un modulo de Guice. Se agrega `Emulator`, chico (abajo).
`Machines` queda igual, para que las lambdas de los tests sigan valiendo.
Los procesadores no necesitan metodo propio: salen de `defaults().getProcessors()`.

Sin nadie que lo cumpla (`Emulator.NONE`):
- `models`: no llama nada. El menu no tiene maquinas nuevas y `GamesFrame:965` ya esconde "Play on machine".
- `machine`: tira excepcion "no hay emulador"; `Opening.failed` ya la muestra.
- `defaults`: un MockEmulatorCore sin modelos; la ventana de ajustes abre con las listas vacias.

## 4. Lados del kit (fase 3)

- Escritorio: Desk, EmulatorCore, MockEmulatorCore, Emulator, DeskEquipment, Opens, AboutAGame, WhatGameThisIs,
  DraggedGame, Explains, Look, MediaSlot, LabelledRows, LevelMeter (y AttachedFrame/MachineWindow de ui).
- Emulador: MachineDesk, MachineCore, EmulatorWindow, MachineFrame, DeviceFrame, DacFrame, ResetsOnPlugging,
  Equipment, MachineTool, Session, InstructionListing, DefaultsCore.

Consecuencia: en la fase 3 el manejo de ventanas de maquina y equipos de `ZXSpectrumDesktopApp`, con KeptSession y
PlaceOfAMachine, se muda con el emulador. Este diseño no resuelve como el escritorio se lo pide.

## 5. Contrato final

```java
public interface EmulatorControl {               // core; sin los 8 borrados ni resume
  void pauseEmulation(); void resetEmulation(); void finishEmulation();
  void saveState(String path); void loadState(String path);
  void setMachineModel(String model); String getCurrentModel(); List<String> getMachineModels();
  void setAudioOption(String option, Object value); void setGeneralOption(String option, Object value);
  void addEmulatorListener(EmulatorListener l); double getEmulationSpeed(); default void notifySpeed(float s);
  /* procesador, ROMs, isPaused, isTurboMode, isMuted, getVolume, get/setFilename: igual */
}
public interface EmulatorCore extends EmulatorControl {
  JComponent getPanel(); KeyListener getKeyListener();
  default List<Settings.Configurable> deviceSettings(); default Settings.Configurable ownSettings();
}
public interface Emulator {
  Emulator NONE = new Emulator() {};
  default void models(BiConsumer<Object, String> each) {}      // el objeto del plugin y su nombre, para Offered.here
  default EmulatorCore machine(TheGame game, String model);    // game o model null como hoy
  default EmulatorCore defaults(OOZxConfiguration config);
}
public interface Desk extends dev.plugdesk.desk.Desk {
  default Emulator emulator();                                  // NONE
  default void keep(MachineWindow machine);                     // antes keep(EmulatorWindow)
  default Optional<TheGame> gameOn(MachineWindow machine);      // antes gameOn(EmulatorWindow)
  default MachineWindow machineFrom(File file);                 // antes EmulatorWindow
  /* choose, choosePart, open(TheGame|String), openSaved, keepRecording, machines, configuration,
     coreOf, place, window, rememberScreen, discards: igual */
}
// lado emulador
public interface MachineDesk extends Desk {
  EmulatorWindow show(Speccy machine, String title, MachineFrame asking);
  @Override EmulatorWindow machineFrom(File file);
  void openMachineFor(File file, MachineFrame asking); void openRecording(MachineFrame asking);
  Map<MachineFrame, String> equipmentOn(EmulatorWindow machine); MachineFrame equipment(String name);
  /* keep(Session, ...), bringBack(Session, ...), sayItDidNotComeBack: movidos tal cual desde Desk */
  static MachineDesk theOne(); static void isRunBy(MachineDesk desk);   // llama a Desk.isRunBy
}
public interface MachineCore extends EmulatorCore {
  default Optional<Speccy> machine();
  default void handOverTo(MachineCore next); default void wear(Map<String, String> look, double zoom);
}
// sin cambios: EmulatorWindow.machine(), Session.loses(Speccy), Equipment.usedBy(Speccy)
```

Cambia ademas `ResetsOnPlugging.resetsOnPlugging(MachineCore onto)`.

Tipos nuevos, por que: `Emulator` para saber que hay sin construir una maquina; `MachineDesk` para que `Desk` deje
de nombrar `Speccy` sin generics ni cast; `MachineCore` para sacar `machine()` del core sin romper los mocks.

### Archivos y lineas netas (estimado a ojo)

| Archivo | Neto |
|---|---|
| core: EmulatorControl, EmulatorListener | -30 |
| K/peripherals: EmulatorCore -12, MockEmulatorCore -65, DefaultsCore -10, Emulator +25, MachineCore +15 | -47 |
| K/devices: Desk -120, MachineDesk +135, DeviceFrame y ResetsOnPlugging 0 | +15 |
| A: SpeccyEmulatorCore -20, ZXSpectrumDesktopApp +15, PlaceOfAMachine, KeptSession, OOSpectrumLauncher 0 | -5 |
| P: SzxSession, RzxFrame, CassetteFrame, SettingsInternalFrame, RecordingTool | 0 |
| **Total main** | **alrededor de -65** |

Tests a tocar: app (AskingForAnotherMachine, TheToolsAreTold, AWindowNothingOpens, AGameOpenedInPlace,
TheDeskKeeps, TheDeskIsMade) y P (ATakeOfTheGame, AMachineComesBack, OpeningHandsTheGame, RzxPlayerDocking,
TheOtherTapes, TheColoursOfARecording). Los mocks que entran al escritorio pasan a implementar MachineCore;
los que redefinen metodos movidos de Desk pasan a MachineDesk.

## 6. Pasos (cada uno compila y pasa los tests en los dos repos)

1. Borrar los metodos y avisos muertos. Superficie cerco: solo achica.
2. `MachineCore`; `machine`, `handOverTo`, `wear` salen de EmulatorCore. Cerco: el tipo nuevo, sus metodos, y las
   firmas que cambian en app (constructor, `createNewEmulator`) y en `resetsOnPlugging`.
3. `Emulator` y `Desk.emulator()`; menu, `machines()` y ajustes salen de ahi. La implementacion es un objeto dentro
   de la app, que en la fase 3 se muda al launcher. Cerco: `Emulator`, `Desk.emulator`.
4. `MachineDesk`; `keep`/`gameOn`/`machineFrom` pasan a `MachineWindow`. Cerco: `MachineDesk` y sus miembros,
   las tres firmas de `Desk`.

Comprobacion final: Desk, EmulatorCore, Emulator y EmulatorControl sin ningun import de la maquina (por grep,
porque los modulos todavia no se separan).

## Dudas y no verificado

1. El plan dice que `EmulatorCore` reemplaza a `Speccy` en los cuatro metodos. Para `loses` y `usedBy` no se puede
   sin cast; aca quedan del lado emulador. Hay que corregir el plan.
2. Sin emulador, las ventanas guardadas que no son maquinas (la de juegos) no volverian, porque KeptSession se muda.
   Si tienen que volver: una ventana de maquina neutra que se escriba sola (un tipo mas). Fase 3 o 6.
3. games, controls y view usan `MachineTool`, que recibe `EmulatorWindow`: en la fase 3 dependen del emulador
   para sus botones, contra lo que el plan lista como independientes.
4. `MachineDesk` necesita su propio holder estatico, como `Desk.Where`; cerco puede marcarlo como estatico mutable.
5. File/Load State no hace nada hoy. Arreglarlo o sacar el menu esta fuera de la fase 1.
6. No verificado: nada compilado ni testeado; no lei las superficies de cerco (el hook rechazo el comando que las
   nombraba); el neto de lineas es a ojo; no mire consumidores fuera de estos dos repos (oozx-translator, zx-lift);
   no revise si `Offered` usa algo mas que la anotacion y la clase del objeto modelo.
