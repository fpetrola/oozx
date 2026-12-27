# Autopsy 2026-12-26-method-statements-3 (method-statements)

<!-- Findings went away. That is the symptom gone, not the cause understood. Read the code around the fix
and answer: what was missing from the model that let this shape appear, where else it shows, and what
rule would stop it next time. cerco stays red until every section is filled; then it files this form in
.cerco/autopsies/ by itself. Places are written path:line, relative to the project root, and must exist. -->

## Symptom

Findings of `method-statements` that went away (written by cerco):

- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.ZXSpectrumDesktopApp(Function, java.util.function.BiFunction)`
- `machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java|com.fpetrola.oozx.speccy.desktop.ZXSpectrumDesktopApp.whatToDo(String, TheGame, String, Runnable, boolean)`

## Cause

The constructor of the desk and whatToDo grew by appending steps: what a drag needed was added as one more line in each. The constructor narrated both making the desk and offering what is on it, and whatToDo narrated a whole opening, since neither had a named place for the new step to go.

model: procedure-instead-of-model

## Context

- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:471 what the desk offers, now named apart from how it is made.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/Opening.java:136 making the machine, one step of an opening that was inline before.
- machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/OOSpectrumLauncher.java:84 the maker of machines the desk is given in its constructor, which shows what the constructor receives already made.

## Same cause elsewhere

machine/app/src/main/java/com/fpetrola/oozx/speccy/desktop/ZXSpectrumDesktopApp.java:597 offering builds each action of the menus beside a long list of them; the list itself keeps growing by one line per thing offered.

## Principle

A method does one thing and says which in its name; steps that share many locals are an object.

## Candidate rule

covered-by: method-statements
The rule marked both methods and its advice, to name each step or make the object that walks them, is what was done: the offering got its own name and the opening became a class of its own.
