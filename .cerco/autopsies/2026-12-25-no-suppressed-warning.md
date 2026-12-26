# Autopsy 2026-12-25-no-suppressed-warning (no-suppressed-warning)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-suppressed-warning` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.done()|@SuppressWarnings("unchecked")`

## Cause

A list of boards went through a worker declared over Object, lost its element type on the way, and was cast back with the warning silenced. The warning was right: the channel between the background and the event thread had no type for what it carried.
model: value-without-a-type

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1079 is the loading worker today, declared over Runnable: what it finds is answered as what is to be done with it, and machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1105 just runs it.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:151 only says whether something opens a file, so the desk has to decide before building a machine; that is where the three ways out of loading come from.

## Same cause elsewhere

none: the worker at machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1079 keeps the list typed inside the action it answers; I looked for workers declared over Object in machine and oozx-plugins sources.

## Principle

A silenced compiler warning marks a place where type information was thrown away and then guessed back.

## Candidate rule

covered-by: no-cast
The unchecked cast that needed the suppression is what no-cast marks, and removing the untyped channel behind it leaves the list with its own type all the way, so there is nothing left to silence.
