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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A game as it was chosen: brought down, unpacked and taken out of whatever carried it the first time something of
 * its file is asked for, which is also when that can fail.
 * <p>
 * Whoever has one does not look at extensions, zips or recordings again: the game hands its real file
 * to whoever reads files, and keeps for each plugin what that plugin has of it, wherever it came from.
 */
public interface TheGame {

  /** What a catalogue calls a game: its id there, its title and, when it says, the emulator's name of its machine. */
  interface InTheCatalogue {
    String id();
    String title();
    Optional<String> machine();

    /** A catalogue knows a game by its id: with none there is nothing to say a catalogue calls it. */
    static InTheCatalogue of(String id, String title, Optional<String> machine) {
      record Catalogued(String id, String title, Optional<String> machine) implements InTheCatalogue {
      }
      return new Catalogued(Objects.requireNonNull(id), title, machine);
    }
  }

  /** What the catalogue the game was taken from calls it, told without touching its file. */
  Optional<InTheCatalogue> inTheCatalogue();

  /** The machine to open it on: the one chosen, or else the catalogue's. Told without touching its file. */
  default Optional<String> machine() {
    return inTheCatalogue().flatMap(InTheCatalogue::machine);
  }

  /** The same game, with whatever of it was brought, for that chosen machine; null is none chosen. */
  TheGame onMachine(String machine);

  /** The address, or the absolute path, it was taken from: what the same game is made from again. */
  String origin();

  /** Whether opening it brings nothing down, told without touching its file. */
  boolean isHere();

  /**
   * The file taken out of a zip, when there were several to choose from. Asking it brings nothing: it is empty until
   * something of the file has been asked for.
   */
  Optional<String> part();

  /** Hands the file to load, the one inside a zip or carried by a recording, to whoever reads files. */
  <T> T fileHandedTo(Function<Path, T> whoReadsIt);

  /**
   * Offers each file on the way to the real one, from the outside in: what was chosen and what was taken out of it, but
   * not the other parts beside them. Answers what the first that takes one makes of it.
   */
  <T> Optional<T> offeredTo(Function<Path, Optional<T>> whoTakesIt);

  /** Whether the other one is this same game, as a tape, a snapshot or a recording, wherever it is. */
  boolean isTheSameAs(TheGame other);

  /**
   * Everything there is of a kind for this game, a file ending in lower case and without the dot whose meaning
   * only the one asking knows, from every place it can be: beside the file, inside what carried it, kept by a plugin, or from a source a plugin adds.
   */
  List<GameData> dataOf(String kind);

  /**
   * What comes with the game, inside what carried it and in the folder of the file chosen, whose file name the
   * one asking accepts. What plugins kept and what sources bring is asked for by kind.
   */
  List<GameData> dataOf(Predicate<String> name);

  /**
   * Keeps a set under a kind and a name, each part by its ending, found again from any other copy of the game. It
   * takes the place of the whole set kept before under them, and an empty one removes it. The datum read back has
   * the name given, the part of the kind as its content, empty when there is none, and every part by its ending.
   */
  void keep(String kind, String name, Map<String, byte[]> set);
}
