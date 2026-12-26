# Autopsy 2026-12-25-reached-through-2 (reached-through)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `reached-through` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java|com.fpetrola.oozx.speccy.desktop.OOSpectrumLauncher.becomeTheMachineItWants(Speccy, File, StartsAMachineOn, String)|speccy.machine`

## Cause

The method that makes a machine become another took the whole emulator and a file, although everything it does is done to its machine, and the file was only there to ask the starter which machine it wanted; so each line went through the emulator to reach the one object it talks to.
model: behaviour-not-on-owner

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:205 takes the machine and what is wanted of it.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:146 is the caller that now asks the starter for the machine of the game before asking the machine to become it.
- machine/core/src/main/java/com/fpetrola/oozx/speccy/modules/machine/Machine.java:98 is where a machine answers for a model by name, so the launcher only needs the machine.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:226 reaches through the same emulator object for its session, loop and scheduler; looked for `speccy.` in the launcher.

## Principle

Tell the object that does the work, not the one that happens to hold it.

## Candidate rule

covered-by: reached-through
The rule marked the three reaches through the emulator, and its message, that the emulator is used only to reach its machine, is the fix that was made.
