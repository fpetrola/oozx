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
import java.util.List;

/**
 * Other copies of the same game on this machine, found by whoever knows what each file is.
 * <p>
 * Asked by file and by kind ("gfx"), answered with files: whoever asks reads what is beside or
 * inside each one itself, so the one answering never keeps colours nor needs to know what they are.
 */
@RoleInterface
public interface TheSameGameElsewhere {

  /**
   * Other files on this machine that are the same game as this one and have that kind beside them or inside.
   * <p>
   * {@code game} is the path of a file on this machine, not a catalogue id; {@code kind} is a file
   * ending, lower case and without the dot ({@code "gfx"}). The answer is paths of files that exist
   * now, usable the same way as {@code game}, never {@code game} itself, and never null: an empty
   * list when the game is not known or no copy has that kind. Best first, but the order is only a
   * suggestion: whoever asks merges and drops repeats across everyone who answers.
   * <p>
   * It may identify files by their content, so it can be slow: it is asked from the thread that
   * loads the game, and whoever answers must be safe off the Swing thread.
   */
  List<String> with(String game, String kind);

}
