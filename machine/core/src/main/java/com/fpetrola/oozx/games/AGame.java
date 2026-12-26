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

import com.google.common.base.Suppliers;
import java.util.stream.Collectors;
import com.fpetrola.oozx.speccy.media.Download;
import dev.plugdesk.app.Configuration;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

final class AGame implements TheGame {
  /** The file chosen, when it is one of this disk, every file brought or taken out, and those on the way to the real one. */
  static final class Brought {
    private final Optional<Path> chosen;
    private final List<Path> files;
    private final Set<Path> lasting;
    private final List<Path> way;
    private final Path real;
    private final Optional<String> part;

    Brought(Optional<Path> chosen, List<Path> files, Set<Path> lasting, List<Path> way, Optional<String> part) {
      this.part = part;
      this.chosen = chosen.map(Path::toAbsolutePath);
      this.files = files.stream().map(file -> file.toAbsolutePath().normalize()).toList();
      this.lasting = lasting.stream().map(file -> file.toAbsolutePath().normalize()).collect(Collectors.toSet());
      this.way = way.stream().map(Path::toAbsolutePath).toList();
      this.real = this.way.get(way.size() - 1);
    }
  }

  private final String chosenAs;
  private final Optional<InTheCatalogue> catalogued;
  private final Supplier<Brought> brought;
  private final List<WhoTheGameIs> recognisers;
  private final List<GameDataSource> sources;
  private Optional<String> id;
  private String contentKey;
  private final AtomicReference<Optional<String>> part;
  private Optional<String> machine = Optional.empty();

  /** Nothing is brought until something of the file is asked for, and a bringing that failed is tried again. */
  AGame(String chosenAs, Optional<InTheCatalogue> catalogued, Supplier<Brought> bringing, List<WhoTheGameIs> recognisers,
      List<GameDataSource> sources) {
    this.chosenAs = chosenAs;
    this.part = new AtomicReference<>(Optional.empty());
    this.catalogued = catalogued;
    this.id = catalogued.map(InTheCatalogue::id);
    this.brought = Suppliers.memoize(() -> {
      Brought it = bringing.get();
      part.set(it.part);
      return it;
    });
    this.recognisers = recognisers;
    this.sources = sources;
  }

  private AGame(AGame same, Optional<String> machine) {
    chosenAs = same.chosenAs;
    catalogued = same.catalogued;
    id = same.id;
    contentKey = same.contentKey;
    brought = same.brought;
    part = same.part;
    recognisers = same.recognisers;
    sources = same.sources;
    this.machine = machine;
  }

  private Path real() {
    return brought.get().real;
  }

  @Override
  public Optional<InTheCatalogue> inTheCatalogue() {
    return catalogued;
  }

  @Override
  public Optional<String> machine() {
    return machine.or(TheGame.super::machine);
  }

  @Override
  public TheGame onMachine(String machine) {
    return new AGame(this, Optional.ofNullable(machine));
  }

  @Override
  public String origin() {
    return Download.of(chosenAs).onThisDisk().map(file -> file.toAbsolutePath().toString()).orElse(chosenAs);
  }

  @Override
  public boolean isHere() {
    return Download.of(chosenAs).isHere();
  }

  @Override
  public Optional<String> part() {
    return part.get();
  }

  @Override
  public <T> T fileHandedTo(Function<Path, T> whoReadsIt) {
    return whoReadsIt.apply(real());
  }

  @Override
  public <T> Optional<T> offeredTo(Function<Path, Optional<T>> whoTakesIt) {
    return brought.get().way.stream().map(whoTakesIt).flatMap(Optional::stream).findFirst();
  }

  @Override
  public boolean isTheSameAs(TheGame other) {
    return keyOf(this).equals(keyOf(other));
  }

  @Override
  public List<GameData> dataOf(String kind) {
    Optional<String> known = id();
    String content = contentKey();
    List<GameData> kept;
    // A game is moved to its id the first time it is asked for, so nobody else may be reading or writing it then.
    synchronized (AGame.class) {
      Path folder = within(folder(known, content), kind);
      kept = filesIn(folder, Files::isDirectory).flatMap(set -> current(set).stream()
          .filter(version -> !partsOf(set).isEmpty())
          .map(version -> kept(version, kind, set.getFileName().toString())))
          .toList();
    }
    return Stream.of(
        comingWith(file -> file.getFileName().toString().toLowerCase().endsWith("." + kind), stem -> named(stem, kind)),
        kept.stream(),
        sources.stream().flatMap(source -> source.of(known.orElse(content), kind).stream())).flatMap(data -> data).toList();
  }

  @Override
  public List<GameData> dataOf(Predicate<String> name) {
    Predicate<Path> wanted = file -> name.test(file.getFileName().toString());
    return comingWith(wanted, stem -> wanted).toList();
  }

  /** What is inside what carried the game, and then what is beside the file chosen, looked for by its name and the real one. */
  private Stream<GameData> comingWith(Predicate<Path> inside, Function<String, Predicate<Path>> besideUnder) {
    Map<Path, String> here = new LinkedHashMap<>();
    List<Path> files = brought.get().files;
    files.stream().filter(inside).forEach(file -> here.put(file, "inside"));
    brought.get().chosen.ifPresent(file -> Stream.of(file, real())
        .flatMap(name -> filesIn(file.getParent(), besideUnder.apply(stem(name)).and(AGame::readable)))
        .forEach(found -> here.put(found.normalize(), "beside")));
    return here.entrySet().stream().map(found -> {
      Path file = found.getKey();
      Optional<Path> handed = Optional.of(file)
          .filter(one -> found.getValue().equals("beside") || brought.get().lasting.contains(one));
      return found(file, handed, file.getFileName().toString(), found.getValue(), found.getValue().equals("beside")
          ? () -> filesIn(file.getParent(), AGame::readable)
          : () -> files.stream().filter(other -> other.getParent().equals(file.getParent())), AGame::read);
    });
  }

  private static boolean readable(Path file) {
    return Files.isRegularFile(file) && Files.isReadable(file);
  }

  @Override
  public void keep(String kind, String name, Map<String, byte[]> set) {
    Optional<String> known = id();
    String content = contentKey();
    synchronized (AGame.class) {
      try {
        Path kept = within(within(folder(known, content), kind), name);
        Path fresh = Files.createDirectories(kept.resolve(UUID.randomUUID() + ".keeping"));
        for (Map.Entry<String, byte[]> part : set.entrySet()) {
          Files.write(within(fresh, "set." + part.getKey()), part.getValue());
        }
        long next = current(kept).map(version -> Long.parseLong(version.getFileName().toString()) + 1).orElse(1L);
        Path published = Files.move(fresh, kept.resolve(Long.toString(next)), StandardCopyOption.ATOMIC_MOVE);
        filesIn(kept, other -> !other.equals(published)).forEach(AGame::delete);
        if (set.isEmpty()) delete(kept);
      } catch (IOException cannotWrite) {
        throw new UncheckedIOException(cannotWrite);
      }
    }
  }

  /** A set is published whole as the next numbered folder: the highest one is what is kept now. */
  private static Optional<Path> current(Path set) {
    return filesIn(set, version -> version.getFileName().toString().matches("\\d+"))
        .max(Comparator.comparingLong(version -> Long.parseLong(version.getFileName().toString())));
  }

  private static List<Path> partsOf(Path set) {
    return current(set).stream().flatMap(version -> filesIn(version, any -> true)).toList();
  }

  private static void delete(Path tree) {
    if (!Files.exists(tree)) return;
    try (Stream<Path> all = Files.walk(tree)) {
      for (Path path : all.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(path);
      }
    } catch (IOException cannotDelete) {
      throw new UncheckedIOException(cannotDelete);
    }
  }

  private static String stem(Path file) {
    return file.getFileName().toString().replaceFirst("\\.[^.]*$", "");
  }

  private static Path within(Path folder, String name) {
    Path inside = folder.resolve(name).normalize();
    if (folder.normalize().equals(inside.getParent())) return inside;
    throw new IllegalArgumentException(name + " is not a name inside " + folder);
  }

  private static Predicate<Path> named(String stem, String kind) {
    return file -> file.getFileName().toString().equalsIgnoreCase(stem + "." + kind);
  }

  private static Stream<Path> filesIn(Path folder, Predicate<Path> wanted) {
    if (!Files.isDirectory(folder)) return Stream.empty();
    try (Stream<Path> files = Files.list(folder)) {
      return files.filter(wanted).sorted().toList().stream();
    } catch (IOException unreadable) {
      throw new UncheckedIOException(unreadable);
    }
  }

  /** Read whole at once: a set kept again takes these files away. */
  private static GameData kept(Path version, String kind, String name) {
    Map<Path, byte[]> parts = filesIn(version, any -> true).collect(Collectors.toMap(part -> part, AGame::read));
    return found(version.resolve("set." + kind), Optional.empty(), name, "kept", () -> parts.keySet().stream(), parts::get);
  }

  /** A datum, with the way to see what is in its place: what shares the name of its file there comes with it. */
  private static GameData found(Path file, Optional<Path> handed, String name, String origin, Supplier<Stream<Path>> place, Function<Path, byte[]> bytes) {
    return new GameData() {
      @Override
      public String name() {
        return name;
      }

      @Override
      public String origin() {
        return origin;
      }

      @Override
      public byte[] content() {
        return Objects.requireNonNullElseGet(bytes.apply(file), () -> new byte[0]);
      }

      @Override
      public <T> Optional<T> fileHandedTo(Function<Path, T> whoReadsIt) {
        return handed.map(whoReadsIt);
      }

      @Override
      public Optional<byte[]> with(String kind) {
        return place.get().filter(named(stem(file), kind)).findFirst().map(bytes);
      }

      @Override
      public Set<String> companions() {
        return place.get().map(other -> other.getFileName().toString())
            .filter(other -> other.contains(".") && stem(Path.of(other)).equalsIgnoreCase(stem(file)))
            .map(other -> other.substring(other.lastIndexOf('.') + 1).toLowerCase()).collect(Collectors.toSet());
      }
    };
  }

  private static byte[] read(Path file) {
    try {
      return Files.readAllBytes(file);
    } catch (IOException unreadable) {
      throw new UncheckedIOException(unreadable);
    }
  }

  /** The game's own folder; what was kept by content before anyone recognised it moves to the catalogue's id. */
  private Path folder(Optional<String> known, String content) {
    Path games = Configuration.home().toPath().resolve("games");
    Path byContent = games.resolve(content);
    return known.map(id -> movedTo(byContent, games.resolve(id))).orElse(byContent);
  }

  /** Each set moves whole, under a new name when another one has its own. */
  private static Path movedTo(Path before, Path now) {
    filesIn(before, Files::isDirectory).forEach(kind -> filesIn(kind, Files::isDirectory).forEach(set -> {
      Path there = Stream.iterate("", prefix -> "other-" + prefix)
          .map(prefix -> now.resolve(kind.getFileName()).resolve(prefix + set.getFileName()))
          .filter(taken -> partsOf(taken).isEmpty() || holdsTheSame(taken, set)).findFirst().orElseThrow();
      if (partsOf(set).isEmpty() || !partsOf(there).isEmpty()) {
        delete(set);
        return;
      }
      delete(there);
      try {
        Files.createDirectories(there.getParent());
        Files.move(set, there, StandardCopyOption.ATOMIC_MOVE);
      } catch (IOException cannotMove) {
        throw new UncheckedIOException(cannotMove);
      }
    }));
    return now;
  }

  private static boolean holdsTheSame(Path there, Path set) {
    List<Path> mine = partsOf(set);
    return mine.size() == partsOf(there).size() && partsOf(there).stream().allMatch(theirs -> mine.stream().anyMatch(part -> {
      try {
        return part.getFileName().equals(theirs.getFileName()) && Files.mismatch(part, theirs) == -1;
      } catch (IOException unreadable) {
        throw new UncheckedIOException(unreadable);
      }
    }));
  }

  private String keyOf(TheGame game) {
    return game.inTheCatalogue().map(InTheCatalogue::id).orElseGet(() -> game.fileHandedTo(this::keyOf));
  }

  /** What a game's data is kept by: the catalogue's id when someone recognises it, else the content of its file. */
  private String keyOf(Path file) {
    return catalogued.isEmpty() && file.equals(real()) ? id().orElseGet(this::contentKey) : recognised(file).orElseGet(() -> byContent(file));
  }

  private String contentKey() {
    if (contentKey == null) contentKey = byContent(real());
    return contentKey;
  }

  /** Only a yes is remembered: a game nobody knows today may be known later, and what it kept moves then. */
  private synchronized Optional<String> id() {
    id = id.or(() -> recognised(real()));
    return id;
  }

  private Optional<String> recognised(Path file) {
    return recognisers.stream().map(who -> who.keyOf(file)).flatMap(Optional::stream).findFirst();
  }

  private static String byContent(Path file) {
    try {
      return "sha256-" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(read(file)));
    } catch (NoSuchAlgorithmException everyJavaHasIt) {
      throw new IllegalStateException(everyJavaHasIt);
    }
  }
}
