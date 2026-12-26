# Autopsy 2026-12-25-no-conditional-chain (no-conditional-chain)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-conditional-chain` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.open(String)|if-chain`

## Cause

Opening a path asked in a chain what the text was: a zip to unpack, a file some window opens, or something for a machine. Each arrival repeated part of that question because nothing stood for "what was chosen": a zip, an address and a file were all a String until the last branch.
model: concept-without-a-class

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:401 now only asks for the game of the path and hands it on; machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:410 has the single remaining choice, a window that opens it or a machine.
- machine/core/src/main/java/com/fpetrola/oozx/games/ShelfHere.java:50 is the one owner of turning what was chosen, a file, a zip or an address, into a game.

## Same cause elsewhere

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:816 and machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1059 still go to loading without passing by open(Chosen), so what a path is is found again there through the shelf.

## Principle

What a thing is should be settled once, where it comes in, and everyone else should ask that object.

## Candidate rule

covered-by: no-conditional-chain
The rule marked the chain over the kind of the path. Asking why the kind was decided there leads to the missing object for a chosen game: with the shelf building it, the zip branch is not the desk's business and one choice is left.
