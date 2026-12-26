# Autopsy 2026-12-26-method-decisions (method-decisions)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-decisions` that went away (written by cerco):

- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.bringBack(Session, List)`

## Cause

Bringing windows back decided, inside the same loop, which of those kept still have something to come back from and how each one is
opened. The first is a question about what was written down, a file that is gone or something the window said of itself, and had no
name: it showed as a file that could be null and was asked about again further down.
model: procedure-instead-of-model

## Context

- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:267 is that question with its name, asked once before anything is opened.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/KeptSession.java:75 takes no answer as nothing left to wait for, so what is gone and what opened must
  both be out of the answer: that is the reason the question comes first.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/KeptSession.java:53 asks a similar thing of the same data, whether the file is in the folder of this home.

## Principle

A method tells one thing at one level of detail; choosing what to work on is a step apart from the work.

## Candidate rule

covered-by: method-decisions
It had counted the decisions of this method, and looking at which were about the window and which about what was written showed that
two of them were a single question asked before the work; the rule needs nothing more to find the next one of this kind.
