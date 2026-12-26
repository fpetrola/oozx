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

import dev.crystal.plugins.api.RoleInterface;
import java.nio.file.Path;
import java.util.Optional;

/** Whoever recognises games, a catalogue: the id it gives a file is what the game's data is kept by. */
@RoleInterface
public interface WhoTheGameIs {

  /** The catalogue's id of the game in this file, or empty when it is not recognised. */
  Optional<String> keyOf(Path file);
}
