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
import com.fpetrola.oozx.speccy.media.Download;
import com.fpetrola.oozx.speccy.media.DownloadAndUnzip;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

/** The shelf of this machine: games kept under the home, recognised and carried by whatever plugins are here. */
final class ShelfHere implements Shelf {
  private final List<WhoTheGameIs> recognisers;
  private final List<Carrier> carriers;
  private final List<GameDataSource> sources;

  ShelfHere(List<WhoTheGameIs> recognisers, List<Carrier> carriers, List<GameDataSource> sources) {
    this.recognisers = recognisers;
    this.carriers = Stream.concat(Stream.<Carrier>of(this::unzipped), carriers.stream()).toList();
    this.sources = sources;
  }

  @Override
  public TheGame of(String chosen) {
    return of(chosen, names -> "");
  }

  /** Nothing is read here: the file is brought when first asked for. The parts are what can be loaded among what came from an address, or else out of the first envelope that had any. */
  @Override
  public TheGame of(String chosen, Function<List<String>, String> which) {
    return new AGame(chosen, Optional.empty(), () -> brought(chosen, which), recognisers, sources);
  }

  @Override
  public TheGame of(String origin, Function<List<String>, String> which, TheGame.InTheCatalogue known) {
    return new AGame(origin, Optional.of(known), () -> brought(origin, which), recognisers, sources);
  }

  @Override
  public Map<String, byte[]> partsOf(Path file) {
    return carriers.stream().map(carrier -> carrier.partsOf(file)).filter(parts -> !parts.isEmpty())
        .findFirst().orElse(Map.of());
  }

  @Override
  public List<String> namesTellingApart(List<String> paths) {
    return paths.stream().map(path -> {
      String name = DownloadAndUnzip.nameOf(path);
      List<String> namesakes = paths.stream().filter(other -> !other.equals(path) && DownloadAndUnzip.nameOf(other).equals(name)).toList();
      if (namesakes.isEmpty()) return name;
      int shown = 2;
      while (endOf(path, shown).size() == shown && sharedEnd(path, namesakes, shown)) shown++;
      List<String> end = endOf(path, shown);
      return name + "  (" + String.join("/", end.subList(0, end.size() - 1)) + ")";
    }).toList();
  }

  private static boolean sharedEnd(String path, List<String> others, int segments) {
    return others.stream().anyMatch(other -> endOf(other, segments).equals(endOf(path, segments)));
  }

  private static List<String> endOf(String path, int segments) {
    String[] all = path.split("[/\\\\]");
    return List.of(all).subList(Math.max(0, all.length - segments), all.length);
  }

  private AGame.Brought brought(String chosen, Function<List<String>, String> which) {
    List<Path> amongSeveral = new ArrayList<>();
    Function<List<Path>, Path> picks = parts -> {
      List<String> names = parts.stream().map(one -> one.getFileName().toString()).distinct().toList();
      String part = which.apply(names);
      Path picked = parts.stream().filter(one -> one.getFileName().toString().equals(part)).findFirst()
          .orElseGet(() -> Objects.requireNonNullElse(DownloadAndUnzip.chooseLoadable(parts), parts.get(0)));
      if (names.size() > 1) amongSeveral.add(picked);
      return picked;
    };
    Optional<Path> here = Download.of(chosen).onThisDisk();
    List<Path> files = new ArrayList<>(here.map(List::of).orElseGet(() -> fetched(chosen)));
    Set<Path> lasting = new HashSet<>(files);
    List<Path> parts = here.isEmpty() ? openable(files) : List.of();
    Path real = parts.isEmpty() ? worthLoading(files) : picks.apply(parts);
    List<Path> way = new ArrayList<>();
    for (Path next = real; next != null; ) {
      way.add(next);
      List<Path> carried = carriedBy(next);
      files.addAll(carried);
      // Only a zip is taken out into the same place every time: what a plugin carries out is gone at exit.
      if (lasting.contains(next) && isZip(next)) lasting.addAll(carried);
      if (parts.isEmpty()) {
        parts = openable(carried);
        next = parts.isEmpty() ? null : picks.apply(parts);
      } else {
        next = DownloadAndUnzip.chooseLoadable(carried);
      }
    }
    return new AGame.Brought(here, files, lasting, way,
        amongSeveral.stream().map(one -> one.getFileName().toString()).findFirst());
  }

  /** What can be loaded, or else what some carrier takes something out of: only the carrier knows its files. */
  private List<Path> openable(List<Path> files) {
    List<Path> loadable = files.stream().filter(file -> DownloadAndUnzip.loadable(file.getFileName().toString())).toList();
    return loadable.isEmpty() ? files.stream().filter(file -> !carriedBy(file).isEmpty()).toList() : loadable;
  }

  private List<Path> fetched(String address) {
    try {
      return Download.of(address).brought();
    } catch (IOException unreachable) {
      throw new UncheckedIOException(unreachable);
    }
  }

  private static boolean isZip(Path file) {
    return file.getFileName().toString().toLowerCase().endsWith(".zip");
  }

  private List<Path> unzipped(Path source) {
    return isZip(source) ? fetched(source.toUri().toString()) : List.of();
  }

  private List<Path> carriedBy(Path file) {
    return carriers.stream().map(carrier -> carrier.takenOutOf(file)).filter(carried -> !carried.isEmpty())
        .findFirst().orElse(List.of());
  }

  private static Path worthLoading(List<Path> files) {
    if (files.size() == 1) return files.get(0);
    Path best = DownloadAndUnzip.chooseLoadable(files);
    if (best == null) throw new IllegalArgumentException("nothing this emulator can open among " + files);
    return best;
  }
}
