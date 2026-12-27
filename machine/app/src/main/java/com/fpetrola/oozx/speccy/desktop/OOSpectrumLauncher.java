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
import com.fpetrola.oozx.games.TheGame;
import javax.swing.SwingUtilities;

import com.fpetrola.oozx.speccy.modules.snapshot.Snapshots;
import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import com.fpetrola.oozx.speccy.modules.timer.Speed;
import com.fpetrola.oozx.speccy.peripherals.EmulatorCore;


import java.io.File;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;
import com.fpetrola.oozx.speccy.modules.machine.Machine;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Function;

import static java.util.concurrent.Executors.newScheduledThreadPool;
import static java.util.concurrent.Executors.newSingleThreadScheduledExecutor;
import static java.util.concurrent.TimeUnit.MILLISECONDS;

public class OOSpectrumLauncher {
  /** A machine for a file, or a bare one for no game, of the model named or the usual; told to like before anything is loaded. */
  @FunctionalInterface
  interface Machines {
    EmulatorCore of(TheGame game, String model, Consumer<Speccy> like);
  }

  private ScheduledExecutorService scheduledExecutorService = newScheduledThreadPool(10);
  /** What is still happening on the machine just started: a tape typing LOAD, or nothing. */
  private StartsAMachineOn.Going going;

  public static void main(String[] args) {
    // Windows and everything in them are built on the event thread, which is where Swing says
    // they belong: building them on this one worked by luck, and a look and feel that checks
    // (Radiance does, and refuses) left the desktop with components that were never finished.
    SwingUtilities.invokeLater(() -> new OOSpectrumLauncher().init(args));
  }

  /** The desk, and on it the files it was started with: a double click on a tape starts this with that tape. */
  private void init(String... toOpen) {
    // Some machines need a ROM this build cannot ship. Nothing is fetched without a yes, and
    // whoever is in front of the machine is the only one who can give it.
    com.fpetrola.oozx.config.RomFiles.askingFirst(RomNotShippedDialog.asking());

    ZXSpectrumDesktopApp[] appHolder = new ZXSpectrumDesktopApp[1];

    // Both ways of building a machine end here, so its core drives it however it was built.
    java.util.function.Function<Speccy, EmulatorCore> known = speccy -> {
      EmulatorCore core = new com.fpetrola.oozx.speccy.peripherals.SpeccyEmulatorCore(speccy);
      speccy.control = core;
      return core;
    };

    Function<String, EmulatorCore> mockCoreState =
        session -> known.apply(createSpeccy2(session));
    ZXSpectrumDesktopApp zxSpectrumDesktopApp = new ZXSpectrumDesktopApp(mockCoreState, new Starting(known));

    appHolder[0] = zxSpectrumDesktopApp;
    inItsWindow(zxSpectrumDesktopApp, toOpen);
  }

  final class Starting implements Machines {
    private final Function<Speccy, EmulatorCore> known;

    Starting(Function<Speccy, EmulatorCore> known) {
      this.known = known;
    }

    @Override
    public EmulatorCore of(TheGame game, String model, Consumer<Speccy> like) {
      // Nothing asked for: a machine at the BASIC prompt, which is what "New Machine" means.
      if (game == null) return known.apply(createBareSpeccy(model));
      File file = game.fileHandedTo(Path::toFile);
      if (!somethingOpens(file)) throw new IllegalStateException("nothing in this build opens ." + kindOf(file) + " files");
      EmulatorCore core = known.apply(createSpeccy(game, model, like));
      core.setFilename(game.fileHandedTo(Path::toString));
      return core;
    }
  }

  private static java.util.function.Consumer<File> arrivingAt(ZXSpectrumDesktopApp desk) {
    return file -> {
      if (somethingOpens(file)) desk.loadInNewEmulator(file.getPath());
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
      java.util.Optional.ofNullable(WhatIsPluggedIn.theOne().aboutGames()).ifPresentOrElse(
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

  /** A machine with nothing loaded, the one asked for or else the usual, sitting at the BASIC prompt at real speed. */
  private Speccy createBareSpeccy(String chosenMachine) {
    Speccy speccy = Speccy.create();
    speccy.speed.emulation = Speed.REAL_TIME;
    speccy.init();
    becomeTheMachineItWants(speccy.machine, Optional.ofNullable(chosenMachine));
    extracted(speccy);
    return speccy;
  }

  public Speccy createSpeccy(String filename) {
    return createSpeccy(filename, null);
  }

  /**
   * A machine for a file, started by whoever knows that kind of file.
   * <p>
   * Which kinds there are is what this build has: a deck and a snapshot reader are jars, and
   * each says which files it starts a machine on and what to do with one. Nothing here knows
   * what a tape is.
   */
  public Speccy createSpeccy(String filename, String chosenMachine) {
    return createSpeccy(Shelf.create().of(filename), chosenMachine, made -> { });
  }

  private Speccy createSpeccy(TheGame game, String chosenMachine, Consumer<Speccy> like) {
    File file = game.fileHandedTo(Path::toFile);
    Speccy speccy = Speccy.create();
    StartsAMachineOn opener = whoStartsOn(file);

    speccy.speed.emulation = Speed.REAL_TIME;
    speccy.init();
    becomeTheMachineItWants(speccy.machine, Optional.ofNullable(chosenMachine)
        .or(() -> Optional.ofNullable(opener).flatMap(starter -> starter.machineFor(game))));
    if (opener == null) nothingHereOpensThat(file);
    like.accept(speccy);
    going = opener == null ? null : opener.start(speccy, game);

    extracted(speccy);

    return speccy;
  }

  /**
   * Says so, rather than coming up at the BASIC prompt as if nothing had been asked for. A
   * build carries the reader for one kind of file and the rest arrive as plugins, so a tape or
   * a snapshot opened without them did exactly that and said nothing at all.
   */
  /** Whether anything in this build knows how to start a machine on that kind of file. */
  public static boolean somethingOpens(File file) {
    return whoStartsOn(file) != null;
  }

  static void nothingHereOpensThat(File file) {
    dev.plugdesk.app.TellsThePerson.thisBuildCannot(
        ("Nothing in this build knows how to open %s, so what came up is a machine at the BASIC "
            + "prompt with nothing loaded into it.\n\nReading that kind of file is what a plugin does.")
            .formatted(file.getName()));
  }

  /** What a file is, as a release says what it opens: the end of its name. */
  public static String kindOf(File file) {
    return file.getName().replaceFirst("^.*\\.", "").toLowerCase();
  }


  /** The first that says it knows that kind of file, or none. */
  private static StartsAMachineOn whoStartsOn(File file) {
    return WhatIsPluggedIn.theOne().whoStartsOn(file);
  }

  /**
   * The machine a tape asks for, asked of the tape first and of its name second.
   * <p>
   * A TZX says so itself: its hardware type block lists the machines it runs on and marks the
   * ones whose features it uses. That is the statement to go by - a game marked as using the
   * 128K's has music there and silence on a 48K, and starting it on the smaller machine is how
   * somebody never hears it. Where several are named, the biggest is taken, except that one it
   * says it uses beats a bigger one it merely runs on.
   * <p>
   * A TAP says nothing - it is blocks and no statement about anything - so for those the only
   * thing left is what the archive called the file. Where an entry offers both releases they are
   * named for it, and loading the 128K one into a 48K machine reaches the end of the tape and
   * answers "out of memory": a 48K BASIC error, and the machine saying exactly what is wrong.
   * The same word the scorer reads when it puts one release ahead of the other, so the two
   * cannot come to different conclusions about which is which.
   */
  /**
   * The machine somebody asked for, or the one the file says it was made for. Whether this build
   * can be that machine at all is a question for whoever is watching, which is why it is asked
   * here and not by the file.
   */
  private void becomeTheMachineItWants(Machine machine, Optional<String> wanted) {
    wanted.flatMap(machine::model).ifPresent(type -> {
      if (!dev.plugdesk.app.Configuration.shared().of(com.fpetrola.oozx.config.RomFiles.class).readyFor(type)) return;
      machine.selectDefault();
      machine.select(type);
    });
  }

  /** A machine from a session kept in the settings, however it was kept. */
  private Speccy createSpeccy2(String session) {
    Speccy speccy = Speccy.create();
    speccy.speed.emulation = Speed.REAL_TIME;
    speccy.init();
    try {
      Snapshots.of(speccy).loadPacked(session);
    } catch (RuntimeException cannot) {
      speccy.end();
      throw cannot;
    }
    speccy.timer.changeSpeed(100);

    extracted(speccy);

    return speccy;
  }

  private void extracted(Speccy speccy) {

    StartsAMachineOn.Going stepping = going;
    going = null;

    speccy.session.looping();
    scheduledExecutorService.schedule(() -> {
      while (speccy.isAlive()) {
        // Stepped from this thread so the keystrokes cannot race the loop that reads them.
        if (stepping != null && !stepping.done()) {
          stepping.step();
          if (stepping.done() && stepping.wrong() != null) {
            System.err.println("Auto load failed: " + stepping.wrong());
          }
        }
        speccy.loop.doOpcodes();
        speccy.scheduler.runDue();
      }
      // On this thread, once the loop is out: nothing is still stepping what is let go of.
      speccy.end();
      speccy.session.outOfTheLoop();
    }, 0, MILLISECONDS);
  }

}
