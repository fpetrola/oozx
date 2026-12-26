# Autopsy 2026-12-24-no-suppressed-warning (no-suppressed-warning)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-suppressed-warning` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.done()|@SuppressWarnings("unchecked")`

## Cause

The warning was silenced because a generic list lost its element type when it went through Object, and the compiler was right to object to getting it back. The suppression was a symptom of the untyped channel between the background and the event thread, not of generics.
model: value-without-a-type

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:917 is the other worker of the desk: it answers one type, Chosen, and its done() only hands it on, which is the shape the loading worker lacked.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:152 says only whether something opens a file, so the desk has to decide before building the machine and the decision has three ways out.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1141 is one of those ways out: what it needs (path, game, whenDone) is all known where the answer is found.

## Same cause elsewhere

none: searched machine/*/src/main and oozx-plugins tools/games for SwingWorker; the others answer a single type, and none is declared over Object.

## Principle

A silenced compiler warning marks a place where type information was thrown away and then guessed back.

## Candidate rule

covered-by: no-cast
The unchecked cast that needed the suppression is what no-cast marks, and removing the untyped channel behind it removes the need to silence anything.
