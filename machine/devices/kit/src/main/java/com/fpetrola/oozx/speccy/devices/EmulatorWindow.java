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

import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.windows.MachineWindow;

/** A machine's window says which machine it shows, for the equipment clipped onto it. */
public interface EmulatorWindow extends MachineWindow {
  Speccy machine();

  /** The desk it is on; one that does nothing where it is on none. */
  default MachineDesk desk() {
    return new MachineDesk() {
    };
  }

  /** The desk's window it is, when it is one, for putting it where it was. */
  default java.util.Optional<javax.swing.JInternalFrame> frame() {
    return java.util.Optional.empty();
  }

  /** The game opens as any does; once it is on a machine, that one takes the place of this. */
  default void replaceWith(com.fpetrola.oozx.games.TheGame game) {
  }
}
