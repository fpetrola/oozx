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


package model.tests.media;

import java.util.Set;
import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.modules.snapshot.SnapshotFormat;
import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.media.DownloadAndUnzip;
import com.fpetrola.oozx.speccy.media.snapshot.CarriedInASnapshot;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** What a file itself carries is inside its game, as it is now. */
class WhatASnapshotCarriesTest {

  /** A format whose file lists what it carries, a {@code kind=content} on each line. */
  public static final class CarryingFiles implements SnapshotFormat {
    @Override
    public boolean reads(File file) {
      return file.getName().endsWith(".carrying");
    }

    @Override
    public void read(byte[] file, Speccy machine, Consumer<String> notes) {
    }

    @Override
    public Map<String, byte[]> carried(byte[] file) {
      Map<String, byte[]> carried = new LinkedHashMap<>();
      new String(file, StandardCharsets.ISO_8859_1).lines().map(line -> line.split("=", 2))
          .forEach(pair -> carried.put(pair[0], pair[1].getBytes(StandardCharsets.ISO_8859_1)));
      return carried;
    }
  }

  @TempDir
  Path disk;

  private static List<String> colours(Path file) {
    return Shelf.create().of(file.toString()).dataOf("gfx").stream().map(data -> data.origin() + " " + data.name()
        + " " + data.with("cfg").map(String::new).orElse("none")).toList();
  }

  @Test
  void aDamagedFileCarriesNothingAndNobodyThrows() throws IOException {
    Path good = Files.writeString(disk.resolve("exolon.carrying"), "gfx=colours\n");
    Path damaged = Files.writeString(disk.resolve("torn.carrying"), "gfx\n");
    Path unreadable = Files.createDirectory(disk.resolve("folder.carrying"));

    assertEquals(Map.of(), new CarriedInASnapshot().partsOf(damaged));
    assertEquals(Map.of(), Shelf.create().partsOf(damaged));
    assertEquals(Map.of(), Shelf.create().partsOf(unreadable));
    assertEquals(Set.of("gfx"), Shelf.create().partsOf(good).keySet());
    assertEquals(List.of(), new CarriedInASnapshot().takenOutOf(damaged));
    assertEquals(List.of(), new CarriedInASnapshot().takenOutOf(unreadable));
    assertEquals(List.of("inside exolon.gfx none"), colours(good));
  }

  @Test
  void itIsInsideAndAsTheFileHasItNow() throws IOException {
    Path file = Files.writeString(disk.resolve("exolon.carrying"), "gfx=colours\ncfg=setup\n");
    assertEquals(List.of("inside exolon.gfx setup"), colours(file));
    Files.writeString(file, "gfx=colours\n");
    assertEquals(List.of("inside exolon.gfx none"), colours(file));
    Files.writeString(file, "");
    assertEquals(List.of(), colours(file));
  }

  @Test
  void aNameThatWouldLeaveItsFolderIsNotWritten() throws IOException {
    String marker = "escaped-" + System.nanoTime();
    colours(Files.writeString(disk.resolve(".carrying"), "./" + marker + "=x\ngfx=colours\n"));
    assertFalse(Files.deleteIfExists(Path.of(System.getProperty("java.io.tmpdir"), marker)));
  }

  @Test
  void aGameKeepsWhatItCarriedWhenItsFileIsOpenedAgain() throws IOException {
    Path file = Files.writeString(disk.resolve("exolon.carrying"), "gfx=first\n");
    TheGame first = Shelf.create().of(file.toString());
    first.fileHandedTo(brought -> brought);
    Files.writeString(file, "gfx=second\n");
    TheGame second = Shelf.create().of(file.toString());
    assertEquals("first", new String(first.dataOf("gfx").get(0).content()));
    assertEquals("second", new String(second.dataOf("gfx").get(0).content()));
    assertFalse(Files.exists(DownloadAndUnzip.placeFor(file.toUri().toString()).resolveSibling("exolon.carrying.carried")));
  }
}
