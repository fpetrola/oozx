# Autopsy 2026-12-27-no-null-return (no-null-return)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-null-return` that went away (written by cerco):

- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.equipment(String)|return null`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.keep(Session, JInternalFrame, File, int)|return null`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.machineFrom(File)|return null`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.show(com.fpetrola.oozx.Speccy, String, MachineFrame)|return null`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.window(String)|return null`

## Cause

Every member of the neutral desk had a do-nothing default, and for those that answer something the default was null, so absence
had no type and each caller had to know it. A recording's window was also returned although no production caller read it. For the
window of a name the null came from the desk library's own contract, which the library now states as an Optional. What may be
absent says so, and what nobody read is gone.
model: variation-as-data

## Context

- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:141 answers the window of a name as an Optional.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/MachineDesk.java:46 returns nothing, as the player never took the window.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:648 composes the desk's window and the equipment's with no null between them.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:787 answers an Optional, while other lookups of
the same file still turn one into null, frozen by the baseline.

## Principle

A method's type tells the whole truth about what it returns.

## Candidate rule

covered-by: no-null-return
The rule had marked the defaults and told to return an Optional or a null object, and that a case nobody answers should not
return at all. Following that gave the Optionals and showed that the recording window's result had no reader.
