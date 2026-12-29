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

package model.tests.media;

import com.fpetrola.oozx.games.Shelf;
import dev.plugdesk.app.Configuration;
import com.fpetrola.oozx.speccy.media.DownloadAndUnzip;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Which of an entry's several downloads gets picked, and where what comes down is kept.
 * <p>
 * A game in the archive usually has more than one file and they are not interchangeable: a
 * snapshot loads at once, a tape has to be played in, and some of them the archive is not allowed
 * to hand over at all. Picking wrongly looks from the outside like a download that refuses.
 */
class DownloadChoiceTest {

  private static final Function<String, String> WHOLE_URL = url -> url;

  @Test
  void a_tape_only_entry_is_still_something_to_load() {
    // The browser used to keep its own shorter list of formats than the scorer, so an entry
    // offered only as a TAP was dropped before anything ranked it - and dropped in silence.
    assertTrue(DownloadAndUnzip.loadable("https://zxinfo.dk/media/pub/g/Game.tap.zip"),
        "a tape is loadable and was being discarded");
    assertTrue(DownloadAndUnzip.loadable("https://zxinfo.dk/media/pub/g/Game.szx"));
    assertTrue(DownloadAndUnzip.loadable("https://zxinfo.dk/media/pub/g/Game.csw"));
  }

  @Test
  void a_disk_image_is_not_something_this_emulator_opens() {
    // Which is the honest answer for the first thing a search for "dizz" finds: its only file is
    // a TR-DOS disk, and there is no loader for one.
    assertFalse(DownloadAndUnzip.loadable(
        "https://zxinfo.dk/media/pub/sinclair/trdos/games/d/DizzyElusive.trd.zip"));
  }


  @Test
  void the_plain_tosec_dump_beats_the_ones_somebody_got_at() {
    // TOSEC names one release many times over: hacked, cracked, translated, re-dumped. Any of
    // them loads, but the fingerprint catalogue is built from whichever is chosen, so a game
    // recorded from [h Byte Rus] is recorded as something nobody else has.
    String plain = "https://archive.org/download/set/Games.zip/Games/1942/1942%20(1986)(Elite%20Systems).tap";
    String hacked = "https://archive.org/download/set/Games.zip/Games/1942/1942%20(1986)(Elite%20Systems)%5Bh%20Byte%20Rus%5D.tap";
    assertEquals(plain, DownloadAndUnzip.preferred(List.of(hacked, plain), WHOLE_URL),
        "took the copy somebody else had already changed");
    // And it outweighs the format: a snapshot loads without a tape's timing, but Commando as
    // somebody else re-dumped it is not what a search for Commando is meant to find.
    String alternate = "https://archive.org/download/set/Games.zip/Games/Commando/Commando%20(1985)(Elite%20Systems)%5Ba2%5D.z80";
    String tape = "https://archive.org/download/set/Games.zip/Games/Commando/Commando%20(1985)(Elite%20Systems).tzx";
    assertEquals(tape, DownloadAndUnzip.preferred(List.of(alternate, tape), WHOLE_URL),
        "a marked snapshot beat the plain tape");
  }

  @Test
  void a_file_is_named_the_way_it_reads_and_not_the_way_a_url_spells_it() {
    // The menu that offers the versions of a game is built from these, and a TOSEC name arrives
    // with every space and bracket escaped: "Knight%20Lore%20(1984)(Ricochet)%5Bre-release%5D.tzx".
    assertEquals("Knight Lore (1984)(Ricochet)[re-release].tzx", DownloadAndUnzip.nameOf(
        "https://archive.org/download/set/Games.zip/Games/Knight%20Lore/Knight%20Lore%20(1984)(Ricochet)%5Bre-release%5D.tzx"));
    // A plus is a plus in a path, not a space: Pac-Man Emulator is published as _+2A_+3.tap.
    assertEquals("Pac-ManEmulator_v1.6_+2A_+3.tap",
        DownloadAndUnzip.nameOf("https://zxinfo.dk/media/pub/p/Pac-ManEmulator_v1.6_+2A_+3.tap"));
    // And a name that never went through a URL comes back untouched, escaping or not.
    assertEquals("Head Over Heels .tap", DownloadAndUnzip.nameOf("/tmp/games/Head Over Heels .tap"));
  }

  @Test
  void a_snapshot_beats_a_tape_and_48k_beats_128k() {
    String tape = "https://zxinfo.dk/media/pub/g/Game.tzx.zip";
    String snapshot = "https://zxinfo.dk/media/pub/g/Game.z80.zip";
    assertEquals(snapshot, DownloadAndUnzip.preferred(List.of(tape, snapshot), WHOLE_URL));

    String for128 = "https://zxinfo.dk/media/pub/g/Game128.z80.zip";
    String for48 = "https://zxinfo.dk/media/pub/g/Game48.z80.zip";
    assertEquals(for48, DownloadAndUnzip.preferred(List.of(for128, for48), WHOLE_URL),
        "the emulator boots a 48K machine");
  }


  @Test
  void the_list_offered_is_in_the_order_it_would_have_chosen() {
    // The submenu that lets somebody take the 128K release instead of the 48K one is built from
    // this, so the top of that list has to be what would have been picked for them. Two rules
    // that disagree would put the default in the middle of the menu.
    String tape = "https://zxinfo.dk/media/pub/g/Game.tzx.zip";
    String snapshot = "https://zxinfo.dk/media/pub/g/Game.z80.zip";
    String for128 = "https://zxinfo.dk/media/pub/g/Game128.tzx.zip";
    java.util.List<String> ordered =
        DownloadAndUnzip.byPreference(List.of(for128, tape, snapshot), WHOLE_URL);
    assertEquals(snapshot, ordered.get(0), "the list does not start with what it would choose");
    assertEquals(DownloadAndUnzip.preferred(ordered, WHOLE_URL), ordered.get(0),
        "the order and the choice disagree");
    assertEquals(3, ordered.size(), "the list lost one on the way");
  }

  @Test
  void nothing_loadable_answers_nothing() {
    assertNull(DownloadAndUnzip.preferred(
        List.of("https://zxinfo.dk/media/pub/g/Game.trd.zip",
            "https://zxinfo.dk/media/pub/g/Cover.jpg"), WHOLE_URL),
        "answered with something it cannot open");
    assertNull(DownloadAndUnzip.chooseLoadable(List.of()),
        "a folder with nothing in it was answered with its first file");
  }

  @Test
  void what_comes_out_of_an_archive_is_still_there_tomorrow() throws Exception {
    // A session keeps a machine's tape by where it is, and the temporary folder is emptied when
    // the computer starts again. Two archives with a game.tap each also unpacked into the same
    // folder, so opening the second changed the first one's tape under it.
    Path archives = Files.createTempDirectory("archives");
    Path one = Shelf.create().of(zipWith(archives.resolve("one.zip"), "game.tap", 1).toUri().toString()).fileHandedTo(file -> file);
    Path other = Shelf.create().of(zipWith(archives.resolve("other.zip"), "game.tap", 2).toUri().toString()).fileHandedTo(file -> file);
    assertTrue(one.startsWith(Configuration.home().toPath()), "kept in " + one + ", which does not last");
    assertArrayEquals(new byte[]{1}, Files.readAllBytes(one), "the second archive's tape went over the first's");
    assertArrayEquals(new byte[]{2}, Files.readAllBytes(other));
  }

  @Test
  void what_comes_down_is_kept_where_its_address_says() throws Exception {
    // A folder named by a hash of the URL kept things apart and hid them: nobody could walk
    // ~/.oozx/downloads and find the tape they fetched last week. The address itself does both.
    Path archives = Files.createTempDirectory("archives");
    Path tape = Shelf.create().of(zipWith(archives.resolve("Big Brother.tzx.zip"), "game.tzx", 3).toUri().toString()).fileHandedTo(file -> file);
    assertEquals(Configuration.home().toPath().resolve("downloads").resolve("disk")
        .resolve(archives.toAbsolutePath().toString().substring(1)).resolve("Big Brother.tzx.zip").resolve("game.tzx"), tape);
    assertEquals(Path.of("zxinfo.dk", "media", "zxdb", "entries", "0030743", "BigBrother.z80.zip"),
        Configuration.home().toPath().resolve("downloads").relativize(
            DownloadAndUnzip.placeFor("https://zxinfo.dk/media/zxdb/entries/0030743/BigBrother.z80.zip")));
    assertEquals(Path.of("www.rzxarchive.co.uk", "0", "techted48.rzx"),
        Configuration.home().toPath().resolve("downloads").relativize(
            DownloadAndUnzip.placeFor("https://www.rzxarchive.co.uk/0/techted48.rzx")));
  }

  private static Path zipWith(Path zip, String entry, int content) throws Exception {
    try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(zip))) {
      out.putNextEntry(new ZipEntry(entry));
      out.write(content);
      out.closeEntry();
    }
    return zip;
  }
}
