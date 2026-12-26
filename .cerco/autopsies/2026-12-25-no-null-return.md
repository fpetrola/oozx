# Autopsy 2026-12-25-no-null-return (no-null-return)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-null-return` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.openableRecording(java.io.File)|return null`

## Cause

openableRecording took the file of a dialog that might have been cancelled and answered null both for "nothing chosen" and, by the same type, a choice otherwise. Its job, finding the part inside a zip, belongs to the shelf, so the method is gone; cancelling the dialog is still answered with null by its caller.
model: variation-as-data

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1016 builds what was chosen from the game, for any file, zip or address, which is what openableRecording did only for a local zip.
- machine/core/src/main/java/com/fpetrola/oozx/games/ShelfHere.java:50 takes the choice among the parts as a question passed in, so no method has to answer for a missing file.

## Same cause elsewhere

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1042 still returns null when the dialog is cancelled and machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:915 tests for it: "nothing was chosen" has no value of its own.

## Principle

A method type should tell whether there is something to answer, instead of leaving each caller to remember it.

## Candidate rule

covered-by: no-null-return
The rule marked the null answered for no file. Reading why it was answered shows a method doing two things, passing on a cancelled dialog and opening a zip; the second moved to the shelf and the first is still marked at its caller.
