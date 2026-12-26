# Autopsy 2026-12-25-method-length (method-length)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-length` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.load(String, Desk.Game, Runnable, boolean)`

## Cause

The loading method decided where the bytes were, what the file was, whether something opens it, what else was beside it and how to build the machine, and then interpreted its own answer on the event thread. There was no object for a chosen game, so the method carried paths and re-derived everything from them.
model: procedure-instead-of-model

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1079 is the loading worker today, declared over Runnable: what it finds is answered as what is to be done with it, and machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1105 just runs it.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:151 only says whether something opens a file, so the desk has to decide before building a machine; that is where the three ways out of loading come from.
- machine/core/src/main/java/com/fpetrola/oozx/games/ShelfHere.java:50 is who now finds, fetches and unpacks what was chosen; the loading method receives a game to ask.

## Same cause elsewhere

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1123 nothingOpens takes six values that travel together through loading: the same attempt to open something, still without a type.

## Principle

A method that both decides what something is and acts on it grows with every new kind of thing it can be handed.

## Candidate rule

covered-by: method-length
The rule marked the long loading method, and naming its steps showed that fetching and unpacking were questions about the game rather than about the desk, so they moved to the shelf and the rest answers with the action to run.
