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

package com.fpetrola.oozx.speccy.media;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** What one address holds, kept with the person's things. */
public interface Download {

  /** Every file it brought, loadable or not; for a zip kept before what it brought was written down, whatever its folder holds. */
  List<Path> brought() throws IOException;

  /** The file of this disk that the address is, as a path or a file: address; empty for an address elsewhere. */
  Optional<Path> onThisDisk();

  /** Whether nothing has to be brought to have it: a file of this disk that exists, or what was brought before. */
  boolean isHere();

  /** The name of what is loaded from it, told by the address alone: ZXDB lists a plain .tzx as .tzx.zip. */
  String nameInside();

  static Download of(String address) {
    return new DownloadAndUnzip(address);
  }
}
