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


package com.fpetrola.oozx.speccy.desktop;

import com.fpetrola.oozx.speccy.devices.Session;
import java.awt.Rectangle;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;
import dev.plugdesk.desk.WhatIsMissing;
import java.lang.reflect.Field;
import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.games.Carrier;
import com.fpetrola.oozx.speccy.devices.Equipment;
import com.fpetrola.oozx.speccy.devices.Opens;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.BiConsumer;
import com.fpetrola.oozx.games.GameData;
import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.devices.Desk;
import com.fpetrola.oozx.speccy.devices.MachineFrame;
import com.fpetrola.oozx.speccy.devices.WhatGameThisIs;
import com.fpetrola.oozx.speccy.peripherals.MachineCore;
import com.fpetrola.oozx.speccy.peripherals.SpeccyEmulatorCore;
import com.sun.net.httpserver.HttpServer;
import java.awt.Window;
import java.net.InetSocketAddress;
import java.io.File;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.JOptionPane;
import javax.swing.JFileChooser;
import javax.swing.JMenuItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/** A zip chosen on the desk is still the game once a machine, a deck or a recent file is made of it. */
class TheDeskKeepsTheChosenGameTest {

  @TempDir
  Path disk;

  private static final BlockingQueue<String> said = new LinkedBlockingQueue<>();
  private static final List<String> questions = new CopyOnWriteArrayList<>();
  private static volatile boolean declined;
  private MockedStatic<JOptionPane> messages;
  private MockedConstruction<JDialog> dialogs;
  private Timer awake;

  /**
   * Dialogs are stood in for on the event thread, the only one they reach; the timer keeps that thread
   * from being replaced, and closes what a real screen may still show from another one.
   */
  @BeforeEach
  void noDialogsOnTheScreen() throws Exception {
    said.clear();
    declined = false;
    SwingUtilities.invokeAndWait(() -> {
      messages = mockStatic(JOptionPane.class, asked -> {
        if (asked.getMethod().getName().equals("showMessageDialog")) said.add(String.valueOf(asked.<Object>getArgument(1)));
        if (!asked.getMethod().getName().equals("showInputDialog")) return null;
        questions.add(String.valueOf(asked.<Object>getArgument(1)));
        return declined ? null : asked.<Object[]>getArgument(5)[1];
      });
      dialogs = mockConstruction(JDialog.class);
      awake = new Timer(100, tick -> Arrays.stream(Window.getWindows())
          .filter(JDialog.class::isInstance).forEach(Window::dispose));
      awake.start();
    });
  }

  @AfterEach
  void theScreenIsBack() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      awake.stop();
      dialogs.close();
      messages.close();
    });
  }

  private Path zip(String name, String entry) throws Exception {
    Path zip = disk.resolve(name);
    try (OutputStream out = Files.newOutputStream(zip); ZipOutputStream packed = new ZipOutputStream(out)) {
      packed.putNextEntry(new ZipEntry(entry));
      packed.write(1);
    }
    return zip;
  }

  /** The real desk, with no window opened for a file, only told which. */
  private static ZXSpectrumDesktopApp desk(MachinesOnTheDesk.MachineMaker machines, AtomicReference<File> opened)
      throws Exception {
    AtomicReference<ZXSpectrumDesktopApp> made = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> made.set(new ZXSpectrumDesktopApp(new MachinesOnTheDesk() {
      @Override
      public MachinesOnTheDesk.MachineMaker building() {
        return machines;
      }

      @Override
      public Optional<MachineFrame> openFor(File file) {
        opened.set(file);
        return Optional.empty();
      }
    })));
    return made.get();
  }

  private TheGame given(Consumer<ZXSpectrumDesktopApp> asked) throws Exception {
    CompletableFuture<TheGame> given = new CompletableFuture<>();
    ZXSpectrumDesktopApp desk = desk((game, machine, like) -> {
      given.complete(game);
      while (true) LockSupport.park();
    }, new AtomicReference<>());
    SwingUtilities.invokeLater(() -> asked.accept(desk));
    return given.get(20, TimeUnit.SECONDS);
  }

  @Test
  void aZipWithOneGameIsWhatTheMachineIsGiven() throws Exception {
    Path zip = zip("exolon.zip", "game.z80");
    TheGame game = given(desk -> desk.open(zip.toString()));
    Files.writeString(disk.resolve("exolon.gfx"), "colours");
    assertEquals("game.z80", game.fileHandedTo(file -> file.getFileName().toString()));
    assertEquals(List.of("beside"), game.dataOf("gfx").stream().map(GameData::origin).toList());
  }

  @Test
  void thePartOfAZipThatWasChosenReachesTheMachineAndSoDoesTheZip() throws Exception {
    Path zip = disk.resolve("two.zip");
    try (OutputStream out = Files.newOutputStream(zip); ZipOutputStream packed = new ZipOutputStream(out)) {
      for (String entry : List.of("a.z80", "b.z80")) {
        packed.putNextEntry(new ZipEntry(entry));
        packed.write(1);
      }
    }
    TheGame game = given(desk -> play(desk, "two", zip.toUri().toString(), "b.z80"));
    assertEquals("b.z80", game.fileHandedTo(file -> file.getFileName().toString()));
  }

  @Test
  void whichPartOfSeveralIsAskedOnTheEventThreadWhereverItIsAskedFrom() throws Exception {
    String zip = twoSides().toUri().toString();
    TheGame game = given(desk -> play(desk, "two", zip, null));
    assertEquals("b.z80", game.fileHandedTo(file -> file.getFileName().toString()));
    ZXSpectrumDesktopApp desk = desk((file, machine, like) -> null, new AtomicReference<>());
    AtomicReference<String> chosen = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> chosen.set(desk.choosePart("two", List.of("a.z80", "b.z80"))));
    assertEquals("b.z80", chosen.get());
    assertEquals("b.z80", Desk.theOne().choosePart("two", List.of("a.z80", "b.z80")));
    assertEquals("two has 2 parts. Which one?", questions.getLast());
    questions.clear();
    assertEquals("a.z80", desk.choosePart("one", List.of("a.z80")));
    assertEquals(List.of(), questions);
  }

  @Test
  void aRecordingOfSeveralPartsOfAGameIsAskedForOnceAndReachesItsPlayer() throws Exception {
    String zipped = packed("asked.zip", "qa.toyrec", "qb.toyrec").toString();
    TheGame game = Shelf.create().of(zipped, parts -> Desk.theOne().choosePart("Exolon", parts),
        new Listed("0001720", "Exolon", Optional.empty()));
    CompletableFuture<Boolean> done = new CompletableFuture<>();
    questions.clear();
    assertEquals("player qb.toyrec", receivedBy((desk, received) -> desk.open(game, () -> done.complete(true)), ".toyrec"));
    assertTrue(done.get(20, TimeUnit.SECONDS));
    assertEquals(List.of("Exolon has 2 parts. Which one?"), questions);
    assertEquals(zipped + "#qb.toyrec", origin.get());
    assertSame(game, played.get());
    assertEquals("0001720 Exolon", played.get().inTheCatalogue().map(known -> known.id() + " " + known.title()).orElseThrow());
  }

  /** As a recording kept or picked: opened with the part noted, and asked when there is none. */
  private static void play(ZXSpectrumDesktopApp desk, String label, String url, String entry) {
    desk.open(new OOZxConfiguration.Favorite(url, label, "RECORDING", null, entry)
        .on(Shelf.create(), parts -> desk.choosePart(label, parts)), () -> { });
  }

  /** Opened that way, then again from the history and from a favourite: always that part, on the 128K. */
  private void comesBackOnThe128(String part, Consumer<ZXSpectrumDesktopApp> first) throws Exception {
    Noting noting = new Noting();
    OOZxConfiguration.SnapshotHistoryEntry entry = noting.noted(noting.asked(first));
    noting.noted(noting.asked(desk -> desk.openSaved(entry)));
    SwingUtilities.invokeAndWait(() -> noting.desk.keep(noting.windows.getLast()));
    OOZxConfiguration.Favorite kept = noting.desk.configuration().getFavorites().getLast();
    noting.noted(noting.asked(desk -> desk.open(kept.on(Shelf.create(), parts -> "a.z80"), () -> { })));
    assertEquals(Collections.nCopies(3, "Spectrum 128K"), noting.machines);
    assertEquals(Collections.nCopies(3, part), noting.given);
  }

  @Test
  void aFileOfNoCatalogueComesBackOnTheMachineChosen() throws Exception {
    String file = named("mine.z80").toString();
    comesBackOnThe128("mine.z80", desk -> desk.open(Shelf.create().of(file).onMachine("Spectrum 128K"), () -> { }));
  }

  @Test
  void aPartOfAZipOfNoCatalogueComesBackOnTheMachineChosen() throws Exception {
    String zip = twoSides().toString();
    comesBackOnThe128("b.z80",
        desk -> desk.open(Shelf.create().of(zip, parts -> "b.z80").onMachine("Spectrum 128K"), () -> { }));
  }

  @Test
  void cancellingWhichPartOpensNothing() throws Exception {
    Noting noting = new Noting();
    String zip = twoSides().toString();
    CompletableFuture<Boolean> done = new CompletableFuture<>();
    declined = true;
    questions.clear();
    List<Consumer<ZXSpectrumDesktopApp>> ways = List.of(
        desk -> desk.open(zip),
        desk -> play(desk, "two", zip, null),
        desk -> desk.open(Shelf.create().of(zip, parts -> desk.choosePart("two", parts)), () -> done.complete(true)));
    for (int way = 0; way < ways.size(); way++) {
      noting.asked(ways.get(way));
      for (int waited = 0; waited < 200 && questions.size() <= way; waited++) Thread.sleep(50);
    }
    assertTrue(done.get(20, TimeUnit.SECONDS));
    Thread.sleep(500);
    assertEquals(3, questions.size());
    assertEquals(List.of(), noting.given);
    assertEquals(List.of(), noting.history());
    assertNull(said.poll());
  }

  @Test
  void theDeckOfAMachineMadeFromAZipIsGivenTheTape() throws Exception {
    Path zip = zip("exolon.tap.zip", "exolon.tap");
    AtomicReference<File> opened = new AtomicReference<>();
    Files.write(disk.resolve("exolon.tap"), new byte[] {1});
    ZXSpectrumDesktopApp desk = desk((file, machine, like) -> null, opened);
    Speccy speccy = Speccy.create();
    speccy.init();
    SwingUtilities.invokeAndWait(() -> AWindowNothingOpensYetTest.machines(desk).createNewEmulator(startedOn(speccy, disk.resolve("exolon.tap")), zip.toString()));
    assertEquals("exolon.tap", opened.get().getName());
  }

  @Test
  void pluginsSeeTheRealFileAndTheHistoryNamesItAsWhoeverKnowsGames() throws Exception {
    Path zip = zip("exolon.zip", "exolon.z80");
    Noting noting = new Noting();
    Object installed = plugged("aboutGames", Set.of(knowing(new Listed("0001720", "Exolon", Optional.empty()))));
    try {
      assertEquals("Exolon", noting.noted(noting.asked(desk -> desk.open(zip.toString()))).getGameName());
    } finally {
      plugged("aboutGames", installed);
    }
    assertEquals(List.of("exolon.z80"), noting.given);
    SwingUtilities.invokeAndWait(() -> noting.desk.keep(noting.windows.getLast()));
    assertTrue(noting.desk.configuration().getFavorites().stream()
        .anyMatch(kept -> kept.getSource().equals(zip.toString()) && "0001720".equals(kept.getGameId())));
  }

  private static WhatGameThisIs knowing(TheGame.InTheCatalogue answer) {
    return new WhatGameThisIs() {
      @Override
      public Optional<TheGame.InTheCatalogue> gameIn(TheGame game) {
        return Optional.ofNullable(answer);
      }

      @Override
      public void show(TheGame game) {
      }
    };
  }

  @Test
  void aZipThatCannotBeReadDoesNotStopItsMachineFromComingBack() throws Exception {
    Path zip = Files.writeString(disk.resolve("broken.zip"), "not a zip");
    AtomicReference<File> opened = new AtomicReference<>();
    ZXSpectrumDesktopApp desk = desk((file, machine, like) -> null, opened);
    Speccy speccy = Speccy.create();
    speccy.init();
    SwingUtilities.invokeAndWait(() -> AWindowNothingOpensYetTest.machines(desk).createNewEmulator(new SpeccyEmulatorCore(speccy), zip.toString()));
  }

  @Test
  void whoeverAskedForAGameIsToldWhenItIsLoadedAndWhenItCouldNotBe() throws Exception {
    Path snapshot = Files.write(disk.resolve("exolon.z80"), new byte[] {1});
    Speccy speccy = Speccy.create();
    speccy.init();
    for (MachinesOnTheDesk.MachineMaker machines : List.<MachinesOnTheDesk.MachineMaker>of(
        (file, machine, like) -> startedOn(speccy, snapshot),
        (file, machine, like) -> {
          throw new IllegalStateException("no machine");
        })) {
      ZXSpectrumDesktopApp desk = desk(machines, new AtomicReference<>());
      CompletableFuture<Boolean> told = new CompletableFuture<>();
      SwingUtilities.invokeAndWait(
          () -> desk.open(Shelf.create().of(snapshot.toString()), () -> told.complete(true)));
      assertTrue(told.get(20, TimeUnit.SECONDS));
    }
  }

  @Test
  void aStateThatCannotBeSavedIsSaidEveryTime() throws Exception {
    File chosen = disk.resolve("exolon.nobody").toFile();
    SwingUtilities.invokeAndWait(() -> {
      try (var choosers = mockConstruction(JFileChooser.class, (chooser, how) -> {
        when(chooser.showSaveDialog(any())).thenReturn(JFileChooser.APPROVE_OPTION);
        when(chooser.getSelectedFile()).thenReturn(chosen);
        when(chooser.getCurrentDirectory()).thenReturn(disk.toFile());
      })) {
        ZXSpectrumDesktopApp desk = AWindowNothingOpensYetTest.deskWith((game, machine, like) -> null);
        Speccy speccy = Speccy.create();
        speccy.init();
        AWindowNothingOpensYetTest.machines(desk).createNewEmulator(new SpeccyEmulatorCore(speccy));
        JMenuItem save = Arrays.stream(desk.menus().getMenu(0).getMenuComponents()).filter(JMenuItem.class::isInstance)
            .map(JMenuItem.class::cast).filter(item -> item.getText().equals("Save State...")).findFirst().orElseThrow();
        said.clear();
        save.doClick(0);
        save.doClick(0);
      }
    });
    for (int time = 0; time < 2; time++) assertTrue(String.valueOf(said.poll(20, TimeUnit.SECONDS)).startsWith("Could not save " + chosen));
  }

  /** A desk with an empty history and nothing kept, telling what its machines are given. */
  private final class Noting {
    final List<String> given = new CopyOnWriteArrayList<>();
    final List<String> machines = new CopyOnWriteArrayList<>();
    final AtomicInteger restored = new AtomicInteger();
    final List<EmulatorInternalFrame> windows = new CopyOnWriteArrayList<>();
    final ZXSpectrumDesktopApp desk;
    final Supplier<MachineCore> bare;

    Noting() throws Exception {
      Speccy speccy = Speccy.create();
      speccy.init();
      bare = () -> new SpeccyEmulatorCore(speccy);
      AtomicReference<ZXSpectrumDesktopApp> made = new AtomicReference<>();
      MachinesOnTheDesk.MachineMaker building = (game, machine, like) -> {
        given.add(game == null ? "bare" : game.fileHandedTo(file -> file.getFileName().toString()));
        machines.add(String.valueOf(machine));
        return new SpeccyEmulatorCore(speccy);
      };
      MachinesOnTheDesk.MachineMaker restoring = new MachinesOnTheDesk.MachineMaker() {
        @Override
        public MachineCore of(TheGame game, String machine, Consumer<Speccy> like) {
          return building.of(game, machine, like);
        }

        @Override
        public Optional<MachineCore> restored(String session) {
          restored.incrementAndGet();
          return Optional.of(new SpeccyEmulatorCore(speccy));
        }
      };
      SwingUtilities.invokeAndWait(() -> made.set(new ZXSpectrumDesktopApp(new MachinesOnTheDesk() {
        @Override
        public MachinesOnTheDesk.MachineMaker building() {
          return restoring;
        }

        @Override
        public Optional<MachineFrame> openFor(File file) {
          return Optional.empty();
        }

        @Override
        public EmulatorInternalFrame createNewEmulator(MachineCore built, String path) {
          EmulatorInternalFrame window = super.createNewEmulator(built, path);
          windows.add(window);
          return window;
        }
      })));
      desk = made.get();
      SwingUtilities.invokeAndWait(() -> {
        desk.configuration().getSnapshotHistory().clear();
        desk.configuration().getFavorites().clear();
      });
    }

    List<OOZxConfiguration.SnapshotHistoryEntry> history() throws Exception {
      AtomicReference<List<OOZxConfiguration.SnapshotHistoryEntry>> now = new AtomicReference<>();
      SwingUtilities.invokeAndWait(() -> now.set(List.copyOf(desk.configuration().getSnapshotHistory().values())));
      return now.get();
    }

    /** The entry noted at that time or after it, waited for. */
    OOZxConfiguration.SnapshotHistoryEntry noted(long since) throws Exception {
      for (int waited = 0; waited < 400; waited++) {
        List<OOZxConfiguration.SnapshotHistoryEntry> now = history();
        if (!now.isEmpty() && now.getLast().getLoadedTime() >= since) return now.getLast();
        Thread.sleep(50);
      }
      throw new AssertionError("nothing was noted");
    }

    long asked(Consumer<ZXSpectrumDesktopApp> what) throws Exception {
      Thread.sleep(5);
      long now = System.currentTimeMillis();
      SwingUtilities.invokeLater(() -> what.accept(desk));
      return now;
    }
  }

  @Test
  void theDeskKnowsWhichGameItOpenedOnAMachine() throws Exception {
    Path zip = zip("exolon.zip", "game.z80");
    Noting noting = new Noting();
    noting.noted(noting.asked(desk -> desk.open(zip.toString())));
    SwingUtilities.invokeAndWait(() -> {
      Desk desk = noting.desk;
      assertEquals(Optional.of(zip.toString()), desk.gameOn(noting.windows.getLast()).map(TheGame::origin));
      assertEquals(Optional.empty(), desk.gameOn(AWindowNothingOpensYetTest.machines(noting.desk).createNewEmulator(noting.bare.get())));
    });
  }

  private Path twoSides() throws Exception {
    return packed("sides.zip", "a.z80", "b.z80");
  }

  private static final TheGame.InTheCatalogue CATALOGUED_EXOLON =
      new Listed("0001720", "Exolon", Optional.of("Spectrum 128K"));

  private static Consumer<ZXSpectrumDesktopApp> sideBOf(Path zip) {
    return desk -> desk.open(Shelf.create().of(zip.toString(), parts -> "b.z80", CATALOGUED_EXOLON), () -> { });
  }

  @Test
  void whatIsOpenedIsNotedOnceWithItsPartAndNoState() throws Exception {
    Noting noting = new Noting();
    Path zip = twoSides();
    noting.noted(noting.asked(sideBOf(zip)));
    OOZxConfiguration.SnapshotHistoryEntry entry = noting.noted(noting.asked(sideBOf(zip)));
    assertEquals(List.of("Exolon", zip.toString()), List.of(entry.getGameName(), entry.getFilePath()));
    assertNull(entry.getInitialStateId());
    assertEquals(1, noting.history().size());
    assertEquals("b.z80", entry.on(Shelf.create(), parts -> "a.z80").fileHandedTo(file -> file.getFileName().toString()));
  }

  @Test
  void aHistoryThatCannotBeWrittenIsNoErrorOfOpening() throws Exception {
    Noting noting = new Noting();
    CompletableFuture<Boolean> tried = new CompletableFuture<>();
    noting.desk.config = new OOZxConfiguration() {
      @Override
      public void played(TheGame game, String title) {
        tried.complete(true);
        throw new IllegalStateException("cannot note");
      }
    };
    noting.asked(desk -> desk.open(disk.resolve("unnoted.z80").toString()));
    named("unnoted.z80");
    assertTrue(tried.get(20, TimeUnit.SECONDS));
    Thread.sleep(300);
    assertNull(said.poll());
  }

  /** The history of a config.json as written when entries kept a state and windows what nobody reads now. */
  private static OOZxConfiguration.SnapshotHistoryEntry readFromAnOldFile(Noting noting, String file, String name) throws Exception {
    String window = "{\"type\":\"EMULATOR\",\"zorder\":1,\"snapshotName\":\"s\",\"searchQuery\":\"q\","
        + "\"turboMode\":true,\"muted\":true,\"paused\":true,\"snapshotId\":\"snapshot_2\"}";
    String path = new ObjectMapper().writeValueAsString(file);
    OOZxConfiguration old = OOZxConfiguration.read("{\"openWindows\":[" + window + "],\"mainWindowState\":" + window
        + ",\"snapshots\":{\"snapshot_1\":\"an old state\"},\"snapshotHistory\":{" + path + ":{\"gameName\":\"" + name
        + "\",\"filePath\":" + path + ",\"loadedTime\":1700000000000,\"initialStateId\":\"snapshot_1\"}}}");
    assertEquals("snapshot_2", old.getOpenWindows().getFirst().getSnapshotId());
    SwingUtilities.invokeAndWait(() -> {
      noting.desk.configuration().setSnapshots(old.getSnapshots());
      noting.desk.configuration().setSnapshotHistory(old.getSnapshotHistory());
    });
    return old.getSnapshotHistory().values().iterator().next();
  }

  @Test
  void aMachineAnOlderOneKeptInsideTheConfigurationComesBackOnceWhereItWas() throws Exception {
    Noting noting = new Noting();
    OOZxConfiguration old = OOZxConfiguration.read("{\"openWindows\":[{\"type\":\"EMULATOR\",\"x\":30,\"y\":40,"
        + "\"width\":500,\"height\":400,\"snapshotId\":\"snapshot_2\"}],\"snapshots\":{\"snapshot_2\":\"an old state\"}}");
    SwingUtilities.invokeAndWait(() -> {
      noting.desk.configuration().setSnapshots(old.getSnapshots());
      assertEquals(List.of(), noting.desk.bringBack(Session.WITHOUT_MACHINES, old.getOpenWindows()));
    });
    assertEquals(1, noting.restored.get());
    assertEquals(new Rectangle(30, 40, 500, 400), noting.windows.getLast().getBounds());
  }

  @Test
  void aFullHistoryKeepsNoState() throws Exception {
    Noting noting = new Noting();
    for (int i = 0; i < 25; i++) {
      Path snapshot = named("game" + i + ".z80");
      noting.noted(noting.asked(desk -> desk.open(snapshot.toString())));
    }
    assertEquals(20, noting.history().size());
    assertEquals(Map.of(), noting.desk.configuration().getSnapshots());
    int size = new ObjectMapper().writeValueAsString(noting.desk.configuration()).length();
    assertTrue(size < 20_000, size + " characters");
  }

  @Test
  void aTapeReopenedFromTheHistoryIsLoadedAgainAsTheFirstTimeWhateverStateAnOldEntryHad() throws Exception {
    Noting noting = new Noting();
    Path tape = named("tape.tap");
    Object starters = plugged("starters", Set.of(STARTS_A_MACHINE));
    noting.noted(noting.asked(desk -> desk.open(tape.toString())));
    OOZxConfiguration.SnapshotHistoryEntry old = readFromAnOldFile(noting, tape.toString(), "tape.tap");
    try {
      noting.noted(noting.asked(desk -> desk.openSaved(old)));
      assertEquals(List.of("tape.tap", "tape.tap"), noting.given);
      assertEquals(0, noting.restored.get());
    } finally {
      plugged("starters", starters);
    }
  }

  @Test
  void anEntryWhoseFileIsGoneComesBackFromItsOldStateOrSaysSoAndStays() throws Exception {
    Noting noting = new Noting();
    Path gone = disk.resolve("gone.z80");
    OOZxConfiguration.SnapshotHistoryEntry old = readFromAnOldFile(noting, gone.toString(), "Gone");
    SwingUtilities.invokeAndWait(() -> noting.desk.openSaved(old));
    assertEquals(1, noting.restored.get());
    SwingUtilities.invokeAndWait(() -> noting.desk.openSaved(new OOZxConfiguration.SnapshotHistoryEntry("Gone", gone.toString(), 0)));
    String message = said.poll(20, TimeUnit.SECONDS);
    assertTrue(message != null && message.contains("gone.z80"), message);
    assertEquals(List.of(), noting.given);
    assertEquals(1, noting.history().size());
  }

  @Test
  void aFavouriteOfAnEntryRestoredFromItsStateKeepsWhatTheCatalogueSaid() throws Exception {
    Noting noting = new Noting();
    String gone = disk.resolve("gone.z80").toString();
    SwingUtilities.invokeAndWait(() -> {
      OOZxConfiguration config = noting.desk.configuration();
      config.played(Shelf.create().of(gone, parts -> "", CATALOGUED_EXOLON), "Exolon");
      String state = "snapshot_1";
      config.setSnapshots(new HashMap<>(Map.of(state, "an old state")));
      config.getSnapshotHistory().values().forEach(entry -> entry.setInitialStateId(state));
      noting.desk.openSaved(config.getSnapshotHistory().values().iterator().next());
      noting.desk.keep(noting.windows.getLast());
    });
    OOZxConfiguration.Favorite kept = noting.desk.configuration().getFavorites().getLast();
    assertEquals(List.of("Exolon", "0001720"), List.of(kept.getTitle(), kept.getGameId()));
    assertEquals(Optional.of("Spectrum 128K"),
        kept.on(Shelf.create(), parts -> "").inTheCatalogue().flatMap(TheGame.InTheCatalogue::machine));
  }

  @Test
  void aFavouriteOfAnEntryRestoredFromItsStateKeepsTheTitleOnlyTheHistoryKnew() throws Exception {
    Noting noting = new Noting();
    OOZxConfiguration.SnapshotHistoryEntry old = readFromAnOldFile(noting, disk.resolve("gone.z80").toString(), "Jet Set");
    SwingUtilities.invokeAndWait(() -> {
      noting.desk.openSaved(old);
      noting.desk.keep(noting.windows.getLast());
    });
    assertEquals(1, noting.restored.get());
    assertEquals("Jet Set", noting.desk.configuration().getFavorites().getLast().getTitle());
  }

  @Test
  void theStarOfAMachineARecordingDrivesKeepsTheRecording() throws Exception {
    Noting noting = new Noting();
    Equipment playing = playingAlready("http://somewhere/played.rzx", "Played");
    Object equipment = plugged("equipment", Set.of(playing));
    try {
      SwingUtilities.invokeAndWait(() -> {
        EmulatorInternalFrame machine = AWindowNothingOpensYetTest.machines(noting.desk).createNewEmulator(noting.bare.get());
        AWindowNothingOpensYetTest.machines(noting.desk).equipment().another(playing.name()).orElseThrow()
            .attachTo(machine);
        noting.desk.keep(machine);
      });
    } finally {
      plugged("equipment", equipment);
    }
    OOZxConfiguration.Favorite kept = noting.desk.configuration().getFavorites().getLast();
    assertEquals(List.of("http://somewhere/played.rzx", "Played", "RECORDING"),
        List.of(kept.getSource(), kept.getTitle(), kept.isRecording() ? "RECORDING" : "GAME"));
  }

  private static Equipment playingAlready(String from, String label) {
    return new Equipment() {
      @Override
      public String name() {
        return "Toy recording";
      }

      @Override
      public boolean opens(File file) {
        return false;
      }

      @Override
      public MachineFrame open() {
        class Playing extends MachineFrame implements Opens {
          Playing() {
            super("Toy recording");
            assemble(new javax.swing.JPanel());
          }

          @Override
          protected String expandTip() {
            return "";
          }

          @Override
          protected String attachTip() {
            return "";
          }

          @Override
          public void open(File file) {
          }

          @Override
          public boolean empty() {
            return false;
          }

          @Override
          public String cameFrom() {
            return from;
          }

          @Override
          public String label() {
            return label;
          }
        }
        return new Playing();
      }
    };
  }

  @Test
  void anEntryWithNoFileStartsAMachineOnItsOwn() throws Exception {
    Noting noting = new Noting();
    SwingUtilities.invokeAndWait(() -> {
      noting.desk.openSaved(new OOZxConfiguration.SnapshotHistoryEntry("", "", 0));
    });
    Thread.sleep(300);
    assertEquals(List.of("bare"), noting.given);
    assertNull(said.poll());
  }

  @Test
  void anEntryOfAnAddressIsBroughtOffTheEventThread() throws Exception {
    Noting noting = new Noting();
    CountDownLatch returned = new CountDownLatch(1);
    CompletableFuture<Boolean> answeredAfterReturning = new CompletableFuture<>();
    HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/", exchange -> {
      try {
        answeredAfterReturning.complete(returned.await(5, TimeUnit.SECONDS));
      } catch (InterruptedException stopped) {
        throw new IOException(stopped);
      }
      exchange.sendResponseHeaders(200, 1);
      exchange.getResponseBody().write(1);
      exchange.close();
    });
    server.start();
    try {
      String address = "http://127.0.0.1:" + server.getAddress().getPort() + "/far" + System.nanoTime() + ".z80";
      OOZxConfiguration.SnapshotHistoryEntry old = readFromAnOldFile(noting, address, "Far");
      SwingUtilities.invokeAndWait(() -> {
        noting.desk.openSaved(old);
        returned.countDown();
      });
      assertTrue(answeredAfterReturning.get(20, TimeUnit.SECONDS));
      noting.noted(noting.history().getLast().getLoadedTime() + 1);
      assertEquals(1, noting.given.size());
      assertEquals(0, noting.restored.get());
    } finally {
      server.stop(0);
    }
  }

  @Test
  void reopenedFromTheHistoryItIsTheSamePartUnderTheSameTitle() throws Exception {
    Noting noting = new Noting();
    Path zip = twoSides();
    OOZxConfiguration.SnapshotHistoryEntry first = noting.noted(noting.asked(sideBOf(zip)));
    noting.given.clear();
    OOZxConfiguration.SnapshotHistoryEntry again =
        noting.noted(noting.asked(desk -> desk.openSaved(first)));
    assertEquals(List.of("b.z80"), noting.given);
    assertEquals("Exolon", again.getGameName());
    SwingUtilities.invokeAndWait(() -> noting.desk.keep(noting.windows.getLast()));
    OOZxConfiguration.Favorite kept = noting.desk.configuration().getFavorites().getLast();
    assertEquals(List.of("Exolon", "b.z80", "0001720"), List.of(kept.getTitle(), kept.getEntry(), kept.getGameId()));
    assertEquals(Optional.of("Spectrum 128K"),
        kept.on(Shelf.create(), parts -> "a.z80").inTheCatalogue().flatMap(TheGame.InTheCatalogue::machine));
  }

  @Test
  void aTitleNobodyElseKnowsSurvivesBeingReopened() throws Exception {
    Noting noting = new Noting();
    Path snapshot = named("jsw.z80");
    Object installed = plugged("aboutGames", Set.of(knowing(null)));
    try {
      SwingUtilities.invokeAndWait(() -> noting.desk.configuration().played(Shelf.create().of(snapshot.toString()), "Jet Set"));
      OOZxConfiguration.SnapshotHistoryEntry kept = noting.history().getLast();
      assertEquals("Jet Set", noting.noted(noting.asked(desk -> desk.openSaved(kept))).getGameName());
      SwingUtilities.invokeAndWait(() -> noting.desk.keep(noting.windows.getLast()));
      assertEquals("Jet Set", noting.desk.configuration().getFavorites().getLast().getTitle());
    } finally {
      plugged("aboutGames", installed);
    }
  }

  @Test
  void anEntryNoCatalogueChoseIsRecognisedAgainOnBeingReopened() throws Exception {
    Noting noting = new Noting();
    Path snapshot = named("known.z80");
    OOZxConfiguration.SnapshotHistoryEntry first = noting.noted(noting.asked(desk -> desk.open(snapshot.toString())));
    Object installed = plugged("aboutGames", Set.of(knowing(new Listed("0001720", "Exolon", Optional.of("Spectrum 128K")))));
    try {
      assertEquals("Exolon", noting.noted(noting.asked(desk -> desk.openSaved(first))).getGameName());
      assertEquals("Spectrum 128K", noting.machines.getLast());
    } finally {
      plugged("aboutGames", installed);
    }
  }

  public static class ToyRecordings implements Carrier {
    @Override
    public List<Path> takenOutOf(Path file) {
      if (!file.toString().endsWith(".toyrec")) return List.of();
      try {
        return List.of(Files.copy(file, Files.createTempDirectory("toy").resolve("photo.z80")));
      } catch (IOException broken) {
        throw new UncheckedIOException(broken);
      }
    }
  }

  private static final AtomicReference<String> handed = new AtomicReference<>();

  private static final AtomicReference<String> origin = new AtomicReference<>();

  private static final AtomicReference<TheGame> played = new AtomicReference<>();

  private static Equipment playerOf(BlockingQueue<String> received, String... endings) {
    return new Equipment() {
      @Override
      public String name() {
        return "Toy player";
      }

      @Override
      public boolean opens(File file) {
        return Arrays.stream(endings).anyMatch(file.getName()::endsWith);
      }

      @Override
      public MachineFrame open() {
        class Player extends MachineFrame implements Opens {
          Player() {
            super("Toy player");
          }

          @Override
          protected String expandTip() {
            return "";
          }

          @Override
          protected String attachTip() {
            return "";
          }

          @Override
          public void open(File file) {
            received.add("player " + file.getName());
          }

          @Override
          public void open(TheGame game, File file, String from) {
            handed.set(game.fileHandedTo(real -> real.getFileName().toString()));
            played.set(game);
            origin.set(game.part().map(entry -> from + "#" + entry).orElse(from));
            Opens.super.open(game, file, from);
          }

          @Override
          public boolean empty() {
            return true;
          }
        }
        return new Player();
      }
    };
  }

  private static final StartsAMachineOn STARTS_A_MACHINE = new StartsAMachineOn() {
    @Override
    public boolean handles(File file) {
      return file.getName().endsWith(".z80") || file.getName().endsWith(".tap");
    }

    @Override
    public Going start(Speccy machine, TheGame game) {
      return null;
    }
  };

  private static Object plugged(String field, Object now) throws Exception {
    Field set = WhatIsPluggedIn.class.getDeclaredField(field);
    set.setAccessible(true);
    Object before = set.get(WhatIsPluggedIn.theOne());
    set.set(WhatIsPluggedIn.theOne(), now);
    return before;
  }

  /** Who is given the file in the end, on a desk with that player plugged in, answering whatever it asks. */
  private static String receivedBy(BiConsumer<ZXSpectrumDesktopApp, BlockingQueue<String>> asked, String... playerEndings)
      throws Exception {
    BlockingQueue<String> received = new LinkedBlockingQueue<>();
    Object equipment = plugged("equipment", Set.of(playerOf(received, playerEndings)));
    Object starters = plugged("starters", Set.of(STARTS_A_MACHINE));
    try {
      ZXSpectrumDesktopApp desk = desk((game, machine, like) -> {
        received.add("machine " + game.fileHandedTo(file -> file.getFileName().toString()));
        throw new IllegalStateException("only watching");
      }, new AtomicReference<>());
      SwingUtilities.invokeLater(() -> asked.accept(desk, received));
      String first = received.poll(20, TimeUnit.SECONDS);
      Thread.sleep(500);
      return first;
    } finally {
      plugged("equipment", equipment);
      plugged("starters", starters);
    }
  }

  private Path packed(String name, String... entries) throws Exception {
    Path zip = disk.resolve(name);
    try (OutputStream out = Files.newOutputStream(zip); ZipOutputStream packed = new ZipOutputStream(out)) {
      for (String entry : entries) {
        packed.putNextEntry(new ZipEntry(entry));
        packed.write(1);
      }
    }
    return zip;
  }

  private Path named(String name) throws Exception {
    return Files.write(disk.resolve(name), new byte[] {1});
  }

  private String arriving(Path file, String... playerEndings) throws Exception {
    Method arrivingAt = OOSpectrumLauncher.class.getDeclaredMethod("arrivingAt", ZXSpectrumDesktopApp.class);
    arrivingAt.setAccessible(true);
    return receivedBy((desk, received) -> {
      try {
        ((Consumer<File>) arrivingAt.invoke(null, desk)).accept(file.toFile());
      } catch (ReflectiveOperationException broken) {
        throw new IllegalStateException(broken);
      }
    }, playerEndings);
  }

  @Test
  void whatArrivesGoesWhereItDid() throws Exception {
    assertEquals("machine za.z80", arriving(named("za.z80"), ".rzx", ".tap"));
    assertEquals("machine tb.tap", arriving(named("tb.tap"), ".rzx", ".tap"));
    assertEquals("player rc.rzx", arriving(named("rc.rzx"), ".rzx", ".tap"));
    assertEquals("player td.tap", arriving(packed("one.zip", "td.tap"), ".rzx", ".tap"));
    assertEquals("machine ze.z80", arriving(packed("alone.zip", "ze.z80"), ".rzx", ".tap"));
  }

  @Test
  void aZipWithSeveralPartsAsksWhichOnTheScreen() throws Exception {
    assertEquals("machine zg.z80", arriving(packed("several.zip", "zf.z80", "zg.z80"), ".rzx", ".tap"));
  }

  @Test
  void aFileThatCarriesAPictureReachesItsPlayerWholeAloneAndInAZip() throws Exception {
    Path alone = named("ha.toyrec");
    Path zipped = packed("carried.zip", "ib.toyrec");
    assertEquals("player ha.toyrec", arriving(alone, ".toyrec"));
    assertEquals("player ib.toyrec", arriving(zipped, ".toyrec"));
    assertEquals("photo.z80", handed.get());
    assertEquals("player ha.toyrec", receivedBy((desk, received) -> desk.open(alone.toString()), ".toyrec"));
    assertEquals("player ha.toyrec", receivedBy((desk, received) -> desk.loadInNewEmulator(alone.toString()), ".toyrec"));
    assertEquals("player ha.toyrec", receivedBy((desk, received) -> desk.open(Shelf.create().of(alone.toString()), () -> { }),
        ".toyrec"));
    assertEquals("player ib.toyrec", receivedBy((desk, received) -> play(desk, "toy", zipped.toUri().toString(), null),
        ".toyrec"));
  }

  @Test
  void withoutItsPlayerThePictureItCarriesIsLoaded() throws Exception {
    assertEquals("machine photo.z80", arriving(named("jc.toyrec")));
    assertEquals("machine photo.z80", arriving(packed("unplayed.zip", "kd.toyrec")));
  }

  private String toldTheOriginIs(Consumer<ZXSpectrumDesktopApp> asked) throws Exception {
    origin.set("nobody told");
    receivedBy((desk, received) -> asked.accept(desk), ".toyrec", ".toy");
    return origin.get();
  }

  @Test
  void thePlayerIsToldWhereWhatItGetsWasChosen() throws Exception {
    String zipped = packed("origin.zip", "le.toyrec").toString();
    assertEquals(zipped, toldTheOriginIs(desk -> desk.loadInNewEmulator(zipped)));
    assertEquals(zipped,
        toldTheOriginIs(desk -> desk.open(Shelf.create().of(zipped), () -> { })));
    String alone = named("alone.toy").toString();
    assertNull(toldTheOriginIs(desk -> desk.loadInNewEmulator(alone)));
  }

  @Test
  void aRelativePathIsNotKeptAsTheOrigin() throws Exception {
    String zipped = Path.of("").toAbsolutePath().relativize(packed("relative.zip", "mf.toyrec")).toString();
    String alone = Path.of("").toAbsolutePath().relativize(named("ng.toy")).toString();
    assertEquals(new File(zipped).getAbsolutePath(), toldTheOriginIs(desk -> desk.open(zipped)));
    assertNull(toldTheOriginIs(desk -> desk.open(alone)));
  }

  @Test
  void aFileAddressPlayedByAPluginOpensAndCanBeOpenedAgain() throws Exception {
    Path recording = named("my recording.toy");
    Path zipped = packed("my games.zip", "pj.toyrec");
    for (Function<Path, String> address : List.<Function<Path, String>>of(
        path -> path.toFile().toURI().toString(), path -> path.toUri().toString())) {
      assertNull(toldTheOriginIs(desk -> play(desk, "Mine", address.apply(recording), null)));
      assertEquals(zipped.toString(), toldTheOriginIs(desk -> play(desk, "Mine", address.apply(zipped), null)));
      assertEquals("player pj.toyrec", receivedBy((desk, received) -> play(desk, "Mine", address.apply(zipped), null), ".toyrec"));
    }
  }

  @Test
  void thePartChosenOfAZipIsKeptWithWhereItCameFrom() throws Exception {
    String zipped = packed("two.zip", "qa.toyrec", "qb.toyrec").toString();
    assertEquals(zipped + "#qb.toyrec", toldTheOriginIs(desk -> play(desk, "toy", zipped, "qb.toyrec")));
  }

  /** The favourites of this test's files once the machine opened that way is kept. */
  private List<String> keptAfter(Consumer<ZXSpectrumDesktopApp> asked) throws Exception {
    Speccy speccy = Speccy.create();
    speccy.init();
    MachineCore core = new SpeccyEmulatorCore(speccy);
    CompletableFuture<Boolean> playing = new CompletableFuture<>();
    AtomicReference<ZXSpectrumDesktopApp> made = new AtomicReference<>();
    AtomicReference<EmulatorInternalFrame> window = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> made.set(new ZXSpectrumDesktopApp(new MachinesOnTheDesk() {
      @Override
      public MachinesOnTheDesk.MachineMaker building() {
        return (game, machine, like) -> {
          core.setFilename(game.fileHandedTo(Path::toString));
          return core;
        };
      }

      @Override
      public EmulatorInternalFrame createNewEmulator(MachineCore built, String path) {
        EmulatorInternalFrame frame = super.createNewEmulator(built, path);
        window.set(frame);
        playing.complete(true);
        return frame;
      }
    })));
    SwingUtilities.invokeLater(() -> asked.accept(made.get()));
    playing.get(20, TimeUnit.SECONDS);
    keeping(made.get(), () -> made.get().keep(window.get()));
    return kept(made.get());
  }

  /** Without writing the settings file, which the machines left running by other tests are still adding to. */
  private static void keeping(ZXSpectrumDesktopApp desk, Runnable keep) throws Exception {
    var written = desk.configuration().configuration;
    desk.configuration().configuration = null;
    try {
      SwingUtilities.invokeAndWait(keep);
    } finally {
      desk.configuration().configuration = written;
    }
  }

  private List<String> kept(ZXSpectrumDesktopApp desk) {
    return desk.configuration().getFavorites().stream()
        .filter(kept -> kept.getSource().contains(disk.getFileName().toString()))
        .map(kept -> kept.getSource() + " " + kept.getEntry() + " " + kept.getTitle()).toList();
  }

  @Test
  void twoPartsOfAZipAreTwoFavouritesEachCalledAfterItsPart() throws Exception {
    Path zip = packed("sides.zip", "a.z80", "b.z80");
    assertEquals(List.of(zip + " b.z80 b.z80"), keptAfter(desk -> play(desk, "sides", zip.toString(), "b.z80")));
    assertEquals(List.of(zip + " b.z80 b.z80", zip + " a.z80 a.z80"),
        keptAfter(desk -> play(desk, "sides", zip.toString(), "a.z80")));
  }

  @Test
  void theOnlyGameOfAZipIsNoPartOfIt() throws Exception {
    Path zip = packed("only.zip", "c.z80");
    assertEquals(List.of(zip + " null only.zip"), keptAfter(desk -> desk.open(zip.toString())));
  }

  @Test
  void aRelativePathLoadedInANewMachineIsKeptAbsolute() throws Exception {
    Path zip = packed("near.zip", "d.z80");
    String relative = Path.of("").toAbsolutePath().relativize(zip).toString();
    assertEquals(List.of(new File(relative).getAbsolutePath() + " null near.zip"),
        keptAfter(desk -> desk.loadInNewEmulator(relative)));
  }

  @Test
  void theGameOfAFileAddressIsKeptByItsPath() throws Exception {
    Path zip = packed("addressed.zip", "e.z80");
    assertEquals(List.of(zip + " null addressed.zip"),
        keptAfter(desk -> desk.open(Shelf.create().of(zip.toUri().toString()), () -> { })));
  }

  @Test
  void aFileDownloadedAloneAndAPictureCarriedAreNoParts() throws Exception {
    HttpServer web = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    web.createContext("/", asked -> {
      asked.sendResponseHeaders(200, 1);
      asked.getResponseBody().write(1);
      asked.close();
    });
    web.start();
    try {
      String address = "http://127.0.0.1:" + web.getAddress().getPort() + "/plain.toyrec";
      assertEquals(address, toldTheOriginIs(desk -> play(desk, "Plain", address, null)));
      String alone = named("carrying.toyrec").toString();
      assertEquals(alone, toldTheOriginIs(desk -> desk.loadInNewEmulator(alone)));
    } finally {
      web.stop(0);
    }
  }

  private record Listed(String id, String title, Optional<String> machine) implements TheGame.InTheCatalogue {
  }

  @Test
  void theGameOfACatalogueResultIsTheOneItsMachineIsGiven() throws Exception {
    TheGame result = Shelf.create().of(named("exolon.z80").toString(),
        parts -> "", new Listed("0001720", "Exolon", Optional.of("Spectrum 128K")));
    CompletableFuture<Object> given = new CompletableFuture<>();
    ZXSpectrumDesktopApp desk = desk((game, machine, like) -> {
      given.complete(List.of(game, machine));
      while (true) LockSupport.park();
    }, new AtomicReference<>());
    SwingUtilities.invokeLater(() -> desk.open(result, () -> { }));
    assertEquals(List.of(result, "Spectrum 128K"), given.get(20, TimeUnit.SECONDS));
  }

  @Test
  void theGameOfACatalogueResultIsTheOneItsPlayerIsGiven() throws Exception {
    TheGame result = Shelf.create().of(packed("rec.zip", "qc.toyrec").toString(),
        parts -> "", new Listed("0001720", "Exolon", Optional.empty()));
    CompletableFuture<Boolean> done = new CompletableFuture<>();
    assertEquals("player qc.toyrec", receivedBy((desk, received) -> desk.open(result, () -> done.complete(true)), ".toyrec"));
    assertSame(result, played.get());
    assertTrue(done.get(20, TimeUnit.SECONDS));
  }

  @Test
  void thePartOfAGameReachesItsPlayer() throws Exception {
    String zipped = packed("parts.zip", "qa.toyrec", "qb.toyrec").toString();
    TheGame game = Shelf.create().of(zipped, parts -> "qb.toyrec");
    assertEquals(zipped + "#qb.toyrec", toldTheOriginIs(desk -> desk.open(game, () -> { })));
  }

  @Test
  void whenNothingOpensAGameItsAskerIsToldAndThePartIsStillTheOneChosenOnceItCan() throws Exception {
    String zipped = packed("later.zip", "qa.toyrec", "qb.toyrec").toString();
    TheGame game = Shelf.create().of(zipped, parts -> "qb.toyrec");
    BlockingQueue<String> received = new LinkedBlockingQueue<>();
    CompletableFuture<Runnable> broughtIn = new CompletableFuture<>();
    CompletableFuture<Boolean> done = new CompletableFuture<>();
    Object equipment = plugged("equipment", Set.of());
    Object starters = plugged("starters", Set.of());
    ZXSpectrumDesktopApp desk = desk((given, machine, like) -> null, new AtomicReference<>());
    AtomicReference<MockedStatic<WhatIsMissing>> catalogue = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> catalogue.set(mockStatic(WhatIsMissing.class, asked -> {
      if (asked.getMethod().getName().equals("bringWhatIsNeeded")) broughtIn.complete(asked.getArgument(3));
      return RETURNS_DEFAULTS.answer(asked);
    })));
    try {
      SwingUtilities.invokeLater(() -> desk.open(game, () -> done.complete(true)));
      Runnable then = broughtIn.get(20, TimeUnit.SECONDS);
      assertTrue(done.get(5, TimeUnit.SECONDS));
      plugged("equipment", Set.of(playerOf(received, ".toyrec")));
      SwingUtilities.invokeLater(then);
      assertEquals("player qb.toyrec", received.poll(20, TimeUnit.SECONDS));
      Thread.sleep(500);
      assertEquals(zipped + "#qb.toyrec", origin.get());
    } finally {
      SwingUtilities.invokeAndWait(catalogue.get()::close);
      plugged("equipment", equipment);
      plugged("starters", starters);
    }
  }

  @Test
  void whatIsBesideIsNotLookedForOnTheEventThread() throws Exception {
    TheGame real = Shelf.create().of(named("oh.zzz").toString());
    List<Boolean> onTheEventThread = new CopyOnWriteArrayList<>();
    TheGame watched = (TheGame) Proxy.newProxyInstance(TheGame.class.getClassLoader(), new Class<?>[] {TheGame.class},
        (proxy, method, arguments) -> {
          if (method.getName().equals("dataOf")) onTheEventThread.add(SwingUtilities.isEventDispatchThread());
          return method.invoke(real, arguments);
        });
    ZXSpectrumDesktopApp desk = desk((game, machine, like) -> null, new AtomicReference<>());
    CompletableFuture<Object> offered = new CompletableFuture<>();
    AtomicReference<MockedStatic<WhatIsMissing>> catalogue = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> catalogue.set(mockStatic(WhatIsMissing.class, asked -> {
      if (asked.getMethod().getName().equals("bringWhatIsNeeded")) offered.complete(null);
      return RETURNS_DEFAULTS.answer(asked);
    })));
    try {
      SwingUtilities.invokeAndWait(() -> desk.open(watched, () -> { }));
      offered.get(20, TimeUnit.SECONDS);
    } finally {
      SwingUtilities.invokeAndWait(catalogue.get()::close);
    }
    assertEquals(List.of(false), onTheEventThread);
  }

  @Test
  void aPlayerWhoseWindowPlaysNothingEndsInAMessage() throws Exception {
    AtomicInteger windows = new AtomicInteger();
    Object equipment = plugged("equipment", Set.of(new Equipment() {
      @Override
      public String name() {
        return "Mute player";
      }

      @Override
      public boolean opens(File file) {
        return file.getName().endsWith(".zzz");
      }

      @Override
      public MachineFrame open() {
        windows.incrementAndGet();
        return new MachineFrame("Mute player") {
          @Override
          protected String expandTip() {
            return "";
          }

          @Override
          protected String attachTip() {
            return "";
          }
        };
      }
    }));
    try {
      String file = named("pi.zzz").toString();
      ZXSpectrumDesktopApp desk = desk((game, machine, like) -> null, new AtomicReference<>());
      SwingUtilities.invokeLater(() -> desk.open(file));
      String message = said.poll(20, TimeUnit.SECONDS);
      Thread.sleep(500);
      assertTrue(message != null && message.startsWith("Could not load "), message);
      assertTrue(windows.get() <= 2, windows + " windows opened");
    } finally {
      plugged("equipment", equipment);
    }
  }

  @Test
  void aFileAddressThatNamesNothingIsReportedAsAnyFailureToLoad() throws Exception {
    ZXSpectrumDesktopApp desk = desk((game, machine, like) -> null, new AtomicReference<>());
    CompletableFuture<Boolean> told = new CompletableFuture<>();
    SwingUtilities.invokeAndWait(
        () -> desk.open(Shelf.create().of("file:/gone x.zip"), () -> told.complete(true)));
    assertTrue(told.get(20, TimeUnit.SECONDS));
    assertTrue(said.poll(20, TimeUnit.SECONDS).startsWith("Could not load "));
  }

  private static MachineCore startedOn(Speccy speccy, Path real) {
    MachineCore core = new SpeccyEmulatorCore(speccy);
    core.setFilename(real.toString());
    return core;
  }

  @Test
  void whatIsBesideIsOfferedWithoutTheChosenZipItself() throws Exception {
    assumeFalse(GraphicsEnvironment.isHeadless(), "opening a game says so in a window");
    Path zip = zip("exo lon.zip", "exolon.z80");
    Files.writeString(disk.resolve("exo lon.gfx"), "colours");
    Method kindsBeside = Opening.class.getDeclaredMethod("kindsBeside");
    kindsBeside.setAccessible(true);
    ZXSpectrumDesktopApp desk = desk((file, machine, like) -> null, new AtomicReference<>());
    Function<String, Object> beside = origin -> {
      Opening opening = new Opening(() -> AWindowNothingOpensYetTest.machines(desk), Shelf.create().of(origin), Optional.empty(), () -> { });
      try {
        return kindsBeside.invoke(opening);
      } catch (ReflectiveOperationException broken) {
        throw new IllegalStateException(broken);
      } finally {
        opening.cancel(false);
      }
    };
    assertEquals(List.of("gfx"), beside.apply(zip.toString()));
    assertEquals(List.of("gfx"), beside.apply(zip.toFile().toURI().toString()));
    assertTrue(Files.exists(zip));
  }
}
