# Autopsy 2026-12-28-optional-to-null (optional-to-null)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `optional-to-null` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.EmulatorInternalFrame.machine()|orElse(null)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.machineBeingUsed()|orElse(null)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.openFor(java.io.File)|orElse(null)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.playIn(Opens, TheGame, java.io.File)|orElse(null)`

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

Some are real fixes (whoStartsOn, machineBeingUsed, openFor answer Optional). EmulatorInternalFrame.machine() is fixed too: every window has a machine, and only test doubles made it optional. playIn, nameOf and coreOf still give null, because Opens.open, plugdesk's Desk.nameOf and Desk.coreOf are published contracts that take or give null.

model: state-without-an-object

## Context

<!-- At least two places you read, path:line, one of them outside the fixed file(s): callers, the
hierarchy, the data that flows in, the code that forced the shape. Say what each one showed. -->

- machine/spectrum/src/main/java/com/fpetrola/oozx/speccy/desktop/WhatIsPluggedIn.java:123 whoStartsOn answers Optional.
- machine/spectrum/src/main/java/com/fpetrola/oozx/speccy/desktop/MachinesOnTheDesk.java:255 so does the machine being used.
- machine/spectrum/src/main/java/com/fpetrola/oozx/speccy/desktop/EquipmentOnTheDesk.java:212 and openFor.
- machine/spectrum/src/main/java/com/fpetrola/oozx/speccy/desktop/EmulatorInternalFrame.java:96 machine() answers the machine itself.

## Same cause elsewhere

<!-- Other places (path:line) where the same missing model shows, even under a different rule or no rule
at all; they are the next fixes. Or `none` and how you looked. -->

machine/spectrum/src/main/java/com/fpetrola/oozx/speccy/desktop/EquipmentOnTheDesk.java:197, machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:377 and machine/spectrum/src/main/java/com/fpetrola/oozx/speccy/desktop/WhatIsPluggedIn.java:119 still turn an Optional into null for published contracts.

## Principle

<!-- The design principle at stake: tell don't ask, command-query separation, single owner of a concept,
polymorphism over type tests, information hiding... -->

Absence that is ordinary is said in the type, and it stays said until whoever uses it.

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

covered-by: optional-to-null
The rule marked each place an absence became null again; where the contract was ours the message now answers Optional, and the rest are contracts plugins call.
