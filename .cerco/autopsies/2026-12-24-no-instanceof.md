# Autopsy 2026-12-24-no-instanceof (no-instanceof)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-instanceof` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.done()|instanceof List<?>`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.done()|instanceof java.io.File`

## Cause

The receiver tested the runtime type of the worker answer to pick a branch, a dispatch written by hand outside the values. The values were unrelated library and desk types with no common interface; the common thing about them is only what the desk does next, and a Runnable says exactly that.
model: dispatch-from-outside

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:917 is the other worker of the desk: it answers one type, Chosen, and its done() only hands it on, which is the shape the loading worker lacked.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:152 says only whether something opens a file, so the desk has to decide before building the machine and the decision has three ways out.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1141 is one of those ways out: what it needs (path, game, whenDone) is all known where the answer is found.

## Same cause elsewhere

none: searched machine/*/src/main and oozx-plugins tools/games for SwingWorker; the others answer a single type, and none is declared over Object.

## Principle

Polymorphism over type tests: the choice is made once, where the case is known, and the caller just runs it.

## Candidate rule

covered-by: no-cast
The type test sat next to the marked cast of the same value, and both disappear with the same missing model, the outcome that knows what to do.
