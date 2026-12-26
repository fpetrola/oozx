# Autopsy 2026-12-26-no-static-method-2 (no-static-method)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-static-method` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.reason(Throwable)`

## Cause

What went wrong, said for a person, is told by the widgets of the base. The desk had made it first and kept its own name for it,
handing the question on, so that its dialogs did not have to change; another object needed the same and asked the desk for
something that was never the desk's. The same fact had two doors, and only one of them had something behind it.
model: knowledge-without-one-owner

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:977 and machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:851 are the two dialogs that used it, and ask the widgets now.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/KeptSession.java:77 needed the same words, and had been asking the desk for them.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:274 already asked the widgets, from a module that does not know this desk.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:96 is another name kept after its work moved to the widgets, in the window of a machine.

## Principle

Single owner of a concept: how a failure is said is decided by the widgets, and nobody repeats it only to keep an old name.

## Candidate rule

covered-by: no-static-method
It had marked a behaviour with no state of the class it was in, and following what it told, to put it with its owner, showed that
the owner had it already and that this only handed the question on; no other rule is needed to find the next one of this kind.
