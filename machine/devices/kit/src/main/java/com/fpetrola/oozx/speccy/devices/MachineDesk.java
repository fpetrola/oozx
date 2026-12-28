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

import java.io.File;
import java.util.Map;
import java.util.Optional;

/** What a window clipped onto a machine asks of whoever runs machines: what takes the machine itself or the equipment on it. */
public interface MachineDesk {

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
}
