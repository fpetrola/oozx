# Autopsy 2026-12-26-method-statements (method-statements)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-statements` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/KeptSession.java|com.fpetrola.oozx.speccy.desktop.KeptSession.putMachinesAway()`

## Cause

Putting the machines away did two things of different kinds one after the other: what happens to each window of the session,
and making the thread attend, without leaving the event it is in, what those machines had left queued. The second is a wait of
Swing with its own reason and its own vocabulary, but it had no name: it was only the lines under a comment, told step by step.
model: procedure-instead-of-model

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/KeptSession.java:120 is that wait with its name, and the comment that announced the lines is now what documents it.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1094 hands this to the plugins, which look for who still holds one right after it returns: that is
  why what was queued has to be attended before, and not when the event ends.

## Same cause elsewhere

none: `createSecondaryLoop` appears once in the main code of oozx, in machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/KeptSession.java:122, and no other
method there waits for the queue in the middle of something else.

## Principle

A method tells one thing at one level of detail: a step with a reason of its own has a name of its own.

## Candidate rule

covered-by: method-statements
It had counted the statements, and looking for which of them went together the comment over the last block gave the answer: a wait
with its own reason in the middle of a loop over windows. The rule needs nothing more to find the next one of this kind.
