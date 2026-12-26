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

import com.fpetrola.emulation.helpers.snapshots.SnapshotFile;
import com.fpetrola.oozx.speccy.devices.DeskEquipment;
import com.fpetrola.oozx.speccy.devices.Equipment;
import com.fpetrola.oozx.speccy.devices.MachineTool;
import com.fpetrola.oozx.speccy.devices.WhatGameThisIs;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import com.fpetrola.oozx.speccy.screen.ScreenEffect;
import com.google.inject.Inject;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Lo que hay para enchufar, recibido y no buscado.
 * <p>
 * Cada uno de estos conjuntos es una vista viva: lo que llega aparece ahi sin que nadie vuelva a
 * preguntar, y lo que se saca deja de estar. Antes el escritorio le pedia cada lista a quien
 * carga los plugins y se guardaba una copia, asi que tenia que acordarse de volver a pedirla
 * cada vez que la carpeta cambiaba - y cuando se olvidaba, el menu mentia.
 */
public class WhatIsPluggedIn implements ToldAMachineGoes {

  /**
   * El unico del programa, armado una vez. Un segundo injector daria un segundo de cada cosa, y
   * dos ventanas del mismo teclado sobre la misma maquina son dos juegos de teclas contestando.
   */
  private static WhatIsPluggedIn theOne;

  public static synchronized WhatIsPluggedIn theOne() {
    if (theOne == null) {
      theOne = com.google.inject.Guice.createInjector(dev.plugdesk.app.Plugins.asModule())
          .getInstance(WhatIsPluggedIn.class);
    }
    return theOne;
  }

  private final Set<Equipment> equipment;
  private final Set<DeskEquipment> deskWindows;
  private final Set<ScreenEffect> effects;
  private final Set<SnapshotFile> formats;
  private final Set<StartsAMachineOn> starters;
  private final Set<WhatGameThisIs> aboutGames;
  private final Set<MachineTool> tools;

  @Inject
  public WhatIsPluggedIn(Set<Equipment> equipment, Set<DeskEquipment> deskWindows,
      Set<ScreenEffect> effects, Set<SnapshotFile> formats, Set<StartsAMachineOn> starters,
      Set<WhatGameThisIs> aboutGames, Set<MachineTool> tools) {
    this.equipment = equipment;
    this.deskWindows = deskWindows;
    this.effects = effects;
    this.formats = formats;
    this.starters = starters;
    this.aboutGames = aboutGames;
    this.tools = tools;
  }

  /** Lo que se pone en la barra de una ventana de maquina, en un orden que no cambia de vez en vez. */
  public List<MachineTool> tools() {
    return tools.stream().sorted(Comparator.comparingInt(MachineTool::place)
        .thenComparing(MachineTool::tooltip)).toList();
  }

  @Override
  public void closed(com.fpetrola.oozx.speccy.devices.EmulatorWindow window) {
    tools.forEach(tool -> tool.closed(window));
  }

  /** Quien sabe de juegos, o nadie: un catalogo es un jar y puede no estar puesto. */
  public WhatGameThisIs aboutGames() {
    return aboutGames.stream().findFirst().orElse(null);
  }

  /** Quien sabe empezar una maquina sobre ese archivo, o nadie. */
  public StartsAMachineOn whoStartsOn(java.io.File file) {
    return starters.stream().filter(one -> one.handles(file)).findFirst().orElse(null);
  }

  /** En el orden en que el menu las muestra, que es el unico orden que alguien espera. */
  public List<Equipment> equipment() {
    return equipment.stream().sorted(Comparator.comparing(Equipment::name)).toList();
  }

  /** Quien abre este archivo: el primero, en el orden del menu, que dice que lo abre. */
  public Optional<Equipment> opening(java.io.File file) {
    return equipment().stream().filter(kind -> kind.opens(file)).findFirst();
  }

  public Optional<Equipment> equipment(String name) {
    return equipment.stream().filter(kind -> kind.name().equals(name)).findFirst();
  }

  public List<DeskEquipment> deskWindows() {
    return List.copyOf(deskWindows);
  }

  public Optional<DeskEquipment> deskWindowNamed(String name) {
    return deskWindows.stream().filter(kind -> kind.name().equals(name)).findFirst();
  }

  public Optional<DeskEquipment> deskWindowAt(String path) {
    return deskWindows.stream().filter(kind -> kind.path().equals(path)).findFirst();
  }

  public List<ScreenEffect> effects() {
    return List.copyOf(effects);
  }

  public List<SnapshotFile> formats() {
    return List.copyOf(formats);
  }
}

interface ToldAMachineGoes {
  void closed(com.fpetrola.oozx.speccy.devices.EmulatorWindow window);
}
