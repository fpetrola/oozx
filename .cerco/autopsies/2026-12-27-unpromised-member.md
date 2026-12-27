# Autopsy 2026-12-27-unpromised-member (unpromised-member)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `unpromised-member` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|EmulatorInternalFrame.EmulatorInternalFrame(EmulatorCore, int, int, ZXSpectrumDesktopApp)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|ZXSpectrumDesktopApp.ZXSpectrumDesktopApp(java.util.function.BiFunction<String, String, EmulatorCore>, Function<String, EmulatorCore>)`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/peripherals/MockEmulatorCore.java|MockEmulatorCore.notifyStateChange/1`

## Cause

Public was the default when these were written, not a promise to anyone. The two constructors are used only inside their package,
and their parameters changed with the core's type, which is when they were written again without it. The state-change notifier
of the stand-in core served calls that only printed, for a listener method nobody implemented, and both went.
model: protocol-by-convention

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:434 is the desk's constructor, now of the package.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:78 is its production caller, in the same package.
- machine/app/src/test/java/com/fpetrola/oozx/speccy/desktop/TheToolsAreToldTheMachineGoesTest.java:76 builds it from the same package too.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1192 is one of the many public methods of the desk
that only its package calls, frozen by the baseline.

## Principle

A member is public because something outside was promised it, not because nobody decided otherwise.

## Candidate rule

covered-by: unpromised-member
The rule had marked the three members as public and promised by nothing; asking who calls each is all it takes to narrow or remove
them, which is what was done when their signatures were touched.
