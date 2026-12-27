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
package model.tests.snapshot;

import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.bridge.LocalLibretroCore;
import com.fpetrola.oozx.speccy.bridge.retro_game_info;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class AGameNothingOpensIsNotLoadedTest {

  @Test
  void theCoreAnswersThatItCouldNot() {
    Speccy speccy = Speccy.create();
    speccy.init();
    retro_game_info game = new retro_game_info();
    game.path = "src/test/resources/snapshots/manicminer.z80";
    assertFalse(new LocalLibretroCore(speccy.scheduler, speccy.display, speccy.machine, speccy.cpu, speccy.zxClock,
        speccy.ports, speccy).retro_load_game(game));
  }
}
