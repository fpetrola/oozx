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
import com.fpetrola.oozx.speccy.windows.MachineWindow;

import javax.swing.JInternalFrame;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
   * Opens a game, fetched if it has to be, as whoever is in front would: on a machine of its own, or in what plays it.
   *
   * @param whenDone run on the event thread once it is up or the attempt failed, so that whoever
   *                 asked can stop saying it is working on it
   */
  default void open(TheGame game, Runnable whenDone) {
    emulator().open(game, whenDone);
  }

  /**
   * Keeps a recording to come back to. The address alone comes back to an archive rather than to
   * the recording that was being watched, so which file inside it was playing goes too.
   */
  default void keepRecording(String url, String entry, String title) {
  }

  /** Keeps what that machine runs to come back to: its game, or the recording driving it. */
  default void keep(MachineWindow machine) {
    machine.keep();
  }

  /** The game opened on that machine, which may be long after it was opened; empty when the desk knows of none. */
  default java.util.Optional<TheGame> gameOn(MachineWindow machine) {
    return machine.game();
  }

  /** What runs the machines; none where nothing does. */
  default com.fpetrola.oozx.speccy.peripherals.Emulator emulator() {
    return com.fpetrola.oozx.speccy.peripherals.Emulator.NONE;
  }

  /** The machines this build can open a game on, for offering them beside it. */
  default java.util.List<String> machines() {
    return emulator().machines();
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
    emulator().openSaved(entry);
  }

  /** La maquina detras de esa ventana, o null si no es la de una maquina. */
  default com.fpetrola.oozx.speccy.peripherals.EmulatorCore coreOf(java.awt.Component window) {
    return null;
  }

  /** An entry of its menus, for whoever offers one that no plugin brings. */
  default dev.plugdesk.desk.Action offering(String path, javax.swing.KeyStroke key, int place, Runnable doing) {
    return new dev.plugdesk.desk.Action() {
      @Override
      public String path() {
        return path;
      }

      @Override
      public java.util.List<javax.swing.KeyStroke> keys() {
        return java.util.List.of(key);
      }

      @Override
      public int place() {
        return place;
      }

      @Override
      public void run() {
        doing.run();
      }
    };
  }

  /** The same, also a button on the bar, at the place an entry has when it says none. */
  default dev.plugdesk.desk.Action offering(String path, javax.swing.KeyStroke key, javax.swing.Icon button,
      Runnable doing) {
    dev.plugdesk.desk.Action entry = offering(path, key, 100, doing);
    return new dev.plugdesk.desk.Action() {
      @Override
      public String path() {
        return entry.path();
      }

      @Override
      public java.util.List<javax.swing.KeyStroke> keys() {
        return entry.keys();
      }

      @Override
      public javax.swing.Icon icon() {
        return button;
      }

      @Override
      public void run() {
        entry.run();
      }
    };
  }

  /** Pone la ventana en el escritorio, adelante. */
  default void place(javax.swing.JInternalFrame window) {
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

  /** A window of that name, opened as the desk's menu opens it: the one of the desk, or another of equipment; empty where none is. */
  default Optional<JInternalFrame> window(String name) {
    return Optional.empty();
  }

  /** A window with the machine of that file, opened as any file is; none where none came of it. */
  default java.util.Optional<? extends MachineWindow> machineFrom(File file) {
    return emulator().machineFrom(file);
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
      keep(session, window, new File(folder, n + "." + session.extension())).ifPresent(kept::add);
    }
    return kept;
  }

  /**
   * That window written down: where it is, maximised or minimised, and what it is: a machine as that file and
   * any other as the session says. None where the session does not keep it, or could not.
   */
  private Optional<WindowState> keep(Session session, JInternalFrame window, File file) {
    try {
      java.awt.Rectangle place = window.getNormalBounds();
      Optional<String> machine = emulator().writtenMachine(window, file);
      WindowState state = new WindowState(machine.map(path -> "EMULATOR").orElse("WINDOW"), place.x, place.y, place.width, place.height);
      state.setMaximum(window.isMaximum());
      state.setIcon(window.isIcon());
      machine.ifPresentOrElse(state::setFilePath, () -> state.setInside(session.keep(window)));
      return Optional.of(state).filter(kept -> machine.isPresent() || !kept.getInside().isEmpty());
    } catch (Exception | LinkageError cannot) {
      System.err.println("Error guardando la ventana " + window.getTitle() + ": " + cannot);
      return Optional.empty();
    }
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
        window = state.getFilePath() != null
            ? emulator().machineBack(new File(state.getFilePath())).orElseThrow(() -> new IllegalStateException("nothing here runs machines"))
            : session.bringBack(state.getInside()).orElseThrow(() -> new IllegalStateException("nothing here opens it"));
        if (state.getFilePath() == null) place(window);
        if (state.getWidth() > 0) window.setBounds(state.getX(), state.getY(), state.getWidth(), state.getHeight());
        window.setMaximum(state.isMaximum());
        window.setIcon(state.isIcon());
      } catch (Exception | LinkageError cannot) {
        tellItDidNotComeBack(state, cannot);
        Optional.ofNullable(window).ifPresent(JInternalFrame::dispose);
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

  /** The desk itself, for a dialog to be over. */
  default javax.swing.JComponent component() {
    return new javax.swing.JPanel();
  }

  /** Where its windows are, free to be put and ordered. */
  default javax.swing.JDesktopPane area() {
    return new javax.swing.JDesktopPane();
  }

  /** The file a state is saved to, as the person picks it; empty when they give up. */
  default Optional<String> chooseStateToSave() {
    return Optional.empty();
  }

  default Optional<String> chooseStateToLoad() {
    return Optional.empty();
  }

  /** Asks for a recording: the game of it, none if none was picked. */
  default Optional<TheGame> chooseRecording() throws java.io.IOException {
    return Optional.empty();
  }

  /** A button listing what plugins not here would bring of that role; empty when there is nothing. */
  default Optional<javax.swing.JButton> more(Class<?> role, String tooltip) {
    return Optional.empty();
  }

  /** Decides off the event thread, as it may fetch, unpack and ask, and then acts on it on that thread. */
  default <T> void decided(String whenItFails, java.util.concurrent.Callable<T> decide,
                           java.util.function.Consumer<T> then) {
  }

  /** What that work answers; work the person declined cancels the worker doing it. */
  default <T> T unlessDeclined(javax.swing.SwingWorker<?, ?> worker, java.util.concurrent.Callable<T> work) throws Exception {
    try {
      return work.call();
    } catch (java.util.concurrent.CancellationException declined) {
      worker.cancel(false);
      throw declined;
    }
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
