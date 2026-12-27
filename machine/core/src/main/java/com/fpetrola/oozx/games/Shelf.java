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


package com.fpetrola.oozx.games;

import dev.plugdesk.app.Plugins;

/** Where games are taken from: the one place where whatever was chosen becomes a game. */
public interface Shelf {

  /** The game of a path or an address: brought down, unpacked and taken out of what carries it when first asked for. */
  TheGame of(String chosen);

  /**
   * The same, asking which part is meant when what was chosen has parts that can be loaded: {@code which} is called on
   * the first request for the file, on the asking thread, so Swing's must not ask for a game that is being brought.
   */
  TheGame of(String chosen, java.util.function.Function<java.util.List<String>, String> which);

  /** The game of a catalogue's result: its file is not looked at until asked for, and nobody is asked who it is. */
  TheGame of(String origin, java.util.function.Function<java.util.List<String>, String> which, TheGame.InTheCatalogue known);

  /** What a file carries, as told by whichever carrier knows, without making a game of it. */
  java.util.Map<String, byte[]> partsOf(java.nio.file.Path file);

  /** Each file by its name and, where several share it, the fewest of its folders that tell it apart. */
  java.util.List<String> namesTellingApart(java.util.List<String> paths);

  /** The shelf of this machine, recognising, taking apart and finding data with whatever plugins are here now. */
  static Shelf create() {
    return new ShelfHere(Plugins.found(WhoTheGameIs.class), Plugins.found(Carrier.class), Plugins.found(GameDataSource.class));
  }
}
