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
import com.fpetrola.oozx.speccy.devices.MachineFrame;
import com.fpetrola.oozx.speccy.media.Download;
import com.fpetrola.oozx.speccy.media.DownloadAndUnzip;
import com.fpetrola.oozx.speccy.peripherals.MachineCore;
import dev.plugdesk.app.Releases;
import dev.plugdesk.desk.WhatIsMissing;
import dev.plugdesk.desk.Widgets;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/** One game on its way to a machine: which it is, where it goes, and what to do about what is missing for it. */
class Opening extends SwingWorker<Runnable, Void> {
  /** What openings, and the places they go to, ask of the place.desk(). */
  interface Host extends OOSpectrumLauncher.Machines {
    Place.Waiting waiting();

    boolean playedByAPlayer(TheGame game);

    /** Runs the making and answers the machine it put on the place.desk(), if it did. */
    Optional<EmulatorInternalFrame> made(Runnable making);

    void reuseFirst(MachineFrame window);

    void started(MachineCore core, TheGame game, Optional<String> called, Optional<TheGame.InTheCatalogue> who);

    default <T> T unlessDeclined(SwingWorker<?, ?> worker, Callable<T> work) throws Exception {
      try {
        return work.call();
      } catch (CancellationException declined) {
        worker.cancel(false);
        throw declined;
      }
    }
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
    return place.desk().unlessDeclined(this, this::decide);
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
    JOptionPane.showMessageDialog(place.desk(), "Could not load " + said + ".\n\n" + Widgets.reason(e), "Load failed",
        JOptionPane.ERROR_MESSAGE);
    whenDone.run();
  }

  /** What is to be done with it, on the event thread: hand it to its player, start a machine or ask for what is missing. */
  private Runnable decide() {
    File file = game.fileHandedTo(Path::toFile).getAbsoluteFile();
    File first = game.offeredTo(step -> Optional.of(step.toFile())
        .filter(one -> OOSpectrumLauncher.somethingOpens(one) || has.opening(one).isPresent())).orElse(file);
    if (first.isFile() && !OOSpectrumLauncher.somethingOpens(first))
      return has.opening(first).<Runnable>map(kind -> () -> played(first)).orElseGet(() -> nothingOpens(file));
    loading.tell(title(), LoadingCard.Stage.STARTING);
    return beside(file).orElseGet(() -> onAMachine());
  }

  private void played(File first) {
    place.taken(() -> {
      if (!place.desk().playedByAPlayer(game))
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
        .map(model -> place.desk().of(game, model, place::likeness)).orElseGet(() -> place.desk().of(game, null, place::likeness));
    discard = core::finishEmulation;
    return () -> {
      place.taken(() -> place.desk().started(core, game, who.map(TheGame.InTheCatalogue::title).or(() -> called), who));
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
        .map(data -> OOSpectrumLauncher.kindOf(new File(data.name()))).distinct()
        .filter(kind -> !picked.toLowerCase().endsWith("." + kind)).toList();
  }

  /** What is missing is offered together with what was wanted: brought, the same game is opened. */
  private Optional<Runnable> beside(File file) {
    if (brought || !file.isFile()) return Optional.empty();
    List<Releases.Board> boards = WhatIsMissing.bringingBeside(kindsBeside());
    Runnable offer = () -> WhatIsMissing.offer(place.desk(), boards,
        "Beside " + DownloadAndUnzip.nameOf(game.origin()) + " there is more of the game than this build uses.",
        () -> {
          place.desk().somethingWasPluggedIn();
          again(game, whenDone);
        }, () -> again(game, whenDone));
    return Optional.of(offer).filter(any -> !boards.isEmpty());
  }

  private Runnable nothingOpens(File file) {
    if (brought) return () -> {
      JOptionPane.showMessageDialog(place.desk(), "Nothing in this build knows how to open " + file.getName()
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
    List<String> wanted = new ArrayList<>(List.of(OOSpectrumLauncher.kindOf(file)));
    wanted.addAll(WhatIsMissing.nobodyHereAnswers(beside));
    WhatIsMissing.bringWhatIsNeeded(place.desk(), wanted, "Nothing in this build knows how to open " + file.getName() + ".",
        this::openWithWhatWasBrought);
  }

  private void openWithWhatWasBrought() {
    place.desk().somethingWasPluggedIn();
    place.taken(() -> {
      if (!place.desk().playedByAPlayer(game)) again(recognisedAnew(), () -> { });
    });
  }

  private TheGame recognisedAnew() {
    Function<List<String>, String> which = parts -> game.part().orElse("");
    TheGame anew = game.inTheCatalogue().map(known -> Shelf.create().of(game.origin(), which, known))
        .orElseGet(() -> Shelf.create().of(game.origin(), which));
    return game.machine().map(anew::onMachine).orElse(anew);
  }
}
