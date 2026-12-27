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
package com.fpetrola.oozx.plugins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import dev.plugdesk.app.Plugins;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Who names the other copies of a game answers with files, never the asked one, never null. */
class TheSameGameElsewhereTest {

  /** Knows two copies of one game, each with its colours beside it. */
  private static final class TwoCopies implements TheSameGameElsewhere {
    private final Map<String, List<String>> copies = Map.of(
        "/games/exolon.sna", List.of("/colours/exolon.ezx", "/games/exolon.sna"),
        "/colours/exolon.ezx", List.of("/games/exolon.sna"));

    @Override
    public List<String> with(TheGame asked, String kind) {
      String game = asked.origin();
      if (!"gfx".equals(kind)) return List.of();
      return copies.getOrDefault(game, List.of()).stream().filter(other -> !other.equals(game)).toList();
    }
  }

  @Test
  void withNobodyToAskThereIsNoOtherCopy() {
    assertEquals(List.of(), Plugins.found(TheSameGameElsewhere.class));
  }

  @Test
  void theOtherCopiesAreNamedByTheirFilesAndNeverTheAskedOne() {
    List<String> others = new TwoCopies().with(game("/games/exolon.sna"), "gfx");
    assertEquals(List.of("/colours/exolon.ezx"), others);
    assertFalse(others.contains("/games/exolon.sna"));
  }

  @Test
  void anUnknownGameOrAKindNoCopyHasIsAnEmptyListNotNull() {
    TheSameGameElsewhere elsewhere = new TwoCopies();
    assertNotNull(elsewhere.with(game("/games/unknown.sna"), "gfx"));
    assertEquals(List.of(), elsewhere.with(game("/games/unknown.sna"), "gfx"));
    assertEquals(List.of(), elsewhere.with(game("/games/exolon.sna"), "pok"));
  }

  private static TheGame game(String path) {
    return Shelf.create().of(path);
  }
}
