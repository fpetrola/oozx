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

import java.io.File;

/** A snapshot format as far as its file goes: what is known of it without a machine. */
@RoleInterface
public interface SnapshotOnFile {

  /** Whether this is the format of that file. */
  boolean reads(File file);

  /**
   * The RAM a file holds, bank after bank, understood without a machine: what a game is recognised
   * by. Nothing if the format cannot say, or the file is not one of it.
   */
  default java.util.Optional<byte[]> ram(byte[] file) {
    return java.util.Optional.empty();
  }

  /**
   * The part of that RAM a processor has in front of it: what is paged in. A bank nobody pages in can
   * still hold the program loaded before, so only this part is certainly the game.
   */
  default java.util.Optional<byte[]> ramInSight(byte[] file) {
    return ram(file);
  }

  /** What the format is called, for saying which one a file is. */
  default String label() {
    return getClass().getSimpleName();
  }

  /**
   * What the file carries beside the machine, each under the name it has there, so that whoever
   * uses it needs to know nothing of the format: what a game otherwise keeps in files beside it,
   * or the blocks the format does not read itself.
   */
  default java.util.Map<String, byte[]> carried(byte[] file) {
    return java.util.Map.of();
  }
}
