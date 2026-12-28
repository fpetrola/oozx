/*
 * Copyright (c) 2023-2026 Fernando Damian Petrola
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.fpetrola.oozx.speccy.windows;

/**
 * A window showing a machine, which is what an {@link AttachedFrame} clips onto.
 * <p>
 * The frame used to look for the application's own window class, so the thing underneath knew the
 * name of the thing on top. It only ever needed to know which windows are machines, and a machine
 * window is in a position to say so.
 */
public interface MachineWindow {
  /**
   * What this window shows the machine on, for a peripheral that has to work on top of the picture
   * - a mouse, a light gun, anything that points at the screen. The frame underneath cannot know
   * what an emulator core is, and does not have to: it needs the component and nothing else.
   */
  javax.swing.JComponent picture();

  /** The desk's window it is, when it is one, for putting it where it was. */
  default java.util.Optional<javax.swing.JInternalFrame> frame() {
    return java.util.Optional.empty();
  }

  /** What is typed on it goes here. */
  default java.awt.event.KeyListener keys() {
    return new java.awt.event.KeyAdapter() {
    };
  }

  /** The game opened on it, which may be long after it was opened. */
  default java.util.Optional<com.fpetrola.oozx.games.TheGame> game() {
    return java.util.Optional.empty();
  }

  /** Keeps what it runs to come back to: its game, or the recording driving it. */
  default void keep() {
  }
}
