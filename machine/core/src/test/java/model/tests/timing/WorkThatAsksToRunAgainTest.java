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

package model.tests.timing;

import com.fpetrola.oozx.speccy.modules.z80.MachineLoop;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorkThatAsksToRunAgainTest {
  private final MachineLoop loop = new MachineLoop(null, null);
  private int rounds;

  @Test
  void waitsForTheNextRound() {
    loop.later(this::again);

    loop.applyWhatWasDeferred();
    assertEquals(1, rounds);
    loop.applyWhatWasDeferred();
    assertEquals(2, rounds);
  }

  private void again() {
    if (++rounds < 3) loop.later(this::again);
  }
}
