# Autopsy 2026-12-26-no-swallowed-exception-2 (no-swallowed-exception)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-swallowed-exception` that went away (written by cerco):

- `machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java|com.fpetrola.oozx.speccy.modules.snapshot.Snapshots.packed()|catch(com.fpetrola.emulation.helpers.snapshots.SnapshotException)`

## Cause

Keeping a session had two writers of the same thing, the format that walks the machine and the older saver of one other format,
and the choice between them was made where the session was kept. A refusal of the first was ignored because the second was
waiting behind it, so the person got a poorer session and was never told why. The branch removes the older saver, and a
kept session is now only read, through the format that says it opens it.
model: knowledge-without-one-owner

## Context

- machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java:92 writes through the one format found and lets its refusal out; machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java:111 opens a kept session through the same single choice, and machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java:162 lets that refusal out too.
- machine/core/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/SnapshotFormat.java:50 is where the refusal comes from: a format says it cannot write by throwing, so whoever ignores it has to have something else to do instead.

## Same cause elsewhere

none: looked at every catch around a format's read, write and carried. The ones in machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java:93 rethrow, and machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/media/snapshot/CarriedInASnapshot.java:41 logs and
tells nothing from a damaged file, with no second writer or reader behind it.

## Principle

Single owner of a concept: a machine written down has one writer, and when it refuses that is an answer, not a detour.

## Candidate rule

covered-by: no-swallowed-exception
It had marked the catch that ignored the refusal, and following what it told, to let the failure reach somebody, showed there was
only a place for silence because a second writer stood behind the first; removing that second writer removed the catch with it.
