# Autopsy 2026-12-26-unpromised-member (unpromised-member)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `unpromised-member` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|ZXSpectrumDesktopApp.void main(String[])`

## Cause

Starting oozx belongs to `OOSpectrumLauncher`, which builds the desk on the event thread and hands it the files it was started
with. The desk window kept a second entrance of its own, a `main` with an empty body, left from when it was the program's
class: the decision of how the program starts was written in two places, and one of them had stopped doing anything.
model: knowledge-without-one-owner

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:47 is the entrance that works: it goes to
  the event thread before anything is built and opens the files given.
- machine/app/pom.xml:211 names OOSpectrumLauncher as the main class of the jar, so nothing packaged started the empty one.
- A search of poms, run configurations, scripts and sources of oozx, plugdesk and the plugins found no use of the desk's `main`.

## Same cause elsewhere

Listing every `main` of the emulator and machine modules shows two more that start nothing of the program:
emulator/src/main/java/com/fpetrola/z80/instructions/Main1.java:46 (a class that is only this method, named by no other source) and
machine/spectrum/src/main/java/com/fpetrola/emulation/SnapshotUnicodePacker.java:43 (a trial with a fixed ManicMiner.sna, inside the
class that packs snapshots).

## Principle

Single owner of a concept: how the program starts is decided by the launcher, and the desk is only what the launcher builds.

## Candidate rule

covered-by: unpromised-member
It had marked this `main` as an entrance promised by nobody, and following what it told, looking for who enters by it, led to
the launcher as the only owner of the start and to a method whose body was empty; no other rule is needed to find it again.
