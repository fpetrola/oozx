# Autopsy 2026-12-25-no-null-return-5 (no-null-return)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-null-return` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.playingInto(JInternalFrame)|return null`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/machine/StartsAMachineOn.java|com.fpetrola.oozx.speccy.machine.StartsAMachineOn.machineFor(File)|return null`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/EmulatorWindow.java|com.fpetrola.oozx.speccy.devices.EmulatorWindow.game()|return null`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/WhatGameThisIs.java|com.fpetrola.oozx.speccy.devices.WhatGameThisIs.gameIn(String)|return null`

## Cause

Each of these answered that there is no game, or nobody playing, with null: the desk, the window and the catalogue had no way to say absence, so every caller had to know which of the three nulls it was holding and test it.
model: state-without-an-object

## Context

- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/WhatGameThisIs.java:41 now says in its type that a game may not be recognised.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:766 says the same of what plays into a machine.
- machine/core/src/main/java/com/fpetrola/oozx/games/TheGame.java:56 already answered the machine of a game as an Optional.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1356 and the role that starts a machine still answer null for nothing to do; looked for `return null` in machine/devices/kit and the desk.

## Principle

An absence is part of the answer's type, so the caller cannot forget it.

## Candidate rule

covered-by: no-null-return
The rule marked the three null answers one by one and what it asks for, a type for the absence, is exactly what was missing in each of them.
