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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import com.fpetrola.oozx.speccy.media.Download;
import com.fpetrola.oozx.speccy.media.DownloadAndUnzip;

import com.sun.net.httpserver.HttpServer;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.FileTime;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.io.UncheckedIOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.stream.Stream;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Whatever is chosen, a path, a zip, a recording or an address, comes back as one game that knows its real file and what plugins have of it. */
class ShelfTest {

  @TempDir
  Path disk;

  private String home;

  @BeforeEach
  void aHomeOfItsOwn() {
    home = System.getProperty("user.home");
    System.setProperty("user.home", disk.resolve("home").toString());
  }

  private final Map<String, byte[]> served = new ConcurrentHashMap<>();
  private final AtomicInteger asked = new AtomicInteger();
  private HttpServer server;

  /** What is served answers 200; anything else is a server with a problem of its own. */
  private String address(String pathAndQuery) throws IOException {
    if (server == null) {
      server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      server.createContext("/", exchange -> {
        asked.incrementAndGet();
        byte[] body = served.get(exchange.getRequestURI().toString());
        if (body != null && (new String(body, StandardCharsets.ISO_8859_1).startsWith("<html")
            || exchange.getRequestURI().toString().contains("mislabelled"))) {
          exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        }
        exchange.sendResponseHeaders(body == null ? 503 : 200, body == null ? -1 : body.length);
        if (body != null) exchange.getResponseBody().write(body);
        exchange.close();
      });
      server.start();
    }
    return "http://127.0.0.1:" + server.getAddress().getPort() + pathAndQuery;
  }

  @AfterEach
  void theRealHomeBack() {
    if (server != null) server.stop(0);
    System.setProperty("user.home", home);
  }

  /** Says which game a file is by its content, as a catalogue would: here a few bytes name it. */
  private static final class ByContent implements WhoTheGameIs {
    @Override
    public Optional<String> keyOf(Path file) {
      try {
        String content = Files.readString(file, StandardCharsets.ISO_8859_1);
        return content.startsWith("exolon") ? Optional.of("0001720") : Optional.empty();
      } catch (IOException unreadable) {
        return Optional.empty();
      }
    }
  }

  /** A recording carries its snapshot: here the snapshot is a file of the same name beside it. */
  private static final class RecordingCarrier implements Carrier {
    @Override
    public List<Path> takenOutOf(Path file) {
      if (!file.getFileName().toString().endsWith(".rzx")) return List.of();
      return List.of(file.resolveSibling(file.getFileName().toString().replace(".rzx", ".z80")));
    }
  }

  private Shelf games(WhoTheGameIs who, Carrier... carriers) {
    return new ShelfHere(List.of(who), List.of(carriers), List.of());
  }

  private Shelf games() {
    return games(new ByContent(), new RecordingCarrier());
  }

  private Path file(String name, String content) throws IOException {
    Path file = disk.resolve(name);
    Files.createDirectories(file.getParent());
    return Files.writeString(file, content, StandardCharsets.ISO_8859_1);
  }

  private Path zip(String name, Map<String, String> entries) throws IOException {
    Path zip = disk.resolve(name);
    try (OutputStream out = Files.newOutputStream(zip); ZipOutputStream packed = new ZipOutputStream(out)) {
      for (Map.Entry<String, String> entry : entries.entrySet()) {
        packed.putNextEntry(new ZipEntry(entry.getKey()));
        packed.write(entry.getValue().getBytes(StandardCharsets.ISO_8859_1));
        packed.closeEntry();
      }
    }
    return zip;
  }

  private static String nameOfTheFile(TheGame game) {
    return game.fileHandedTo(file -> file.getFileName().toString());
  }

  @Test
  void theShelfOfThisMachineWorksWithNoPluginHere() throws IOException {
    Path zip = zip("exolon.tap.zip", Map.of("exolon.tap", "exolon tape"));
    assertEquals("exolon.tap", nameOfTheFile(Shelf.create().of(zip.toString())));
  }

  public static final class OnlyKnownOnDisk implements SnapshotOnFile {
    @Override
    public boolean reads(java.io.File file) {
      return file.getName().endsWith(".onfile");
    }

    @Override
    public Optional<byte[]> ram(byte[] file) {
      return Optional.of(file);
    }
  }

  @Test
  void whatAFormatDoesNotSayOfItsFileIsAllInSightAndCalledByItsName() {
    SnapshotOnFile format = new OnlyKnownOnDisk();
    byte[] file = {1};
    assertArrayEquals(file, format.ramInSight(file).orElseThrow());
    assertEquals("OnlyKnownOnDisk", format.label());
  }

  @Test
  void aFormatThatOnlyKnowsTheFileIsEnoughToChooseItOutOfAZip() throws IOException {
    Path zip = zip("exolon.zip", Map.of("exolon.tap", "exolon tape", "exolon.onfile", "exolon"));
    assertEquals("exolon.onfile", nameOfTheFile(games().of(zip.toString())));
  }

  @Test
  void aSnapshotIsItsOwnRealFile() throws IOException {
    Path snapshot = file("games/exolon.z80", "exolon 48");
    assertEquals(snapshot, games().of(snapshot.toString()).fileHandedTo(file -> file));
  }

  @Test
  void aZipGivesTheEntryWorthLoadingUnpacked() throws IOException {
    Path zip = zip("exolon.tap.zip", Map.of("readme.txt", "hello", "exolon.tap", "exolon tape"));
    TheGame game = games().of(zip.toString());
    assertEquals("exolon.tap", nameOfTheFile(game));
    assertEquals("exolon tape", game.fileHandedTo(ShelfTest::read));
  }

  @Test
  void aRecordingGivesItsSnapshotAndIsTheSameGameAsThatSnapshotAlone() throws IOException {
    file("recordings/exolon.z80", "exolon 48");
    Path recording = file("recordings/exolon.rzx", "a recording");
    Path alone = file("elsewhere/exolon.sna", "exolon 48");
    TheGame recorded = games().of(recording.toString());
    assertEquals("exolon.z80", nameOfTheFile(recorded));
    assertTrue(recorded.isTheSameAs(games().of(alone.toString())));
  }

  @Test
  void twoDifferentGamesAreNotTheSame() throws IOException {
    TheGame exolon = games().of(file("a/exolon.z80", "exolon").toString());
    TheGame other = games().of(file("a/other.z80", "something else").toString());
    assertFalse(exolon.isTheSameAs(other));
  }

  @Test
  void whatAPluginKeepsForAGameIsFoundFromAnyCopyOfIt() throws IOException {
    games().of(file("one/exolon.z80", "exolon").toString()).keep("gfx", "exolon", Map.of("gfx", new byte[] {1, 2}));
    List<GameData> found = games().of(file("two/exolon.sna", "exolon").toString()).dataOf("gfx");
    assertEquals(1, found.size());
    assertEquals("exolon", found.get(0).name());
    assertArrayEquals(new byte[] {1, 2}, found.get(0).content());
  }

  @Test
  void whatIsBesideTheChosenFileIsDataOfTheGame() throws IOException {
    file("games/exolon.gfx", "colours");
    file("games/other.gfx", "not these");
    List<GameData> found = games().of(file("games/exolon.z80", "exolon").toString()).dataOf("gfx");
    assertEquals(List.of("exolon.gfx"), found.stream().map(GameData::name).toList());
  }

  @Test
  void whatTheZipBringsWithTheGameIsDataOfTheGame() throws IOException {
    Path zip = zip("exolon.zip", Map.of("exolon.z80", "exolon", "exolon.gfx", "colours"));
    List<GameData> found = games().of(zip.toString()).dataOf("gfx");
    assertEquals(List.of("colours"), found.stream().map(data -> new String(data.content(), StandardCharsets.ISO_8859_1)).toList());
  }

  @Test
  void eachDataSaysWhereItCameFromSoThePersonCanBeTold() throws IOException {
    file("games/exolon.gfx", "colours");
    TheGame game = games().of(file("games/exolon.z80", "exolon").toString());
    game.keep("gfx", "chosen", Map.of("gfx", new byte[] {3}));
    assertEquals(List.of("beside", "kept"), game.dataOf("gfx").stream().map(GameData::origin).sorted().toList());
  }

  @Test
  void aGameNobodyRecognisesKeepsByContentAndMovesItsDataWhenItIsRecognised() throws IOException {
    Path unknown = file("games/mystery.z80", "mystery");
    WhoTheGameIs nobody = file -> Optional.empty();
    games(nobody).of(unknown.toString()).keep("gfx", "mystery", Map.of("gfx", new byte[] {4}));
    WhoTheGameIs recognises = file -> Optional.of("0009999");
    assertEquals(1, games(recognises).of(unknown.toString()).dataOf("gfx").size());
    assertEquals(1, games(recognises).of(file("other/copy.z80", "mystery").toString()).dataOf("gfx").size());
  }

  @Test
  void aSourceOfAPluginsOwnAddsItsDataWithoutTouchingTheCore() throws IOException {
    GameDataSource remote = (key, kind) -> List.of(new GameData() {
      @Override
      public String name() {
        return key + "." + kind;
      }

      @Override
      public String origin() {
        return "remote";
      }

      @Override
      public boolean isHere() {
        return false;
      }

      @Override
      public byte[] content() {
        throw new AssertionError("listing what a game has brought it down");
      }
    });
    Shelf games = new ShelfHere(List.of(new ByContent()), List.of(), List.of(remote));
    file("games/exolon.gfx", "colours");
    List<GameData> found = games.of(file("games/exolon.z80", "exolon").toString()).dataOf("gfx");
    assertEquals(List.of("exolon.gfx here", "0001720.gfx away"),
        found.stream().map(data -> data.name() + (data.isHere() ? " here" : " away")).toList());
  }

  @Test
  void anAddressIsBroughtDownOnceAndThenFoundWithoutIt() throws IOException {
    String address = address("/exolon.z80");
    served.put("/exolon.z80", bytes("exolon"));
    assertEquals("exolon", games().of(address).fileHandedTo(ShelfTest::read));
    served.clear();
    assertEquals("exolon", games().of(address).fileHandedTo(ShelfTest::read));
    assertEquals(1, asked.get());
  }

  @Test
  void aZipOfThisDiskThatChangedIsTakenOutAgain() throws IOException {
    String address = zip("exolon.zip", Map.of("exolon.z80", "old")).toUri().toString();
    assertEquals("old", games().of(address).fileHandedTo(ShelfTest::read));
    zip("exolon.zip", Map.of("exolon.z80", "new"));
    assertEquals("new", games().of(address).fileHandedTo(ShelfTest::read));
  }

  private static List<String> named(TheGame game, String kind) {
    return game.dataOf(kind).stream().map(data -> data.origin() + " " + data.name()).toList();
  }

  private static String companion(GameData data, String kind) {
    return data.with(kind).map(content -> new String(content, StandardCharsets.ISO_8859_1)).orElse("none");
  }

  @Test
  void whatTheEnvelopeBringsIsInsideWhateverItIsCalled() throws IOException {
    Path zip = zip("exolon.zip", Map.of("exolon.z80", "exolon", "extras/colours.gfx", "colours", "extras/colours.cfg", "setup"));
    GameData colours = games().of(zip.toString()).dataOf("gfx").get(0);
    assertEquals("inside colours.gfx", colours.origin() + " " + colours.name());
    assertEquals("setup", companion(colours, "cfg"));
    assertEquals("none", companion(colours, "gf0"));
  }

  @Test
  void whatAnAddressBringsIsInsideAndNotBeside() throws IOException {
    served.put("/exolon.zip", zipped(Map.of("exolon.z80", "exolon", "exolon.gfx", "colours")));
    String address = address("/exolon.zip");
    assertEquals(List.of("inside exolon.gfx"), named(games().of(address), "gfx"));
    assertEquals(List.of("inside exolon.gfx"), named(games().of(address), "gfx"));
  }

  @Test
  void besideIsLookedForByTheChosenNameAndTheRealOne() throws IOException {
    Path zip = zip("exolon.tap.zip", Map.of("exolon.tap", "exolon"));
    file("exolon.gfx", "real name");
    file("exolon.tap.gfx", "chosen name");
    file("exolon.cfg", "setup");
    TheGame game = games().of(zip.toString());
    assertEquals(List.of("beside exolon.tap.gfx", "beside exolon.gfx"), named(game, "gfx"));
    assertEquals("setup", companion(game.dataOf("gfx").get(1), "cfg"));
  }

  @Test
  void whatWasKeptComesWithWhatWasKeptUnderItsName() throws IOException {
    TheGame game = games().of(file("games/exolon.z80", "exolon").toString());
    game.keep("gfx", "chosen", Map.of("gfx", new byte[] {3}, "cfg", bytes("setup")));
    assertEquals("setup", companion(game.dataOf("gfx").get(0), "cfg"));
  }

  @Test
  void theRecordingThatWasOpenedIsDataOfItsGame() throws IOException {
    file("recordings/exolon.z80", "exolon");
    Path recording = file("recordings/exolon.rzx", "a recording");
    assertEquals(List.of("beside exolon.rzx"), named(games().of(recording.toString()), "rzx"));
    served.put("/parts.zip", zipped(Map.of("one.rzx", "1", "two.rzx", "2", "one.z80", "exolon", "two.z80", "exolon")));
    assertEquals(List.of("inside one.rzx", "inside two.rzx"), named(games().of(address("/parts.zip")), "rzx"));
    Path zip = zip("mine.zip", Map.of("part.rzx", "1", "part.z80", "exolon"));
    assertEquals(List.of("inside part.rzx"), named(games().of(zip.toString()), "rzx"));
  }

  @Test
  void aCompanionTheZipNoLongerHoldsDoesNotComeAlong() throws IOException {
    Path zip = zip("exolon.zip", Map.of("exolon.z80", "exolon", "day.gfx", "d", "day.gf0", "old"));
    assertEquals("old", companion(games().of(zip.toString()).dataOf("gfx").get(0), "gf0"));
    zip("exolon.zip", Map.of("exolon.z80", "exolon", "day.gfx", "d"));
    assertEquals("none", companion(games().of(zip.toString()).dataOf("gfx").get(0), "gf0"));
  }

  @Test
  void aZipCutShortLeavesNothingAndIsAskedForAgain() throws IOException {
    Map<String, String> entries = new java.util.LinkedHashMap<>();
    entries.put("exolon.tap", "exolon tape");
    entries.put("exolon.gfx", "colours");
    byte[] whole = zipped(entries);
    int second = new String(whole, StandardCharsets.ISO_8859_1).indexOf("PK\3\4", 4);
    served.put("/exolon.zip", java.util.Arrays.copyOf(whole, second));
    String address = address("/exolon.zip");
    assertThrows(RuntimeException.class, () -> nameOfTheFile(games().of(address)));
    served.put("/exolon.zip", whole);
    assertEquals(1, games().of(address).dataOf("gfx").size());
  }

  @Test
  void aWebPageSentInPlaceOfAGameIsRefused() throws IOException {
    served.put("/exolon.z80", bytes("<html>not found</html>"));
    String address = address("/exolon.z80");
    RuntimeException refused = assertThrows(RuntimeException.class, () -> nameOfTheFile(games().of(address)));
    assertTrue(refused.getMessage().contains("web page"), refused.getMessage());
    served.put("/exolon.z80", bytes("exolon"));
    assertEquals("exolon", games().of(address).fileHandedTo(ShelfTest::read));
  }

  @Test
  void aPageAskedForAsAPageComesDown() throws IOException {
    served.put("/list.html", bytes("<html>list</html>"));
    assertEquals("<html>list</html>",
        new String(DownloadAndUnzip.downloadFile(java.net.URI.create(address("/list.html")).toURL()), StandardCharsets.ISO_8859_1));
  }

  @Test
  void aGameLabelledAsAWebPageComesDown() throws IOException {
    served.put("/mislabelled.tap", bytes("tape"));
    assertEquals("tape",
        new String(DownloadAndUnzip.downloadFile(java.net.URI.create(address("/mislabelled.tap")).toURL()), StandardCharsets.ISO_8859_1));
  }

  @Test
  void aWebPageWithBlanksAndAByteOrderMarkBeforeItIsStillRefused() throws IOException {
    served.put("/mislabelled.z80", bytes("\u00ef\u00bb\u00bf \r\n\t<!DOCTYPE html>"));
    String address = address("/mislabelled.z80");
    assertThrows(RuntimeException.class, () -> nameOfTheFile(games().of(address)));
  }

  @Test
  void aSetAlreadyThereUnderTheIdIsNotKeptTwice() throws IOException {
    Path unknown = file("games/mystery.z80", "mystery");
    Map<String, byte[]> set = Map.of("gfx", bytes("gfx"), "cfg", bytes("cfg"));
    games(file -> Optional.empty()).of(unknown.toString()).keep("gfx", "night", set);
    games(file -> Optional.of("0009999")).of(file("games/other.z80", "other").toString()).keep("gfx", "night", set);
    assertEquals(1, games(file -> Optional.of("0009999")).of(unknown.toString()).dataOf("gfx").size());
  }

  @Test
  void whatTheFileCarriesComesBeforeWhatIsBesideIt() throws IOException {
    Path carried = file("out/exolon.gfx", "inside");
    Path chosen = file("games/exolon.ezx", "exolon");
    file("games/exolon.gfx", "beside");
    Carrier snapshot = file -> file.toString().endsWith(".ezx") ? List.of(carried) : List.of();
    assertEquals(List.of("inside exolon.gfx", "beside exolon.gfx"),
        named(games(new ByContent(), snapshot).of(chosen.toString()), "gfx"));
  }

  @Test
  void theContentOfAGameIsReadForItsKeyOnlyOnce() throws IOException {
    Path unknown = file("games/mystery.z80", "mystery");
    TheGame game = games(file -> Optional.empty()).of(unknown.toString());
    game.keep("gfx", "day", Map.of("gfx", bytes("mine")));
    Files.writeString(unknown, "another content");
    assertEquals(1, game.dataOf("gfx").stream().filter(data -> data.origin().equals("kept")).count());
  }

  @Test
  void aGameRecognisedLaterMovesWhatItKeptAndIsAskedAboutOnceEachTime() throws IOException {
    AtomicReference<Optional<String>> id = new AtomicReference<>(Optional.empty());
    AtomicInteger questions = new AtomicInteger();
    TheGame game = games(file -> {
      questions.incrementAndGet();
      return id.get();
    }).of(file("games/mystery.z80", "mystery").toString());
    game.keep("gfx", "day", Map.of("gfx", bytes("mine")));
    id.set(Optional.of("0009999"));
    questions.set(0);
    assertEquals(1, game.dataOf("gfx").size());
    assertEquals(1, questions.get());
    assertTrue(Files.exists(disk.resolve("home/.oozx/games/0009999/gfx/day")));
  }

  @Test
  void aSetKeptAgainReplacesTheWholeOfTheOneBefore() throws IOException {
    TheGame game = games().of(file("games/exolon.z80", "exolon").toString());
    game.keep("gfx", "day", Map.of("gfx", bytes("old"), "cfg", bytes("old setup")));
    game.keep("gfx", "day", Map.of("gfx", bytes("new")));
    GameData kept = game.dataOf("gfx").get(0);
    assertEquals("day new none " + Set.of("gfx"), kept.name() + " " + new String(kept.content(), StandardCharsets.ISO_8859_1)
        + " " + companion(kept, "cfg") + " " + kept.companions());
    game.keep("gfx", "day", Map.of());
    assertEquals(List.of(), game.dataOf("gfx"));
    assertFalse(Files.exists(disk.resolve("home/.oozx/games/0001720/gfx/day")));
  }

  @Test
  void aPluginKeepsItsOwnKindWithoutItBeingTheGamesColours() throws IOException {
    TheGame game = games().of(file("games/exolon.z80", "exolon").toString());
    game.keep("spec256", "night", Map.of("gfx", bytes("colours"), "cfg", bytes("setup"), "gf0", bytes("plane")));
    assertEquals(List.of(), game.dataOf("gfx"));
    GameData set = game.dataOf("spec256").get(0);
    assertEquals("night 0 colours setup", set.name() + " " + set.content().length + " " + companion(set, "gfx") + " " + companion(set, "cfg"));
    assertEquals(Set.of("gfx", "cfg", "gf0"), set.companions());
    game.keep("spec256", "night", Map.of("cfg", bytes("another setup")));
    assertEquals("setup", companion(set, "cfg"));
    assertEquals(Set.of("gfx", "cfg", "gf0"), set.companions());
  }

  @Test
  void whatAnInterruptedKeepLeftIsNotData() throws IOException {
    TheGame game = games().of(file("games/exolon.z80", "exolon").toString());
    game.keep("gfx", "day", Map.of("gfx", bytes("previous"), "cfg", bytes("its setup")));
    file("home/.oozx/games/0001720/gfx/day/1234.keeping/set.gfx", "half");
    file("home/.oozx/games/0001720/gfx/night/1234.keeping/set.gfx", "half");
    assertEquals(List.of("kept day"), named(game, "gfx"));
    assertEquals("its setup", companion(game.dataOf("gfx").get(0), "cfg"));
    game.keep("gfx", "day", Map.of("gfx", bytes("new")));
    assertEquals("new", new String(game.dataOf("gfx").get(0).content(), StandardCharsets.ISO_8859_1));
    try (Stream<Path> versions = Files.list(disk.resolve("home/.oozx/games/0001720/gfx/day"))) {
      assertEquals(1, versions.count());
    }
  }

  @Test
  void everyDataTellsWhatComesWithItThatCanBeRead() throws IOException {
    Path zip = zip("exolon.zip", Map.of("exolon.z80", "exolon", "day/colours.gfx", "day", "day/colours.gf0", "day0"));
    file("exolon.gfx", "beside");
    Path unreadable = file("exolon.cfg", "setup");
    TheGame game = games().of(zip.toString());
    game.keep("gfx", "mine", Map.of("gfx", bytes("mine"), "b00", bytes("back")));
    Files.setPosixFilePermissions(unreadable, Set.of());
    assertEquals(List.of("inside [gf0, gfx]", "beside [gfx, zip]", "kept [b00, gfx]"), game.dataOf("gfx").stream()
        .map(data -> data.origin() + " " + new TreeSet<>(data.companions())).toList());
  }

  private static List<String> handed(TheGame game, String kind) {
    return game.dataOf(kind).stream()
        .map(data -> data.fileHandedTo(ShelfTest::textOf).orElse("no file")).toList();
  }

  private static String textOf(Path file) {
    try {
      return Files.readString(file, StandardCharsets.ISO_8859_1);
    } catch (IOException unreadable) {
      throw new UncheckedIOException(unreadable);
    }
  }

  @Test
  void eachTapeOfAZipHandsItsOwnFileThatStaysForTheNextTime() throws IOException {
    Path zip = zip("sides.zip", Map.of("a.tap", "side a", "b.tap", "side b"));
    TheGame game = games().of(zip.toString());
    assertEquals(List.of("side a", "side b"), handed(game, "tap"));
    List<Path> first = game.dataOf("tap").stream().flatMap(data -> data.fileHandedTo(file -> file).stream()).toList();
    assertEquals(first, games().of(zip.toString()).dataOf("tap").stream()
        .flatMap(data -> data.fileHandedTo(file -> file).stream()).toList());
  }

  @Test
  void aTapeAndADiskOfAZipHandEachItsOwn() throws IOException {
    TheGame game = games().of(zip("both.zip", Map.of("game.tap", "tape", "game.trd", "disk")).toString());
    assertEquals(List.of("tape"), handed(game, "tap"));
    assertEquals(List.of("disk"), handed(game, "trd"));
  }

  @Test
  void aTapeBesideTheChosenFileHandsItsOwn() throws IOException {
    file("games/exolon.tap", "tape beside");
    assertEquals(List.of("tape beside"), handed(games().of(file("games/exolon.z80", "exolon").toString()), "tap"));
  }

  @Test
  void whatIsInsideASnapshotOrKeptIsInNoFileToHand() throws IOException {
    Path taken = file("taken/exolon.tap", "exolon tape");
    Carrier snapshot = file -> file.toString().endsWith(".z80") ? List.of(taken) : List.of();
    TheGame game = games(new ByContent(), snapshot).of(file("games/exolon.z80", "exolon").toString());
    game.keep("tap", "saved", Map.of("tap", bytes("kept tape")));
    assertEquals(List.of("no file", "no file"), handed(game, "tap"));
  }

  @Test
  void whatComesWithTheGameIsNotReadUntilAskedFor() throws IOException {
    Path zip = zip("exolon.zip", Map.of("exolon.z80", "exolon"));
    Path beside = file("exolon.gfx", "beside");
    GameData found = games().of(zip.toString()).dataOf(name -> name.endsWith(".gfx")).get(0);
    Files.writeString(beside, "changed since");
    assertEquals("changed since", new String(found.content(), StandardCharsets.ISO_8859_1));
  }

  @Test
  void aFileAddressIsAFileOfThisDisk() throws IOException {
    Path zip = zip("with space.zip", Map.of("game.z80", "zipped"));
    file("with space.gfx", "beside");
    Path tape = file("my tape.tap", "recorded");
    for (Function<Path, String> address : List.<Function<Path, String>>of(
        path -> path.toFile().toURI().toString(), path -> path.toUri().toString())) {
      TheGame game = games().of(address.apply(zip));
      assertEquals("zipped", game.fileHandedTo(ShelfTest::read));
      assertEquals(List.of("beside with space.gfx"), named(game, "gfx"));
      assertEquals(tape, games().of(address.apply(tape)).fileHandedTo(file -> file));
    }
  }

  @Test
  void aFileAddressWrittenWithoutEscapesOpensToo() throws IOException {
    Path tape = file("100% my tape #1.tap", "recorded");
    assertEquals(tape, games().of("file:" + tape).fileHandedTo(file -> file));
    assertEquals(tape, games().of("file://" + tape).fileHandedTo(file -> file));
    assertEquals(Optional.of(Path.of("C:\\game.z80")), Download.of("C:\\game.z80").onThisDisk());
    assertEquals(Optional.empty(), Download.of("http://host/a game.zip?id=1").onThisDisk());
  }

  @Test
  void askingWhetherAFileAddressIsOfThisDiskNeverFails() {
    assertEquals(Optional.of(Path.of("/gone x.rzx")), Download.of("file:/gone x.rzx").onThisDisk());
    assertEquals(Optional.of(Path.of("gone x.rzx")), Download.of("file:gone x.rzx").onThisDisk());
    assertEquals(Optional.of(Path.of("/server/x.rzx")), Download.of("file://server/x.rzx").onThisDisk());
    assertEquals(Optional.of(Path.of("/tmp/x.rzx")), Download.of("file://LocalHost/tmp/x.rzx").onThisDisk());
    assertEquals(Optional.of(Path.of("/gone 100%.rzx")), Download.of("file:/gone%20100%.rzx").onThisDisk());
  }

  @Test
  void whatCannotBeReadBesideTheGameIsNotThere() throws IOException {
    Path zip = zip("exolon.zip", Map.of("exolon.z80", "exolon"));
    Files.setPosixFilePermissions(file("exolon.gfx", "shut"), Set.of());
    TheGame game = games().of(zip.toString());
    assertEquals(List.of(), named(game, "gfx"));
    assertEquals(List.of(), game.dataOf(name -> name.endsWith(".gfx")));
  }

  @Test
  void whatGoesAwayBeforeItIsReadSaysSo() throws IOException {
    Path zip = zip("exolon.zip", Map.of("exolon.z80", "exolon"));
    Path beside = file("exolon.gfx", "beside");
    GameData found = games().of(zip.toString()).dataOf("gfx").get(0);
    Files.delete(beside);
    assertThrows(UncheckedIOException.class, found::content);
  }

  @Test
  void whatComesWithTheGameCanBeAskedForByARuleAboutItsName() throws IOException {
    Path zip = zip("exolon.zip", Map.of("exolon.z80", "exolon", "rom0.gfx", "zero", "other.gfx", "other"));
    file("rom1.gfx", "one");
    TheGame game = games().of(zip.toString());
    game.keep("gfx", "rom2", Map.of("gfx", bytes("two")));
    assertEquals(List.of("inside rom0.gfx", "beside rom1.gfx"), game.dataOf(name -> name.matches("rom\\d\\.gfx")).stream()
        .map(data -> data.origin() + " " + data.name()).toList());
  }

  @Test
  void twoAskingAtOnceWhenAGameIsFirstRecognisedLoseNothing() throws Exception {
    ExecutorService askers = Executors.newFixedThreadPool(4);
    try {
      for (int round = 0; round < 50; round++) {
        String key = "000" + round;
        Path unknown = file("games/mystery" + round + ".z80", "mystery" + round);
        TheGame before = games(file -> Optional.empty()).of(unknown.toString());
        for (int set = 0; set < 10; set++) before.keep("gfx", "set" + set, Map.of("gfx", bytes("mine")));
        TheGame one = games(file -> Optional.of(key)).of(unknown.toString());
        TheGame other = games(file -> Optional.of(key)).of(unknown.toString());
        CyclicBarrier together = new CyclicBarrier(4);
        for (Future<Integer> answer : askers.invokeAll(Stream.of(one, one, other, other).<Callable<Integer>>map(game -> () -> {
          together.await();
          return game.dataOf("gfx").size();
        }).toList())) {
          assertEquals(10, answer.get(), "round " + round);
        }
      }
    } finally {
      askers.shutdown();
    }
  }

  @Test
  void whatThePersonKeptInTheFolderOfAZipStaysAndIsNotWhatTheZipBrought() throws IOException {
    Path zip = zip("two.zip", Map.of("a.z80", "old", "a.gfx", "colours"));
    nameOfTheFile(games().of(zip.toString()));
    Path folder = DownloadAndUnzip.placeFor(zip.toUri().toString());
    Path saved = Files.writeString(folder.resolve("mine.pok"), "mine");
    Path link = Files.createSymbolicLink(folder.resolve("link.pok"), saved);
    zip("two.zip", Map.of("a.z80", "new"));
    TheGame again = games().of(zip.toString());
    assertEquals("new", again.fileHandedTo(ShelfTest::read));
    assertTrue(Files.exists(saved) && Files.isSymbolicLink(link));
    assertEquals(List.of(), named(again, "gfx"));
    assertEquals(List.of(), named(again, "pok"));
  }

  @Test
  void twoFirstLoadsAtOnceOfAZipOfAnAddressBothGetAllOfIt() throws Exception {
    Map<String, String> parts = new java.util.HashMap<>();
    for (int part = 0; part < 500; part++) parts.put(part + ".z80", "x");
    byte[] many = Files.readAllBytes(zip("many.zip", parts));
    ExecutorService other = Executors.newSingleThreadExecutor();
    try {
      for (int round = 0; round < 4; round++) {
        served.put("/" + round + "/many.zip", many);
        String address = address("/" + round + "/many.zip");
        Future<List<Path>> first = other.submit(() -> loadableOf(address));
        File folder = DownloadAndUnzip.placeFor(address).toFile();
        while (!first.isDone() && (folder.list() == null || folder.list().length == 0)) Thread.onSpinWait();
        assertEquals(500, loadableOf(address).size(), "round " + round);
        first.get();
      }
    } finally {
      other.shutdown();
    }
  }

  @Test
  void whatThePersonSavedInTheFolderOfADownloadedZipIsNotWhatItBrought() throws IOException {
    served.put("/two.zip", Files.readAllBytes(zip("two.zip", Map.of("game.z80", "game"))));
    String address = address("/two.zip");
    nameOfTheFile(games().of(address));
    Files.writeString(DownloadAndUnzip.placeFor(address).resolve("0mine.z80"), "mine");
    served.clear();
    assertEquals("game.z80", nameOfTheFile(games().of(address)));
    assertEquals(1, asked.get());
  }

  @Test
  void aZipBroughtBeforeWhatItHeldWasNotedOpensWithoutBeingAskedForAgain() throws IOException {
    String address = address("/old.zip");
    Path folder = Files.createDirectories(DownloadAndUnzip.placeFor(address));
    Files.writeString(folder.resolve("game.z80"), "game");
    assertEquals("game.z80", nameOfTheFile(games().of(address)));
    assertEquals(0, asked.get());
  }

  @Test
  void aDownloadGivesAllThatTheAddressBroughtLoadableOrNot() throws IOException {
    served.put("/all.zip", Files.readAllBytes(zip("all.zip", Map.of("game.z80", "game", "game.pok", "pokes"))));
    String address = address("/all.zip");
    Path folder = DownloadAndUnzip.placeFor(address);
    assertEquals(List.of(folder.resolve("game.pok"), folder.resolve("game.z80")), Download.of(address).brought());
  }

  @Test
  void whoeverTakesAFileOnTheWayToTheGameIsAskedFromTheOutsideInAndNotTheOtherParts() throws IOException {
    Path zip = zip("two.zip", Map.of("a.z80", "a", "b.z80", "b"));
    List<String> asked = new java.util.ArrayList<>();
    TheGame game = games().of(zip.toString(), parts -> "b.z80");
    assertEquals(Optional.empty(), game.offeredTo(file -> {
      asked.add(file.getFileName().toString());
      return Optional.empty();
    }));
    assertEquals(List.of("two.zip", "b.z80"), asked);
    assertEquals(Optional.of("two.zip"), game.offeredTo(file -> Optional.of(file.getFileName().toString())));
  }

  @Test
  void thePartIsTheOneChosenAmongSeveralAndIsToldWithoutBringingAnything() throws IOException {
    Path zip = zip("sides.zip", Map.of("a.z80", "a", "b.z80", "b"));
    TheGame game = games().of(zip.toString(), parts -> "b.z80");
    assertEquals(Optional.empty(), game.part());
    nameOfTheFile(game);
    assertEquals(Optional.of("b.z80"), game.part());
  }

  @Test
  void whatHadNothingToChooseBetweenHasNoPart() throws IOException {
    file("recordings/exolon.z80", "exolon 48");
    for (Path alone : List.of(file("x.z80", "game"), zip("one.zip", Map.of("a.z80", "a")),
        file("recordings/exolon.rzx", "a recording"))) {
      TheGame game = games().of(alone.toString());
      nameOfTheFile(game);
      assertEquals(Optional.empty(), game.part(), alone.toString());
    }
  }

  @Test
  void aFolderNamedLikeTheGameIsNotBesideIt() throws IOException {
    TheGame game = games().of(file("x.z80", "game").toString());
    file("x.pok", "pokes");
    Files.createDirectory(disk.resolve("x.gfx"));
    assertEquals(List.of(), game.dataOf("gfx"));
    GameData pokes = game.dataOf("pok").get(0);
    assertEquals(Set.of("pok", "z80"), pokes.companions());
    assertEquals(Optional.empty(), pokes.with("gfx"));
    assertEquals(List.of("x.pok", "x.z80"), game.dataOf(name -> name.startsWith("x.")).stream().map(GameData::name).sorted().toList());
  }

  @Test
  void aZipLeftHalfWrittenIsBroughtAgain() throws IOException {
    Map<String, String> parts = new java.util.LinkedHashMap<>();
    parts.put("a.z80", "a");
    parts.put("b.z80", "b");
    byte[] both = Files.readAllBytes(zip("half.zip", parts));
    served.put("/half.zip", both);
    String address = address("/half.zip");
    Path folder = DownloadAndUnzip.placeFor(address);
    Path inTheWay = Files.createDirectories(folder.resolve("b.z80"));
    assertThrows(IOException.class, () -> loadableOf(address));
    Files.delete(inTheWay);
    Path mine = Files.writeString(folder.resolve("mine.z80"), "mine");
    served.clear();
    assertThrows(IOException.class, () -> loadableOf(address));
    served.put("/half.zip", both);
    assertEquals(List.of(folder.resolve("a.z80"), folder.resolve("b.z80")), loadableOf(address));
    assertTrue(Files.exists(mine));
  }

  @Test
  void aDownloadThatHangsDoesNotHoldUpAnother() throws Exception {
    CountDownLatch release = new CountDownLatch(1), asking = new CountDownLatch(1);
    HttpServer hanging = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    hanging.createContext("/", exchange -> {
      asking.countDown();
      try {
        release.await();
      } catch (InterruptedException over) {
        Thread.currentThread().interrupt();
      }
      exchange.sendResponseHeaders(503, -1);
      exchange.close();
    });
    hanging.start();
    ExecutorService others = Executors.newFixedThreadPool(2);
    try {
      others.submit(() -> loadableOf("http://127.0.0.1:" + hanging.getAddress().getPort() + "/stuck.zip"));
      asking.await();
      served.put("/fine.zip", Files.readAllBytes(zip("fine.zip", Map.of("game.z80", "game"))));
      String fine = address("/fine.zip");
      assertEquals(1, others.submit(() -> loadableOf(fine)).get(5, TimeUnit.SECONDS).size());
    } finally {
      release.countDown();
      others.shutdown();
      hanging.stop(0);
    }
  }

  @Test
  void twoLoadsAtOnceOfAZipWithLeftoversBothWork() throws Exception {
    String address = zip("two.zip", Map.of("a.z80", "x")).toUri().toString();
    Path folder = Files.createDirectories(DownloadAndUnzip.placeFor(address));
    ExecutorService loaders = Executors.newFixedThreadPool(8);
    try {
      for (int round = 0; round < 20; round++) {
        for (int leftover = 0; leftover < 200; leftover++) Files.writeString(folder.resolve(leftover + ".pok"), "");
        for (Future<List<Path>> load : loaders.invokeAll(Collections.<Callable<List<Path>>>nCopies(8, () -> loadableOf(address)))) {
          assertEquals(1, load.get().size());
        }
      }
    } finally {
      loaders.shutdown();
    }
  }

  @Test
  void aZipAsksWhichOfItsPartsAndGivesItWithoutForgettingWhichZipItWas() throws IOException {
    Path zip = zip("two.zip", Map.of("a.z80", "exolon", "b.z80", "another", "notes.txt", "x"));
    file("two.gfx", "beside");
    Shelf shelf = games();
    List<List<String>> asked = new java.util.ArrayList<>();
    Function<List<String>, String> second = parts -> {
      asked.add(parts);
      return "b.z80";
    };
    TheGame game = shelf.of(zip.toString(), second);
    assertEquals("b.z80", nameOfTheFile(game));
    assertEquals(List.of("beside two.gfx"), named(game, "gfx"));
    served.put("/two.zip", Files.readAllBytes(zip));
    assertEquals("b.z80", nameOfTheFile(shelf.of(address("/two.zip"), second)));
    assertEquals("alone.z80", nameOfTheFile(shelf.of(file("alone.z80", "exolon").toString(), second)));
    assertEquals(List.of(List.of("a.z80", "b.z80"), List.of("a.z80", "b.z80")), asked);
  }

  @Test
  void aSetKeptByContentKeepsTogetherWhenItsNameIsTaken() throws IOException {
    Path unknown = file("games/mystery.z80", "mystery");
    games(file -> Optional.empty()).of(unknown.toString()).keep("gfx", "day", Map.of("gfx", bytes("mine"), "cfg", bytes("my setup")));
    games(file -> Optional.of("0009999")).of(file("games/other.z80", "other").toString()).keep("gfx", "day", Map.of("gfx", bytes("theirs")));
    List<String> sets = games(file -> Optional.of("0009999")).of(unknown.toString()).dataOf("gfx").stream()
        .map(data -> new String(data.content(), StandardCharsets.ISO_8859_1) + " / " + companion(data, "cfg")).sorted().toList();
    assertEquals(List.of("mine / my setup", "theirs / none"), sets);
  }

  @Test
  void openingALocalZipAgainNeverShowsAReaderHalfAFile() throws IOException {
    String address = zip("game.zip", Map.of("a.z80", "exolon as it was")).toUri().toString();
    Path entry = loadableOf(address).get(0);
    Files.setLastModifiedTime(entry, FileTime.fromMillis(0));
    loadableOf(address);
    assertEquals(FileTime.fromMillis(0), Files.getLastModifiedTime(entry), "the same was written again");

    try (InputStream reading = Files.newInputStream(entry)) {
      zip("game.zip", Map.of("a.z80", "new"));
      loadableOf(address);
      assertEquals("exolon as it was", new String(reading.readAllBytes(), StandardCharsets.UTF_8));
    }
    assertEquals("new", textOf(entry));
    assertEquals(List.of(entry.getFileName()), filesBeside(entry));
  }

  private static List<Path> filesBeside(Path file) throws IOException {
    try (Stream<Path> files = Files.list(file.getParent())) {
      return files.map(Path::getFileName).toList();
    }
  }

  @Test
  void eachSetOfColoursTakesItsCompanionsFromWhereItIs() throws IOException {
    Path zip = zip("exolon.zip", Map.of("exolon.z80", "exolon", "day/colours.gfx", "day", "day/colours.gf0", "day0",
        "night/colours.gfx", "night", "night/colours.gf0", "night0"));
    file("exolon.gfx", "beside");
    file("exolon.gf0", "beside0");
    assertEquals(List.of("beside beside0", "day day0", "night night0"), games().of(zip.toString()).dataOf("gfx").stream()
        .map(data -> new String(data.content(), StandardCharsets.ISO_8859_1) + " " + companion(data, "gf0")).sorted().toList());
  }

  private static byte[] bytes(String content) {
    return content.getBytes(StandardCharsets.ISO_8859_1);
  }

  private byte[] zipped(Map<String, String> entries) throws IOException {
    return Files.readAllBytes(zip("to-serve.zip", entries));
  }

  @Test
  void aZipThatFailedToComeDownIsAskedForAgain() throws IOException {
    String address = address("/exolon.tap.zip");
    assertThrows(RuntimeException.class, () -> nameOfTheFile(games().of(address)));
    served.put("/exolon.tap.zip", zipped(Map.of("exolon.tap", "exolon tape")));
    assertEquals("exolon.tap", nameOfTheFile(games().of(address)));
  }

  @Test
  void anEmptyFolderLeftByAnEarlierFailureIsNotADownload() throws IOException {
    String address = address("/exolon.tap.zip");
    Files.createDirectories(DownloadAndUnzip.placeFor(address));
    served.put("/exolon.tap.zip", zipped(Map.of("exolon.tap", "exolon tape")));
    assertEquals("exolon.tap", nameOfTheFile(games().of(address)));
  }

  @Test
  void aZipWithFoldersGivesTheSameTheSecondTimeWithoutAskingAgain() throws IOException {
    String address = address("/exolon.zip");
    served.put("/exolon.zip", zipped(Map.of("folder/game.tap", "exolon tape", "folder/more/readme.txt", "hello", "notes.txt", "n")));
    Path first = games().of(address).fileHandedTo(file -> file);
    assertEquals(first, games().of(address).fileHandedTo(file -> file));
    assertEquals(1, asked.get());
  }

  @Test
  void whatTheQueryAsksForIsKeptApart() throws IOException {
    served.put("/get.php?id=1", bytes("first"));
    served.put("/get.php?id=2", bytes("second"));
    Path one = Download.of(address("/get.php?id=1")).brought().get(0);
    assertEquals("second", games().of(address("/get.php?id=2")).fileHandedTo(ShelfTest::read));
    assertEquals("first", read(one));
    assertEquals("get.php", one.getFileName().toString());
    assertEquals(DownloadAndUnzip.placeFor(address("/get.php?id=1")), one);
  }

  @Test
  void aQueryOfAnyCharactersAndLengthStillNamesAPlace() throws IOException {
    String query = "/get.php?name=a%2Fb*&token=" + "x".repeat(400);
    served.put(query, bytes("long"));
    Path place = Download.of(address(query)).brought().get(0);
    assertEquals(DownloadAndUnzip.placeFor(address(query)), place);
    assertNotEquals(place, DownloadAndUnzip.placeFor(address(query + "y")));
  }

  @Test
  void aZipAskedForWithAQueryIsStillAZip() throws IOException {
    served.put("/exolon.zip?key=1", zipped(Map.of("exolon.tap", "exolon tape")));
    assertEquals(List.of("exolon.tap"), loadableOf(address("/exolon.zip?key=1")).stream()
        .map(file -> file.getFileName().toString()).toList());
  }

  @Test
  void aPathWithNoFolderIsAGameLikeAnyOther() throws IOException {
    Path snapshot = Files.writeString(Path.of("rel.z80"), "exolon");
    Path colours = Files.writeString(Path.of("rel.gfx"), "colours");
    try {
      assertEquals(List.of("rel.gfx"), games().of("rel.z80").dataOf("gfx").stream().map(GameData::name).toList());
    } finally {
      Files.delete(snapshot);
      Files.delete(colours);
    }
  }

  @Test
  void whatWasKeptByContentJoinsWhatTheCatalogueIdAlreadyHas() throws IOException {
    Path unknown = file("games/mystery.z80", "mystery");
    WhoTheGameIs recognises = file -> Optional.of("0009999");
    TheGame before = games(file -> Optional.empty()).of(unknown.toString());
    before.keep("gfx", "shared", Map.of("gfx", new byte[] {1}));
    before.keep("gfx", "same", Map.of("gfx", new byte[] {5}));
    before.keep("pok", "cheats", Map.of("pok", new byte[] {6}));
    TheGame there = games(recognises).of(file("games/other.z80", "other").toString());
    there.keep("gfx", "shared", Map.of("gfx", new byte[] {2}));
    there.keep("gfx", "same", Map.of("gfx", new byte[] {5}));
    TheGame game = games(recognises).of(unknown.toString());
    assertEquals(List.of(1, 2, 5), game.dataOf("gfx").stream().map(data -> (int) data.content()[0]).sorted().toList());
    assertArrayEquals(new byte[] {2}, there.dataOf("gfx").stream().filter(data -> data.name().equals("shared")).findFirst().orElseThrow().content());
    assertEquals(1, game.dataOf("pok").size());
  }

  @Test
  void nothingIsKeptOrReadOutsideTheGamesFolder() throws IOException {
    TheGame game = games().of(file("games/exolon.z80", "exolon").toString());
    Path outside = disk.resolve("outside");
    for (String escaping : List.of("../../../../outside", outside.toString(), "..", "")) {
      assertThrows(IllegalArgumentException.class, () -> game.keep("gfx", escaping, Map.of("gfx", new byte[] {1})), escaping);
      assertThrows(IllegalArgumentException.class, () -> game.keep("gfx", "set", Map.of("/../../../../../" + escaping, new byte[] {1})), escaping);
      assertThrows(IllegalArgumentException.class, () -> game.keep(escaping, "outside", Map.of("gfx", new byte[] {1})), escaping);
      assertThrows(IllegalArgumentException.class, () -> game.dataOf(escaping), escaping);
    }
    assertFalse(Files.exists(outside));
  }

  private static String read(Path file) {
    try {
      return Files.readString(file, StandardCharsets.ISO_8859_1);
    } catch (IOException unreadable) {
      throw new IllegalStateException(unreadable);
    }
  }
  @Test
  void armingGamesAsksForNothing() throws IOException {
    for (int result = 0; result < 200; result++) games().of(address("/" + result + ".z80"));
    games().of("file:/gone x.zip");
    assertEquals(0, asked.get());
  }

  @Test
  void aGameIsBroughtOnceWhateverIsAskedOfIt() throws IOException {
    served.put("/exolon.z80", bytes("exolon"));
    TheGame game = games().of(address("/exolon.z80"));
    assertEquals(0, asked.get());
    game.keep("gfx", "day", Map.of("gfx", bytes("mine")));
    assertEquals(1, game.dataOf("gfx").size());
    assertEquals("exolon", game.fileHandedTo(ShelfTest::read));
    assertEquals(Optional.of("exolon.z80"), game.offeredTo(file -> Optional.of(file.getFileName().toString())));
    assertTrue(game.isTheSameAs(game));
    assertEquals(1, asked.get());
  }

  @Test
  void aBringingThatFailedIsTriedAgainByTheSameGame() throws IOException {
    TheGame game = games().of(address("/exolon.z80"));
    assertThrows(UncheckedIOException.class, () -> nameOfTheFile(game));
    served.put("/exolon.z80", bytes("exolon"));
    assertEquals("exolon", game.fileHandedTo(ShelfTest::read));
    assertEquals(2, asked.get());
  }

  @Test
  void twoAskingAtOnceBringItOnceAndAskForThePartOnce() throws Exception {
    served.put("/parts.zip", zipped(Map.of("one.z80", "1", "two.z80", "2")));
    AtomicInteger questions = new AtomicInteger();
    TheGame game = games().of(address("/parts.zip"), parts -> {
      questions.incrementAndGet();
      pause();
      return "two.z80";
    });
    ExecutorService both = Executors.newFixedThreadPool(2);
    try {
      for (Future<String> asking : both.invokeAll(Collections.nCopies(2, (Callable<String>) () -> nameOfTheFile(game)))) {
        assertEquals("two.z80", asking.get());
      }
    } finally {
      both.shutdown();
    }
    assertEquals(List.of(1, 1), List.of(asked.get(), questions.get()));
  }

  @Test
  void theCatalogueIsAskedOnceAboutAGameItRecognises() throws IOException {
    AtomicInteger questions = new AtomicInteger();
    TheGame game = games(file -> {
      questions.incrementAndGet();
      return Optional.of("0001720");
    }).of(file("games/exolon.z80", "exolon").toString());
    game.keep("gfx", "day", Map.of("gfx", bytes("mine")));
    game.dataOf("gfx");
    assertTrue(game.isTheSameAs(game));
    assertEquals(1, questions.get());
  }

  private static void pause() {
    try {
      Thread.sleep(200);
    } catch (InterruptedException interrupted) {
      throw new IllegalStateException(interrupted);
    }
  }

  private record Listed(String id, String title, Optional<String> machine) implements TheGame.InTheCatalogue {
  }

  private static TheGame.InTheCatalogue entry(String id) {
    return new Listed(id, "Exolon", Optional.of("Spectrum 48K"));
  }

  @Test
  void theSameGameForAnotherMachineBringsAndAsksNothingMore() throws IOException {
    served.put("/parts.zip", zipped(Map.of("one.z80", "1", "two.z80", "2")));
    AtomicInteger questions = new AtomicInteger();
    TheGame game = games().of(address("/parts.zip"), parts -> {
      questions.incrementAndGet();
      return "two.z80";
    }, entry("0001720"));
    TheGame elsewhere = game.onMachine("Spectrum 128K");
    assertEquals(List.of(0, 0), List.of(asked.get(), questions.get()));
    assertEquals(List.of(Optional.of("Spectrum 128K"), Optional.of("Spectrum 48K"), Optional.of("Spectrum 48K")),
        List.of(elsewhere.machine(), game.machine(), elsewhere.onMachine(null).machine()));
    assertEquals(game.inTheCatalogue(), elsewhere.inTheCatalogue());
    assertEquals(game.origin(), elsewhere.origin());
    assertEquals("two.z80", nameOfTheFile(game));
    assertEquals(Optional.of("two.z80"), elsewhere.part());
    assertEquals("two.z80", nameOfTheFile(elsewhere));
    assertEquals(List.of(1, 1), List.of(asked.get(), questions.get()));
    assertEquals(Optional.empty(), games().of(address("/parts.zip")).machine());
  }

  @Test
  void whatTheCatalogueSaysOfTwoHundredResultsAsksForNothing() throws IOException {
    AtomicInteger questions = new AtomicInteger();
    Shelf shelf = games(file -> {
      questions.incrementAndGet();
      return Optional.empty();
    });
    List<TheGame> results = new java.util.ArrayList<>();
    for (int result = 0; result < 200; result++) results.add(shelf.of(address("/" + result + ".z80"), parts -> "", entry("id" + result % 100)));
    for (int result = 0; result < 200; result++) {
      TheGame game = results.get(result);
      assertEquals(entry("id" + result % 100), game.inTheCatalogue().orElseThrow());
      assertEquals(address("/" + result + ".z80"), game.origin());
      assertFalse(game.isHere());
      assertEquals(result % 100 == 0, game.isTheSameAs(results.get(0)));
    }
    assertEquals(List.of(0, 0), List.of(asked.get(), questions.get()));
  }

  @Test
  void aGameIsHereOnceBroughtDownAndALocalFileWhileItExists() throws IOException {
    served.put("/exolon.z80", bytes("exolon"));
    served.put("/exolon.zip", zipped(Map.of("exolon.z80", "exolon")));
    for (String path : List.of("/exolon.z80", "/exolon.zip", "/missing.zip")) {
      TheGame game = games().of(address(path));
      assertFalse(game.isHere(), path);
      if (path.startsWith("/missing")) {
        assertThrows(UncheckedIOException.class, () -> nameOfTheFile(game));
        assertFalse(game.isHere(), path);
        continue;
      }
      nameOfTheFile(game);
      assertTrue(game.isHere(), path);
      assertTrue(games().of(address(path)).isHere(), path);
    }
    Path local = file("games/exolon.z80", "exolon");
    Path packed = zip("exolon.zip", Map.of("exolon.z80", "exolon"));
    for (String here : List.of(local.toString(), local.toUri().toString(), packed.toString(), packed.toUri().toString())) {
      assertTrue(games().of(here).isHere(), here);
    }
    Files.delete(local);
    assertFalse(games().of(local.toString()).isHere());
  }

  @Test
  void whereAGameCameFromMakesItAgain() throws IOException {
    Path local = file("games/exolon.z80", "exolon");
    served.put("/exolon.z80", bytes("exolon"));
    String relative = Path.of("").toAbsolutePath().relativize(local).toString();
    for (String chosen : List.of(relative, local.toUri().toString(), address("/exolon.z80"))) {
      TheGame game = games().of(chosen);
      assertEquals(chosen.startsWith("http") ? chosen : local.toString(),
          chosen.startsWith("http") ? game.origin() : Path.of(game.origin()).normalize().toString());
      assertEquals("exolon", games().of(game.origin()).fileHandedTo(ShelfTest::read));
    }
    assertEquals(1, asked.get());
  }

  @Test
  void aCatalogueGameKeepsUnderTheCataloguesIdAndIsTheSameAsItsFile() throws IOException {
    Path local = file("games/mystery.z80", "mystery");
    AtomicInteger questions = new AtomicInteger();
    Shelf shelf = games(file -> {
      questions.incrementAndGet();
      return new ByContent().keyOf(file);
    });
    TheGame result = shelf.of(local.toString(), parts -> "", entry("0001720"));
    result.keep("gfx", "day", Map.of("gfx", bytes("mine")));
    assertEquals(1, result.dataOf("gfx").size());
    assertEquals(0, questions.get());
    assertTrue(Files.exists(disk.resolve("home/.oozx/games/0001720/gfx/day")));
    TheGame recognised = shelf.of(file("other/exolon.sna", "exolon").toString());
    assertTrue(result.isTheSameAs(recognised));
    assertTrue(recognised.isTheSameAs(result));
    TheGame unknown = shelf.of(local.toString());
    assertFalse(result.isTheSameAs(unknown));
    assertFalse(unknown.isTheSameAs(result));
  }

  @Test
  void aCatalogueGameOfSeveralPartsAsksWhich() throws IOException {
    Path zip = zip("two.zip", Map.of("a.z80", "exolon", "b.z80", "another"));
    TheGame game = games().of(zip.toString(), parts -> "b.z80", entry("0001720"));
    assertEquals("b.z80", nameOfTheFile(game));
    assertEquals(entry("0001720"), game.inTheCatalogue().orElseThrow());
  }

  @Test
  void askingWhetherAGameIsHereDoesNotFailWhenItCannotBeKnown() throws IOException {
    served.put("/exolon.zip", zipped(Map.of("exolon.z80", "exolon")));
    String address = address("/exolon.zip");
    nameOfTheFile(games().of(address));
    Path noted = DownloadAndUnzip.placeFor(address).resolveSibling("exolon.zip.held");
    Files.setPosixFilePermissions(noted, Set.of());
    assertFalse(games().of(address).isHere());
  }

  @Test
  void aDownloadCutShortIsRefusedAndNothingOfItKept() throws IOException {
    String address = address("/");
    server.createContext("/short", exchange -> {
      exchange.sendResponseHeaders(200, 1000);
      exchange.getResponseBody().write(new byte[10]);
      exchange.getResponseBody().flush();
      exchange.close();
    });
    for (String name : List.of("short/exolon.z80", "short/exolon.zip")) {
      TheGame game = games().of(address + name);
      assertThrows(UncheckedIOException.class, () -> nameOfTheFile(game), name);
      assertFalse(game.isHere(), name);
    }
  }

  @Test
  void filesOfOneNameAreToldApartByTheirFolders() {
    assertEquals(List.of("jsw.tap", "miner.z80  (a)", "miner.z80  (old/b)", "miner.z80  (new/b)"),
        games().namesTellingApart(List.of("/games/jsw.tap", "http://x/a/miner.z80", "/old/b/miner.z80", "/new/b/miner.z80")));
  }

  private static List<Path> loadableOf(String address) throws IOException {
    return Download.of(address).brought().stream()
        .filter(file -> DownloadAndUnzip.loadable(file.getFileName().toString())).toList();
  }
}
