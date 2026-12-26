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

/** Where games are written down, to be opened again. */
public interface KeepsGames {

  /** Kept as a favourite under that title; false when it already was one. */
  boolean keep(TheGame game, String title);

  /** Whether its origin and part are a favourite already. */
  boolean keeps(KeptGame kept);

  /** Kept as a favourite with what was written down of it, bringing no file; false when it already was one. */
  boolean keep(KeptGame kept);

  /** Takes out that favourite and no other: the one of its origin and part, if there is one. */
  void forget(KeptGame kept);

  /** Noted as the last one played. */
  void played(TheGame game, String title);
}
