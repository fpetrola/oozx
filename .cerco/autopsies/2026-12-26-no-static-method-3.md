# Autopsy 2026-12-26-no-static-method-3 (no-static-method)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-static-method` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.EmulatorInternalFrame.loadIcon(String)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.EmulatorInternalFrame.tighten(Container)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.EmulatorInternalFrame.tighten(Container, int)`

## Cause

The window of the emulator kept static forwarders to load icons and to tighten tool bars from before those lived in the desk library. They answered nothing about an emulator window: callers reached them through it only because that is where they were first written.

model: behaviour-not-on-owner

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:226 the tool bar of the emulator window now asks the library's widgets directly.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/MediaSlot.java:67 a device window that already asked the library for the same, without going through the emulator window.

## Same cause elsewhere

none: searched the desk package for static methods that only call another class with the same arguments, and found no other forwarder.

## Principle

Behaviour is offered by the class that owns it; a second door to it in an unrelated class only hides the owner.

## Candidate rule

covered-by: no-static-method
The rule marked the three static methods and they turned out to be only forwarders: deciding where each belongs showed that the library already owned them, so removing them was all there was to do.
