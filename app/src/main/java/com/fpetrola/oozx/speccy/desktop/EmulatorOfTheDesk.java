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

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.plugins.BesideTheGame;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration.SnapshotHistoryEntry;
import com.fpetrola.oozx.speccy.devices.DeskEquipment;
import com.fpetrola.oozx.speccy.devices.Explains;
import com.fpetrola.oozx.speccy.devices.Session;
import com.fpetrola.oozx.speccy.peripherals.Emulator;
import dev.crystal.plugins.api.Offer;
import dev.plugdesk.app.Configuration;
import dev.plugdesk.app.Plugins;
import dev.plugdesk.app.Section;
import dev.plugdesk.desk.Look;
import dev.plugdesk.desk.Offered;
import dev.plugdesk.desk.WhatIsMissing;

import javax.swing.JInternalFrame;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The emulator a desk has, followed as plugins come and go. With none, what asks to play offers to bring one, and does
 * what was asked once it is in.
 */
final class EmulatorOfTheDesk implements DeskEmulator {
  /** What was unplugged for depending on the emulator, to be plugged in again with it. */
  @Section("emulator")
  public static class WentWithIt {
    @JsonProperty
    private List<String> plugins = new ArrayList<>();
    private List<String> pluggedWithIt = List.of();

    private void leaving(String emulator) {
      pluggedWithIt = new ArrayList<>(Plugins.pluggedIn());
      pluggedWithIt.remove(emulator);
    }

    private void rememberWhatWent() {
      if (pluggedWithIt.isEmpty()) return;
      pluggedWithIt.removeAll(Plugins.pluggedIn());
      remember(pluggedWithIt);
      pluggedWithIt = List.of();
    }

    private void remember(List<String> ids) {
      plugins = ids;
      Configuration.shared().save();
    }

    private void plugBackIn() {
      if (plugins.isEmpty()) return;
      List<String> left = plugins;
      remember(List.of());
      left.forEach(Plugins::add);
    }
  }

  private final ZXSpectrumDesktopApp desk;
  private final DeskSession kept;
  private final Runnable menusChanged;
  private final Supplier<Emulator> installed;
  private final Emulator none = new Emulator() {
    @Override
    public void open(TheGame game, Runnable whenDone) {
      whenDone.run();
      offerOne(() -> desk.open(game, () -> { }));
    }

    @Override
    public void openChosen(TheGame chosen) {
      offerOne(() -> desk.emulator().openChosen(chosen));
    }

    @Override
    public void openSaved(SnapshotHistoryEntry entry) {
      offerOne(() -> desk.openSaved(entry));
    }
  };
  private final List<Class<?>> kinds = new ArrayList<>();
  private Emulator current = none;
  private String plugin = "";

  EmulatorOfTheDesk(ZXSpectrumDesktopApp desk, DeskSession kept, Runnable menusChanged, Supplier<Emulator> installed) {
    this.desk = desk;
    this.kept = kept;
    this.menusChanged = menusChanged;
    this.installed = installed;
    Plugins.whenHeld(leaving -> leaving.contains(plugin) ? leaves(leaving) : kept.putMachinesAway());
    Plugins.beforeTakingOut(this::takingOut);
  }

  @Override
  public Emulator current() {
    return current;
  }

  @Override
  public boolean isMissing() {
    return current == none;
  }

  @Override
  public Offered offered(Consumer<Offer> done) {
    return new Offered(kinds, null, done);
  }

  @Override
  public void follow() {
    if (isMissing()) wentWithIt().rememberWhatWent();
    Emulator found = installed.get();
    Emulator now = found == Emulator.NONE ? none : found;
    if (now == current && !kinds.isEmpty()) current.plugged();
    else take(now);
  }

  private void take(Emulator found) {
    current = found;
    plugin = Objects.toString(Plugins.whoBrought(found), "");
    kinds.clear();
    Stream.of(Stream.of(Explains.class, DeskEquipment.class), found.offeredKinds().stream(), Stream.of(Look.class))
        .<Class<?>>flatMap(some -> some).forEach(kinds::add);
    WhatIsMissing.answering(Stream.concat(found.answers().stream(),
        Stream.of(Emulator.class, BesideTheGame.class, Session.class)).toList());
    found.start();
    if (!isMissing()) wentWithIt().plugBackIn();
  }

  private void offerOne(Runnable asked) {
    WhatIsMissing.bringWhatIsNeeded(desk, Emulator.class.getSimpleName(), "Playing takes an emulator, and none is installed.", () -> {
      desk.somethingWasPluggedIn();
      asked.run();
    });
  }

  /** Refused, the removal is left for the next start by whoever asked for it, so it is called off. */
  private Runnable leaves(Set<String> leaving) {
    if (!kept.mayLeave()) return () -> leaving.forEach(Plugins::add);
    takingOut(plugin);
    return kept::again;
  }

  /** What is on the desk from that plugin is closed while its classes still load, and comes back with them. */
  private void takingOut(String going) {
    if (going.equals(plugin)) {
      wentWithIt().leaving(going);
      Emulator leaving = current;
      kept.putAway(windows -> windows.keySet().stream()
          .filter(window -> leaving.coreOf(window).isPresent() || leaving.nameOf(window).isPresent())
          .toList().forEach(JInternalFrame::dispose));
      leaving.closing();
      take(none);
      menusChanged.run();
      return;
    }
    Set<String> theirs = Plugins.found(DeskEquipment.class).stream()
        .filter(kind -> going.equals(Plugins.whoBrought(kind))).map(DeskEquipment::name).collect(Collectors.toSet());
    if (!theirs.isEmpty()) kept.putAway(windows -> windows.keySet().stream()
        .filter(window -> theirs.contains(desk.nameOf(window))).forEach(JInternalFrame::dispose));
  }

  private static WentWithIt wentWithIt() {
    return Configuration.shared().of(WentWithIt.class);
  }
}
