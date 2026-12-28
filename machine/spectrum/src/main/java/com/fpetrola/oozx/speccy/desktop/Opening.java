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
import com.fpetrola.oozx.speccy.devices.Desk;
import com.fpetrola.oozx.speccy.devices.MachineDesk;
import com.fpetrola.oozx.speccy.devices.MachineFrame;
import com.fpetrola.oozx.speccy.peripherals.Emulator;
import com.fpetrola.oozx.speccy.media.Download;
import com.fpetrola.oozx.speccy.media.DownloadAndUnzip;
import com.fpetrola.oozx.speccy.peripherals.MachineCore;
import dev.plugdesk.app.Releases;
import dev.plugdesk.desk.WhatIsMissing;
import dev.plugdesk.desk.Widgets;

import javax.swing.JInternalFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/** One game on its way to a machine: which it is, where it goes, and what to do about what is missing for it. */
class Opening extends SwingWorker<Runnable, Void> {
  /** The machines of a desk, as what puts one on it has them. */
  interface Host extends Emulator {
    Desk onDesk();

    MachinesOnTheDesk.MachineMaker building();

    Clipping equipment();

    @Override
    Optional<EmulatorInternalFrame> machineBeingUsed();

    Optional<EmulatorInternalFrame> machine(Component window);

    /** Runs the making and answers the machine it put on the desk, if it did. */
    Optional<EmulatorInternalFrame> made(Runnable making);

    void started(MachineCore core, TheGame game, Optional<String> called, Optional<TheGame.InTheCatalogue> who);

    EmulatorInternalFrame createNewEmulator(MachineCore core, String filePath);

    default EmulatorInternalFrame createNewEmulator(MachineCore core) {
      return createNewEmulator(core, null);
    }

    /** The window that plays that file, opened and given it; none where no kind of equipment does. */
    default Optional<MachineFrame> openFor(File file) {
      return equipment().openFor(file);
    }
  }

  /** The equipment of a desk, clipped onto its machines. */
  interface Clipping extends MachineDesk, Emulator {
    boolean playedByAPlayer(TheGame game);

    Optional<MachineFrame> openFor(File file);

    /** A window of its equipment, asked for under its name as any of the desk's is. */
    @Override
    default Optional<? extends JInternalFrame> window(String name) {
      return another(name);
    }

    /** That window is the one of its kind to be reused from now on. */
    void reuseFirst(MachineFrame window);

    /** A machine arrived, built on that file: it gets the window that asked for one, or the one its file opens. */
    void joined(EmulatorInternalFrame machine, String path);
  }

  private final Place place;
  private final TheGame game;
  private final Optional<String> called;
  private final Runnable whenDone;
  private final WhatIsPluggedIn has = WhatIsPluggedIn.theOne();
  private final Place.Waiting loading;
  private boolean brought;
  private Runnable discard = () -> { };

  Opening(Place place, TheGame game, Optional<String> called, Runnable whenDone) {
    this.place = place;
    this.game = game;
    this.called = called;
    this.whenDone = whenDone;
    this.loading = place.waiting();
    loading.tell(title(), game.isHere() ? LoadingCard.Stage.LOADING : LoadingCard.Stage.DOWNLOADING);
    game.inTheCatalogue().ifPresent(this::picture);
  }

  private Optional<String> titled() {
    return called.or(() -> game.inTheCatalogue().map(TheGame.InTheCatalogue::title));
  }

  private String title() {
    return titled().orElseGet(() -> Download.of(game.origin()).nameInside().replaceFirst("\\.[^.]*$", ""));
  }

  private void picture(TheGame.InTheCatalogue who) {
    loading.fetch(() -> Optional.ofNullable(has.aboutGames()).flatMap(knows -> knows.screenOf(who)));
  }

  /** The one way to a machine. */
  @Override
  protected Runnable doInBackground() throws Exception {
    return place.machines().onDesk().unlessDeclined(this, this::decide);
  }

  @Override
  protected void done() {
    loading.leave();
    if (place.givenUp()) {
      discard.run();
      whenDone.run();
      return;
    }
    try {
      (isCancelled() ? whenDone : get()).run();
    } catch (Exception e) {
      failed(e);
    }
  }

  private void failed(Exception e) {
    String said = titled().map(title -> "\"" + title + "\"").orElseGet(game::origin);
    JOptionPane.showMessageDialog(place.machines().onDesk().component(),
        "Could not load " + said + ".\n\n" + Widgets.reason(e), "Load failed",
        JOptionPane.ERROR_MESSAGE);
    whenDone.run();
  }

  /** What is to be done with it, on the event thread: hand it to its player, start a machine or ask for what is missing. */
  private Runnable decide() {
    File file = game.fileHandedTo(Path::toFile).getAbsoluteFile();
    File first = game.offeredTo(step -> Optional.of(step.toFile())
        .filter(one -> has.whoStartsOn(one).isPresent() || has.opening(one).isPresent())).orElse(file);
    if (first.isFile() && has.whoStartsOn(first).isEmpty())
      return has.opening(first).<Runnable>map(kind -> () -> played(first)).orElseGet(() -> nothingOpens(file));
    loading.tell(title(), LoadingCard.Stage.STARTING);
    return beside(file).orElseGet(() -> onAMachine());
  }

  private void played(File first) {
    place.taken(() -> {
      if (!place.machines().equipment().playedByAPlayer(game))
        throw new IllegalStateException("The window that opens " + first.getName() + " does not play it.");
    });
    whenDone.run();
  }

  private Runnable onAMachine() {
    Optional<TheGame.InTheCatalogue> who = game.inTheCatalogue()
        .or(() -> Optional.ofNullable(has.aboutGames()).flatMap(knows -> knows.gameIn(game)));
    if (game.inTheCatalogue().isEmpty()) who.ifPresent(found -> {
      loading.tell(called.orElseGet(found::title), LoadingCard.Stage.STARTING);
      picture(found);
    });
    MachineCore core = game.machine().or(() -> who.flatMap(TheGame.InTheCatalogue::machine))
        .map(model -> place.machines().building().of(game, model, place::likeness))
        .orElseGet(() -> place.machines().building().of(game, null, place::likeness));
    discard = core::finishEmulation;
    return () -> {
      place.taken(() -> place.machines().started(core, game, who.map(TheGame.InTheCatalogue::title).or(() -> called), who));
      whenDone.run();
    };
  }

  private void again(TheGame taking, Runnable then) {
    Opening next = new Opening(place, taking, called, then);
    next.brought = true;
    next.execute();
  }

  private List<String> kindsBeside() {
    String picked = Download.of(game.origin()).onThisDisk().map(here -> here.getFileName().toString())
        .orElseGet(() -> DownloadAndUnzip.nameOf(game.origin())), real = game.fileHandedTo(file -> file.getFileName().toString());
    UnaryOperator<String> stem = name -> name.replaceFirst("\\.[^.]*$", "").toLowerCase();
    return game.dataOf(name -> !name.equals(picked) && !name.equals(real)
            && (stem.apply(name).equals(stem.apply(picked)) || stem.apply(name).equals(stem.apply(real)))).stream()
        .map(data -> kindOf(new File(data.name()))).distinct()
        .filter(kind -> !picked.toLowerCase().endsWith("." + kind)).toList();
  }

  /** What a file is, as a release says what it opens: the end of its name. */
  private static String kindOf(File file) {
    return file.getName().replaceFirst("^.*\\.", "").toLowerCase();
  }

  /** What is missing is offered together with what was wanted: brought, the same game is opened. */
  private Optional<Runnable> beside(File file) {
    if (brought || !file.isFile()) return Optional.empty();
    List<Releases.Board> boards = WhatIsMissing.bringingBeside(kindsBeside());
    Runnable offer = () -> WhatIsMissing.offer(place.machines().onDesk().component(), boards,
        "Beside " + DownloadAndUnzip.nameOf(game.origin()) + " there is more of the game than this build uses.",
        () -> {
          place.machines().onDesk().changed();
          again(game, whenDone);
        }, () -> again(game, whenDone));
    return Optional.of(offer).filter(any -> !boards.isEmpty());
  }

  private Runnable nothingOpens(File file) {
    if (brought) return () -> {
      JOptionPane.showMessageDialog(place.machines().onDesk().component(), "Nothing in this build knows how to open " + file.getName()
          + ".\n\nWhat was brought in did not change that.", "This build cannot do that", JOptionPane.WARNING_MESSAGE);
      whenDone.run();
    };
    List<String> beside = kindsBeside();
    return () -> {
      bringWhatOpens(file, beside);
      whenDone.run();
    };
  }

  private void bringWhatOpens(File file, List<String> beside) {
    List<String> wanted = new ArrayList<>(List.of(kindOf(file)));
    wanted.addAll(WhatIsMissing.nobodyHereAnswers(beside));
    WhatIsMissing.bringWhatIsNeeded(place.machines().onDesk().component(), wanted, "Nothing in this build knows how to open " + file.getName() + ".",
        this::openWithWhatWasBrought);
  }

  private void openWithWhatWasBrought() {
    place.machines().onDesk().changed();
    place.taken(() -> {
      if (!place.machines().equipment().playedByAPlayer(game)) again(recognisedAnew(), () -> { });
    });
  }

  private TheGame recognisedAnew() {
    Function<List<String>, String> which = parts -> game.part().orElse("");
    TheGame anew = game.inTheCatalogue().map(known -> Shelf.create().of(game.origin(), which, known))
        .orElseGet(() -> Shelf.create().of(game.origin(), which));
    return game.machine().map(anew::onMachine).orElse(anew);
  }
}
