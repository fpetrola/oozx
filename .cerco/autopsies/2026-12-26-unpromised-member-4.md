# Autopsy 2026-12-26-unpromised-member-4 (unpromised-member)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `unpromised-member` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|EmulatorInternalFrame.ImageIcon loadIcon(String)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|EmulatorInternalFrame.field[TOOLBAR_ICON_SIZE]`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|EmulatorInternalFrame.void tighten(Container)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|EmulatorInternalFrame.void tighten(Container, int)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|ZXSpectrumDesktopApp.showLoading/1`

## Cause

How the desk paints an icon and tightens a toolbar belongs to the window kit, `Widgets` of plugdesk. The machine's frame kept
methods of the same names that only passed the call on, left from before that kit existed, and the desk imported its icons
through the frame: one knowledge with two doors, one of them empty. The loading notice was in the same place for another
reason: opening a game was a procedure of the desk, so the notice was a step of it and nobody could ask for it by a promise.
model: knowledge-without-one-owner

## Context

- machine/ui/src/main/java/com/fpetrola/oozx/speccy/windows/Widgets.java:48 passes `loadIcon` on to plugdesk's own, which is
  who really loads it; the frame's was a third step in the same chain.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/Opening.java:47 is where the loading notice is asked for now: an opening promises what it needs of the desk it runs on.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:28 imports the kit's `loadIcon` directly, and :236 tightens the toolbar the same way.

## Same cause elsewhere

machine/ui/src/main/java/com/fpetrola/oozx/speccy/windows/Widgets.java:48 and :84 are the same shape: `loadIcon` and `tighten`
that only call plugdesk's `Widgets`. They stay while published plugins call them by that name.

## Principle

Single owner of a concept: the kit of windows owns how they look, and whoever needs it asks the kit, not a neighbour who asks it.

## Candidate rule

covered-by: unpromised-member
It had marked the four members of the frame as entrances nobody promises; following who enters by them led to the kit as the
owner and to four bodies that only passed the call on, which could then be deleted without anything taking their place.
