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

import dev.crystal.plugins.api.RoleInterface;
import java.io.IOException;

/**
 * Una ventana de maquina con lo que tiene alrededor, como un archivo, y de vuelta: lo que deja
 * cada maquina como estaba al cerrar el escritorio y volver a abrirlo. Y cada otra ventana del
 * escritorio, de la que el escritorio sabe solo donde esta.
 * <p>
 * El escritorio no sabe que hay en el archivo ni como se escribe: lo guarda donde guarda lo suyo,
 * y al volver lo abre como abre cualquier archivo. La maquina sale de ahi, y esto le devuelve a su
 * ventana el resto.
 */
@RoleInterface
public interface Session {

  /** What the desk asks for when nothing installed keeps sessions, and what a plugin that does answers. */
  String ASKED_AS = "session";

  /** Como terminan los archivos que escribe. */
  String extension();

  /** La maquina de esa ventana y lo que tiene alrededor. */
  byte[] write(EmulatorWindow window) throws IOException;

  /** What was written on that machine's media and would not come back from what {@link #write} writes. */
  default java.util.List<String> loses(com.fpetrola.oozx.Speccy machine) {
    return java.util.List.copyOf(machine.unsaved().values());
  }

  /** Sobre la maquina ya leida de ese archivo, lo que su ventana tenia alrededor. */
  void bringBack(byte[] file, EmulatorWindow window);

  /** Que ventana es esa y lo que tiene adentro, por nombre; nada si no es de las que vuelven. */
  default java.util.Map<String, String> keep(javax.swing.JInternalFrame window) {
    return Desk.theOne().inside(window);
  }

  /** Esa ventana otra vez en el escritorio, como estaba por dentro; ninguna si ya no hay quien la abra. */
  default java.util.Optional<javax.swing.JInternalFrame> bringBack(java.util.Map<String, String> kept) {
    Desk desk = Desk.theOne();
    return java.util.Optional.ofNullable(kept.get(Desk.NAME)).flatMap(desk::window).map(window -> desk.givenBack(window, kept));
  }

  /** Donde nada instalado escribe maquinas: las otras ventanas vuelven igual, por el nombre que les da el escritorio. */
  Session WITHOUT_MACHINES = new Session() {
    public String extension() {
      return "none";
    }

    public byte[] write(EmulatorWindow window) throws IOException {
      throw new IOException("nothing installed writes a machine down");
    }

    public void bringBack(byte[] file, EmulatorWindow window) {
      throw new IllegalStateException("nothing installed reads a machine back");
    }
  };
}
