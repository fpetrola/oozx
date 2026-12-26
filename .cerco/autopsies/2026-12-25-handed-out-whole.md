# Autopsy 2026-12-25-handed-out-whole (handed-out-whole)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `handed-out-whole` that went away (written by cerco):

- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|com.fpetrola.oozx.speccy.config.OOZxConfiguration.WindowState.getAppliedPokes()|appliedPokes`

## Cause

`WindowState.getAppliedPokes()` handed out the live list so that whoever applied a poke could add to it: the configuration
held, for one feature, a list it never read. The window's own contents already have an owner, the opaque `inside` map the
session writes, and the pokes list was left beside it with no writer and no reader.
model: knowledge-without-one-owner

## Context

- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:252 writes what a window has inside as the
  session says it; nothing there passes through a poke list.
- machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java:564 is that owner, the opaque `inside`
  map, which is why the typed list had no use left.
- A search of the sources of oozx, of the plugin checkouts and of plugdesk found no use of `PokModState` or `appliedPokes`
  outside OOZxConfiguration.

## Same cause elsewhere

machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java:660 (`getSnapshotName`) and
machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java:668 (`getSearchQuery`): window contents of
particular windows kept as fields of `WindowState`, with no caller in the same source search.

## Principle

Single owner of a concept: what a window or a feature keeps belongs to it, and the configuration carries it without knowing it.

## Candidate rule

covered-by: unpromised-member
It had marked every one of these accessors as promised by nobody, and following that, looking for who calls them, led straight
to a class with no caller whose concept belongs to the pokes feature and not to the configuration.
