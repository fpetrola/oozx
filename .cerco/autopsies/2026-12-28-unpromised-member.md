# Autopsy 2026-12-28-unpromised-member (unpromised-member)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `unpromised-member` that went away (written by cerco):

- `machine/core/src/main/java/com/fpetrola/oozx/speccy/modules/z80/MachineLoop.java|MachineLoop.MachineLoop(Scheduler, SpectrumZ80Clock)`

## Cause

Two things. The loop kept a pause of its own and knew nothing of the life of the machine it runs, so a machine finished while
paused never left the wait: ending worked only if somebody lifted the pause first, which nothing said. Being handed the session
is what changed the constructor. And that constructor was public although only the injector and one test, which lived in another
package, ever call it.
model: protocol-by-convention

## Context

- machine/core/src/main/java/com/fpetrola/oozx/speccy/modules/z80/MachineLoop.java:78 is the wait of a pause, which now also ends with the session.
- machine/core/src/main/java/com/fpetrola/oozx/Speccy.java:222 is who runs the loop and looks at the session only between rounds, never reached during a pause.
- machine/core/src/main/java/com/fpetrola/oozx/Speccy.java:115 is the machine's own constructor, of the package and made by the injector, as this one is now.
- machine/core/src/test/java/com/fpetrola/oozx/speccy/modules/z80/WorkThatAsksToRunAgainTest.java:25 is the only direct caller,
  moved to the package of what it tests.

## Same cause elsewhere

- machine/core/src/main/java/com/fpetrola/oozx/speccy/modules/timer/Timer.java:58 is a public constructor that only the injector calls.
- machine/core/src/main/java/com/fpetrola/oozx/speccy/modules/sound/Sound.java:73 is another; both are frozen by the baseline.

## Principle

A part that waits has to wait for everything that can end the wait, and what only the injector builds is not an entrance for others.

## Candidate rule

covered-by: unpromised-member
The rule had marked this constructor as an entrance promised to nobody. Asking who calls it showed the injector and a single test, so
it was narrowed to its package when its parameters changed, instead of proposing the new signature as one more promise.
