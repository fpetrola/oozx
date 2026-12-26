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

package com.fpetrola.oozx.speccy.modules.snapshot;

import com.fpetrola.emulation.helpers.snapshots.SnapshotFactory;
import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import java.nio.file.Path;
import dev.plugdesk.app.TellsThePerson;

import com.fpetrola.emulation.helpers.machine.MachineTypes;
import com.fpetrola.emulation.helpers.snapshots.SnapshotLoader;
import com.fpetrola.emulation.helpers.snapshots.SnapshotSaver;
import com.fpetrola.emulation.helpers.snapshots.SpectrumState;
import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.machine.SpectrumMachine;
import com.fpetrola.oozx.speccy.peripherals.AbstractPeripheral;
import com.fpetrola.oozx.speccy.modules.display.Display;
import com.fpetrola.oozx.speccy.modules.machine.Machine;
import com.fpetrola.oozx.speccy.modules.memory.SpectrumMemory;
import com.fpetrola.oozx.speccy.modules.memory.MemoryBus;
import com.fpetrola.oozx.speccy.modules.z80.Cpu;
import com.fpetrola.z80.bytecode.RegistersBase;
import com.fpetrola.z80.cpu.IO;
import com.fpetrola.z80.cpu.State;
import com.google.inject.Inject;
import com.google.inject.Singleton;

/**
 * This machine written out as a snapshot, and a snapshot put back into it.
 * <p>
 * It is the seam between a file format and a machine that is running, and it belongs to neither:
 * the readers and writers in the snapshots package turn bytes into a {@link SpectrumState} and
 * back and know nothing of this emulator, and the processor knows nothing of files. What is
 * between them is here - which machine to be, which banks go where, and what has to be written
 * through a port rather than poked, so that the machine ends up in the state the file describes
 * and not merely holding its bytes.
 */
@Singleton
public class Snapshots extends AbstractPeripheral {
  private final Machine machine;
  private final MemoryBus memory;
  private final SpectrumMemory banks;
  private final IO io;
  private final Display display;
  /** The processor itself, not the {@link com.fpetrola.oozx.speccy.modules.z80.Cpu} a machine drives: what goes back into it is its registers. */
  private final Cpu cpu;
  private final com.fpetrola.oozx.speccy.modules.keyboard.KeyMatrix keys;
  private final com.fpetrola.oozx.speccy.peripherals.PeripheralRegistry peripherals;

  @Inject
  public Snapshots(Machine machine, MemoryBus memory, SpectrumMemory banks, IO io, Display display, Cpu cpu,
                   com.fpetrola.oozx.speccy.modules.keyboard.KeyMatrix keys,
                   com.fpetrola.oozx.speccy.peripherals.PeripheralRegistry peripherals,
                   java.util.Set<RestoredFromASnapshot> parts,
                   com.google.inject.Provider<Speccy> speccy) {
    super(java.util.List.of());
    this.speccy = speccy;
    this.peripherals = peripherals;
    this.banks = banks;
    this.machine = machine;
    this.memory = memory;
    this.io = io;
    this.display = display;
    this.cpu = cpu;
    this.keys = keys;
    this.parts = parts;
  }

  /** The machine this is part of, for a format that walks it. Asked for late: it is built with this inside. */
  private final com.google.inject.Provider<Speccy> speccy;

  /** What the last snapshot read or written with a format left out, said by the format. */
  private java.util.List<String> notes = java.util.List.of();

  /** Las partes que se llevan algo propio adentro del snapshot, sean de la base o de un plugin. */
  private final java.util.Set<RestoredFromASnapshot> parts;

  /** The machine as it stands, written where it can be opened again like any other snapshot. */
  public boolean fitsOn(SpectrumMachine machine) {
    return true;
  }

  /** The one at that emulator, which a window or a recording reaches the way it reaches any device. */
  public static Snapshots of(Speccy speccy) {
    return (Snapshots) speccy.peripheralRegistry.find(Snapshots.class);
  }

  public void save(String fileName) {
    java.io.File file = new java.io.File(fileName);
    java.util.Optional<com.fpetrola.oozx.formats.SnapshotFormat> format = formats().stream().filter(one -> one.writes(file)).findFirst();
    if (format.isPresent()) {
      java.util.List<String> said = new java.util.ArrayList<>();
      try {
        java.nio.file.Files.write(file.toPath(), format.get().write(speccy.get(), said::add));
      } catch (java.io.IOException | com.fpetrola.emulation.helpers.snapshots.SnapshotException cannot) {
        throw new RuntimeException(cannot);
      }
      notes = java.util.List.copyOf(said);
      return;
    }
    SnapshotSaver.setupSnapshotWithState(registersOf(state()), fileName, state());
  }

  /** Sessions kept as an SZX say so at the start; the ones without it are the .z80 they were kept as before. */
  private static final String SZX = "szx:";

  /**
   * The machine packed into text short enough for a settings file to carry: as an SZX, which keeps
   * the banks, the paging, the AY and whatever else a format walking the machine knows; as the
   * .z80 of before only when no SZX format is here.
   */
  public String packed() {
    java.util.Optional<com.fpetrola.oozx.formats.SnapshotFormat> szx = szx();
    if (szx.isPresent()) {
      try {
        return SZX + SnapshotSaver.packed(szx.get().write(speccy.get(), note -> { }));
      } catch (com.fpetrola.emulation.helpers.snapshots.SnapshotException cannotBeWritten) {
        // falls to the .z80 of before
      }
    }
    return SnapshotSaver.getSnapshotAsUnicodePacked(registersOf(state()), state());
  }

  /** A session kept by {@link #packed()}, put back: an SZX, or a .z80 kept before sessions were SZX. */
  public void loadPacked(String packed) {
    if (packed.startsWith(SZX)) {
      com.fpetrola.oozx.formats.SnapshotFormat szx = szx()
          .orElseThrow(() -> new IllegalStateException("a session kept as an SZX, and no SZX format here to read it"));
      byte[] bytes = SnapshotSaver.unpacked(packed.substring(SZX.length()));
      java.util.List<String> said = new java.util.ArrayList<>();
      try {
        keys.releaseAll();
        szx.read(bytes, speccy.get(), said::add);
      } catch (com.fpetrola.emulation.helpers.snapshots.SnapshotException cannotBeRead) {
        throw new RuntimeException(cannotBeRead);
      }
      notes = java.util.List.copyOf(said);
      display.paintNow();
      return;
    }
    load(SnapshotSaver.loadSnapshotFromUnicodePacked(packed));
  }

  private static java.util.Optional<com.fpetrola.oozx.formats.SnapshotFormat> szx() {
    java.io.File name = new java.io.File("session.szx");
    return formats().stream().filter(one -> one.writes(name)).findFirst();
  }

  public void load(String url) {
    load(Shelf.create().of(url));
  }

  /** The snapshot of a game, so that whoever keeps something of it is told of the game that was chosen. */
  private void load(TheGame game) {
    String url = game.fileHandedTo(Path::toString);
    java.io.File file = new java.io.File(url);
    java.util.Optional<com.fpetrola.oozx.formats.SnapshotFormat> format = formats().stream().filter(one -> one.reads(file)).findFirst();
    if (format.isPresent()) {
      loadWith(format.get(), file);
    } else {
      SpectrumState snapshot = SnapshotLoader.readSnapshot(url);
      if (snapshot == null) return;
      load(snapshot);
      state().clock.setTStates(snapshot.getTstates());
    }
    whateverKeepsFilesBesideIt(game);
  }

  /** The formats that walk the machine, asked each time: one plugged in while running counts from then. */
  private static java.util.List<com.fpetrola.oozx.formats.SnapshotFormat> formats() {
    return dev.plugdesk.app.Plugins.found(com.fpetrola.oozx.formats.SnapshotFormat.class);
  }

  /** What the last snapshot read or written with a format left out. */
  public java.util.List<String> notes() {
    return notes;
  }

  /** A file read by a format that walks the machine, the keys let go first. */
  private void loadWith(com.fpetrola.oozx.formats.SnapshotFormat format, java.io.File file) {
    java.util.List<String> said = new java.util.ArrayList<>();
    try {
      byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
      keys.releaseAll();
      format.read(bytes, speccy.get(), said::add);
    } catch (java.io.IOException | com.fpetrola.emulation.helpers.snapshots.SnapshotException cannot) {
      throw new RuntimeException(cannot);
    }
    notes = java.util.List.copyOf(said);
  }

  /**
   * A snapshot came from somewhere, and a device may keep a file of its own next to it. This is
   * the only thing said about the game, and it is said to whoever asked to hear it. The screen is
   * drawn again after, because what it keeps may be the colours it is drawn in.
   */
  private void whateverKeepsFilesBesideIt(TheGame game) {
    com.fpetrola.oozx.speccy.peripherals.FilesOfItsOwn device =
        peripherals.anyThatIs(com.fpetrola.oozx.speccy.peripherals.FilesOfItsOwn.class);
    if (device != null) device.beside(game);
    display.paintNow();
  }

  /**
   * Puts a snapshot into the machine, on the machine it was taken on.
   * <p>
   * A snapshot is not just registers and bytes: it names a model, and a 128K one cannot be
   * poured into a 48K map. It has eight banks where a 48K machine has three, and the game goes
   * on paging them - writing a bank number to 0x7FFD and carrying on at 0xC000 expecting to find
   * it there. Flattening banks 5, 2 and 0 into a 48K machine and dropping the rest gets you a
   * screen that looks right and a game that runs off into whatever the one bank it kept happens
   * to hold, a few frames later. So the machine is chosen first and the snapshot loaded into it,
   * bank for bank, with the paging it was saved under put back.
   */
  public void load(SpectrumState spectrumState) {
    selectMachineFor(spectrumState);
    // What somebody is holding down has nothing to do with the state being poured in, and a key
    // left held is read by the game that arrives: it walks into a wall, or never leaves its menu.
    keys.releaseAll();

    State state = state();
    RegistersBase registersBase = registersOf(state);
    if (spectrumState.getSpectrumModel().codeModel == MachineTypes.CodeModel.SPECTRUM48K) {
      SnapshotLoader.setupFromSpectrumState(registersBase, state, spectrumState);
    } else {
      loadPagedRam(spectrumState);
      SnapshotLoader.setZ80State(registersBase, spectrumState.getZ80State());
      state.clock.setTStates(spectrumState.getTstates());
    }
    theColoursItWasTakenIn(spectrumState);
    display.paintNow();
  }

  /**
   * A snapshot is a machine as it stood, and one taken of a machine painting in sixty-four colours
   * of its own has to come back painting in them. Which are they, and whether the machine was
   * painting in them at all, is written in the file and has been read for a long time; until there
   * was a chip to put them into there was nowhere to put them.
   */
  private void theColoursItWasTakenIn(SpectrumState snapshot) {
    com.fpetrola.oozx.speccy.modules.display.ColoursOfItsOwn chip =
        peripherals.anyThatIs(com.fpetrola.oozx.speccy.modules.display.ColoursOfItsOwn.class);
    if (chip == null) return;
    chip.fitted(snapshot.isULAPlusEnabled());
    peripherals.update();
    if (snapshot.isULAPlusEnabled()) {
      chip.asItWas(snapshot.getULAPlusPalette(), snapshot.isULAPlusActive());
    }
  }

  /** The processor's registers, which a snapshot both reads and writes through the same object. */
  private RegistersBase registersOf(State state) {
    return new RegistersBase(state);
  }

  private State state() {
    return cpu.getOoz80().getState();
  }

  /**
   * Becomes the machine the snapshot was taken on, if it is not already it.
   * <p>
   * Only when it differs: selecting a model resets it, and a 48K snapshot arriving at a machine
   * that is already a 48K one has nothing to gain from that. Going through the default first is
   * how a model change is done everywhere else here, so that the new machine starts from a state
   * that is known rather than from the leftovers of the last one.
   */
  private void selectMachineFor(SpectrumState snapshot) {
    MachineTypes wanted = snapshot.getSpectrumModel();
    if (machine.running().filter(running -> running.snapshotModel() == wanted).isPresent()) {
      return;
    }
    machine.forSnapshotModel(wanted).ifPresentOrElse(type -> {
      machine.selectDefault();
      machine.select(type);
    }, () -> TellsThePerson.thisBuildCannot(("This snapshot was taken on a %s, and this build carries no machine that runs its code. "
        + "It was loaded into the %s that was already running, where it will most likely show nothing at all.").formatted(
        wanted.getLongModelName(), machine.running().map(com.fpetrola.oozx.speccy.machine.Spectrum::getName).orElse("machine")), wanted.name()));
  }

  /**
   * Copies the snapshot's eight banks into the machine's, then puts back the paging it was saved
   * under - which is the half that matters, because it decides what the game finds at 0xC000 when
   * it resumes, and which of the two screens is the one being shown.
   * <p>
   * The paging goes back through the machine's own port rather than by mapping pages here, so
   * that whatever else a model hangs off that port - the ROM it selects, the shadow screen, the
   * lock bit that a game sets once and relies on - happens the way it does when a game writes it.
   */
  private void loadPagedRam(SpectrumState spectrumState) {
    for (int bank = 0; bank < 8; bank++) {
      byte[] page = spectrumState.getMemoryState().getPageRam(bank);
      if (page == null) {
        continue;
      }
      banks.ram(bank).fill(page);
    }
    if (spectrumState.getSpectrumModel().codeModel == MachineTypes.CodeModel.SPECTRUMPLUS3) {
      io.out(0x1ffd, spectrumState.getPort1ffd() & 0xff);
    }
    io.out(0x7ffd, spectrumState.getPort7ffd() & 0xff);
    parts.forEach(part -> part.restore(spectrumState));
  }

  /**
   * A machine put back as it was: a snapshot is a machine that already ran, so there is nothing
   * to load and nothing to type. It reads the formats there are, which is whatever this build
   * knows plus whatever arrived.
   */
  public static final class ASnapshotStartsAMachine implements StartsAMachineOn {

    private static final Going ALREADY_THERE = new Going() {
      @Override
      public boolean done() {
        return true;
      }

      @Override
      public void step() {
      }
    };

    @Override
    public boolean handles(java.io.File file) {
      return formats().stream().anyMatch(format -> format.reads(file))
          || SnapshotFactory.getSnapshot(file) != null;
    }

    @Override
    public Going start(Speccy machine, TheGame game) {
      Snapshots.of(machine).load(game);
      return ALREADY_THERE;
    }
  }
}
