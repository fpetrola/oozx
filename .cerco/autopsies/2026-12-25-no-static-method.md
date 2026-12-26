# Autopsy 2026-12-25-no-static-method (no-static-method)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-static-method` that went away (written by cerco):

- `machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java|com.fpetrola.oozx.speccy.media.DownloadAndUnzip.fetch(String)`

## Cause

Downloading grew as static entry points, one for each shape a caller wanted the answer in, instead of an object that stands for one address and is asked for what it brought. When the shelf took over choosing the file of a game, the shortest entry point lost its last caller and nothing made it visible.
model: procedure-instead-of-model

## Context

- machine/core/src/main/java/com/fpetrola/oozx/games/ShelfHere.java:69 is who chooses the loadable file of a game today, from the list of everything brought.
- machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:44 is the object for one address that already exists.
- machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:72 is a static entry that builds that object only to ask it one thing.

## Same cause elsewhere

machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:63, machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:72 and machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:133 are static entries of the same kind; they have callers in published plugins and stay.

## Principle

What is done with an address belongs to the object for that address, not to one static function per caller.

## Candidate rule

covered-by: no-static-method
The rule already marks each static entry, and reading the marked ones shows the ones that only build the object to forward to it.
