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
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class SnapshotFormatTest {
  @Test
  void aFormatSaysOnlyWhatItCan() {
    SnapshotFormat format = new SnapshotFormat() {
      public boolean reads(File file) {
        return false;
      }

      public void read(byte[] file, Speccy machine, Consumer<String> notes) {
      }

      public String label() {
        return "Nothing";
      }
    };
    Consumer<String> notes = note -> { };

    assertFalse(format.writes(new File("one.two")));
    assertThrows(IOException.class, () -> format.write(null, notes));
    assertThrows(IOException.class, () -> format.write(null, Map.of(), notes));
    assertTrue(format.ram(new byte[2]).isEmpty());
    assertTrue(format.ramInSight(new byte[2]).isEmpty());
    assertEquals(Map.of(), format.carried(new byte[2]));
  }
}
