# Autopsy 2026-12-25-walked-from-outside (walked-from-outside)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `walked-from-outside` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.internalFrameClosed(InternalFrameEvent)|tools()`

## Cause

Letting the tools of the bars know that a machine goes was written inside the listener that reacts to a closed frame,
which fetched the list and called each tool. The object that holds the tools had no way to be told that news once,
so when leaving the desk also had to tell them, the same loop appeared a second time, and nobody owned the moment.

model: structure-walked-from-outside

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/WhatIsPluggedIn.java:85 — the owner of the tools, which now passes the news on; before it only handed out a sorted list.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/MachineTool.java:71 — the tool is already prepared to be told, so only the one who tells all of them was missing.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:198 — a machine being disposed tells it while its devices are still plugged in.

## Same cause elsewhere

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:238 — walks the same list to build or refresh something of each tool.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:278 — walks the same list to build or refresh something of each tool.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:343 — walks the same list to build or refresh something of each tool.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:625 — walks the same list to build or refresh something of each tool.

Found by reading every use of tools() under machine.

## Principle

Tell, don't ask: whoever holds a group of listeners is the one that passes news to them, and callers only give the news.

## Candidate rule

covered-by: walked-from-outside
The rule marked both loops over tools() as soon as the second one was written, and its advice, an operation on the owner of the list, is exactly what was missing: one method that tells every tool. Nothing deeper was hidden behind the symptom here.
