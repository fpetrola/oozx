# Autopsy 2026-12-24-unpromised-member (unpromised-member)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `unpromised-member` that went away (written by cerco):

- `machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java|DownloadAndUnzip.unzip/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java|DownloadAndUnzip.void main(String[])`

## Cause

<!-- Not what the rule says, but why the code was written that way: the concept, responsibility or
abstraction that was missing or in the wrong place. In your own words, not copied from another autopsy.
Then, on a line of its own, `model: <id>` with the one that fits best of:
  behaviour-not-on-owner: the object holding the data lacks the behaviour
  variation-as-data: a variant is encoded as a value that others decide on
  dispatch-from-outside: the hierarchy exists but the operation lives outside it
  structure-walked-from-outside: the structure does not know how to walk itself
  concept-without-a-class: data that travels together has no type
  value-without-a-type: a primitive or a string plays a role of the domain
  state-without-an-object: a mode or a phase is kept in flags or in null
  shape-repeated: the same shape is written again with one part varying
  knowledge-without-one-owner: the same fact or decision lives in several places
  procedure-instead-of-model: a procedure is narrated step by step
  protocol-by-convention: a collaboration works only if callers do things in order
  hierarchy-without-is-a: a type inherits what it does not do, or stands between others doing nothing
-->

Nothing in the model was "the game that was chosen": the desktop got a String and asked DownloadAndUnzip, a bag of static helpers about files at URLs, to turn it into a path through an instance method that only wrapped the static fetch, plus a main kept as a manual try-out. The responsibility of turning what was chosen into a loadable game had no owner, so it lived as a public convenience on the download helper. With Shelf/TheGame owning that, the desktop asks the shelf and the wrapper and its main have nobody left.
model: concept-without-a-class


## Context

<!-- At least two places you read, path:line, one of them outside the fixed file(s): callers, the
hierarchy, the data that flows in, the code that forced the shape. Say what each one showed. -->

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1103 was the only caller of `unzip`: it checked `startsWith("http")` itself and asked for a path; it now asks `Shelf.create().of(path)` for the game.
- machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:40 `fetch` is what `unzip` wrapped: fetch plus choosing the loadable entry, already static and used by published plugins.
- machine/core/src/main/java/com/fpetrola/oozx/games/ShelfHere.java:54 is where bringing an address down now lives, reusing the download cache instead of fetching again.


## Same cause elsewhere

<!-- Other places (path:line) where the same missing model shows, even under a different rule or no rule
at all; they are the next fixes. Or `none` and how you looked. -->

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:887 and :1061 take recordings out of zips with `DownloadAndUnzip.fetchAll` by themselves (plan phase 3, with the choice of part kept).
- machine/core/src/main/java/com/fpetrola/oozx/plugins/BesideTheGame.java:80 `kindsBeside` walks the game's folder by name on its own (plan phase 4).


## Principle

<!-- The design principle at stake: tell don't ask, command-query separation, single owner of a concept,
polymorphism over type tests, information hiding... -->

Single owner of a concept: turning what a person chose into a game, brought down, unpacked and taken out of what carries it, belongs to one object that everyone asks, not to helpers each caller combines.


## Candidate rule

<!-- One of:
rule: <new-rule-id>  then what it would detect, what it would tell the agent, and an example path:line
none: why no deterministic check could catch this cause; a person files it with mvn cerco:approve, and
      while one waits every other autopsy proposes a rule
covered-by: <id of a rule this cerco has>  when that rule had marked this code and what it told already
      led to the missing model: say why, in 150 characters or more. Not the way out when the rule
      found the symptom and something else was the cause
same-as: <id of a filed autopsy>  when one already proposed the rule; the sections above still describe
this case -->

covered-by: unpromised-member
The rule marked `unzip` and `main` as public members no interface promised; asking which interface should promise "give me a loadable path for this address" is what showed that no type of the domain owned the chosen game, and that owner (Shelf/TheGame, sealed in proposal 0012) is the missing model this rule led to.

