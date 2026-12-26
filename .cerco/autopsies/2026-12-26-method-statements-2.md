# Autopsy 2026-12-26-method-statements-2 (method-statements)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-statements` that went away (written by cerco):

- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.keep(Session, JInternalFrame, File, int)`

## Cause

Writing a window down told, in the same breath, where the window is and how the file of a machine gets written: asking the session
for the bytes, making the folder, writing. The machine had no step of its own for that, so there was nowhere to say what happens
when it cannot be written, and the answer ended up being that the whole window was forgotten, with its earlier file.
model: procedure-instead-of-model

## Context

- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:223 is that step with its name: it answers with the file the machine is in, the new one or the one before.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/KeptSession.java:85 deletes what nothing written names, which is why a machine that
  could not be written has to go on naming the file it had.

## Same cause elsewhere

machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:240 is the way back of the same thing and still tells it all in one method: opening, putting where it
was and saying what failed, the last of which has a name of its own since this change.

## Principle

A method tells one thing at one level of detail, and a step that can fail in its own way has a name to say what happens then.

## Candidate rule

covered-by: method-statements
It had counted the statements of this method, and looking for which went together showed that all those of the file belonged to the
machine and not to the window, which was the step without a name; no other rule is needed to find the next one of this kind.
