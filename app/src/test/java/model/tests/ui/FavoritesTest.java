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

package model.tests.ui;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fpetrola.oozx.games.KeepsGames;
import com.fpetrola.oozx.games.KeptGame;
import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Favourites are only worth keeping if they come back.
 * <p>
 * The round trip goes through Jackson directly rather than through save and load, which would
 * write over whoever is running the test's own configuration in their home directory.
 */
public class FavoritesTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  @Test
  public void aFavouriteSurvivesBeingWrittenDownAndReadBack() throws Exception {
    OOZxConfiguration.Favorite kept = new OOZxConfiguration.Favorite(
        "https://www.rzxarchive.co.uk/j/jetsetwilly128k.rzx", "Jet Set Willy 128K",
        "RECORDING", "2594");

    String json = MAPPER.writeValueAsString(kept);
    OOZxConfiguration.Favorite back = MAPPER.readValue(json, OOZxConfiguration.Favorite.class);

    assertEquals(kept.getSource(), back.getSource(), "the source is what makes it launchable");
    assertEquals(kept.getTitle(), back.getTitle());
    assertEquals(kept.getGameId(), back.getGameId());
    assertTrue(back.isRecording(), "a recording has to come back as one, or it goes to the "
        + "emulator instead of the player");
  }

  @Test
  public void theWholeConfigurationCarriesThemAlong() throws Exception {
    OOZxConfiguration configuration = new OOZxConfiguration();
    configuration.setFavorites(List.of(
        new OOZxConfiguration.Favorite("/games/manic.tzx", "Manic Miner", "GAME", null)));

    OOZxConfiguration back = MAPPER.readValue(MAPPER.writeValueAsString(configuration),
        OOZxConfiguration.class);

    assertEquals(1, back.getFavorites().size());
    assertEquals("Manic Miner", back.getFavorites().get(0).getTitle());
    assertFalse(back.getFavorites().get(0).isRecording());
  }

  /**
   * A recording inside a zip has to remember which file it was.
   * <p>
   * Recordings often come several to an archive, and a favourite that kept only the URL would
   * come back asking again which part was meant, or quietly open a different one.
   */
  @Test
  public void aRecordingRemembersWhichFileInTheArchiveItWas() throws Exception {
    OOZxConfiguration.Favorite kept = new OOZxConfiguration.Favorite(
        "https://www.rzxarchive.co.uk/j/jabato.zip", "Jabato", "RECORDING", null, "jabato-2.rzx");

    OOZxConfiguration.Favorite back = MAPPER.readValue(MAPPER.writeValueAsString(kept),
        OOZxConfiguration.Favorite.class);

    assertEquals("jabato-2.rzx", back.getEntry(), "without this it reopens the wrong part");
    assertTrue(back.isRecording());
  }

  @Test
  public void theChosenLookAndFeelIsKept() throws Exception {
    OOZxConfiguration configuration = new OOZxConfiguration();
    configuration.setLookAndFeel("Darcula");

    OOZxConfiguration back = MAPPER.readValue(MAPPER.writeValueAsString(configuration),
        OOZxConfiguration.class);

    assertEquals("Darcula", back.getLookAndFeel());
  }

  /**
   * A configuration written by another version still opens, keeping everything else in it.
   * <p>
   * This is the one that matters most, and it is not obvious why: load() catches the read
   * failure and answers a fresh configuration, so a field the code no longer knows would not
   * crash — it would quietly return an empty file, and the favourites, the recent files and the
   * window positions would all be gone at the next start. Refusing to read is worse here than
   * ignoring what is not understood.
   */
  @Test
  public void aConfigurationFromAnotherVersionStillOpens() throws Exception {
    String written = "{\"recentFiles\":[\"/games/manic.tzx\"],"
        + "\"tvScreen\":\"AERIAL\",\"scanLines\":true,\"showBorder\":true,"
        + "\"somethingNobodyHasWrittenYet\":42}";

    OOZxConfiguration back = OOZxConfiguration.read(written);

    assertEquals(1, back.getRecentFiles().size(), "the rest of the file has to survive");
    assertEquals("/games/manic.tzx", back.getRecentFiles().get(0));
  }

  @Test
  public void theListsKeptByAnotherVersionComeBackWholeWhateverElseTheyCarry() throws Exception {
    OOZxConfiguration back = OOZxConfiguration.read("{\"favorites\":[{\"source\":\"/tmp/oozx/jsw.z80\","
        + "\"title\":\"jsw.z80\",\"kind\":\"GAME\",\"gameId\":null,\"entry\":null,\"machine\":\"Spectrum 128K\"}],"
        + "\"snapshotHistory\":{\"/tmp/oozx/jsw.z80\":{\"gameName\":\"jsw.z80\",\"filePath\":\"/tmp/oozx/jsw.z80\","
        + "\"loadedTime\":1700000000000,\"initialStateId\":\"snapshot_1\",\"part\":\"jsw.z80\"}}}");

    assertEquals("/tmp/oozx/jsw.z80", back.getFavorites().get(0).getSource());
    assertEquals("/tmp/oozx/jsw.z80", back.getSnapshotHistory().get("/tmp/oozx/jsw.z80").getFilePath());
    assertEquals("snapshot_1", back.getSnapshotHistory().get("/tmp/oozx/jsw.z80").getInitialStateId());
  }

  /**
   * What a new emulator starts its picture with survives a restart.
   * <p>
   * Kept as plain text on purpose: a file written by another version of the screen engine still
   * opens, an unknown knob is ignored, and a missing one leaves that knob alone. The alternative
   * — refusing to load a configuration because one effect was renamed — costs everything else in
   * the file for nothing.
   */
  @Test
  public void whatNewEmulatorsStartWithIsKept() throws Exception {
    OOZxConfiguration configuration = new OOZxConfiguration();
    configuration.setScreenDefaults(new java.util.LinkedHashMap<>(java.util.Map.of(
        "scaler", "Scale2x", "lead", "COMPOSITE", "scanlines", "0.35")));

    OOZxConfiguration back = MAPPER.readValue(MAPPER.writeValueAsString(configuration),
        OOZxConfiguration.class);

    assertEquals("Scale2x", back.getScreenDefaults().get("scaler"));
    assertEquals("0.35", back.getScreenDefaults().get("scanlines"));
    assertEquals(3, back.getScreenDefaults().size());
  }

  /**
   * A look someone saved comes back by name and by values.
   * <p>
   * Stored as plain maps rather than as the profile objects: the same reason the defaults are,
   * and one more — a record whose shape changes would stop the whole list from reading, so a
   * knob renamed in the engine would cost every saved look instead of that one setting.
   */
  @Test
  public void savedLooksComeBack() throws Exception {
    OOZxConfiguration configuration = new OOZxConfiguration();
    configuration.setKeptScreenProfiles(new java.util.LinkedHashMap<>(java.util.Map.of(
        "My telly", new java.util.LinkedHashMap<>(java.util.Map.of(
            "lead", "Composite Video", "scanlines", "0.4", "scaler", "xBRZ 2x")))));

    OOZxConfiguration back = OOZxConfiguration.read(MAPPER.writeValueAsString(configuration));

    assertEquals(1, back.getKeptScreenProfiles().size());
    assertEquals("0.4", back.getKeptScreenProfiles().get("My telly").get("scanlines"));
    assertEquals("xBRZ 2x", back.getKeptScreenProfiles().get("My telly").get("scaler"));
  }

  @Test
  public void partsOfOneZipAreKeptApartAndForgottenOneByOne() {
    OOZxConfiguration configuration = new OOZxConfiguration() {
      public void save() {
      }
    };
    assertTrue(configuration.addFavorite(new OOZxConfiguration.Favorite("/games/sides.zip", "a", "GAME", null, "a.z80")));
    assertTrue(configuration.addFavorite(new OOZxConfiguration.Favorite("/games/sides.zip", "b", "GAME", null, "b.z80")));
    assertFalse(configuration.addFavorite(new OOZxConfiguration.Favorite("/games/sides.zip", "b", "GAME", null, "b.z80")));
    assertTrue(configuration.keeps(new OOZxConfiguration.Favorite("/games/sides.zip", "a", "GAME", null, "a.z80")));
    assertTrue(configuration.keeps(new OOZxConfiguration.Favorite("/games/sides.zip", "b", "GAME", null, "b.z80")));

    configuration.forget(new OOZxConfiguration.Favorite("/games/sides.zip", "a", "GAME", null, "a.z80"));
    assertEquals(1, configuration.getFavorites().size());
    configuration.forget(new OOZxConfiguration.Favorite("/games/sides.zip", "b", "GAME", null, "b.z80"));
    assertEquals(0, configuration.getFavorites().size());
  }

  private static OOZxConfiguration unsaved() {
    return new OOZxConfiguration() {
      public void save() {
      }
    };
  }

  @TempDir
  Path disk;

  private Path sides() throws Exception {
    Path zip = disk.resolve("sides.zip");
    try (ZipOutputStream packed = new ZipOutputStream(Files.newOutputStream(zip))) {
      for (String entry : List.of("a.z80", "b.z80")) {
        packed.putNextEntry(new ZipEntry(entry));
        packed.write(1);
      }
    }
    return zip;
  }

  private static TheGame.InTheCatalogue exolon() {
    return new TheGame.InTheCatalogue() {
      public String id() {
        return "0001720";
      }

      public String title() {
        return "Exolon";
      }

      public Optional<String> machine() {
        return Optional.of("Spectrum 128K");
      }
    };
  }

  private TheGame exolonSideB() throws Exception {
    TheGame game = Shelf.create().of(sides().toString(), parts -> "b.z80", exolon());
    game.fileHandedTo(file -> file);
    return game;
  }

  private static void assertExolonSideB(TheGame back) {
    TheGame.InTheCatalogue known = back.inTheCatalogue().orElseThrow();
    assertEquals(List.of("0001720", "Exolon", "Spectrum 128K"),
        List.of(known.id(), known.title(), known.machine().orElseThrow()));
    assertEquals("b.z80", back.fileHandedTo(file -> file.getFileName().toString()));
  }

  @Test
  public void aKeptGameComesBackWithWhatTheCatalogueSaidAndItsPartWithoutAsking() throws Exception {
    OOZxConfiguration configuration = unsaved();
    KeepsGames keeper = configuration;
    assertTrue(keeper.keep(exolonSideB(), "Exolon"));
    assertFalse(keeper.keep(exolonSideB(), "Exolon"));
    OOZxConfiguration back = OOZxConfiguration.read(MAPPER.writeValueAsString(configuration));
    OOZxConfiguration.Favorite favorite = back.getFavorites().get(0);
    assertEquals("b.z80", favorite.getEntry());
    KeptGame kept = favorite;
    assertExolonSideB(kept.on(Shelf.create(), parts -> {
      throw new AssertionError("asked " + parts);
    }));
  }

  @Test
  public void aPlayedGameComesBackTheSameAndIsListedOnce() throws Exception {
    OOZxConfiguration configuration = unsaved();
    configuration.played(exolonSideB(), "Exolon");
    configuration.played(Shelf.create().of("/games/other.z80"), "other");
    configuration.played(exolonSideB(), "Exolon");
    OOZxConfiguration back = OOZxConfiguration.read(MAPPER.writeValueAsString(configuration));
    List<OOZxConfiguration.SnapshotHistoryEntry> entries = List.copyOf(back.getSnapshotHistory().values());
    assertEquals(List.of("other", "Exolon"),
        entries.stream().map(OOZxConfiguration.SnapshotHistoryEntry::getGameName).toList());
    assertExolonSideB(entries.get(1).on(Shelf.create(), parts -> {
      throw new AssertionError("asked " + parts);
    }));
  }

  @Test
  public void aPartThatIsNoLongerThereIsAskedFor() throws Exception {
    TheGame back = new OOZxConfiguration.Favorite(sides().toString(), "Exolon", "GAME", null, "gone.z80")
        .on(Shelf.create(), parts -> "b.z80");
    assertEquals(Optional.empty(), back.inTheCatalogue());
    assertEquals("b.z80", back.fileHandedTo(file -> file.getFileName().toString()));
  }

  @Test
  public void whatNobodyCataloguedWritesNoFieldMoreThanBefore() throws Exception {
    OOZxConfiguration configuration = unsaved();
    TheGame game = Shelf.create().of(sides().toString());
    configuration.keep(game, "sides");
    configuration.played(game, "sides");
    String json = MAPPER.writeValueAsString(configuration);
    assertFalse(json.contains("\"machine\"") || json.contains("\"part\""), json);
    assertNull(configuration.getSnapshotHistory().values().iterator().next().getInitialStateId());
  }

  private static final class Counted extends OOZxConfiguration {
    int saved, told;

    Counted() {
      setOnFavoritesChanged(() -> told++);
    }

    @Override
    public void save() {
      saved++;
    }

    List<Integer> since() {
      List<Integer> counts = List.of(saved, told);
      saved = told = 0;
      return counts;
    }

    List<String> titles() {
      return getFavorites().stream().map(Favorite::getTitle).toList();
    }
  }

  @Test
  public void forgettingAFavouriteTakesOutThatOneAloneSavingAndTellingOnce() {
    Counted configuration = new Counted();
    for (String part : List.of("a", "b", "c"))
      configuration.addFavorite(new OOZxConfiguration.Favorite("/games/sides.zip", part, "GAME", null, part));
    KeptGame second = configuration.getFavorites().get(1);
    configuration.since();
    KeepsGames keeper = configuration;
    keeper.forget(second);
    assertEquals(List.of("a", "c"), configuration.titles());
    assertEquals(List.of(1, 1), configuration.since());
    keeper.forget(second);
    assertEquals(List.of(0, 0), configuration.since());
  }

  @Test
  public void forgettingAPlayedEntryTakesTheFavouriteOfItsOriginAndPart() throws Exception {
    Counted configuration = new Counted();
    configuration.addFavorite(new OOZxConfiguration.Favorite(sides().toString(), "A", "GAME", null, "a.z80"));
    configuration.keep(exolonSideB(), "B");
    configuration.played(exolonSideB(), "Exolon");
    configuration.played(Shelf.create().of("/games/never.z80"), "never kept");
    List<OOZxConfiguration.SnapshotHistoryEntry> played = List.copyOf(configuration.getSnapshotHistory().values());
    configuration.since();
    configuration.forget(played.get(1));
    assertEquals(List.of(0, 0), configuration.since());
    configuration.forget(played.get(0));
    assertEquals(List.of("A"), configuration.titles());
    assertEquals(List.of(1, 1), configuration.since());
    assertEquals(2, configuration.getSnapshotHistory().size());
  }

  @Test
  public void keepingAFavouriteAgainTakesWhatTheGameBringsAndTellsOnlyIfSomethingChanged() {
    Counted configuration = new Counted();
    String source = "/games/exolon.z80";
    configuration.addFavorite(new OOZxConfiguration.Favorite(source, "exolon.z80", "GAME", null));
    configuration.since();
    TheGame plain = Shelf.create().of(source);
    assertFalse(configuration.keep(plain, "another name"));
    assertEquals(List.of(0, 0), configuration.since());
    TheGame listed = Shelf.create().of(source, parts -> "",
        TheGame.InTheCatalogue.of("7", "Exolon", Optional.of("Spectrum 128K")));
    assertFalse(configuration.keep(listed, "another name"));
    assertEquals(List.of(1, 1), configuration.since());
    assertFalse(configuration.keep(listed, "another name"));
    assertFalse(configuration.keep(Shelf.create().of(source, parts -> "",
        TheGame.InTheCatalogue.of("7", "Exolon", Optional.empty())), "another name"));
    assertEquals(List.of(0, 0), configuration.since());
    OOZxConfiguration.Favorite kept = configuration.getFavorites().get(0);
    assertEquals(List.of("Exolon", "7"), List.of(kept.getTitle(), kept.getGameId()));
    assertEquals(Optional.of("Spectrum 128K"), kept.on(Shelf.create(), parts -> "").inTheCatalogue()
        .flatMap(TheGame.InTheCatalogue::machine));
  }

  private static TheGame side(String zip, String part) {
    TheGame game = Shelf.create().of(zip, parts -> part,
        TheGame.InTheCatalogue.of("7", "Exolon", Optional.of("Spectrum 128K")));
    game.fileHandedTo(file -> file);
    return game;
  }

  @Test
  public void theStarOfAPlayedEntrySpeaksOfItsPartAlone() throws Exception {
    String zip = disk.resolve("b.tap.zip").toString();
    try (ZipOutputStream packed = new ZipOutputStream(Files.newOutputStream(Path.of(zip)))) {
      for (String entry : List.of("a.tap", "b.tap")) {
        packed.putNextEntry(new ZipEntry(entry));
        packed.write(1);
      }
    }
    Counted configuration = new Counted();
    configuration.played(side(zip, "b.tap"), "Exolon B");
    KeptGame played = configuration.getSnapshotHistory().values().iterator().next();
    KeepsGames keeper = configuration;
    configuration.keep(side(zip, "a.tap"), "A");
    assertFalse(keeper.keeps(played));
    configuration.keep(side(zip, "b.tap"), "B");
    configuration.addFavorite(new OOZxConfiguration.Favorite("/games/third.z80", "third", "GAME", null));
    configuration.since();
    assertTrue(keeper.keeps(played));
    assertFalse(keeper.keep(played));
    assertEquals(List.of(1, 1), configuration.since());
    assertEquals(List.of("A", "Exolon B", "third"), configuration.titles());
    keeper.forget(played);
    assertEquals(List.of("A", "third"), configuration.titles());
    assertFalse(keeper.keeps(played));
    configuration.since();
    assertTrue(keeper.keep(played));
    assertEquals(List.of(1, 1), configuration.since());
    assertEquals(List.of("A", "third", "Exolon B"), configuration.titles());
    OOZxConfiguration.Favorite added = configuration.getFavorites().getLast();
    assertEquals(List.of(zip, "b.tap", "7", "GAME"),
        List.of(added.getSource(), added.getEntry(), added.getGameId(), added.getKind()));
    assertEquals(Optional.of("Spectrum 128K"), added.on(Shelf.create(), parts -> "").inTheCatalogue()
        .flatMap(TheGame.InTheCatalogue::machine));
  }

  private static Optional<String> machineOf(KeptGame kept) {
    return kept.on(Shelf.create(), parts -> "").inTheCatalogue().flatMap(TheGame.InTheCatalogue::machine);
  }

  @Test
  public void whatIsKeptIsAskedForOnAnotherMachineWithoutTouchingIt() throws Exception {
    Counted configuration = new Counted();
    configuration.played(exolonSideB(), "Exolon");
    KeptGame played = configuration.getSnapshotHistory().values().iterator().next();
    configuration.since();
    KeptGame elsewhere = played.onMachine("Spectrum 48K");
    TheGame game = elsewhere.on(Shelf.create(), parts -> {
      throw new AssertionError("asked " + parts);
    });
    assertEquals("b.z80", game.fileHandedTo(file -> file.getFileName().toString()));
    assertEquals(List.of("0001720", "Exolon", "Spectrum 48K"), game.inTheCatalogue()
        .map(known -> List.of(known.id(), known.title(), known.machine().orElseThrow())).orElseThrow());
    assertEquals(Optional.empty(), machineOf(played.onMachine(null)));
    assertEquals(Optional.of("Spectrum 128K"), machineOf(played));
    assertEquals(List.of(0, 0), configuration.since());

    OOZxConfiguration.Favorite recording = new OOZxConfiguration.Favorite("/games/a.rzx", "A", "RECORDING", "7");
    configuration.addFavorite((OOZxConfiguration.Favorite) recording.onMachine("Spectrum 48K"));
    assertTrue(configuration.getFavorites().getLast().isRecording());
    assertEquals(Optional.empty(), machineOf(recording));
  }

  @Test
  public void keepingAKeptGameAgainTakesItsMachineAndTellsOnlyIfSomethingChanged() throws Exception {
    Counted configuration = new Counted();
    configuration.keep(exolonSideB(), "Exolon");
    KeptGame favorite = configuration.getFavorites().getFirst();
    configuration.since();
    assertFalse(configuration.keep(favorite.onMachine("Spectrum 48K")));
    assertEquals(List.of(1, 1), configuration.since());
    assertFalse(configuration.keep(favorite.onMachine("Spectrum 48K")));
    assertFalse(configuration.keep(favorite.onMachine(null)));
    assertEquals(List.of(0, 0), configuration.since());
    assertEquals(Optional.of("Spectrum 48K"), machineOf(configuration.getFavorites().getFirst()));
  }

  @Test
  public void aMachineChosenForWhatNoCatalogueKnowsStaysWritten() throws Exception {
    Counted configuration = new Counted();
    OOZxConfiguration.Favorite loose = new OOZxConfiguration.Favorite("/games/mine.z80", "mine", "GAME", null);
    assertTrue(configuration.keep(loose.onMachine("Spectrum 48K")));
    assertFalse(configuration.keep(new OOZxConfiguration.Favorite("/games/mine.z80", "other", "GAME", null)
        .onMachine("Spectrum 128K")));
    OOZxConfiguration back = OOZxConfiguration.read(MAPPER.writeValueAsString(configuration));
    assertEquals("mine", back.getFavorites().getFirst().getTitle());
    assertEquals(Optional.of("Spectrum 128K"),
        back.getFavorites().getFirst().on(Shelf.create(), parts -> "").machine());
  }

  @Test
  public void aFavouriteForgottenIsKeptAgainAsItWas() {
    Counted configuration = new Counted();
    OOZxConfiguration.Favorite recording = new OOZxConfiguration.Favorite("/games/a.rzx", "A", "RECORDING", "7", "x.rzx");
    configuration.addFavorite(recording);
    configuration.forget(recording);
    assertTrue(configuration.keep(recording));
    assertTrue(configuration.keeps(recording));
    assertTrue(configuration.getFavorites().getFirst().isRecording());
  }

  @Test
  public void whatIsNeitherAFavouriteNorAnEntryCannotBeKept() {
    KeptGame stranger = new KeptGame() {
      public TheGame on(Shelf shelf, Function<List<String>, String> ask) {
        return null;
      }

      public KeptGame onMachine(String machine) {
        return this;
      }
    };
    assertThrows(IllegalArgumentException.class, () -> new Counted().keep(stranger));
  }

  @Test
  public void withNoIdThereIsNothingOfACatalogue() {
    assertThrows(NullPointerException.class, () -> TheGame.InTheCatalogue.of(null, "Exolon", Optional.empty()));
  }

  /** Favouriting the same thing twice should not list it twice. */
  @Test
  public void theSameSourceIsKeptOnlyOnce() {
    OOZxConfiguration configuration = new OOZxConfiguration() {
      public void save() {           // the real one writes to the user's home
      }
    };

    assertTrue(configuration.addFavorite(
        new OOZxConfiguration.Favorite("/games/manic.tzx", "Manic Miner", "GAME", null)));
    assertFalse(configuration.addFavorite(
        new OOZxConfiguration.Favorite("/games/manic.tzx", "Manic Miner again", "GAME", null)));

    assertEquals(1, configuration.getFavorites().size());
    assertTrue(configuration.keeps(new OOZxConfiguration.Favorite("/games/manic.tzx", "Manic Miner", "GAME", null)));

    configuration.forget(new OOZxConfiguration.Favorite("/games/manic.tzx", "Manic Miner", "GAME", null));
    assertEquals(0, configuration.getFavorites().size());
  }
}
