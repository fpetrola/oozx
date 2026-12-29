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

package com.fpetrola.oozx;

import com.fpetrola.oozx.speccy.modules.z80.SpectrumZ80Clock;
import com.fpetrola.oozx.speccy.machine.Spectrum;
import com.fpetrola.oozx.speccy.peripherals.HoldsUnsaved;
import com.fpetrola.oozx.speccy.peripherals.PeripheralRegistry;
import com.fpetrola.oozx.speccy.modules.display.Picture;
import com.fpetrola.oozx.speccy.modules.scheduler.Scheduler;
import com.fpetrola.oozx.speccy.modules.timer.Timer;
import com.fpetrola.oozx.speccy.modules.ula.Ula;
import com.fpetrola.oozx.speccy.modules.display.Display;
import com.fpetrola.oozx.speccy.modules.machine.Machine;
import com.fpetrola.oozx.speccy.modules.memory.SpectrumMemory;
import com.fpetrola.oozx.speccy.modules.memory.MemoryBus;
import com.fpetrola.oozx.speccy.modules.sound.Sound;
import com.fpetrola.oozx.speccy.machine.*;
import com.fpetrola.oozx.speccy.modules.keyboard.KeyMatrix;
import com.fpetrola.oozx.speccy.modules.z80.Cpu;
import com.fpetrola.oozx.speccy.modules.ports.MachinePortBus;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.fpetrola.oozx.config.Settings;
import com.fpetrola.oozx.speccy.peripherals.Peripheral;
import com.fpetrola.oozx.speccy.peripherals.Pluggable;
import java.util.Set;
import com.fpetrola.oozx.speccy.modules.timer.Speed;
import com.google.inject.util.Modules;
import com.google.inject.Inject;
import com.google.inject.Singleton;

@Singleton
public class Speccy implements Likeness, HoldsUnsaved, RunsOnItsThread {
  public final SpectrumZ80Clock zxClock;
  public final EmulationSession session;
  public final Speed speed;
  public final com.fpetrola.oozx.speccy.modules.z80.MachineLoop loop;
  public final com.fpetrola.oozx.speccy.modules.z80.Processors processors;
  /** The frontend driving this machine, when there is one: the app parks it here and reads it back. */
  public com.fpetrola.oozx.EmulatorControl control;
  /** This machine's configuration, for whoever has to reach a section nothing else hands out. */
  public final dev.plugdesk.app.Configuration configuration;
  /** This machine's settings, which start as the file says; null for one built without the file. */
  private Settings settings;

  /** What this machine's settings are and where they came from, for whoever shows them to a person. */
  public Settings settings() {
    return settings;
  }
  /** Where the ROMs come from, for whoever lets a person choose one: the machine itself only ever asks for bytes. */
  public final com.fpetrola.oozx.config.RomFiles roms;
  public final MemoryBus memory;
  public final SpectrumMemory banks;
  public final Display display;
  public final KeyMatrix keys;
  public final PeripheralRegistry peripheralRegistry;
  public final MachinePortBus ports;
  public final Sound sound;
  public final Ula ula;
  public final Scheduler scheduler;
  public final Machine machine;
  public final Cpu cpu;
  public final Picture picture;

  public final Timer timer;

  /**
   * Builds the object graph and hands back the assembled emulator.
   * <p>
   * This is the only place in the program that touches the container. Everything below it,
   * including this class, receives what it needs through its constructor.
   */
  public static Speccy create() {
    return create(new SpectrumZ80Clock());
  }

  public static Speccy create(SpectrumZ80Clock clock, com.google.inject.Module... overrides) {
    return dev.plugdesk.app.Plugins.building(() -> madeWith(clock, overrides));
  }

  /**
   * Armada con lo que haya llegado en un jar: las extensiones son parte de lo que la maquina es,
   * asi que se piden antes de que el injector exista, y el resto de las formas de entrar quedan
   * inyectables adentro sin que nadie las vaya a buscar.
   */
  private static Speccy madeWith(SpectrumZ80Clock clock, com.google.inject.Module... overrides) {
    Injector injector = Guice.createInjector(Modules.override(
        new EmulatorModule(clock, dev.plugdesk.app.Plugins.found(
            com.fpetrola.oozx.Extension.class)),
        dev.plugdesk.app.Plugins.asModule()).with(overrides));
    Speccy speccy = injector.getInstance(Speccy.class);
    // The file's values go into the machine here, from outside it: no part of the machine knows
    // there is a file, only that it has a speed, a set of ROMs, and so on.
    speccy.settings = Settings.of(injector);
    return speccy;
  }

  @Inject
  Speccy(SpectrumZ80Clock zxClock, EmulationSession session, MemoryBus memory, SpectrumMemory banks,
                Display display, KeyMatrix keys, PeripheralRegistry peripheralRegistry, MachinePortBus ports, Sound sound, Ula ula,
                Scheduler scheduler, Machine machine, Cpu cpu, Picture picture, Speed speed, dev.plugdesk.app.Configuration configuration, com.fpetrola.oozx.config.RomFiles roms,
                Timer timer, com.fpetrola.oozx.speccy.modules.z80.Processors processors, com.fpetrola.oozx.speccy.modules.z80.MachineLoop loop) {
    this.zxClock = zxClock;
    this.session = session;
    this.speed = speed;
    this.configuration = configuration;
    this.roms = roms;
    this.memory = memory;
    this.banks = banks;
    this.display = display;
    this.keys = keys;
    this.peripheralRegistry = peripheralRegistry;
    this.ports = ports;
    this.sound = sound;
    this.ula = ula;
    this.scheduler = scheduler;
    this.machine = machine;
    this.cpu = cpu;
    this.picture = picture;
    this.timer = timer;
    this.processors = processors;
    this.loop = loop;

    timer.onSpeed(managed -> { if (control != null) control.notifySpeed((float) managed); });
  }

  @Override
  public void becomeLike(Speccy other) {
    speed.emulation = other.speed.emulation();
    Settings.Edits theirs = new Settings.Edits();
    theirs.copyFrom(other.settings().devices());
    theirs.applyTo(settings().devices().stream().map(own -> new Settings.Configurable(own.device(), new Settings.Values() {
      public Object get(String property) {
        return own.values().get(property);
      }

      public void set(String property, Object value) {
        if (!own.device().isMedia(property)) own.values().set(property, value);
      }
    })).toList());
    plugLike(other);
  }

  private void plugLike(Speccy other) {
    Set<Peripheral> wanted = peripheralRegistry.pluggedAsIn(other.peripheralRegistry);
    wanted.removeIf(board -> !board.fitsOn(machine.current) || !roms.readyFor(board));
    peripheralRegistry.allThatAre(Pluggable.class).stream().filter(wanted::contains).forEach(socket -> socket.plugIn(true));
    if (peripheralRegistry.update()) machine.reset(true);
  }

  /**
   * The machine walked part by part: the machine, the model chosen (which pages the memory
   * through its ports, when it does), the processor, the memory, the border and the clock, always in that order, and then every peripheral that is switched on,
   * in the order they were registered. What walks it - a file format reading a snapshot in or
   * writing one out, a description - meets each part as what it is.
   */
  public void accept(com.fpetrola.oozx.speccy.parts.PartVisitor visitor) {
    machine.accept(visitor);
    machine.current.accept(visitor);
    cpu.accept(visitor);
    banks.accept(visitor);
    display.border.accept(visitor);
    zxClock.accept(visitor);
    peripheralRegistry.accept(visitor);
  }

  /**
   * Becomes that model, between two frames: what changes the machine is done on its own loop. What
   * it is made with is brought first, here, where a question can be asked; says whether it could.
   */
  public boolean select(SpectrumMachine type) {
    if (!roms.readyFor(type)) return false;
    loop.later(() -> machine.select(type));
    return true;
  }

  /** The reset button, pressed between two frames. */
  public void reset() {
    loop.later(() -> machine.reset(true));
  }

  /** Runs at that speed from the next frame on. */
  @Override
  public void takeSpeedOf(Speccy other) {
    int chosen = other.speed.emulation();
    loop.later(() -> speed.setEmulation(chosen));
  }

  public void changeSpeed(int emulationSpeed) {
    loop.later(() -> timer.changeSpeed(emulationSpeed));
  }

  @Override
  public void later(Runnable work) {
    loop.later(work);
  }

  public boolean isAlive() {
    return session.isAlive();
  }

  /** Runs until it is finished, and lets go of it, on whatever thread runs this. */
  @Override
  public void run() {
    session.looping();
    while (isAlive()) {
      loop.doOpcodes();
      scheduler.runDue();
    }
    // On this thread, once the loop is out: nothing is still stepping what is let go of.
    end();
    session.outOfTheLoop();
  }

  /**
   * Puts together the one thing that cannot be given to a constructor, and switches the machine on.
   * <p>
   * A startup manager used to do this, resolving an order the parts declared between them, and
   * then a list of start() calls in no particular order stood in for it. Neither is here: a part
   * that has what it needs to work is built with it, the Machine included, models and all.
   * <p>
   * The devices are not here: the registry makes the ones the extensions say they bring, the
   * first time it is asked, which also lets one that arrives later reach a machine already made.
   */
  public void init() {
    machine.selectDefault();
  }

  @Override
  public java.util.Map<Object, String> unsaved() {
    java.util.Map<Object, String> unsaved = new java.util.LinkedHashMap<>();
    peripheralRegistry.allThatAre(HoldsUnsaved.class).forEach(device -> unsaved.putAll(device.unsaved()));
    return unsaved;
  }

  /** What has to be let go of: everything else is dropped with this. */
  public void end() {
    timer.end();
    sound.end();
    peripheralRegistry.end();
  }
}
