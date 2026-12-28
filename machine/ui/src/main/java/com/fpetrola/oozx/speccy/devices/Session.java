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

/**
 * Lo que deja cada ventana del escritorio como estaba al cerrarlo y volver a abrirlo. De una ventana
 * el escritorio sabe solo donde esta; la de una maquina es un archivo, y de eso sabe {@code MachineSession}.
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
  Session WITHOUT_MACHINES = () -> "none";
}
