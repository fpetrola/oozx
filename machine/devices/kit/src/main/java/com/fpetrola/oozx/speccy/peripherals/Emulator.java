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

package com.fpetrola.oozx.speccy.peripherals;

import com.fpetrola.oozx.speccy.config.OOZxConfiguration;
import dev.plugdesk.desk.Action;
import dev.plugdesk.desk.Offered;

import java.util.List;
import java.util.function.Consumer;

/** What the desk is told of whatever runs machines, without building one to find out; with none, there is nothing. */
public interface Emulator {
  Emulator NONE = new Emulator() {
  };

  /**
   * The machines this build can open a game on: a written-down list stood here before, and a machine that arrives in
   * a jar is not on any list written down.
   */
  default List<String> machines() {
    return List.of();
  }

  /** Each of those as the menus offer it, opening the one chosen. */
  default List<Action> newMachines(Offered offered, Consumer<String> open) {
    return List.of();
  }

  /** What a new machine starts with, to be configured with no machine open. */
  default EmulatorCore defaults(OOZxConfiguration config) {
    return new MockEmulatorCore(null);
  }
}
