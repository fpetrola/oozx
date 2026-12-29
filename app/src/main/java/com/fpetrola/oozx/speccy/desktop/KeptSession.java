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

import com.fpetrola.oozx.speccy.config.OOZxConfiguration.WindowState;
import com.fpetrola.oozx.speccy.devices.Session;
import dev.plugdesk.app.Configuration;
import dev.plugdesk.app.Plugins;
import dev.plugdesk.app.TellsThePerson;
import dev.plugdesk.desk.Widgets;

import javax.swing.JInternalFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.SecondaryLoop;
import java.awt.Toolkit;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The windows of a desk from one start to the next. Each one kept is always either open or waiting, and only what the
 * configuration written no longer names is deleted. A machine's file is known by its name in the folder of this home.
 */
class KeptSession implements DeskSession {
  private final ZXSpectrumDesktopApp desk;
  /** The windows kept that are not open: they come back when something is plugged in, or are kept again as they were. */
  private List<WindowState> waiting = new ArrayList<>();
  private final Set<WindowState> asked = new HashSet<>();
  private final Map<String, List<WindowState>> toTell = new HashMap<>();
  /** False until they first came back, and while they do: what was written stays as it was. */
  private boolean settled;

  KeptSession(ZXSpectrumDesktopApp desk) {
    this.desk = desk;
  }

  @Override
  public void comeBack() {
    List<WindowState> kept = desk.configuration().getOpenWindows();
    kept.stream().filter(state -> new File(folder(), nameIn(state)).isFile())
        .forEach(state -> state.setFilePath(new File(folder(), nameIn(state)).getPath()));
    bringBack(kept);
  }

  @Override
  public void again() {
    if (settled) bringBack(waiting);
  }

  private void bringBack(List<WindowState> kept) {
    settled = false;
    waiting = new ArrayList<>(kept);
    try {
      kept.forEach(this::bringBack);
    } finally {
      settled = true;
    }
  }

  private void bringBack(WindowState state) {
    try {
      if (desk.bringBack(session(), List.of(state)).isEmpty()) waiting.remove(state);
    } catch (RuntimeException | Error failed) {
      TellsThePerson.thisBuildCannot("Something that was open did not come back, and is kept until it can: " + Widgets.reason(failed));
    }
  }

  @Override
  public void offerToForget(String notice, WindowState machine) {
    if (asked.add(machine)) toTell.computeIfAbsent(notice, this::askLater).add(machine);
  }

  /** One question for all that failed alike, asked once they have all been tried. */
  private List<WindowState> askLater(String notice) {
    List<WindowState> machines = new ArrayList<>();
    TellsThePerson.that(notice);
    SwingUtilities.invokeLater(() -> {
      toTell.remove(notice);
      String[] choices = {"OK", machines.size() > 1 ? "Forget all " + machines.size() : "Forget it"};
      if (JOptionPane.showOptionDialog(desk, notice, "This build cannot do that", JOptionPane.DEFAULT_OPTION,
          JOptionPane.WARNING_MESSAGE, null, choices, choices[0]) != 1) return;
      machines.stream().filter(waiting::remove).forEach(machine -> new File(machine.getFilePath()).delete());
      write();
    });
    return machines;
  }

  @Override
  public void write() {
    if (!settled) return;
    List<WindowState> now = new ArrayList<>(waiting);
    now.addAll(desk.keep(session(), desk.backToFront(), folder()));
    desk.configuration().setOpenWindows(now);
    Configuration.shared().save();
    List<String> named = now.stream().map(KeptSession::nameIn).toList();
    String ours = "\\d+\\." + session().extension();
    File[] gone = folder().listFiles(file -> file.getName().matches(ours) && !named.contains(file.getName()));
    if (gone != null) List.of(gone).forEach(File::delete);
  }

  /**
   * Guarda cada maquina abierta y la cierra; lo devuelto las vuelve a abrir desde ahi. Una maquina
   * retiene los plugins con que se armo, y esto es lo que la deja rearmarse sin uno. La que nadie
   * puede guardar queda como esta.
   */
  @Override
  public Runnable putMachinesAway() {
    List<String> before = desk.configuration().getOpenWindows().stream().map(KeptSession::nameIn).toList();
    putAway(windows -> windows.forEach((window, states) -> {
      if (states.stream().anyMatch(state -> state.getFilePath() != null && !before.contains(nameIn(state)))) window.dispose();
    }));
    return this::again;
  }

  @Override
  public void putAway(Consumer<Map<JInternalFrame, List<WindowState>>> closing) {
    boolean was = settled;
    Map<JInternalFrame, List<WindowState>> written = new LinkedHashMap<>();
    desk.backToFront().forEach(window -> written.put(window, desk.keep(session(), List.of(window), folder())));
    closing.accept(written);
    written.forEach((window, states) -> {
      if (window.isClosed()) waiting.addAll(states);
    });
    write();
    settled = false;
    attendWhatTheyLeftPending();
    settled = was;
  }

  /**
   * Lo que las maquinas dejaron encolado para este hilo las nombra: se atiende antes de volver,
   * sin salir del evento que pregunto, como hace un dialogo modal.
   */
  private void attendWhatTheyLeftPending() {
    if (!SwingUtilities.isEventDispatchThread()) return;
    SecondaryLoop pending = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
    SwingUtilities.invokeLater(pending::exit);
    pending.enter();
  }

  @Override
  public boolean mayLeave() {
    return desk.discards(desk, desk.emulator().lostOnLeaving(desk.backToFront()));
  }

  private Session session() {
    return Plugins.found(Session.class).stream().findFirst().orElse(Session.WITHOUT_MACHINES);
  }

  private static File folder() {
    return new File(Configuration.home(), "session");
  }

  /** The name of its file, and of none for a window that has no file. */
  private static String nameIn(WindowState state) {
    return new File(String.valueOf(state.getFilePath())).getName();
  }
}
