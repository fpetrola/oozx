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

import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.modules.snapshot.SnapshotFormat;
import com.fpetrola.oozx.speccy.modules.snapshot.Snapshots;
import com.fpetrola.z80.bytecode.RegistersBase;
import com.fpetrola.oozx.speccy.modules.keyboard.SpectrumKey;
import dev.plugdesk.app.TellsThePerson;
import model.harness.PackedText;
import model.harness.MachineTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** A format that arrives as a way in is asked before the old readers, and reads and writes by walking the machine. */
class AFormatWalksTheMachineTest extends MachineTest {
  public static class TwoBytes extends model.harness.TwoBytes {
  }


  @TempDir
  Path folder;

  @Test
  void itReadsAFileIntoTheMachineItWalks() throws Exception {
    Speccy speccy = silentMachine();
    Path file = Files.write(folder.resolve("game.two"), new byte[]{3, 0x42});
    Snapshots.of(speccy).load(file.toString());
    assertEquals(3, speccy.display.border.colour());
    assertEquals(0x42, new RegistersBase(speccy.cpu.getOoz80().getState()).getRegA());
    assertEquals(List.of("read two bytes"), Snapshots.of(speccy).notes());
  }

  @Test
  void itWritesTheMachineItWalks() throws Exception {
    Speccy speccy = silentMachine();
    speccy.display.border.becomes(6);
    new RegistersBase(speccy.cpu.getOoz80().getState()).setRegA(0x17);
    Path file = folder.resolve("saved.two");
    Snapshots.of(speccy).save(file.toString());
    assertArrayEquals(new byte[]{6, 0x17}, Files.readAllBytes(file));
  }

  @Test
  void aFormatThatDoesNotSayWhatIsPagedInHasInSightAllTheRamItSays() {
    SnapshotFormat format = new TwoBytes();
    assertArrayEquals(new byte[]{1, 2}, format.ramInSight(new byte[]{1, 2}).orElseThrow());
    org.junit.jupiter.api.Assertions.assertTrue(format.ramInSight(new byte[]{1, 2, 3}).isEmpty(), "and none when it says none");
  }

  @Test
  void aFileItRefusesIsRefused() throws Exception {
    Speccy speccy = silentMachine();
    Path file = Files.write(folder.resolve("cut.two"), new byte[]{3});
    assertThrows(RuntimeException.class, () -> Snapshots.of(speccy).load(file.toString()));
  }

  @Test
  void aSessionIsOpenedByTheFormatItNamesAndOneThatNamesNoneByTheFormatThatUnderstandsIt() throws Exception {
    String text = PackedText.of(new byte[]{5, 0x21});
    for (String kept : List.of("two:" + text, text)) {
      Speccy speccy = silentMachine();
      Snapshots.of(speccy).loadPacked(kept);
      assertEquals(5, speccy.display.border.colour());
      assertEquals(0x21, new RegistersBase(speccy.cpu.getOoz80().getState()).getRegA());
    }
  }

  /** Nothing falls through: whoever asked is refused, and the person is told what kind of thing would bring it. */
  @Test
  void withNoFormatForItThePersonIsToldWhatIsMissing() throws Exception {
    Snapshots snapshots = Snapshots.of(silentMachine());
    List<String> needed = new java.util.ArrayList<>();
    TellsThePerson.Listening person = new TellsThePerson.Listening() {
      public void about(String what) {
      }

      public void aboutNotDoingIt(String what, String thatNeeds) {
        needed.add(thatNeeds);
      }
    };
    TellsThePerson.listens(person);
    try {
      assertThrows(IllegalStateException.class, () -> snapshots.load(folder.resolve("GAME.Nobody").toString()));
      assertThrows(IllegalStateException.class, () -> snapshots.save(folder.resolve("saved.nobody").toString()));
      assertThrows(IllegalStateException.class, () -> snapshots.loadPacked(PackedText.of(new byte[3])),
          "with formats here, one that none understands is damaged, and no plugin would open it");
      assertThrows(IllegalStateException.class, () -> snapshots.loadPacked("nobody:" + PackedText.of(new byte[2])));
    } finally {
      TellsThePerson.stops(person);
    }
    assertEquals(List.of("nobody", "nobody", "nobody"), needed);
  }

  /** The key that opened the menu is still down when a snapshot is loaded, and the program that arrives must not read it. */
  @Test
  void itLetsGoOfEveryKeyThatWasBeingHeld() throws Exception {
    Speccy speccy = silentMachine();
    int none = speccy.keys.read(0x00);
    speccy.keys.press(SpectrumKey.A);
    org.junit.jupiter.api.Assertions.assertNotEquals(none, speccy.keys.read(0x00), "A should be down to begin with");
    Snapshots.of(speccy).load(Files.write(folder.resolve("game.two"), new byte[2]).toString());
    assertEquals(none, speccy.keys.read(0x00), "the snapshot arrived with A still held");
  }
}
