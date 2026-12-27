# Autopsy 2026-12-27-method-statements (method-statements)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-statements` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.createNewEmulator(EmulatorCore, String)`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.bringBack(Session, List)`

## Cause

Two methods narrated their work step by step. Bringing windows back spelled out, inside one loop, how a machine is read from
its file and how any other window is opened; reading a machine back had no name. It is now a hook of the desk, answered by
whoever runs machines. Building a machine's window kept in locals values it used once; its signature also changed to the type
that names a machine's core, so it is measured as a new method and they are written where they are used.
model: procedure-instead-of-model

## Context

- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:206 chooses between the machine and the window by whether the entry has a file, one expression for each.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/MachineDesk.java:83 is the machine case, which owns the window until it is filled.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1192 is the building of a machine's window.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1231 still reads an old entry, builds its machine and places it in one method.

## Principle

A method does one thing: two cases that share only their ending are two operations and one place for the ending.

## Candidate rule

covered-by: method-statements
The rule had marked `bringBack` and told to extract each step into a method named for what it does. Naming the machine's way back
did that, and it is also the line between a desk that runs machines and one that does not.
