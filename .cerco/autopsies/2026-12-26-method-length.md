# Autopsy 2026-12-26-method-length (method-length)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-length` that went away (written by cerco):

- `machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java|com.fpetrola.oozx.speccy.media.DownloadAndUnzip.scoreOf(String)`

## Cause

That ZXDB names a zipped tape .tzx.zip was known only inside the scoring of download names, written there as two statements and a comment. When the zones of a drop needed the name of what is loaded, the fact had no name to be asked by, and would have been written again.

model: knowledge-without-one-owner

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/WaysToStart.java:97 the second reader of the same fact, which asks a download for the name inside it.
- machine/core/src/main/java/com/fpetrola/oozx/games/ShelfHere.java:118 another place that recognises a zip by its ending, for unpacking what is on the disk.

## Same cause elsewhere

machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:133 asks whether an address is zipped by the same ending, inside the same owner.

## Principle

Each fact about a thing is told by one owner, under a name that others can ask for.

## Candidate rule

covered-by: method-length
The rule had marked the scoring method as too long and asked for each step to be extracted under its name; unwrapping the zip name was one of those steps, and once it has a name the second reader finds it instead of writing it again.
