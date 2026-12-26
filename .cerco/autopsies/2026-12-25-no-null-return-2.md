# Autopsy 2026-12-25-no-null-return-2 (no-null-return)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-null-return` that went away (written by cerco):

- `machine/core/src/main/java/com/fpetrola/oozx/EmulatorControl.java|com.fpetrola.oozx.EmulatorControl.packedState()|return null`

## Cause

The control interface of an emulator asked every implementation for the session text of its machine, though only a machine with snapshots can pack one, so the interface answered nothing by default for the ones without. The packing already belongs to the snapshots of the machine; the session stopped being kept that way and the method was left with no caller.
model: behaviour-not-on-owner

## Context

- machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java:129 is where a machine is packed into text, on the object that knows the formats.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/peripherals/SpeccyEmulatorCore.java:261 hands saving straight to the snapshots of the machine, the same forwarding the removed method did.
- machine/core/src/main/java/com/fpetrola/oozx/EmulatorControl.java:42 is the saving every implementation is still asked for.

## Same cause elsewhere

machine/core/src/main/java/com/fpetrola/oozx/EmulatorControl.java:92 and machine/core/src/main/java/com/fpetrola/oozx/EmulatorControl.java:118 answer an empty text by default for implementations without a machine behind them.

## Principle

An interface should ask of its implementations only what all of them can do, and leave the rest to who holds the data.

## Candidate rule

covered-by: no-null-return
The rule marked a default that answered nothing for implementations without a machine. Asking why some implementations have no answer leads to the fact that packing a session is done by the snapshots of a machine, not by the control of an emulator, so the question was declared on the wrong object, which is the missing model.
