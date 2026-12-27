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

import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration.WindowState;

import javax.swing.JInternalFrame;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What a window that was found can ask of the desk it was opened on.
 * <p>
 * A window knows about one machine - the one it is clipped to - and about nothing else. The two
 * things it cannot do by itself are asking whoever is in front for a file and getting a computer
 * built, both of which belong to whatever put the windows on the screen. This is that, named,
 * so a window can ask for them without being handed the application's own methods.
 * <p>
 * There is one, set by whoever runs the desk. With none - the tests, a headless build - asking
 * for a file gets nothing and asking for a machine does nothing, which is what a window with no
 * desk under it should see.
 * <p>
 * How a desk keeps its windows from one run to the next is here too, so that any desk, the
 * application's or a test's, keeps them and brings them back the same way.
 */
public interface Desk extends dev.plugdesk.desk.Desk {

  Desk NOBODY = new Desk() {
  };

  /** A file from whoever is in front, or null if they did not pick one. */
  default File choose(String what) {
    return null;
  }

  /**
   * Asks whoever is in front which of those parts to open, from any thread, and not at all when there is only one. It
   * serves as the {@code which} of {@link com.fpetrola.oozx.games.Shelf#of(String, java.util.function.Function)} and as
   * the {@code ask} of {@link com.fpetrola.oozx.games.KeptGame#on}; with no desk it picks none, which leaves the shelf
   * to take the best. Cancelled, it throws {@link java.util.concurrent.CancellationException}: nothing is to be opened.
   */
  default String choosePart(String label, List<String> parts) {
    return "";
  }

  /**
   * Builds a computer for this file and clips the window that asked onto it.
   * <p>
   * The window stays where it was put and the machine arrives above it: pressing play on a deck
   * is asking for a computer for THAT deck, not for another one holding the same cassette.
   */
  default void openMachineFor(File file, MachineFrame asking) {
  }

  /**
   * Opens a game, fetched if it has to be, as whoever is in front would: on a machine of its own, or in what plays it.
   *
   * @param whenDone run on the event thread once it is up or the attempt failed, so that whoever
   *                 asked can stop saying it is working on it
   */
  default void open(TheGame game, Runnable whenDone) {
    whenDone.run();
  }

  /**
   * A window for a machine that already exists, clipped to the one that asked.
   * <p>
   * Everything else here starts from a file and gets a machine built; a recording arrives with
   * its own, already loaded to the frame it was saved at, and it only wants a picture.
   *
   * @return the window the machine is shown on, or null where there is no desk to show it
   */
  default EmulatorWindow show(com.fpetrola.oozx.Speccy machine, String title, MachineFrame asking) {
    return null;
  }

  /**
   * Asks for a recording and puts it into the window that asked, or into a free one when none
   * did. Choosing it, fetching it and unpacking the archive it came in are the desk's work: what
   * arrives here is one file that can be played.
   */
  default void openRecording(MachineFrame asking) {
  }

  /**
   * Keeps a recording to come back to. The address alone comes back to an archive rather than to
   * the recording that was being watched, so which file inside it was playing goes too.
   */
  default void keepRecording(String url, String entry, String title) {
  }

  /** Keeps what that machine runs to come back to: its game, or the recording driving it. */
  default void keep(EmulatorWindow machine) {
  }

  /** The game opened on that machine, which may be long after it was opened; empty when the desk knows of none. */
  default java.util.Optional<TheGame> gameOn(EmulatorWindow machine) {
    return java.util.Optional.empty();
  }

  /** The machines this build can open a game on, for offering them beside it. */
  default java.util.List<String> machines() {
    return java.util.List.of();
  }

  /** Lo que el escritorio recuerda entre corridas: favoritos, historial, estados guardados; sin escritorio, nada todavia. */
  default com.fpetrola.oozx.speccy.config.OOZxConfiguration configuration() {
    return new com.fpetrola.oozx.speccy.config.OOZxConfiguration();
  }

  /** Abre lo que haya en ese camino como se abre desde el menu: una maquina, una grabacion, un zip. */
  default void open(String path) {
  }

  /** A kept entry of the history: its game, or the machine saved with it when its file is gone. */
  default void openSaved(com.fpetrola.oozx.speccy.config.OOZxConfiguration.SnapshotHistoryEntry entry) {
  }

  /** La maquina detras de esa ventana, o null si no es la de una maquina. */
  default com.fpetrola.oozx.speccy.peripherals.EmulatorCore coreOf(java.awt.Component window) {
    return null;
  }

  /** Pone la ventana en el escritorio, adelante. */
  default void place(javax.swing.JInternalFrame window) {
  }

  /** The equipment clipped onto that machine's window, each with the name of the kind it is. */
  default java.util.Map<MachineFrame, String> equipmentOn(EmulatorWindow machine) {
    return java.util.Map.of();
  }

  /** A new window of the equipment offered under that name, on the desk and clipped onto nothing; null where none is. */
  default MachineFrame equipment(String name) {
    return null;
  }

  @Override
  default String nameOf(javax.swing.JComponent window) {
    return null;
  }

  @Override
  default void show(dev.plugdesk.desk.Window window) {
  }

  @Override
  default void say(String text) {
  }

  @Override
  default void changed() {
  }

  /** A window of that name, opened as the desk's menu opens it: the one of the desk, or another of equipment; null where none is. */
  default JInternalFrame window(String name) {
    return null;
  }

  /** A window with the machine of that file, opened as any file is; null where none came of it. */
  default EmulatorWindow machineFrom(File file) {
    return null;
  }

  /**
   * Those windows, from the back to the front, written down so that opening them again in that order
   * leaves them stacked as they were: each machine as a new file of that folder, and any other window the
   * session knows.
   */
  default List<WindowState> keep(Session session, List<JInternalFrame> windows, File folder) {
    List<WindowState> kept = new ArrayList<>();
    int n = 0;
    for (JInternalFrame window : windows) {
      while (new File(folder, n + "." + session.extension()).exists()) n++;
      WindowState state = keep(session, window, folder, n);
      if (state != null) kept.add(state);
    }
    return kept;
  }

  /**
   * That window written down: where it is, maximised or minimised, and what it is: a machine as file n
   * of that folder, written by the session, and any other as the session says. Null where the session
   * does not keep it, or could not.
   */
  default WindowState keep(Session session, JInternalFrame window, File folder, int n) {
    try {
      java.awt.Rectangle place = window.getNormalBounds();
      WindowState state = new WindowState(window instanceof EmulatorWindow ? "EMULATOR" : "WINDOW", place.x, place.y, place.width, place.height);
      state.setMaximum(window.isMaximum());
      state.setIcon(window.isIcon());
      if (window instanceof EmulatorWindow machine) {
        state.setFilePath(writtenIn(new File(folder, n + "." + session.extension()), session, machine, window));
        return state;
      }
      state.setInside(session.keep(window));
      return state.getInside().isEmpty() ? null : state;
    } catch (Exception | LinkageError cannot) {
      System.err.println("Error guardando la ventana " + window.getTitle() + ": " + cannot);
      return null;
    }
  }

  /** The file that machine is in now: that one, or the one it was last in when it cannot be written, if it ever was. */
  private static String writtenIn(File file, Session session, EmulatorWindow machine, JInternalFrame window) throws Exception {
    try {
      byte[] bytes = session.write(machine);
      file.getParentFile().mkdirs();
      java.nio.file.Files.write(file.toPath(), bytes);
      window.putClientProperty("written in", file.getPath());
    } catch (Exception | LinkageError cannot) {
      if (window.getClientProperty("written in") == null) throw cannot;
      System.err.println("Error guardando la ventana " + window.getTitle() + ", que queda como estaba: " + cannot);
    }
    return window.getClientProperty("written in").toString();
  }

  /**
   * Each window kept, in that order, where it was: a machine from its file as any file opens, any other as the session
   * brings it back. Those that could not come back are returned, but not a machine whose file is gone.
   */
  default List<WindowState> bringBack(Session session, List<WindowState> kept) {
    List<WindowState> notBack = new ArrayList<>();
    for (WindowState state : kept.stream().filter(Desk::isStillThere).toList()) {
      JInternalFrame window = null;
      try {
        if ("EMULATOR".equals(state.getType())) {
          File file = new File(state.getFilePath());
          EmulatorWindow machine = machineFrom(file);
          window = machine.frame().orElseThrow();
          session.bringBack(java.nio.file.Files.readAllBytes(file.toPath()), machine);
          window.putClientProperty("written in", file.getPath());
        } else {
          window = Objects.requireNonNull(session.bringBack(state.getInside()), "nothing here opens it");
          place(window);
        }
        if (state.getWidth() > 0) window.setBounds(state.getX(), state.getY(), state.getWidth(), state.getHeight());
        window.setMaximum(state.isMaximum());
        window.setIcon(state.isIcon());
      } catch (Exception | LinkageError cannot) {
        tellItDidNotComeBack(state, cannot);
        if (window != null) window.dispose();
        notBack.add(state);
      }
    }
    return notBack;
  }

  private static boolean isStillThere(WindowState state) {
    return state.getInside() != null || state.getFilePath() != null && new File(state.getFilePath()).isFile();
  }

  private void tellItDidNotComeBack(WindowState state, Throwable cannot) {
    System.err.println("Error restaurando " + (state.getFilePath() != null ? state.getFilePath() : state.getInside()) + ": " + cannot);
    if (state.getFilePath() != null) sayItDidNotComeBack(state,
        "A machine that was open did not come back, and is kept until it can: " + dev.plugdesk.desk.Widgets.reason(cannot));
  }

  /** A desk with somebody in front may offer, with that notice, to forget the machine. */
  default void sayItDidNotComeBack(WindowState machine, String notice) {
    dev.plugdesk.app.TellsThePerson.thisBuildCannot(notice);
  }

  /** Whether what was changed may be lost: asked once, naming it, and not at all when nothing was. */
  default boolean discards(java.awt.Component over, java.util.Collection<String> changed) {
    if (changed.isEmpty()) return true;
    Object[] choices = {"Discard", "Cancel"};
    return javax.swing.JOptionPane.showOptionDialog(over, "What was written and not saved will be lost:\n" + String.join("\n", changed),
        "Unsaved changes", javax.swing.JOptionPane.DEFAULT_OPTION, javax.swing.JOptionPane.WARNING_MESSAGE, null,
        choices, choices[1]) == 0;
  }

  /** Un ajuste de pantalla que quedo elegido, para las maquinas que se abran despues. */
  default void rememberScreen(String setting, String value) {
  }

  static Desk theOne() {
    return Where.desk;
  }

  static void isRunBy(Desk desk) {
    Where.desk = desk == null ? NOBODY : desk;
  }

  /** An interface cannot hold a field, and the one there is has to live somewhere. */
  final class Where {
    private static Desk desk = NOBODY;

    private Where() {
    }
  }
}
