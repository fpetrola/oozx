# Autopsy 2026-12-27-no-type-code (no-type-code)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `no-type-code` that went away (written by cerco):

- `machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java|com.fpetrola.oozx.speccy.devices.Desk.bringBack(Session, List)|"EMULATOR".equals(state.getType())`

## Cause

A kept window says what it is twice: a type text, and the presence of a file or of what the window had inside. Only machines have
ever had a file, so the text was a second owner of the same fact, compared by whoever brought windows back. The file now decides;
the text is still written so that an older version reads the configuration.
model: knowledge-without-one-owner

## Context

- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:206 decides by the entry having a file.
- machine/devices/kit/src/main/java/com/fpetrola/oozx/speccy/devices/Desk.java:185 is where the text is still written, from the same answer that writes the file.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:1231 reads entries kept inside the configuration, told apart by their snapshot and not by the text.

## Same cause elsewhere

none: searched both repositories for readers of the type text, and only tests read it.

## Principle

One fact has one owner: a second field that repeats it invites a comparison somewhere else.

## Candidate rule

covered-by: no-type-code
The rule had marked the comparison and told to give the value an owner that decides the cases. The owner already existed, the file
of the entry, and asking for it removed the comparison with the text altogether.
