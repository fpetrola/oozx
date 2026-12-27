# Autopsy 2026-12-26-optional-asked (optional-asked)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `optional-asked` that went away (written by cerco):

- `machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java|com.fpetrola.oozx.speccy.modules.snapshot.Snapshots.load(TheGame)|format`
- `machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java|com.fpetrola.oozx.speccy.modules.snapshot.Snapshots.packed()|szx`
- `machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java|com.fpetrola.oozx.speccy.modules.snapshot.Snapshots.save(String)|format`

## Cause

Whether a format was installed was a question every operation asked for itself, because each had something else to do when the
answer was no: the older reader or writer. The absence was not a state of the build but a fork written three times, in saving,
in loading a game and in keeping a session.
model: knowledge-without-one-owner

## Context

- machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java:175 is now the only place that chooses, and it answers with the format or refuses naming what would bring it; machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java:89 and machine/media/snapshot/src/main/java/com/fpetrola/oozx/speccy/modules/snapshot/Snapshots.java:140 just ask it.
- machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:248 asks the same list only whether a file is one it opens, with nothing else to do when not.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1296 asks whether anything keeps machines and only warns, while machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Session.java:59 already holds a stand-in that refuses.
Looked by searching the callers of Plugins.found in the application, the core and the snapshot module.

## Principle

Tell, don't ask: who needs a format asks for it once and gets it or a refusal, instead of each caller testing and branching.

## Candidate rule

covered-by: optional-asked
It had marked each of the three askings, and following what it told, to stop asking and give the operation to whoever knows the
answer, led to a single place that hands the format over or refuses; the model missing was that one owner of the choice.
