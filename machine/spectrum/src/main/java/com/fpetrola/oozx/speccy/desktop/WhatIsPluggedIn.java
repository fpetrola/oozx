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

import com.fpetrola.oozx.speccy.devices.EmulatorWindow;
import dev.plugdesk.desk.Action;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import java.util.function.Consumer;
import java.util.Objects;
import java.util.function.Supplier;
import com.fpetrola.oozx.speccy.devices.Desk;
import com.fpetrola.oozx.speccy.devices.Equipment;
import com.fpetrola.oozx.speccy.devices.MachineTool;
import com.fpetrola.oozx.speccy.devices.WhatGameThisIs;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import com.google.inject.Inject;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Lo que hay para enchufar a las maquinas, recibido y no buscado.
 * <p>
 * Cada uno de estos conjuntos es una vista viva: lo que llega aparece ahi sin que nadie vuelva a
 * preguntar, y lo que se saca deja de estar. Antes el escritorio le pedia cada lista a quien
 * carga los plugins y se guardaba una copia, asi que tenia que acordarse de volver a pedirla
 * cada vez que la carpeta cambiaba - y cuando se olvidaba, el menu mentia.
 */
public class WhatIsPluggedIn implements ToolsOnAMachine {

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
  private final Set<StartsAMachineOn> starters;
  private final Set<WhatGameThisIs> aboutGames;
  private final Set<MachineTool> tools;

  @Inject
  WhatIsPluggedIn(Set<Equipment> equipment, Set<StartsAMachineOn> starters,
      Set<WhatGameThisIs> aboutGames, Set<MachineTool> tools) {
    this.equipment = equipment;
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
  public void buttons(EmulatorWindow window, Consumer<AbstractButton> into) {
    tools().forEach(tool -> into.accept(tool.button(window)));
  }

  @Override
  public void status(EmulatorWindow window, Consumer<JComponent> into) {
    tools().stream().map(tool -> tool.status(window)).filter(Objects::nonNull).forEach(into);
  }

  @Override
  public void menuItems(EmulatorWindow window, Consumer<JMenuItem> into) {
    tools().stream().map(tool -> tool.menuItem(window)).filter(Objects::nonNull).forEach(into);
  }

  @Override
  public List<Action> keys(Desk desk, Supplier<Optional<? extends EmulatorWindow>> front) {
    return tools().stream().filter(tool -> tool.key() != null)
        .map(tool -> desk.offering("Emulator/" + Action.step(tool.tooltip()), tool.key(), 200,
            () -> front.get().ifPresent(tool::use))).toList();
  }

  @Override
  public void use(String extension, Supplier<Optional<? extends EmulatorWindow>> front) {
    tools().stream().filter(one -> one.getClass().getName().equals(extension)).findFirst()
        .ifPresent(tool -> front.get().ifPresent(tool::use));
  }

  @Override
  public void closed(EmulatorWindow window) {
    tools.forEach(tool -> tool.closed(window));
  }

  /** Quien sabe de juegos, o nadie: un catalogo es un jar y puede no estar puesto. */
  public WhatGameThisIs aboutGames() {
    return aboutGames.stream().findFirst().orElse(null);
  }

  /** Quien sabe empezar una maquina sobre ese archivo, o nadie. */
  public Optional<StartsAMachineOn> whoStartsOn(java.io.File file) {
    return starters.stream().filter(one -> one.handles(file)).findFirst();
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
}

interface ToldAMachineGoes {
  void closed(EmulatorWindow window);
}

/** Every tool of this build at once, as one machine window shows and uses them. */
interface ToolsOnAMachine extends ToldAMachineGoes {
  void buttons(EmulatorWindow window, Consumer<AbstractButton> into);

  void status(EmulatorWindow window, Consumer<JComponent> into);

  void menuItems(EmulatorWindow window, Consumer<JMenuItem> into);

  List<Action> keys(Desk desk, Supplier<Optional<? extends EmulatorWindow>> front);

  void use(String extension, Supplier<Optional<? extends EmulatorWindow>> front);
}
