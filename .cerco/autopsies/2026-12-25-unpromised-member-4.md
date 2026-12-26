# Autopsy 2026-12-25-unpromised-member-4 (unpromised-member)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `unpromised-member` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|EmulatorInternalFrame.EmulatorInternalFrame(EmulatorCore, int, int, ZXSpectrumDesktopApp, Desk.Game)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|ZXSpectrumDesktopApp.createNewEmulator/3`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|ZXSpectrumDesktopApp.keepAsFavorite/2`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|ZXSpectrumDesktopApp.playRecording/3`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/config/OOZxConfiguration.java|OOZxConfiguration.removeFavorite/1`
- `machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java|DownloadAndUnzip.List<Path> fetchAll(String)`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|Game.file/0`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|Game.id/0`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|Game.machine/0`
- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|Game.title/0`

## Cause

The desk and its roles carried the forms from before there was a game object: a record of strings with its accessors, a way to play an address, a way to keep or forget by path. Plugins of the old series were the only reason to keep them public, and no interface of today promises them.
model: concept-without-a-class

## Context

- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/WhatGameThisIs.java:44 shows a card being asked of a game, not of a record.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:733 keeps what a machine runs from its window, which is what the star on the machine's bar has.

## Same cause elsewhere

machine/core/src/main/java/com/fpetrola/oozx/speccy/media/DownloadAndUnzip.java:64 is a public static no interface promises either.

## Principle

A class shows what its interfaces promise; what only old callers needed goes with them.

## Candidate rule

covered-by: unpromised-member
The rule listed exactly the members that only the retired plugins used, and reading who calls each one, in this project and in the plugins, is what told them apart from the ones still needed.
