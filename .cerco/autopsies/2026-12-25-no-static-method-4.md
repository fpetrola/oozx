# Autopsy 2026-12-25-no-static-method-4 (no-static-method)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-static-method` that went away (written by cerco):

- `machine/core/src/main/java/com/fpetrola/oozx/plugins/BesideTheGame.java|com.fpetrola.oozx.plugins.BesideTheGame.anythingBeside(String)`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java|com.fpetrola.oozx.speccy.media.DownloadAndUnzip.fetchAll(String)`

## Cause

Asking for everything an address brought had a static of its own beside the object that stands for one address, only to filter the answer of that object for archives; when the last plugin that wanted the paths stopped unpacking games itself, nothing but tests was left calling it.
model: procedure-instead-of-model

## Context

- machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:80 is the object for one address answering what it brought.
- machine/core/src/main/java/com/fpetrola/oozx/games/ShelfHere.java:90 is who unpacks and chooses today, through that object.

## Same cause elsewhere

machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:64 and machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:124 are statics of the same kind, still used by the catalogue plugin.

## Principle

What is done with an address belongs to the object for that address.

## Candidate rule

covered-by: no-static-method
The rule already marks each static entry, and reading who calls the marked ones is what shows the one that only forwards and filters for nobody.
