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

import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.devices.EmulatorWindow;
import com.fpetrola.oozx.speccy.devices.Equipment;
import com.fpetrola.oozx.speccy.devices.MachineFrame;
import com.fpetrola.oozx.speccy.devices.Opens;
import com.fpetrola.oozx.speccy.peripherals.MachineCore;
import com.fpetrola.oozx.speccy.peripherals.SpeccyEmulatorCore;
import com.fpetrola.oozx.speccy.windows.AttachedFrame;
import dev.plugdesk.desk.Action;
import dev.plugdesk.desk.Offered;

import javax.swing.JComponent;
import javax.swing.JInternalFrame;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Predicate;

/**
 * Every piece of equipment open at once, one per machine, clipped on the same way a deck is. Told by a clock, it opens
 * what the machine in front uses.
 */
class EquipmentOnTheDesk implements Opening.Clipping, ActionListener {
  private final Opening.Host machines;
  /**
   * Kept under the name rather than the offer itself: what is offered is asked for again whenever
   * the plugins change, and two offers of the same board are the same board as far as this goes.
   */
  private final Map<String, List<MachineFrame>> equipment = new HashMap<>();
  /** Which machine windows already had each kind opened for them, so closing it keeps it closed. */
  private final Map<JInternalFrame, Set<String>> openedFor = new WeakHashMap<>();
  /** The window that asked for a computer and has nothing to play into, so it is not handed a second one like it. */
  private MachineFrame windowWantingAMachine;

  EquipmentOnTheDesk(Opening.Host machines) {
    this.machines = machines;
  }

  @Override
  public List<Action> menus(Offered offered) {
    return WhatIsPluggedIn.theOne().equipment().stream().map(kind -> offered.here(kind, kind.name(), () -> show(kind)))
        .sorted(Comparator.comparing(Action::path)).toList();
  }

  /**
   * That piece of equipment, clipped onto the machine in front - which is what plugs it in.
   * Opening the one that is already there rather than a second one, the way the cassette does:
   * two mice on one Spectrum would be two sets of counters answering the same three ports.
   */
  private MachineFrame show(Equipment kind) {
    return show(kind, window -> !window.isAttached()
        || machines.machineBeingUsed().filter(front -> window.getMachineWindow() == front).isPresent());
  }

  /**
   * @param reusable which of the ones already open counts as the same window being asked for
   */
  private MachineFrame show(Equipment kind, Predicate<MachineFrame> reusable) {
    for (MachineFrame window : equipment.getOrDefault(kind.name(), List.of())) {
      if (reusable.test(window)) {
        window.setVisible(true);
        window.toFront();
        return window;
      }
    }

    MachineFrame window = another(kind);
    machines.machineBeingUsed().ifPresent(window::attachTo);
    return window;
  }

  /** One more window of that kind on the desk, clipped onto nothing yet. */
  private MachineFrame another(Equipment kind) {
    List<MachineFrame> open = equipment.computeIfAbsent(kind.name(), k -> new ArrayList<>());
    MachineFrame window = kind.open();
    window.openedBy(this);
    window.setLocation(360 + (open.size() * 30) % 300, 60 + (open.size() * 30) % 200);
    open.add(window);
    // Lo cerrado se olvida: anotado, su plugin no se podia sacar.
    window.addInternalFrameListener(new InternalFrameAdapter() {
      @Override
      public void internalFrameClosed(InternalFrameEvent e) {
        open.remove(window);
        if (open.isEmpty()) equipment.values().remove(open);
      }
    });
    machines.onDesk().area().add(window);
    window.setVisible(true);
    return window;
  }

  @Override
  public Optional<MachineFrame> another(String name) {
    return WhatIsPluggedIn.theOne().equipment(name).map(this::another);
  }

  @Override
  public Optional<String> nameOf(JComponent window) {
    return equipment.keySet().stream().filter(name -> equipment.get(name).contains(window)).findFirst();
  }

  @Override
  public Map<MachineFrame, String> equipmentOn(EmulatorWindow machine) {
    Map<MachineFrame, String> on = new LinkedHashMap<>();
    equipment.forEach((kind, open) -> open.stream()
        .filter(window -> !window.isClosed() && window.isAttached() && window.getMachineWindow() == machine)
        .forEach(window -> on.put(window, kind)));
    return on;
  }

  @Override
  public void reuseFirst(MachineFrame window) {
    equipment.values().forEach(open -> {
      if (open.remove(window)) open.addFirst(window);
    });
  }

  @Override
  public void actionPerformed(ActionEvent tick) {
    machines.machineBeingUsed().ifPresent(front -> front.core().map(MachineCore::machine).ifPresent(speccy -> {
      for (Equipment kind : WhatIsPluggedIn.theOne().equipment()) {
        if (kind.usedBy(speccy) && openedFor.computeIfAbsent(front, k -> new HashSet<>()).add(kind.name())
            && !equipmentOn(front).containsValue(kind.name())) {
          clip(show(kind), front);
        }
      }
    }));
  }

  private void clip(MachineFrame window, EmulatorInternalFrame front) {
    window.setSize(Math.max(front.getWidth() / 3, 280), front.getHeight() / 2);
    window.attachTo(front, AttachedFrame.Dock.RIGHT);
  }

  @Override
  public boolean playedByAPlayer(TheGame chosen) {
    File taken = takenByAPlayer(chosen).orElseGet(() -> chosen.fileHandedTo(Path::toFile));
    Optional<Opens> player = opensFor(taken).flatMap(MachineFrame::player);
    player.ifPresent(opens -> playIn(opens, chosen, taken));
    return player.isPresent();
  }

  /** A machine somebody else built, in an ordinary window: a recording can be stopped and played on by hand. */
  @Override
  public void show(Speccy machine, String title, MachineFrame asking) {
    SpeccyEmulatorCore core = new SpeccyEmulatorCore(machine);
    machine.control = core;
    EmulatorInternalFrame window = machines.createNewEmulator(core);
    window.setTitle(title);
    // Above the controls already on screen, so the pair comes up joined where the person is looking.
    if (asking != null) asking.takeMachine(window);
  }

  /** The recording goes into the window asking, or with none into whichever takes it. */
  @Override
  public void openRecording(MachineFrame asking) {
    machines.onDesk().decided("Could not open a recording.", machines.onDesk()::chooseRecording,
        picked -> picked.ifPresent(chosen -> Optional.ofNullable(asking).flatMap(MachineFrame::player).ifPresentOrElse(
            player -> playIn(player, chosen, takenByAPlayer(chosen).orElseGet(() -> chosen.fileHandedTo(Path::toFile))),
            () -> machines.openChosen(chosen))));
  }

  /** Asked by a window with no machine to play into: one is built and that window gets it. */
  @Override
  public void openMachineFor(File file, MachineFrame asking) {
    windowWantingAMachine = asking;
    machines.onDesk().open(Shelf.create().of(file.getAbsolutePath()), () -> { });
  }

  /** A player is told where it is from only when what it is given is another file. */
  private void playIn(Opens player, TheGame game, File taken) {
    String origin = game.origin();
    player.open(game, taken, game.fileHandedTo(Path::toFile).getAbsoluteFile().equals(new File(origin)) ? null : origin);
  }

  private Optional<File> takenByAPlayer(TheGame game) {
    return game.offeredTo(step -> Optional.of(step.toFile())
        .filter(file -> WhatIsPluggedIn.theOne().opening(file).isPresent()));
  }

  /** Whoever opens this kind of file, opened but not yet given it. */
  private Optional<MachineFrame> opensFor(File file) {
    return WhatIsPluggedIn.theOne().opening(file)
        .map(kind -> show(kind, open -> open.player().filter(Opens::empty).isPresent()));
  }

  @Override
  public Optional<MachineFrame> openFor(File file) {
    Optional<MachineFrame> window = opensFor(file);
    window.flatMap(MachineFrame::player).ifPresent(player -> player.open(file));
    return window;
  }

  /** The deck that goes with a machine built on a cassette goes under it, unless the person had already placed it. */
  @Override
  public void joined(EmulatorInternalFrame machine, String path) {
    try {
      MachineFrame asked = windowWantingAMachine;
      windowWantingAMachine = null;
      if (asked != null && !asked.isClosed()) {
        asked.takeMachine(machine);
        return;
      }
      Optional.ofNullable(path).map(File::new).filter(File::isFile).flatMap(machines::openFor)
          .ifPresent(window -> window.attachTo(machine));
    } catch (RuntimeException halfMade) {
      machine.dispose();
      throw halfMade;
    }
  }
}
