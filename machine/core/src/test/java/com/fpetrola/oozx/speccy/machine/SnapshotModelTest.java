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

package com.fpetrola.oozx.speccy.machine;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static com.fpetrola.oozx.speccy.machine.SnapshotModel.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SnapshotModelTest {

  @Test
  void aFileCarriesTheBanksItsMachineHas() {
    assertEquals(List.of(5), SPECTRUM_16K.banks());
    assertEquals(List.of(5, 2, 0), SPECTRUM_48K.banks());
    assertEquals(List.of(5, 2, 0), TS_2068.banks());
    assertEquals(upTo(8), SPECTRUM_PLUS_3.banks());
    assertEquals(upTo(9), SPECTRUM_SE.banks());
    assertEquals(upTo(16), SCORPION.banks());
    assertEquals(upTo(64), PENTAGON_1024.banks());
  }

  @Test
  void theUsualModelIsTheOneThatPagesTheSameWay() {
    for (SnapshotModel model : values()) {
      SnapshotModel usual = switch (model) {
        case SPECTRUM_16K, SPECTRUM_48K, SPECTRUM_48K_NTSC, TC_2048, TC_2068, TS_2068 -> SPECTRUM_48K;
        case SPECTRUM_PLUS_2A, SPECTRUM_PLUS_3, SPECTRUM_PLUS_3E, SCORPION -> SPECTRUM_PLUS_3;
        default -> SPECTRUM_128K;
      };
      assertEquals(usual, model.usual(), model.name());
    }
  }

  @Test
  void aMachineModelSaysItsBanksAndItsUsualOne() {
    MachineModel model = SPECTRUM_16K;
    assertEquals(List.of(5), model.banks());
    assertEquals(SPECTRUM_48K, model.usual());
  }

  @Test
  void itIsCalledByTheNameOfTheMachine() {
    assertEquals("ZX Spectrum +2A", SPECTRUM_PLUS_2A.toString());
  }

  private static List<Integer> upTo(int banks) {
    return IntStream.range(0, banks).boxed().toList();
  }
}
