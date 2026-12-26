# Autopsy 2026-12-25-unpromised-member (unpromised-member)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `unpromised-member` that went away (written by cerco):

- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.PokModState()`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.PokModState(String, String)`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.PokModState(String, String, String, String, String, String)`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.PokModState(String, String, String, String, String, String, Integer, Integer, Integer)`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.getDescription/0`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.getGameName/0`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.getInstructionType/0`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.getName/0`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.getPokFileName/0`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.getPreviousAddress/0`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.getPreviousBank/0`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.getPreviousValue/0`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.getRawInstruction/0`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.setDescription/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.setGameName/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.setInstructionType/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.setName/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.setPokFileName/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.setPreviousAddress/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.setPreviousBank/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.setPreviousValue/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|PokModState.setRawInstruction/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|WindowState.getAppliedPokes/0`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|WindowState.setAppliedPokes/1`

## Cause

`PokModState` and its accessors described what a poke had changed, a fact that belongs to whoever applies pokes, but it was
declared inside the configuration of the desk. Nothing applies or undoes a poke from there any more, so the whole class
stayed as public members that no interface promises and no code calls; only Jackson would have touched them.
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
