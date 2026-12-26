# Autopsy 2026-12-25-absence-as-state (absence-as-state)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `absence-as-state` that went away (written by cerco):

- `machine/spectrum/src/main/java/com/fpetrola/emulation/helpers/snapshots/SnapshotZ80.java|com.fpetrola.emulation.helpers.snapshots.SnapshotZ80.fIn`

## Cause

SnapshotZ80 read from two places, a File and an array of bytes, and each copy opened its own stream into the same field and asked at the end whether the field had been set. The stream is a thing of one reading, kept as a field of the reader, so null stood for "nothing is open". Reading from content only, with the file read once by the role, leaves a single reading.
model: state-without-an-object

## Context

- machine/spectrum/src/main/java/com/fpetrola/emulation/helpers/snapshots/SnapshotFile.java:48 is the only place where a format reads a File to make a state; SnapshotFactory.payloadOf still reads one, for the fingerprint of a file no format understands.
- machine/spectrum/src/main/java/com/fpetrola/emulation/helpers/snapshots/SnapshotZ80.java:49 and machine/spectrum/src/main/java/com/fpetrola/emulation/helpers/snapshots/SnapshotZ80.java:205 show that the field and one test of it are still there: the finding went because the second copy of the reading went, not because the stream stopped being a field.

## Same cause elsewhere

- machine/spectrum/src/main/java/com/fpetrola/emulation/helpers/snapshots/SnapshotZ80.java:49, the same field with the single test left at machine/spectrum/src/main/java/com/fpetrola/emulation/helpers/snapshots/SnapshotZ80.java:205. A stream local to one reading, handed to loadFromStream, would remove both; it is not done here.

## Principle

What lives only during one operation belongs to that operation, not to a field that must be asked whether it is there.

## Candidate rule

covered-by: absence-as-state
The rule marked the stream field whose null meant no reading in progress. Asking who set it leads to the two copies of the reading, one for files and one for bytes, and to the lifetime of the stream being that of one call.
