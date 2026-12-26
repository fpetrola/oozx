# Autopsy 2026-12-26-no-static-method (no-static-method)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-static-method` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.EmulatorInternalFrame.iconButton(String, String, String)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.EmulatorInternalFrame.iconToggle(String, String, String)`

## Cause

The buttons with a picture belong to the widgets of the base, but the window of a machine made them first, and when they moved
the old names stayed behind so that nothing that called them had to change. The callers went over to the widgets one by one and
these two were left with nobody calling them: the way to make a button was written in the owner and again in who used to be it.
model: knowledge-without-one-owner

## Context

- machine/ui/src/main/java/com/fpetrola/oozx/speccy/windows/Widgets.java:52 is the same button for the plugins already published, handed on to the base's own.
- machine/ui/src/main/java/com/fpetrola/oozx/speccy/windows/AttachedFrame.java:159 asks the widgets for its button, as every caller does by now; a search of the main code and the tests
  of oozx and of the plugins found nobody that asked the window of the machine.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:96 and machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:100 are the other names left
behind in the same move; the first is still used in this file and the second has no caller.

## Principle

Single owner of a concept: how a button with a picture is made is said by the widgets, and nobody repeats it to keep a name.

## Candidate rule

covered-by: no-static-method
It had marked both as behaviour that lives with no state of its own, and following what it told, to put it where it belongs, showed
that it was there already and that these were only the old names with no callers; no other rule is needed to find the next one.
