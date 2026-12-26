# Autopsy 2026-12-26-unpromised-member-2 (unpromised-member)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `unpromised-member` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|ZXSpectrumDesktopApp.putMachinesAway/0`

## Cause

Putting the machines away was a method of the desk that only the desk called, open to its package because nothing else owned
it. The desk kept its session in loose steps, one to come back, one to write, one to put machines aside with a folder of its own,
and no object answered for all of them, so each step was one more method on a class that already does everything. What was
missing is the session itself, which knows what is open, what waits and when what was written may be replaced.
model: concept-without-a-class

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/KeptSession.java:39 is that object now, and machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/DeskSession.java:21 says what the desk
  asks of it, so putting the machines away is a promise and not a door left open.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1094 is the only place that asked for it,
  handing it to the plugins as what to do when one of them is held.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:188 writes the windows of any
  folder and machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:106 is given how to keep them on closing: two callers of one thing nobody named.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:649 is another method open to the package on the desk: what a new screen
starts with is read, written and applied to the open machines there, with no object that is those defaults.

## Principle

Single owner of a concept, and information hiding: what a desk leaves for the next start is decided by one object behind a promise.

## Candidate rule

covered-by: unpromised-member
It had marked the method as an entrance promised by nobody, and asking who should promise it led to the object that was missing: the
session of a desk, with the four things that are asked of it. No other rule is needed to find the next one of this kind.
