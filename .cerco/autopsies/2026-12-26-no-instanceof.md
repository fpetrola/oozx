# Autopsy 2026-12-26-no-instanceof (no-instanceof)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-instanceof` that went away (written by cerco):

- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.bringBack(Session, List)|instanceof JInternalFrame`

## Cause

The desk opens a machine from a file and gets an `EmulatorWindow`, the window as the devices see it: a machine and a
picture. To put that window back where it was, maximised or minimised, it needs what the desk sees, a frame, and nothing in
the type said that the same object is both. So the code tested the class and, when it was not a frame, forgot the window
without a word, which is also how a kept machine could be lost. The window now says itself which frame of the desk it is.
model: behaviour-not-on-owner

## Context

- machine/ui/src/main/java/com/fpetrola/oozx/speccy/windows/MachineWindow.java:11 says a window "is in a position to say" that it
  is a machine's, but offers only its picture, so whoever has to move it is left with asking its class.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:66 is the only window the desk builds, and
  it is a frame and an `EmulatorWindow` at once: the answer was always the object itself.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:179 returns `EmulatorWindow` from `machineFrom` and is
  published to the plugins, so its type could not become the desk's own frame.

## Same cause elsewhere

machine/ui/src/main/java/com/fpetrola/oozx/speccy/windows/AttachedFrame.java:642 asks each component on the desk whether it is a
machine's window and also a frame, to find what it can clip onto; it is the same question with the same missing answer. It stays
because the windows of the published plugins' tests would answer that they are none.

## Principle

Tell, don't ask: the object that plays two parts says how to reach the other one, instead of each client testing its class.

## Candidate rule

covered-by: no-instanceof
It had marked this very test, and what it told, that the frame is not a type of this project and that the window should be given
its typed view where it comes in, is what led to the window answering for its own frame; no other rule is needed to find it.
