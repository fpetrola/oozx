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
import dev.crystal.plugins.api.RoleInterface;
import dev.plugdesk.app.Plugins;
import java.io.IOException;
import java.util.List;

/** A session that also keeps the machines: each one as a file, with what its window had around it. */
@RoleInterface
public interface MachineSession extends Session {

  /** La maquina de esa ventana y lo que tiene alrededor. */
  byte[] write(EmulatorWindow window) throws IOException;

  /** What was written on that machine's media and would not come back from what {@link #write} writes. */
  default List<String> loses(Speccy machine) {
    return List.copyOf(machine.unsaved().values());
  }

  /** Sobre la maquina ya leida de ese archivo, lo que su ventana tenia alrededor. */
  void bringBack(byte[] file, EmulatorWindow window);

  /** Donde nada instalado escribe maquinas. */
  MachineSession NONE = new MachineSession() {
    public String extension() {
      return WITHOUT_MACHINES.extension();
    }

    public byte[] write(EmulatorWindow window) throws IOException {
      throw new IOException("nothing installed writes a machine down");
    }

    public void bringBack(byte[] file, EmulatorWindow window) {
      throw new IllegalStateException("nothing installed reads a machine back");
    }
  };

  /** The one installed that keeps machines, or {@link #NONE}. */
  static MachineSession installed() {
    return Plugins.found(MachineSession.class).stream().findFirst().orElse(NONE);
  }
}
