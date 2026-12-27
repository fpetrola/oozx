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

package com.fpetrola.oozx.speccy.machine;

import java.util.List;
import java.util.stream.IntStream;

/** A model a snapshot can name, whether or not this build has the machine. */
public enum SnapshotModel implements MachineModel {
  SPECTRUM_48K("ZX Spectrum 48K", null, 3),
  SPECTRUM_16K("ZX Spectrum 16K", SPECTRUM_48K, 1),
  SPECTRUM_48K_NTSC("ZX Spectrum 48K (NTSC)", SPECTRUM_48K),
  TC_2048("Timex TC2048", SPECTRUM_48K),
  TC_2068("Timex TC2068", SPECTRUM_48K),
  TS_2068("Timex TS2068", SPECTRUM_48K),
  SPECTRUM_128K("ZX Spectrum 128K", null, 8),
  SPECTRUM_128KE("ZX Spectrum 128Ke", SPECTRUM_128K),
  SPECTRUM_PLUS_2("Amstrad ZX Spectrum +2", SPECTRUM_128K),
  SPECTRUM_SE("ZX Spectrum SE", SPECTRUM_128K, 9),
  PENTAGON_128("Pentagon 128", SPECTRUM_128K),
  PENTAGON_512("Pentagon 512", SPECTRUM_128K, 32),
  PENTAGON_1024("Pentagon 1024", SPECTRUM_128K, 64),
  SPECTRUM_PLUS_3("ZX Spectrum +3", null, 8),
  SPECTRUM_PLUS_2A("ZX Spectrum +2A", SPECTRUM_PLUS_3),
  SPECTRUM_PLUS_3E("ZX Spectrum +3e", SPECTRUM_PLUS_3),
  SCORPION("Scorpion ZS-256", SPECTRUM_PLUS_3, 16);

  private final String label;
  private final SnapshotModel usual;
  private final int ramPages;

  SnapshotModel(String label, SnapshotModel usual) {
    this(label, usual, usual.ramPages);
  }

  SnapshotModel(String label, SnapshotModel usual, int ramPages) {
    this.label = label;
    this.usual = usual == null ? this : usual;
    this.ramPages = ramPages;
  }

  @Override
  public String toString() {
    return label;
  }

  @Override
  public List<Integer> banks() {
    return ramPages > 3 ? IntStream.range(0, ramPages).boxed().toList() : List.of(5, 2, 0).subList(0, ramPages);
  }

  @Override
  public SnapshotModel usual() {
    return usual;
  }
}
