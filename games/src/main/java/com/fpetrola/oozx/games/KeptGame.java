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

import java.util.List;
import java.util.function.Function;

/** A game written down to be opened again: a favourite, or an entry of the history. */
public interface KeptGame {

  /**
   * The game, ready to open, with nothing brought or read. The part kept is taken without asking; without one, or when
   * it is no longer there, {@code ask} is called as by {@link Shelf#of(String, Function)}.
   */
  TheGame on(Shelf shelf, Function<List<String>, String> ask);

  /** The same written down for that machine instead of the one noted, or for none when null. Nothing is kept by it. */
  KeptGame onMachine(String machine);
}
