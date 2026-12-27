# Autopsy 2026-12-26-method-decisions-2 (method-decisions)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-decisions` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.whatToDo(String, TheGame, String, Runnable, boolean)`

## Cause

Opening a game had no object. The desk narrated it in one method that received the path, the game, its title, what to run after, whether it might still ask, and the machine to replace, and that method decided about each of them. The flag and the null were the state of an opening in progress, so every new case added one more branch there.

model: procedure-instead-of-model

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/Opening.java:119 the decision of one opening, which was made by a method of the desk fed with everything about it.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:723 a saved entry, a caller that had to hand the same values over in the same order.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/PlaceOfAMachine.java:70 where the machine goes, which travelled as a nullable argument and was asked about at each step.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:823 playInto passes the asking window, the failure message and the decision along, a smaller opening of a recording.

## Principle

A thing that happens over several steps and remembers where it is belongs to an object that knows its own next step.

## Candidate rule

covered-by: method-decisions
The rule marked the very method and counted its decisions; asking what each one was about led to one opening with its place and its round, and no other check would have named it sooner than that count did.
