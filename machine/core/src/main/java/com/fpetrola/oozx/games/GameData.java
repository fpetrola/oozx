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

import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/** Something a plugin has of a game, read without knowing where it was found. */
public interface GameData {

  String name();

  /** Where it was found, only to tell the person ("beside", "inside", "kept", "remote"): nobody decides by it. */
  String origin();

  byte[] content();

  /** Whether its content is read without bringing anything from the network. */
  default boolean isHere() {
    return true;
  }

  /** Hands the file it is in, one that will still be there next time: empty when it is in none. */
  default <T> Optional<T> fileHandedTo(Function<Path, T> whoReadsIt) {
    return Optional.empty();
  }

  /** The content of the companion of a kind found where this was, under its name. */
  default Optional<byte[]> with(String kind) {
    return Optional.empty();
  }

  /** The endings of what comes with it, the ones {@link #with} answers to. */
  default Set<String> companions() {
    return Set.of();
  }
}
