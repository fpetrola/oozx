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

package com.fpetrola.oozx.speccy.devices;

import javax.swing.JInternalFrame;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.Map;
import java.util.Optional;

/** The desk as whoever runs machines has it: what takes the machine itself or the equipment clipped onto it. */
public interface MachineDesk extends Desk {

  /**
   * Builds a computer for this file and clips the window that asked onto it.
   * <p>
   * The window stays where it was put and the machine arrives above it: pressing play on a deck
   * is asking for a computer for THAT deck, not for another one holding the same cassette.
   */
  default void openMachineFor(File file, MachineFrame asking) {
  }

  /**
   * A window for a machine that already exists, clipped to the one that asked.
   * <p>
   * Everything else here starts from a file and gets a machine built; a recording arrives with
   * its own, already loaded to the frame it was saved at, and it only wants a picture.
   */
  default void show(com.fpetrola.oozx.Speccy machine, String title, MachineFrame asking) {
  }

  /**
   * Asks for a recording and puts it into the window that asked, or into a free one when none
   * did. Choosing it, fetching it and unpacking the archive it came in are the desk's work: what
   * arrives here is one file that can be played.
   */
  default void openRecording(MachineFrame asking) {
  }

  /** The equipment clipped onto that machine's window, each with the name of the kind it is. */
  default Map<MachineFrame, String> equipmentOn(EmulatorWindow machine) {
    return Map.of();
  }

  /** A new window of the equipment offered under that name, on the desk and clipped onto nothing; none where none is. */
  default Optional<MachineFrame> another(String name) {
    return Optional.empty();
  }

  /** The machine that window shows, when it is a machine's window of this desk. */
  default Optional<? extends EmulatorWindow> machine(java.awt.Component window) {
    return Optional.empty();
  }

  @Override
  default Optional<EmulatorWindow> machineFrom(File file) {
    return Optional.empty();
  }

  @Override
  default Optional<String> writtenMachine(Session session, JInternalFrame window, File file) {
    return machine(window).map(shown -> writtenIn(file, session, shown, window));
  }

  @Override
  default Optional<JInternalFrame> machineBack(Session session, File file) throws Exception {
    EmulatorWindow machine = machineFrom(file).orElseThrow();
    JInternalFrame window = machine.frame().orElseThrow();
    try {
      session.bringBack(Files.readAllBytes(file.toPath()), machine);
    } catch (Exception | LinkageError cannot) {
      window.dispose();
      throw cannot;
    }
    window.putClientProperty("written in", file.getPath());
    return Optional.of(window);
  }

  /** The file that machine is in now: that one, or the one it was last in when it cannot be written, if it ever was. */
  private static String writtenIn(File file, Session session, EmulatorWindow machine, JInternalFrame window) {
    try {
      write(file, session, machine);
      window.putClientProperty("written in", file.getPath());
    } catch (RuntimeException | LinkageError cannot) {
      if (window.getClientProperty("written in") == null) throw cannot;
      System.err.println("Error guardando la ventana " + window.getTitle() + ", que queda como estaba: " + cannot);
    }
    return window.getClientProperty("written in").toString();
  }

  private static void write(File file, Session session, EmulatorWindow machine) {
    try {
      byte[] bytes = session.write(machine);
      file.getParentFile().mkdirs();
      Files.write(file.toPath(), bytes);
    } catch (IOException cannot) {
      throw new UncheckedIOException(cannot);
    }
  }
}
