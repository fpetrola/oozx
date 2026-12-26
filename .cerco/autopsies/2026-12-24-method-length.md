# Autopsy 2026-12-24-method-length (method-length)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-length` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.load(String, Desk.Game, Runnable, boolean)`

## Cause

The method narrated loading and then, again, interpreted its own result: the worker answered with a value and the event thread side asked what it was and repeated the branches. Each way out was written twice, once to produce a marker and once to recognise it. With the answer being the action itself there is nothing to recognise.
model: procedure-instead-of-model

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:917 is the other worker of the desk: it answers one type, Chosen, and its done() only hands it on, which is the shape the loading worker lacked.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:152 says only whether something opens a file, so the desk has to decide before building the machine and the decision has three ways out.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1141 is one of those ways out: what it needs (path, game, whenDone) is all known where the answer is found.

## Same cause elsewhere

none: searched machine/*/src/main and oozx-plugins tools/games for SwingWorker; the others answer a single type, and none is declared over Object.

## Principle

An object handed from one thread to another should carry what is to be done with it, not data for the receiver to classify.

## Candidate rule

covered-by: no-cast
A procedure grows when the producer of a result and its consumer are one method that writes the same branches twice; the cast marked in it pointed straight at that pair.
