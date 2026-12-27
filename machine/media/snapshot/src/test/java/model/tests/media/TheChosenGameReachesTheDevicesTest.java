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

import com.fpetrola.oozx.speccy.machine.SpectrumMachine;
import dev.plugdesk.app.Plugins;
import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.games.GameData;
import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import com.fpetrola.oozx.speccy.peripherals.AbstractPeripheral;
import com.fpetrola.oozx.speccy.peripherals.FilesOfItsOwn;
import model.harness.MachineTest;
import com.fpetrola.oozx.speccy.modules.snapshot.LoadsASnapshotAlone;
import com.fpetrola.oozx.speccy.modules.snapshot.Snapshots;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What a device is told of when a machine starts on a game is the game chosen, not the file taken out of it. */
class TheChosenGameReachesTheDevicesTest extends MachineTest {

  public static class KeepsColours extends AbstractPeripheral implements FilesOfItsOwn {
    final List<String> found = new ArrayList<>();

    public KeepsColours() {
      super(List.of());
    }

    @Override
    public boolean fitsOn(SpectrumMachine machine) {
      return true;
    }

    @Override
    public void beside(TheGame game) {
      game.dataOf("gfx").stream().map(GameData::name).forEach(found::add);
    }
  }

  @TempDir
  Path disk;

  @Test
  void aZipWithColoursBesideItReachesTheDeviceWithThem() throws Exception {
    Path zip = disk.resolve("exolon.zip");
    try (OutputStream out = Files.newOutputStream(zip); ZipOutputStream packed = new ZipOutputStream(out)) {
      packed.putNextEntry(new ZipEntry("game.two"));
      packed.write(new byte[]{3, 0x42});
    }
    Files.writeString(disk.resolve("exolon.gfx"), "colours");
    Speccy speccy = silentMachine();
    speccy.peripheralRegistry.register(KeepsColours.class);
    StartsAMachineOn starter = Plugins.found(StartsAMachineOn.class).stream()
        .filter(one -> one.handles(disk.resolve("game.two").toFile())).findFirst().orElseThrow();

    starter.start(speccy, Shelf.create().of(zip.toString()));

    assertEquals(List.of("exolon.gfx"), ((KeepsColours) speccy.peripheralRegistry.find(KeepsColours.class)).found);
  }

  @Test
  void aSnapshotLoadedAloneIsToldToNobody() throws Exception {
    Path game = Files.write(disk.resolve("exolon.two"), new byte[]{3, 0x42});
    Files.writeString(disk.resolve("exolon.gfx"), "colours");
    Speccy speccy = silentMachine();
    speccy.peripheralRegistry.register(KeepsColours.class);
    List<String> found = ((KeepsColours) speccy.peripheralRegistry.find(KeepsColours.class)).found;

    LoadsASnapshotAlone alone = Snapshots.of(speccy);
    alone.loadAlone(game.toFile());
    assertEquals(3, speccy.display.border.colour());
    assertEquals(List.of(), found);
    Snapshots.of(speccy).load(game.toString());
    assertEquals(List.of("exolon.gfx"), found);
  }
}
