# Autopsy 2026-12-26-method-parameters (method-parameters)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-parameters` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.load(String, Supplier, String, Runnable, boolean)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.nothingOpens(String, TheGame, java.io.File, List, String, boolean)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.whatToDo(String, TheGame, String, Runnable, boolean)`

## Cause

The values of one opening were passed from load to whatToDo and to nothingOpens because nothing held them. Six or seven of them travelled together through three methods, and the second round after a plugin is brought was a boolean among them.

model: concept-without-a-class

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/Opening.java:119 the decision of one opening, which was made by a method of the desk fed with everything about it.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:723 a saved entry, a caller that had to hand the same values over in the same order.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/PlaceOfAMachine.java:70 where the machine goes, which travelled as a nullable argument and was asked about at each step.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:800 decided takes a message, a work and what to do with its result, and playInto at line 823 carries the same three.

## Principle

What travels together is an object that does something with it, not a longer list of parameters.

## Candidate rule

covered-by: method-parameters
The rule marked the three methods at once and says that what travels together is an object; the three lists being nearly the same is exactly what showed the missing opening, so it already led to the model.
