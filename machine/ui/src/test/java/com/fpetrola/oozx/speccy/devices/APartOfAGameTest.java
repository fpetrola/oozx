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

import com.fpetrola.oozx.games.TheGame;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.JLabel;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What a plugin promises when it says it has something of a game: its name, how many for that game, and their page. */
class APartOfAGameTest {
  /** Hints, of which only the game numbered 2589 has any. */
  private final AboutAGame hints = new AboutAGame() {
    public String what() {
      return "Hints";
    }

    public int howMany(TheGame.InTheCatalogue known) {
      return "2589".equals(known.id()) ? 3 : 0;
    }

    public JComponent page(TheGame.InTheCatalogue known, Optional<TheGame> asked) {
      return new JLabel(howMany(known) + " hints for " + known.title());
    }
  };

  @Test
  void itCountsWhatThatGameHasAndNoOtherAndItsPageIsOfThatGame() {
    TheGame.InTheCatalogue willy = TheGame.InTheCatalogue.of("2589", "Jet Set Willy", Optional.empty());

    assertEquals("Hints", hints.what());
    assertEquals(3, hints.howMany(willy));
    assertEquals(0, hints.howMany(TheGame.InTheCatalogue.of("1257", "Dark Fusion", Optional.empty())), "with none, nothing is shown of it");
    assertEquals("3 hints for Jet Set Willy", hints.page(willy, Optional.empty()).getAccessibleContext().getAccessibleName());
  }
}
