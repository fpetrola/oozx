# Autopsy 2026-12-25-data-without-behaviour-2 (data-without-behaviour)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `data-without-behaviour` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.keepAsFavorite(Desk.Game, String)|Game`

## Cause

A game reached the desk as a record of four strings, made before there was any object for a game. Every collaborator that needed to know more about it went back to the path inside the record and worked it out again, and the record had to be carried beside the real object once that existed.
model: concept-without-a-class

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:742 keeps a game today by handing the game itself to the settings.
- machine/core/src/main/java/com/fpetrola/oozx/games/TheGame.java:39 is the little a catalogue says of a game, which was all the record carried besides the path.

## Same cause elsewhere

none: looked for records and classes of only strings passed between the desk and its plugins in machine/devices/kit.

## Principle

A concept is one object that is asked for what it knows; a bag of its attributes passed around leaves each receiver to rebuild it.

## Candidate rule

covered-by: data-without-behaviour
The rule marked the method that took the record apart field by field; following it leads to the record itself and to the game object that already did what each receiver was redoing, so no other check is needed.
