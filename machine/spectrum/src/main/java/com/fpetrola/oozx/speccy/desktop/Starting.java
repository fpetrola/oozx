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
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import com.fpetrola.oozx.speccy.modules.machine.Machine;
import com.fpetrola.oozx.speccy.modules.snapshot.Snapshots;
import com.fpetrola.oozx.speccy.modules.timer.Speed;
import com.fpetrola.oozx.speccy.peripherals.MachineCore;
import com.fpetrola.oozx.speccy.peripherals.SpeccyEmulatorCore;

import java.io.File;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;
import java.util.function.Function;

import static java.util.concurrent.Executors.newScheduledThreadPool;
import static java.util.concurrent.TimeUnit.MILLISECONDS;

/** Builds a machine and runs it, each on a thread of its own. */
class Starting implements MachinesOnTheDesk.MachineMaker {
  private final Function<Speccy, MachineCore> known;
  private final ScheduledExecutorService scheduledExecutorService = newScheduledThreadPool(10);
  /** What is still happening on the machine just started: a tape typing LOAD, or nothing. */
  private StartsAMachineOn.Going going;

  Starting() {
    // Both ways of building a machine end here, so its core drives it however it was built.
    this(speccy -> {
      MachineCore core = new SpeccyEmulatorCore(speccy);
      speccy.control = core;
      return core;
    });
  }

  Starting(Function<Speccy, MachineCore> known) {
    this.known = known;
  }

  @Override
  public MachineCore of(TheGame game, String model, Consumer<Speccy> like) {
    // Nothing asked for: a machine at the BASIC prompt, which is what "New Machine" means.
    if (game == null) return known.apply(createBareSpeccy(model));
    File file = game.fileHandedTo(Path::toFile);
    WhatIsPluggedIn has = WhatIsPluggedIn.theOne();
    if (has.whoStartsOn(file).isEmpty()) throw new IllegalStateException("nothing in this build opens " + file.getName());
    MachineCore core = known.apply(createSpeccy(game, model, like));
    core.setFilename(game.fileHandedTo(Path::toString));
    return core;
  }

  @Override
  public Optional<MachineCore> restored(String session) {
    return Optional.of(known.apply(createSpeccy2(session)));
  }

  /** A machine with nothing loaded, the one asked for or else the usual, sitting at the BASIC prompt at real speed. */
  private Speccy createBareSpeccy(String chosenMachine) {
    return running(speccy -> becomeTheMachineItWants(speccy.machine, Optional.ofNullable(chosenMachine)));
  }

  /**
   * A machine for a file, started by whoever knows that kind of file.
   * <p>
   * Which kinds there are is what this build has: a deck and a snapshot reader are jars, and
   * each says which files it starts a machine on and what to do with one. Nothing here knows
   * what a tape is.
   */
  private Speccy createSpeccy(TheGame game, String chosenMachine, Consumer<Speccy> like) {
    File file = game.fileHandedTo(Path::toFile);
    Optional<StartsAMachineOn> opener = WhatIsPluggedIn.theOne().whoStartsOn(file);

    return running(speccy -> {
      becomeTheMachineItWants(speccy.machine, Optional.ofNullable(chosenMachine)
          .or(() -> opener.flatMap(starter -> starter.machineFor(game))));
      if (opener.isEmpty()) nothingHereOpensThat(file);
      like.accept(speccy);
      opener.ifPresent(starter -> going = starter.start(speccy, game));
    });
  }

  /**
   * Says so, rather than coming up at the BASIC prompt as if nothing had been asked for. A
   * build carries the reader for one kind of file and the rest arrive as plugins, so a tape or
   * a snapshot opened without them did exactly that and said nothing at all.
   */
  private void nothingHereOpensThat(File file) {
    dev.plugdesk.app.TellsThePerson.thisBuildCannot(
        ("Nothing in this build knows how to open %s, so what came up is a machine at the BASIC "
            + "prompt with nothing loaded into it.\n\nReading that kind of file is what a plugin does.")
            .formatted(file.getName()));
  }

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

  private Speccy createSpeccy2(String session) {
    return running(speccy -> {
      Snapshots.of(speccy).loadPacked(session);
      speccy.timer.changeSpeed(100);
    });
  }

  /** A new machine made into what is asked and set running; one that cannot be is let go of. */
  private Speccy running(Consumer<Speccy> making) {
    Speccy speccy = Speccy.create();
    speccy.speed.emulation = Speed.REAL_TIME;
    speccy.init();
    try {
      making.accept(speccy);
    } catch (RuntimeException | LinkageError cannot) {
      speccy.end();
      throw cannot;
    }
    extracted(speccy);
    return speccy;
  }

  private void extracted(Speccy speccy) {

    StartsAMachineOn.Going stepping = going;
    going = null;

    // Stepped from the machine's thread so the keystrokes cannot race the loop that reads them.
    if (stepping != null) speccy.later(() -> step(speccy, stepping));
    scheduledExecutorService.schedule(speccy, 0, MILLISECONDS);
  }

  /** One step a round, until it is done. */
  private void step(Speccy speccy, StartsAMachineOn.Going stepping) {
    if (stepping.done()) return;
    stepping.step();
    if (!stepping.done()) speccy.later(() -> step(speccy, stepping));
    else if (stepping.wrong() != null) System.err.println("Auto load failed: " + stepping.wrong());
  }
}
