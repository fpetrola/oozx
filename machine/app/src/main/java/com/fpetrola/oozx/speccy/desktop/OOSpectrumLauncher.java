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

package com.fpetrola.oozx.speccy.desktop;

import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.speccy.devices.WhatGameThisIs;
import com.fpetrola.oozx.speccy.peripherals.Emulator;
import dev.plugdesk.app.Plugins;

import javax.swing.SwingUtilities;
import java.io.File;

public class OOSpectrumLauncher {
  public static void main(String[] args) {
    // Windows and everything in them are built on the event thread, which is where Swing says
    // they belong: building them on this one worked by luck, and a look and feel that checks
    // (Radiance does, and refuses) left the desktop with components that were never finished.
    SwingUtilities.invokeLater(() -> new OOSpectrumLauncher().init(args));
  }

  /** The desk, and on it the files it was started with: a double click on a tape starts this with that tape. */
  private void init(String... toOpen) {
    Emulator emulator = Plugins.found(Emulator.class).stream().findFirst().orElse(Emulator.NONE);
    emulator.asksThePerson();
    ZXSpectrumDesktopApp desk = new ZXSpectrumDesktopApp(emulator);
    inItsWindow(desk, toOpen);
  }

  private static java.util.function.Consumer<File> arrivingAt(ZXSpectrumDesktopApp desk) {
    return file -> {
      if (desk.emulator().starts(file)) desk.loadInNewEmulator(file.getPath());
      else desk.open(file.getPath());
    };
  }

  /**
   * The desk in the window a person sees. A file that arrives from outside - let go of over it,
   * named when starting, or opened from the system's file manager - opens as from the menu, and
   * whoever knows of games says which it is. macOS hands files to a running application rather
   * than as arguments, so that way in is the system's own.
   */
  private static void inItsWindow(ZXSpectrumDesktopApp desk, String[] toOpen) {
    java.util.function.Consumer<File> arrived = file -> {
      arrivingAt(desk).accept(file);
      Plugins.found(WhatGameThisIs.class).stream().findFirst().ifPresentOrElse(
          knows -> knows.show(Shelf.create().of(file.getPath())),
          () -> dev.plugdesk.app.TellsThePerson.thisBuildCannot("nada en este emulador sabe de juegos, asi que no hay"
              + " detalles que mostrar de " + file.getName() + ".", "games"));
    };
    dev.plugdesk.desk.DeskWindow.dropping(desk, arrived);
    dev.plugdesk.desk.DeskWindow.open(dev.plugdesk.app.Application.it().said("title"), desk, desk.menus(), () -> new KeptSession(desk).mayLeave(), desk::keepTheSession);
    // On the screen already: Swing maximises again a window that was before, and takes its size then for its own.
    desk.comeBack();
    for (String path : toOpen) arrived.accept(new File(path).getAbsoluteFile());
    if (java.awt.Desktop.isDesktopSupported() && java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.APP_OPEN_FILE))
      java.awt.Desktop.getDesktop().setOpenFileHandler(opened ->
          SwingUtilities.invokeLater(() -> opened.getFiles().forEach(arrived)));
  }
}
