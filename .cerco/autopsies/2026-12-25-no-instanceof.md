# Autopsy 2026-12-25-no-instanceof (no-instanceof)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-instanceof` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.done()|instanceof List<?>`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.done()|instanceof java.io.File`

## Cause

The receiver of the loading worker tested the runtime type of the answer to choose what to do: a file nobody here opens, a list of plugins to offer, or a machine. The values were library and desk types with nothing in common but what the desk did next with them, and that is what the worker answers now.
model: dispatch-from-outside

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1079 is the loading worker today, declared over Runnable: what it finds is answered as what is to be done with it, and machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1105 just runs it.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:151 only says whether something opens a file, so the desk has to decide before building a machine; that is where the three ways out of loading come from.

## Same cause elsewhere

none: the worker at machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1079 answers a Runnable and the one at machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:904 answers a single record; I looked for workers declared over Object in machine and oozx-plugins sources.

## Principle

Polymorphism over type tests: the choice is made once, where the case is known, and the caller only runs it.

## Candidate rule

covered-by: no-cast
The type tests sat next to the marked casts of the same value, and all of them disappear with the same missing model, an outcome that knows what is to be done with it, which is what following the cast back to the worker shows.
