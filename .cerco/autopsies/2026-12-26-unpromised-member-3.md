# Autopsy 2026-12-26-unpromised-member-3 (unpromised-member)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `unpromised-member` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|EmulatorInternalFrame.JButton iconButton(String, String, String)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|EmulatorInternalFrame.JToggleButton iconToggle(String, String, String)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|ZXSpectrumDesktopApp.String reason(Throwable)`

## Cause

These two were open to the package so that the desk and other windows could make their buttons through the window of a machine, from
when that window was the one that knew how. The work moved to the widgets, the callers followed, and the entrances stayed open with
nobody coming in: the class still offered what it had stopped being the owner of.
model: knowledge-without-one-owner

## Context

- machine/ui/src/main/java/com/fpetrola/oozx/speccy/windows/Widgets.java:52 is the entrance the plugins already published use, handing on to the base.
- machine/ui/src/main/java/com/fpetrola/oozx/speccy/windows/AttachedFrame.java:159 makes its button through the widgets, as every caller found in the main code and the
  tests of oozx and of the plugins.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:100 is another entrance of the same move that nobody uses, left for a change of its own.

## Principle

Information hiding: a class offers what it owns, and when it stops owning it the entrance goes with it.

## Candidate rule

covered-by: unpromised-member
It had marked both as entrances promised by nobody, and asking who comes in by them gave the answer, nobody, and with it who owns
the work since it moved; the rule needs nothing more to find the next one of this kind.
