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

import com.fpetrola.oozx.Speccy;

import java.util.Map;
import java.util.Optional;

/** A core with a machine behind it, as whoever runs machines has it. */
public interface MachineCore extends EmulatorCore {

  /** The machine this core drives; none for one that only stands for a test. */
  default Optional<Speccy> machine() {
    return Optional.empty();
  }

  /** What was set on this machine's window while playing, set on the one that takes its place. */
  default void handOverTo(MachineCore next) {
    next.setGeneralOption("speed", (int) getEmulationSpeed());
    next.setGeneralOption("mute", isMuted());
  }

  default void wear(Map<String, String> look, double zoom) {
  }
}
