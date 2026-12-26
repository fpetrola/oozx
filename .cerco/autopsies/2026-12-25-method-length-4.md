# Autopsy 2026-12-25-method-length-4 (method-length)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-length` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.EmulatorInternalFrame.EmulatorInternalFrame(EmulatorCore, int, int, ZXSpectrumDesktopApp, Desk.Game)`

## Cause

The window of a machine kept a second thing besides its core, the record of the game, set through a second constructor that only the one without it delegated to. The length was that of building the window plus carrying a datum the desk already had by the window in its own map.
model: knowledge-without-one-owner

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:119 is the one constructor left.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:832 answers the game of a window from the map of the desk, which made the field in the window a second copy.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/EmulatorWindow.java:24 is what a plugin may ask a window, which no longer includes a game.

## Same cause elsewhere

none: looked at the other constructors in the file for state the desk already holds.

## Principle

Each fact has one owner; a window does not keep what the desk keeps about it.

## Candidate rule

covered-by: method-length
The rule had the constructor at its ceiling, and reading why it took two constructors is what showed the duplicated state; the length went with it.
