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

import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration;
import com.fpetrola.oozx.speccy.windows.MachineWindow;
import dev.crystal.plugins.api.RoleInterface;
import dev.plugdesk.desk.Action;
import dev.plugdesk.desk.Offered;

import javax.swing.JComponent;
import javax.swing.JInternalFrame;
import java.awt.Component;
import java.io.File;
import java.util.List;
import java.util.Optional;

/**
 * Whatever runs machines, as the desk has it: with none, there is nothing. It asks the desk through
 * {@link com.fpetrola.oozx.speccy.devices.Desk#theOne()} and nothing else.
 */
@RoleInterface
public interface Emulator {
  Emulator NONE = new Emulator() {
  };

  default void start() {
  }

  /** There is somebody in front, to be asked before anything is fetched. */
  default void asksThePerson() {
  }

  /** The kinds of thing it brings that the desk offers, those of plugins not here included. */
  default List<Class<?>> offeredKinds() {
    return List.of();
  }

  /** The roles of its own that a plugin may be brought to answer. */
  default List<Class<?>> answers() {
    return List.of();
  }

  /**
   * The machines this build can open a game on: a written-down list stood here before, and a machine that arrives in
   * a jar is not on any list written down.
   */
  default List<String> machines() {
    return List.of();
  }

  default List<Action> menus(Offered offered) {
    return List.of();
  }

  /** What a new machine starts with, to be configured with no machine open. */
  default EmulatorCore defaults(OOZxConfiguration config) {
    return new MockEmulatorCore(null);
  }

  default boolean starts(File file) {
    return false;
  }

  default void open(TheGame game, Runnable whenDone) {
    whenDone.run();
  }

  /** A game picked by hand: played by whoever plays its kind of file, and if nobody does, opened on a machine. */
  default void openChosen(TheGame chosen) {
  }

  default void openSaved(OOZxConfiguration.SnapshotHistoryEntry entry) {
  }

  default Optional<? extends JInternalFrame> reopen(OOZxConfiguration.WindowState kept) {
    return Optional.empty();
  }

  default Optional<? extends MachineWindow> machineFrom(File file) {
    return Optional.empty();
  }

  default Optional<String> writtenMachine(JInternalFrame window, File file) {
    return Optional.empty();
  }

  default Optional<JInternalFrame> machineBack(File file) throws Exception {
    return Optional.empty();
  }

  /** The machine whatever is in front of the desk stands for, which tools and keys go to. */
  default Optional<? extends MachineWindow> machineBeingUsed() {
    return Optional.empty();
  }

  default Optional<? extends EmulatorCore> coreOf(Component window) {
    return Optional.empty();
  }

  /** Another window of the equipment offered under that name. */
  default Optional<? extends JInternalFrame> window(String name) {
    return Optional.empty();
  }

  default Optional<String> nameOf(JComponent window) {
    return Optional.empty();
  }

  /** What would be lost of the machines in those windows were the desk left. */
  default List<String> lostOnLeaving(List<JInternalFrame> windows) {
    return List.of();
  }

  default void screenChanged(String setting, String value) {
  }

  default void plugged() {
  }

  /** What that extension offers, done on the machine in front. */
  default void use(String extension) {
  }

  /** The desk is closing, its session already written. */
  default void closing() {
  }
}
