# Autopsy 2026-12-26-type-fields (type-fields)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `type-fields` that went away (written by cerco):

- `machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java|com.fpetrola.oozx.speccy.modules.snapshot.Snapshots`

## Cause

The module that was the seam between a file and a machine also did the restoring itself: it chose the model, filled the banks,
wrote the paging ports, set the registers and the colours. So it held the processor, the memory, the banks and the bus of a
machine that each format now walks for itself, and grew a field for every part a snapshot had something to say about.
model: behaviour-not-on-owner

## Context

- machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java:61 to machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java:66 are all it keeps now: the display, the keys, the peripherals, the machine to hand to a format and the notes of the last one.
- machine/core/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/SnapshotFormat.java:42 is where the restoring went: a format is given the whole machine and puts into each part what is its own.

## Same cause elsewhere

none: looked for writes of the paging ports, bank fills and processor mode setters from outside a part in the main sources of
oozx, and found none; the older loader that also restored from outside is removed by this branch.

## Principle

Each part answers for its own state; a coordinator that reaches into every part to fill it grows with each new one.

## Candidate rule

covered-by: type-fields
It had marked the class as keeping too many things, and following what it told, to give each thing to whoever works with it,
showed that the restoring belonged to whoever reads the file walking the machine, which is the model that was missing.
