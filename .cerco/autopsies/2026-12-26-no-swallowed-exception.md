# Autopsy 2026-12-26-no-swallowed-exception (no-swallowed-exception)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-swallowed-exception` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.putMachinesAway()|catch(java.io.IOException)`

## Cause

Taking a plugin out needs every machine closed and opened again, and the desk had no object that knew where a window that is
not open is kept. So this method made a second place of its own, a temporary folder, with its own rules for naming, bringing back
and deleting; and as that place could fail to be made, it had an exception with nobody to tell, which it answered by doing
nothing. With one owner of the kept session there is one folder and one state, and that failure does not exist any more.
model: knowledge-without-one-owner

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/KeptSession.java:39 owns now both ways a window leaves the desk to come
  back, closing it and taking a plugin out, which wrote the same files in two places.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:188 already wrote the machines of any folder given, so
  the temporary one added nothing but a place that a reboot empties.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:106 shows the window, and with it the way to
  close, before anything came back: the same state had to be known there too.

## Same cause elsewhere

none: a search of createTempDirectory and createTempFile in machine/app, machine/core and machine/devices shows no other place where
something of the person's is put aside with rules of its own; the remaining ones hold downloads and copies made again when missing.

## Principle

Single owner of a concept: where the windows that are not open are kept, and when that may be replaced, is decided in one object.

## Candidate rule

covered-by: no-swallowed-exception
It had marked the catch that answered by doing nothing, and looking for who should be told led to the question of why this method
had a place of its own to fail at, which is the missing owner; the rule needs nothing more to find the next one.
