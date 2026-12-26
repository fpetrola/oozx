# Autopsy 2026-12-25-method-length-2 (method-length)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-length` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.createNewEmulator(EmulatorCore, String, Desk.Game)`

## Cause

The method that builds a machine window also noted the history, from a path and a window description, because nothing said that a machine was opened on a game: who knows the game is who loads it, and the builder had to guess title and file again. The timer was built there and never started.
model: concept-without-a-class

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1421 builds the window from a core, a path and a description, and is also reached by recordings and by restored sessions, which are not games opened by anyone.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1109 is the loader, which holds the game itself and now hands it to the window it asked for.
- machine/core/src/main/java/com/fpetrola/oozx/games/TheGame.java:57 is the type that carries origin, catalogue entry and part together, which the builder lacked.

## Same cause elsewhere

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:734 keeping a favourite still looks the machine up by the path written on its window, and finds its game in a map beside the window: a machine window does not declare the game it was opened on.

## Principle

A single owner per concept: what is noted about a game is asked of the game, by whoever has it.

## Candidate rule

covered-by: method-length
The rule had marked the window builder as too long, and asking why it held history code leads to the game not being a thing the builder was given: the noting moved to where the game is known and the builder kept only the window.
