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

import dev.crystal.plugins.api.RoleInterface;
import com.fpetrola.oozx.games.TheGame;
import java.util.List;

/**
 * Other copies of the same game on this machine, found by whoever knows what each file is.
 * <p>
 * Asked by game and by kind, answered with files: whoever asks reads what is beside or
 * inside each one itself, so the one answering never keeps what it finds nor needs to know what it is.
 */
@RoleInterface
public interface TheSameGameElsewhere {

  /**
   * Other files on this machine that are the same game as this one and have that kind beside them or inside.
   * <p>
   * {@code kind} is a file ending, lower case and without the dot. The answer is paths of files that exist now, never
   * the ones the game came from, and never null: an empty list when the game is not known or no copy has that kind.
   * Best first, but the order is only a suggestion: whoever asks merges and drops repeats across everyone who answers.
   * <p>
   * It may identify files by their content, so it can be slow: it is asked from the thread that
   * loads the game, and whoever answers must be safe off the Swing thread.
   */
  List<String> with(TheGame game, String kind);
}
