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
import com.fpetrola.oozx.speccy.config.OOZxConfiguration;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration.WindowState;
import com.fpetrola.oozx.speccy.devices.*;
import com.fpetrola.oozx.speccy.peripherals.*;
import dev.plugdesk.app.Plugins;
import dev.plugdesk.app.TellsThePerson;
import dev.plugdesk.desk.Action;
import dev.plugdesk.desk.Offered;

import javax.swing.*;
import javax.swing.Timer;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import java.awt.*;
import com.fpetrola.oozx.speccy.media.Download;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

import static dev.plugdesk.desk.Widgets.loadIcon;

/** The machines on the desk: the set of them. */
public class MachinesOnTheDesk implements Opening.Host {
  /** A machine for a file, or a bare one for no game, of the model named or the usual; told to like before anything is loaded. */
  @FunctionalInterface
  interface MachineMaker {
    MachineCore of(TheGame game, String model, Consumer<Speccy> like);

    /** A machine from a session kept in the settings, however it was kept. */
    default Optional<MachineCore> restored(String session) {
      return Optional.empty();
    }
  }

  private final MachineMaker starting = new Starting();
  private final List<EmulatorInternalFrame> machines = new ArrayList<>();
  private final EquipmentOnTheDesk equipment = new EquipmentOnTheDesk(this);
  private Desk desk = Desk.NOBODY;
  /** From a machine built and never switched on; asked again once a plugin comes or goes. */
  private List<com.fpetrola.oozx.speccy.machine.Spectrum> models = List.of();
  private int emulatorCount = 0;

  /** The desk is taken here, once, so that what was still coming for one desk never lands on a later one. */
  @Override
  public void start() {
    desk = Desk.theOne();
    desk.area().setTransferHandler(new DropOverlay.OnTheDesk(desk.component()));
    new Timer(1000, equipment).start();
  }

  /** A ROM this build cannot ship is fetched only with a yes from whoever is in front. */
  @Override
  public void asksThePerson() {
    com.fpetrola.oozx.config.RomFiles.askingFirst(RomNotShippedDialog.asking());
  }

  @Override
  public List<Class<?>> offeredKinds() {
    return List.of(Equipment.class, com.fpetrola.oozx.speccy.machine.Spectrum.class);
  }

  @Override
  public List<Class<?>> answers() {
    return List.of(com.fpetrola.oozx.speccy.machine.StartsAMachineOn.class,
        com.fpetrola.oozx.speccy.modules.snapshot.SnapshotFormat.class, Equipment.class, com.fpetrola.oozx.Extension.class);
  }

  @Override
  public Desk onDesk() {
    return desk;
  }

  @Override
  public MachineMaker building() {
    return starting;
  }

  @Override
  public Opening.Clipping equipment() {
    return equipment;
  }

  private List<com.fpetrola.oozx.speccy.machine.Spectrum> models() {
    if (models.isEmpty()) models = Speccy.create().machine.getMachineTypes();
    return models;
  }

  @Override
  public List<String> machines() {
    return models().stream().map(com.fpetrola.oozx.speccy.machine.Spectrum::getName).toList();
  }

  @Override
  public EmulatorCore defaults(OOZxConfiguration config) {
    return new DefaultsCore(config);
  }

  @Override
  public List<Action> menus(Offered offered) {
    List<Action> offers = new ArrayList<>(List.of(
        desk.offering("File/Save State...", KeyStroke.getKeyStroke("ctrl S"), 300, this::saveState),
        desk.offering("File/Load State...", KeyStroke.getKeyStroke("ctrl L"), 301, this::loadState)));
    if (!machines().isEmpty()) offers.add(desk.offering("Emulator/New Machine", KeyStroke.getKeyStroke("ctrl N"),
        loadIcon("Sinclair_ZX_Spectrum-02b.svg"), this::createBare));
    offers.addAll(equipment.menus(offered));
    models().stream().map(model -> offered.here(model, model.getName(),
        () -> createNewEmulator(building().of(null, model.getName(), null)))).forEach(offers::add);
    offers.addAll(WhatIsPluggedIn.theOne().keys(desk, this::machineBeingUsed));
    return offers;
  }

  @Override
  public void use(String extension) {
    WhatIsPluggedIn.theOne().use(extension, this::machineBeingUsed);
  }

  @Override
  public void open(TheGame game, Runnable whenDone) {
    new Opening(() -> this, game, Optional.empty(), whenDone).execute();
  }

  @Override
  public void openChosen(TheGame chosen) {
    if (!equipment.playedByAPlayer(chosen)) open(chosen, () -> { });
  }

  @Override
  public boolean starts(File file) {
    return WhatIsPluggedIn.theOne().whoStartsOn(file).isPresent();
  }

  @Override
  public void openSaved(OOZxConfiguration.SnapshotHistoryEntry entry) {
    String file = entry.getFilePath();
    TheGame game = entry.on(Shelf.create(), parts -> desk.choosePart(entry.getGameName(), parts));
    if (file == null || file.isEmpty()) createBare();
    else openFrom(entry, game);
  }

  private void openFrom(OOZxConfiguration.SnapshotHistoryEntry entry, TheGame game) {
    if (Download.of(entry.getFilePath()).onThisDisk().filter(Files::notExists).isPresent()) openGone(entry, game);
    else new Opening(() -> this, game, Optional.ofNullable(entry.getGameName()), () -> { }).execute();
  }

  /** A state of an entry is from before the history kept none: it serves only for a file gone from this disk. */
  private void openGone(OOZxConfiguration.SnapshotHistoryEntry entry, TheGame game) {
    String state = desk.configuration().getSnapshot(entry.getInitialStateId());
    if (state != null && restoredOnto(state, entry, game)) return;
    JOptionPane.showMessageDialog(desk.component(), "Could not load \""
        + Objects.requireNonNullElse(entry.getGameName(), entry.getFilePath())
        + "\".\n\n" + entry.getFilePath() + " is no longer there.", "Load failed", JOptionPane.ERROR_MESSAGE);
  }

  private boolean restoredOnto(String state, OOZxConfiguration.SnapshotHistoryEntry entry, TheGame game) {
    try {
      return building().restored(state).map(core -> createNewEmulator(core, entry.getFilePath())
          .runs(game, Optional.ofNullable(entry.getGameName()), Optional.empty())).isPresent();
    } catch (Exception ex) {
      System.err.println("Error restaurando snapshot guardado: " + ex.getMessage());
      return false;
    }
  }

  /** A machine for no game, at the BASIC prompt. */
  private EmulatorInternalFrame createBare() {
    return createNewEmulator(building().of(null, null, null));
  }

  @Override
  public void started(MachineCore core, TheGame game, Optional<String> called, Optional<TheGame.InTheCatalogue> who) {
    String title = createNewEmulator(core, game.origin()).runs(game, called, who);
    SwingUtilities.invokeLater(() -> desk.configuration().played(game, title));
  }

  @Override
  public Optional<EmulatorInternalFrame> machine(Component window) {
    return machines.stream().filter(machine -> machine == window).findFirst();
  }

  @Override
  public Optional<? extends JInternalFrame> window(String name) {
    return equipment.window(name);
  }

  @Override
  public Optional<String> nameOf(JComponent window) {
    return equipment.nameOf(window);
  }

  @Override
  public Optional<? extends EmulatorCore> coreOf(Component window) {
    return machine(window).flatMap(WindowOfAMachine::core);
  }

  @Override
  public Optional<EmulatorInternalFrame> made(Runnable making) {
    List<EmulatorInternalFrame> before = List.copyOf(machines);
    making.run();
    return machines.stream().filter(one -> !before.contains(one)).findFirst();
  }

  @Override
  public void plugged() {
    // A plugin can bring a machine: the list learnt before it came is asked again when next wanted.
    models = List.of();
    machines.forEach(WindowOfAMachine::refillTools);
  }

  @Override
  public void closing() {
    machines.forEach(WhatIsPluggedIn.theOne()::closed);
  }

  @Override
  public void screenChanged(String setting, String value) {
    machines.forEach(machine -> machine.core().flatMap(EmulatorCore::screen)
        .ifPresent(screen -> screen.apply(Map.of(setting, value))));
  }

  /** The machines from the one in front to the one at the back; an iconified one counts as the furthest back. */
  private List<EmulatorInternalFrame> machinesFrontToBack() {
    JDesktopPane desktop = desk.area();
    return machines.stream().sorted(Comparator.comparingInt(
        (EmulatorInternalFrame machine) -> machine.isIcon() ? Integer.MAX_VALUE : desktop.getIndexOf(machine))).toList();
  }

  /**
   * The machine whatever is in front stands for: itself, the machine it is clipped onto, or with
   * neither the machine nearest the front. Tools, keys and equipment all ask this one question.
   */
  @Override
  public Optional<EmulatorInternalFrame> machineBeingUsed() {
    JInternalFrame used = desk.area().getSelectedFrame();
    List<EmulatorInternalFrame> frontToBack = machinesFrontToBack();
    return frontToBack.stream()
        .filter(machine -> (machine == used || equipment.equipmentOn(machine).containsKey(used)) && !machine.isClosed())
        .findFirst().or(() -> frontToBack.stream().filter(JInternalFrame::isVisible).findFirst());
  }

  /** A machine's window joins the machines on the desk, and leaves them when closed. */
  private void onTheDesk(EmulatorInternalFrame frame) {
    machines.add(frame);
    if (Plugins.found(MachineSession.class).isEmpty()) TellsThePerson.thisBuildCannot(
        "Nothing installed keeps machines when the desk closes, nor what is plugged into them.", Session.ASKED_AS);
    frame.addInternalFrameListener(new InternalFrameAdapter() {
      @Override
      public void internalFrameClosed(InternalFrameEvent e) {
        machines.remove(frame);
        frame.removeInternalFrameListener(this);
      }
    });
  }

  @Override
  public EmulatorInternalFrame createNewEmulator(MachineCore core, String filePath) {
    boolean unnamed = core.getFilename() == null || core.getFilename().isEmpty();
    if (unnamed && filePath != null && !filePath.isEmpty()) core.setFilename(filePath);
    if (desk.configuration().isTurboByDefault()) core.setGeneralOption("turbo", true);
    EmulatorInternalFrame frame = new EmulatorInternalFrame(core, (emulatorCount * 30) % 400, (emulatorCount * 30) % 300, this,
        filePath);
    onTheDesk(frame);
    // So that clicking the picture still raises its window.
    core.getPanel().setFocusable(true);

    desk.area().add(frame);
    frame.pack();
    frame.setVisible(true);
    emulatorCount++;
    // Here, where every machine passes, rather than at each of the places one gets built.
    equipment.joined(frame, core.getFilename());
    return frame;
  }

  private void saveState() {
    machineBeingUsed().ifPresentOrElse(machine -> desk.chooseStateToSave().ifPresent(path -> save(machine, path)),
        () -> JOptionPane.showMessageDialog(desk.component(), "No hay emulador activo para guardar estado.",
            "Save State", JOptionPane.WARNING_MESSAGE));
  }

  private void loadState() {
    desk.chooseStateToLoad().ifPresent(path -> load(machineBeingUsed().orElseGet(this::createBare), path));
  }

  private void save(WindowOfAMachine machine, String path) {
    desk.decided("Could not save " + path + ".", () -> {
      machine.core().orElseThrow().saveState(path);
      return path;
    }, saved -> { });
  }

  private void load(EmulatorInternalFrame machine, String path) {
    try {
      machine.setSelected(true);
    } catch (java.beans.PropertyVetoException refused) {
      System.err.println("Loaded without coming to the front: " + refused.getMessage());
    }
    machine.core().orElseThrow().loadState(path);
  }

  /** A machine kept in the configuration itself, as they were before sessions were files. */
  @Override
  public Optional<? extends JInternalFrame> reopen(WindowState kept) {
    return Optional.ofNullable(desk.configuration().getSnapshot(kept.getSnapshotId())).filter(state -> !state.isEmpty())
        .flatMap(building()::restored).map(core -> createNewEmulator(core, kept.getFilePath()));
  }

  /** El archivo no es de donde salio la maquina: eso lo dice la sesion. */
  @Override
  public Optional<EmulatorInternalFrame> machineFrom(File file) {
    MachineCore core = building().of(Shelf.create().of(file.getPath()), null, made -> { });
    core.setFilename(null);
    return Optional.of(createNewEmulator(core));
  }

  @Override
  public Optional<String> writtenMachine(JInternalFrame window, File file) {
    return machine(window).flatMap(machine -> machine.writtenTo(file));
  }

  @Override
  public Optional<JInternalFrame> machineBack(File file) throws Exception {
    EmulatorInternalFrame machine = machineFrom(file).orElseThrow();
    machine.broughtBack(file);
    return Optional.of(machine);
  }

  @Override
  public List<String> lostOnLeaving(List<JInternalFrame> windows) {
    return windows.stream().flatMap(window -> machine(window).stream())
        .flatMap(machine -> machine.core().map(MachineCore::machine).stream())
        .flatMap(speccy -> MachineSession.installed().loses(speccy).stream()).toList();
  }
}
