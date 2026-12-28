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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What a desk and a player answer when they do nothing of their own with a game. */
class TheOldAndTheNewWaysAnswerTest {

  @TempDir
  Path disk;

  private TheGame game() throws IOException {
    return Shelf.create().of(Files.writeString(disk.resolve("exolon.z80"), "exolon").toString());
  }

  @Test
  void withNoDeskAGameIsDoneWithAtOnce() throws IOException {
    List<String> done = new ArrayList<>();
    Desk.NOBODY.open(game(), () -> done.add("done"));
    assertEquals(List.of("done"), done);
  }

  @Test
  void withNoDeskTheShelfTakesTheBestPart() throws IOException {
    Path zip = disk.resolve("sides.zip");
    try (var packed = new ZipOutputStream(Files.newOutputStream(zip))) {
      for (String entry : List.of("readme.txt", "exolon.z80", "other.z80")) {
        packed.putNextEntry(new ZipEntry(entry));
        packed.write(1);
      }
    }
    TheGame game = Shelf.create().of(zip.toString(), parts -> Desk.NOBODY.choosePart("Exolon", parts));
    assertEquals(Shelf.create().of(zip.toString()).<Path>fileHandedTo(Path::getFileName),
        game.<Path>fileHandedTo(Path::getFileName));
  }

  @Test
  void aPlayerThatOnlyOpensFilesIsGivenTheOneItRecognised() throws IOException {
    List<File> opened = new ArrayList<>();
    Opens player = new Opens() {
      @Override
      public void open(File file) {
        opened.add(file);
      }

      @Override
      public boolean empty() {
        return true;
      }
    };
    File recording = new File("exolon.rzx");
    player.open(game(), recording, null);
    assertEquals(List.of(recording), opened);
  }

  @Test
  void aStarterWithNoOpinionLeavesTheMachineToTheDesk() throws IOException {
    StartsAMachineOn starter = new StartsAMachineOn() {
      @Override
      public boolean handles(File file) {
        return true;
      }

      @Override
      public Going start(Speccy machine, TheGame game) {
        throw new AssertionError("only asked which machine it wants");
      }
    };
    assertEquals(Optional.empty(), starter.machineFor(game()));
  }

  @Test
  void withNothingInstalledToKeepMachinesNoneIsWritten() {
    assertEquals(MachineSession.NONE, MachineSession.installed());
    assertThrows(IOException.class, () -> MachineSession.installed().write(null));
  }
}
