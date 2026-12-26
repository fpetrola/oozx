# Autopsy 2026-12-25-unpromised-member-2 (unpromised-member)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `unpromised-member` that went away (written by cerco):

- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|OOZxConfiguration.OOZxConfiguration()`

## Cause

The configuration spelled out by hand an empty public constructor, which the language already gives a class that declares
none. It said nothing of its own, and as written code it counted as a member somebody had to promise.
model: knowledge-without-one-owner

## Context

- machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java:77 is how a written one is made, by the
  mapper, which needs a constructor with no arguments and finds the implicit one.
- machine/app/src/test/java/model/tests/ui/FavoritesTest.java:71 makes one with `new`, and compiles and passes unchanged.

## Same cause elsewhere

machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java:461 (`Favorite()`) looks alike but is not:
that class declares other constructors, so the empty one has to be written. Looked for by searching this file.

## Principle

Say a thing once: what the language already states about a class is not written again in it.

## Candidate rule

covered-by: unpromised-member
The rule had marked the constructor as a public member nobody promises, and asking who needs it written showed that nobody
does, since the class has it without declaring it.
