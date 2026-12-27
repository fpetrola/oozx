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


package com.fpetrola.oozx.speccy.media.snapshot;

import com.fpetrola.oozx.speccy.modules.snapshot.SnapshotFormat;
import com.fpetrola.oozx.games.Carrier;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What a snapshot carries beside the machine, taken out as the files it would otherwise have beside it, anew each time. */
public class CarriedInASnapshot implements Carrier {

  @Override
  public Map<String, byte[]> partsOf(Path file) {
    for (SnapshotFormat format : dev.plugdesk.app.Plugins.found(SnapshotFormat.class)) {
      if (!format.reads(file.toFile())) continue;
      try {
        return format.carried(Files.readAllBytes(file));
      } catch (IOException | RuntimeException unreadable) {
        System.getLogger(CarriedInASnapshot.class.getName())
            .log(System.Logger.Level.DEBUG, "nothing told from " + file, unreadable);
        return Map.of();
      }
    }
    return Map.of();
  }

  @Override
  public List<Path> takenOutOf(Path file) {
    String name = file.getFileName().toString().replaceFirst("\\.[^.]*$", "") + ".";
    Map<String, byte[]> carried = new LinkedHashMap<>(partsOf(file));
    carried.keySet().removeIf(kind -> !kind.matches("[\\w-]+"));
    if (carried.isEmpty()) return List.of();
    try {
      Path folder = Files.createTempDirectory("oozx-carried");
      folder.toFile().deleteOnExit();
      List<Path> taken = new ArrayList<>();
      for (Map.Entry<String, byte[]> one : carried.entrySet()) {
        taken.add(Files.write(folder.resolve(name + one.getKey()), one.getValue()));
        taken.getLast().toFile().deleteOnExit();
      }
      return taken;
    } catch (IOException cannotWrite) {
      throw new UncheckedIOException(cannotWrite);
    }
  }
}
