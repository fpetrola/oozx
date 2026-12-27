# Autopsy 2026-12-27-optional-to-null (optional-to-null)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `optional-to-null` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.equipment(String)|orElse(null)`

## Cause

Opening equipment by name had one answer for two callers, whoever needs the piece of equipment and the lookup of a window by name,
and it answered null because that lookup's contract, declared by the desk library, was nullable. The absence was born in a
contract that could not say it. The library's lookup now answers an Optional, so the equipment's answer is handed on as it is.
model: variation-as-data

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1031 answers the equipment of a name as an Optional.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:648 composes it with the desk library's window, both Optional.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/MachineDesk.java:63 declares that there may be none, and machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Session.java:58 hands the same absence on.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:787 is typed, but the name of a window, declared
by the same library, is still nullable and the application converts it, frozen by the baseline.

## Principle

An absence is decided where it is born, not handed on as null.

## Candidate rule

covered-by: optional-to-null
The rule had marked the conversion and told to hand on the Optional itself. Doing so reached the contract that could not carry it,
and changing that contract removed the null at its origin rather than moving it.
