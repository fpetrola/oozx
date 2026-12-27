# Autopsy 2026-12-27-no-instanceof (no-instanceof)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-instanceof` that went away (written by cerco):

- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.keep(Session, JInternalFrame, File, int)|instanceof EmulatorWindow`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/peripherals/MockEmulatorCore.java|com.fpetrola.oozx.speccy.peripherals.MockEmulatorCore.setScreenOption(String, Object)|instanceof com.fpetrola.oozx.speccy.screen.SpeccyScreen`

## Cause

The desk wrote down a list of internal frames and asked each one whether it was also a machine's window, although the
application holds its machines in a list of their own type. The neutral desk could not reach that list. It now asks a hook that
whoever runs machines answers. The other test, in the stand-in core, guarded a picture-settings path that nobody called, and left
with it.
model: structure-walked-from-outside

## Context

- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:185 asks the hook instead of testing the window.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/MachineDesk.java:78 answers it through the machine that the window shows.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:787 answers from the typed list it already had.

## Same cause elsewhere

machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/MachineFrame.java:70 still tests the window it is clipped onto for being a machine's.

## Principle

Whoever holds things by their type hands out the typed view; nobody inspects a general one to find it again.

## Candidate rule

covered-by: no-instanceof
The rule marked the test and said the structure was walked from outside, and that whoever holds it should keep it typed or hand
out the typed view. The application held the typed list, so asking it is exactly what the message led to.
