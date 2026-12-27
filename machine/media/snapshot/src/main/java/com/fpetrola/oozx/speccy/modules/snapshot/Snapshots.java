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

import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.machine.SpectrumMachine;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import com.fpetrola.oozx.speccy.modules.display.Display;
import com.fpetrola.oozx.speccy.modules.keyboard.KeyMatrix;
import com.fpetrola.oozx.speccy.peripherals.AbstractPeripheral;
import com.fpetrola.oozx.speccy.peripherals.FilesOfItsOwn;
import com.fpetrola.oozx.speccy.peripherals.PeripheralRegistry;
import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import dev.plugdesk.app.Plugins;
import dev.plugdesk.app.TellsThePerson;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.zip.GZIPInputStream;

/**
 * This machine written out as a snapshot, and a snapshot put back into it.
 * <p>
 * It is the seam between a file format and a machine that is running, and it belongs to neither: a
 * {@link SnapshotFormat} walks the machine and is found among what is plugged in, and the machine
 * knows nothing of files. What is between them is here: which format takes a file, what is let go
 * of before it is read, and who is told of the game it came from.
 */
@Singleton
public class Snapshots extends AbstractPeripheral implements LoadsASnapshotAlone {
  /** What the desk asks for when nothing here opens a session, which is what a plugin that keeps them answers. */
  private static final String A_SESSION = "session";

  private final Display display;
  private final KeyMatrix keys;
  private final PeripheralRegistry peripherals;
  /** The machine this is part of, for a format that walks it. Asked for late: it is built with this inside. */
  private final Provider<Speccy> speccy;
  private List<String> notes = List.of();

  @Inject
  Snapshots(Display display, KeyMatrix keys, PeripheralRegistry peripherals, Provider<Speccy> speccy) {
    super(List.of());
    this.display = display;
    this.keys = keys;
    this.peripherals = peripherals;
    this.speccy = speccy;
  }

  public boolean fitsOn(SpectrumMachine machine) {
    return true;
  }

  /** The one at that emulator, which a window or a recording reaches the way it reaches any device. */
  public static Snapshots of(Speccy speccy) {
    return (Snapshots) speccy.peripheralRegistry.find(Snapshots.class);
  }

  /** The machine as it stands, written where it can be opened again like any other snapshot. */
  public void save(String fileName) {
    File file = new File(fileName);
    SnapshotFormat format = theOneThat(one -> one.writes(file), "writes " + file.getName(), kindOf(file));
    List<String> said = new ArrayList<>();
    try {
      Files.write(file.toPath(), format.write(speccy.get(), said::add));
    } catch (IOException cannot) {
      throw new RuntimeException(cannot);
    }
    notes = List.copyOf(said);
  }

  /**
   * A session kept in the settings, as they were before they were files: the file gzipped, each byte a character 0x80
   * higher, and before it, up to a colon, its kind. One that does not say its kind is known by what it holds, and
   * where there are formats and none understands it, it is damaged.
   */
  public void loadPacked(String packed) {
    Optional<String> named = Optional.of(packed.indexOf(':')).filter(end -> end >= 0).map(end -> packed.substring(0, end));
    byte[] bytes = unpacked(packed.substring(packed.indexOf(':') + 1));
    Predicate<SnapshotFormat> does = named.map(kind -> new File(A_SESSION + "." + kind))
        .<Predicate<SnapshotFormat>>map(file -> one -> one.reads(file)).orElse(one -> one.ram(bytes).isPresent());
    if (named.isEmpty() && !formats().isEmpty() && formats().stream().noneMatch(does))
      throw new IllegalStateException("The session kept in the settings is damaged.");
    read(theOneThat(does, "opens a session kept in the settings", named.orElse(A_SESSION)), bytes);
  }

  private static byte[] unpacked(String text) {
    byte[] packed = new byte[text.length()];
    for (int at = 0; at < packed.length; at++) packed[at] = (byte) (text.charAt(at) - 0x80);
    try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(packed))) {
      return gzip.readAllBytes();
    } catch (IOException cannot) {
      throw new UncheckedIOException(cannot);
    }
  }

  public void load(String url) {
    load(Shelf.create().of(url));
  }

  /** The snapshot of a game, so that whoever keeps something of it is told of the game that was chosen. */
  private void load(TheGame game) {
    loadAlone(game.fileHandedTo(Path::toFile));
    FilesOfItsOwn device = peripherals.anyThatIs(FilesOfItsOwn.class);
    if (device == null) return;
    device.beside(game);
    // Drawn again: what it keeps may be the colours it is drawn in.
    display.paintNow();
  }

  @Override
  public void loadAlone(File file) {
    SnapshotFormat format = theOneThat(one -> one.reads(file), "opens " + file.getName(), kindOf(file));
    try {
      read(format, Files.readAllBytes(file.toPath()));
    } catch (IOException cannot) {
      throw new RuntimeException(cannot);
    }
  }

  /** What the last snapshot read or written with a format left out. */
  public List<String> notes() {
    return notes;
  }

  /**
   * The keys are let go first: what somebody is holding down has nothing to do with the state being
   * poured in, and the game that arrives would read it and walk into a wall.
   */
  private void read(SnapshotFormat format, byte[] bytes) {
    List<String> said = new ArrayList<>();
    try {
      keys.releaseAll();
      format.read(bytes, speccy.get(), said::add);
    } catch (IOException cannot) {
      throw new RuntimeException(cannot);
    }
    notes = List.copyOf(said);
    display.paintNow();
  }

  /** The formats that walk the machine, asked each time: one plugged in while running counts from then. */
  private static List<SnapshotFormat> formats() {
    return Plugins.found(SnapshotFormat.class);
  }

  /** With none, the person is offered what brings it, and whoever asked is refused. */
  private static SnapshotFormat theOneThat(Predicate<SnapshotFormat> does, String what, String kind) {
    return formats().stream().filter(does).findFirst().orElseThrow(() -> {
      String nothing = "Nothing in this build " + what + ".";
      TellsThePerson.thisBuildCannot(nothing, kind);
      return new IllegalStateException(nothing);
    });
  }

  private static String kindOf(File file) {
    return file.getName().replaceFirst("^.*\\.", "").toLowerCase();
  }

  /**
   * A machine put back as it was: a snapshot is a machine that already ran, so there is nothing
   * to load and nothing to type. It reads the formats there are, which is whatever arrived.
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
    public boolean handles(File file) {
      return formats().stream().anyMatch(format -> format.reads(file));
    }

    @Override
    public Going start(Speccy machine, TheGame game) {
      Snapshots.of(machine).load(game);
      return ALREADY_THERE;
    }
  }
}
