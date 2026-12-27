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

import java.util.Map;
import dev.crystal.plugins.api.RoleInterface;
import java.nio.file.Path;
import java.util.List;

/** A file that carries others, a zip or a recording, understood by whoever takes out what it carries. */
@RoleInterface
public interface Carrier {

  /** The files this one carries, taken out where they can be read, or an empty list when it is not one of its own. */
  List<Path> takenOutOf(Path file);

  /** What this file carries, each under its ending, told without taking it out to the disk; nothing if it cannot say. */
  default Map<String, byte[]> partsOf(Path file) {
    return Map.of();
  }
}
