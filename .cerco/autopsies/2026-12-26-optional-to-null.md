# Autopsy 2026-12-26-optional-to-null (optional-to-null)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `optional-to-null` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.nothingOpens(String, TheGame, java.io.File, List, String, boolean)|orElse(null)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.open(TheGame, Runnable)|orElse(null)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.whatToDo(String, TheGame, String, Runnable, boolean)|orElse(null)`

## Cause

Where a machine would go, which machine a new one should be like and what title a game had were each handed on as a value that could be null, so an Optional was unwrapped to null to fit the parameter. Absence was a mode of the opening that no type stated.

model: state-without-an-object

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/Place.java:30 a free place makes nothing like anything, which replaces handing over a null machine to copy.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/Opening.java:136 the machine is made telling the place to make it like itself, with no value that can be missing.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:732 where the opened game is noted, which receives the title as something that may be absent.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:786 coreOf answers null for a window that is no machine, the same absence unwrapped at another boundary.

## Principle

Absence that changes what is done is a kind of object with its own behaviour, not a null handed along.

## Candidate rule

covered-by: optional-to-null
The rule marked each unwrapping to null; following where those nulls were asked about led to the two kinds of place and to the launcher being told what to copy instead of receiving a machine or nothing.
