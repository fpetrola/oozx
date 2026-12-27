# Surface proposal

<!-- cerco rewrites Grows on every whole run. Fill the other sections; a person reads them and signs with mvn cerco:approve, or says no and the members are taken back. -->

## Grows

- machine/devices/kit
  - `com.fpetrola.oozx.speccy.devices.Desk#emulator(): com.fpetrola.oozx.speccy.peripherals.Emulator`
  - `com.fpetrola.oozx.speccy.devices.ResetsOnPlugging#resetsOnPlugging(MachineCore): boolean`
  - `com.fpetrola.oozx.speccy.peripherals.Emulator interface`
  - `com.fpetrola.oozx.speccy.peripherals.Emulator#machines(): List<String>`
  - `com.fpetrola.oozx.speccy.peripherals.Emulator#newMachines(Offered, Consumer<String>): List<Action>`
  - `com.fpetrola.oozx.speccy.peripherals.Emulator#defaults(OOZxConfiguration): EmulatorCore`
  - `com.fpetrola.oozx.speccy.peripherals.MachineCore interface`
  - `com.fpetrola.oozx.speccy.peripherals.MachineCore#machine(): Optional<Speccy>`
  - `com.fpetrola.oozx.speccy.peripherals.MachineCore#handOverTo(MachineCore): void`
  - `com.fpetrola.oozx.speccy.peripherals.MachineCore#wear(Map<String,String>, double): void`

## Need

The desk has to say what machines there are and what a new one starts with without building one, so that the emulator can leave
as a plugin and a desk without it still opens. Today the desk builds a Speccy to answer, and the core a window has names Speccy
through `machine()`, so the desk's side of the kit cannot be told apart from the emulator's. `Emulator` is what the desk is told
of whoever runs machines, with `NONE` answering with nothing; `MachineCore` is where the three members that speak of a machine go.

## Considered

`Desk#machines` answers with names only: the menus also need each machine as an offer and the settings window needs the defaults,
and the menus' offer needs the object its plugin brought, so it is made on the emulator's side (`newMachines`) instead of handing
the desk an `Object`. `EmulatorCore#getPanel` and its neighbours are what every window has; `machine`, `handOverTo` and `wear`
on that same type would make every desk window depend on `Speccy`, and going back from it to a machine would need a cast.

## Removes

- `com.fpetrola.oozx.speccy.peripherals.EmulatorCore#machine(): Optional<Speccy>`
- `com.fpetrola.oozx.speccy.peripherals.EmulatorCore#handOverTo(EmulatorCore): void`
- `com.fpetrola.oozx.speccy.peripherals.EmulatorCore#wear(Map<String,String>, double): void`
- `com.fpetrola.oozx.speccy.devices.ResetsOnPlugging#resetsOnPlugging(EmulatorCore): boolean`
- The dead members of `EmulatorControl` (`startEmulation`, `stopEmulation`, `resumeEmulation`, `loadFile`, `setVideoOption`,
  `setInputOption`, `setStorageOption`, `setPeripheralOption`, `getTapeStatus`) and of `EmulatorListener`
  (`onEmulationStateChanged`, `onError`, `onTapeStatusChanged`).

## Contract

machine/app/src/test/java/com/fpetrola/oozx/speccy/desktop/TheDeskIsMadeWithoutAWindowTest.java
