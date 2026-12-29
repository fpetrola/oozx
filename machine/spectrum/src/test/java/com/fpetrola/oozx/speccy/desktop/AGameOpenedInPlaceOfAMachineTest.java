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

import com.fpetrola.oozx.speccy.devices.MachineDesk;
import com.fpetrola.oozx.speccy.devices.OnADesk;
import javax.swing.JFileChooser;
import static org.mockito.Mockito.verify;
import java.util.stream.Collectors;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import static org.mockito.Mockito.mockingDetails;
import com.fpetrola.oozx.Likeness;
import com.fpetrola.oozx.Likeness;
import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.modules.sound.SoundCard;
import com.fpetrola.oozx.speccy.modules.timer.Hurried;
import com.fpetrola.oozx.speccy.modules.timer.Speed;
import com.fpetrola.oozx.speccy.peripherals.Matching;
import dev.plugdesk.desk.Carried;
import dev.plugdesk.desk.WhatIsMissing;
import com.fpetrola.oozx.speccy.devices.DraggedGame;
import dev.plugdesk.app.Configuration;
import com.fpetrola.oozx.config.RomFiles;
import dev.plugdesk.app.Plugins;
import com.google.inject.Singleton;
import com.google.inject.Inject;
import com.google.inject.AbstractModule;
import com.fpetrola.oozx.speccy.peripherals.PluggablePeripheral;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import com.fpetrola.oozx.speccy.machine.SpectrumMachine;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.config.Settings;
import com.fpetrola.oozx.Extension;
import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.speccy.devices.DeviceFrame;
import com.fpetrola.oozx.speccy.devices.EmulatorWindow;
import com.fpetrola.oozx.speccy.devices.Equipment;
import com.fpetrola.oozx.speccy.devices.MachineFrame;
import com.fpetrola.oozx.speccy.devices.MachineTool;
import com.fpetrola.oozx.speccy.devices.Opens;
import com.fpetrola.oozx.speccy.devices.ResetsOnPlugging;
import com.fpetrola.oozx.speccy.peripherals.MachineCore;
import com.fpetrola.oozx.speccy.peripherals.MockEmulatorCore;
import com.fpetrola.oozx.speccy.peripherals.Peripheral;
import com.fpetrola.oozx.speccy.peripherals.HoldsUnsaved;
import com.fpetrola.oozx.speccy.devices.MachineSession;
import com.fpetrola.oozx.speccy.devices.WhatGameThisIs;
import static org.mockito.ArgumentMatchers.any;
import com.fpetrola.oozx.speccy.peripherals.Pluggable;
import com.fpetrola.oozx.speccy.peripherals.SpeccyEmulatorCore;
import com.fpetrola.oozx.speccy.screen.SpeccyScreen;
import com.fpetrola.oozx.speccy.windows.AttachedFrame.Dock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;
import java.awt.Point;
import java.awt.Component;
import java.awt.Container;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.Rectangle;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.lang.reflect.Proxy;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

public class AGameOpenedInPlaceOfAMachineTest {

  @TempDir
  Path disk;

  private final List<String> said = new CopyOnWriteArrayList<>();
  private final List<String> happened = new ArrayList<>();
  private MockedStatic<JOptionPane> messages;
  private MockedStatic<WhatIsPluggedIn> pluggedIn;
  private MockedConstruction<JDialog> dialogs;
  private ZXSpectrumDesktopApp desk;
  private Supplier<MachineCore> next;
  private final List<Speccy> likes = new CopyOnWriteArrayList<>();
  private final List<String> started = new ArrayList<>();
  private final List<Deck> decks = new ArrayList<>();
  private final List<String> opened = new CopyOnWriteArrayList<>();

  private final SoundCard unstarted = mock(SoundCard.class);

  private final StartsAMachineOn toys = new StartsAMachineOn() {
    public boolean handles(File file) {
      return file.getName().endsWith(".toy") || file.getName().endsWith(".z80");
    }

    public Going start(Speccy machine, TheGame game) {
      if (game.origin().endsWith("broken.toy")) {
        machine.sound.setCard(unstarted);
        throw new IllegalStateException("broken");
      }
      ToyBoard board = board(machine, ToyBoard.class);
      started.add("plugged " + board.isPluggedIn() + ", active " + machine.peripheralRegistry.isActive(ToyBoard.class)
          + ", hard resets " + board.hardResets + ", volume " + board.getVolume() + ", card " + board.getCard()
          + ", fast loading " + machine.speed.fastLoading + ", elsewhere " + board(machine, Elsewhere.class).isPluggedIn());
      return null;
    }
  };

  private final MachineTool recording = new MachineTool() {
    public javax.swing.Icon icon() {
      return null;
    }

    public String tooltip() {
      return "Recording";
    }

    public void use(EmulatorWindow window) {
    }

    public void closed(EmulatorWindow window) {
      happened.add("closed with " + machines().equipment().equipmentOn(window).size() + " clipped on");
    }
  };

  @BeforeEach
  void aDesk() throws Exception {
    Set<Equipment> kinds = Set.of(kind("Plain", Toy::new), kind("Full", Player::new), kind("Board", Resetting::new),
        kind("Deck", this::deck, ".z80"),
        kind("Replay", Recorder::new, ".toyrec"));
    WhatIsPluggedIn plugged = new WhatIsPluggedIn(kinds, Set.of(toys), Set.of(), Set.of(recording));
    onScreen(() -> {
      messages = mockStatic(JOptionPane.class, asked -> {
        if (asked.getMethod().getName().equals("showMessageDialog")) said.add(String.valueOf(asked.<Object>getArgument(1)));
        if (asked.getMethod().getName().equals("showOptionDialog")) return ask(asked.<Object>getArgument(1));
        return null;
      });
      dialogs = mockConstruction(JDialog.class);
      pluggedIn = mockStatic(WhatIsPluggedIn.class);
      pluggedIn.when(WhatIsPluggedIn::theOne).thenReturn(plugged);
      desk = newDesk();
    });
  }

  private MachineFrame another(String name) {
    return machines().equipment().another(name).orElseThrow();
  }

  private MachinesOnTheDesk machines() {
    return AWindowNothingOpensYetTest.machines(desk);
  }

  private ZXSpectrumDesktopApp newDesk() {
    return AWindowNothingOpensYetTest.deskWith((game, machine, like) -> {
      if (game != null) opened.add(game.origin());
      Speccy probe = mock(Speccy.class);
      if (like != null) like.accept(probe);
      mockingDetails(probe).getInvocations().forEach(call -> likes.add(call.getArgument(0)));
      return next.get();
    });
  }

  @AfterEach
  void theScreenIsBack() throws Exception {
    onScreen(() -> {
      pluggedIn.close();
      dialogs.close();
      messages.close();
    });
  }

  @Test
  void theNewMachineSitsAndRunsAsTheOldOneDidAndTakesItsWindows() throws Exception {
    Running before = new Running();
    Running after = new Running();
    before.speed = 200;
    before.muted = true;
    EmulatorInternalFrame old = machine(before);
    List<MachineFrame> clipped = new ArrayList<>();
    onScreen(() -> {
      old.setBounds(40, 50, 500, 400);
      for (String name : List.of("Plain", "Full", "Board")) {
        MachineFrame window = another(name);
        window.attachTo(old, Dock.LEFT);
        clipped.add(window);
      }
    });

    next = () -> after;
    replace(old, old::isClosed);

    onScreen(() -> {
      EmulatorInternalFrame now = theOnlyMachine();
      assertEquals(new Rectangle(40, 50, 500, 400), now.getBounds());
      assertEquals(List.of("speed 200", "mute true"), after.told);
      assertEquals(now, clipped.get(0).getMachineWindow());
      assertEquals(Dock.LEFT, clipped.get(0).dockedTo());
      assertFalse(clipped.get(0).isClosed());
      assertTrue(clipped.get(1).isClosed(), "a window with something in it goes with its machine");
      assertTrue(clipped.get(2).isClosed(), "a board that would reset the new machine stays");
      assertEquals("closed with 3 clipped on", happened.getFirst());
    });
  }

  @Test
  void theDeckOfTheNewTapeSitsWhereTheOldDeckDidAndIsAsBig() throws Exception {
    Deck before = (Deck) onDeck("old.tape");
    assertTrue(before.isClosed(), "it goes with its machine and its tape");
    assertEquals(2, decks.size());
    assertEquals(new File(disk.toFile(), "other.z80"), decks.getLast().tape);
  }

  @Test
  void anEmptyDeckThatMovesOverIsTheOneTheTapeGoesInto() throws Exception {
    Deck before = (Deck) onDeck(null);
    assertFalse(before.isClosed());
    assertEquals(List.of(before), decks);
    assertEquals(new File(disk.toFile(), "other.z80"), before.tape);
  }

  /** The deck clipped on the left of a machine, with that in it, after the machine gave its place to a tape. */
  private MachineFrame onDeck(String tape) throws Exception {
    EmulatorInternalFrame old = machine(new Running());
    List<MachineFrame> clipped = new ArrayList<>();
    onScreen(() -> {
      clipped.add(another("Deck"));
      if (tape != null) ((Deck) clipped.getFirst()).open(new File(tape));
      clipped.getFirst().setSize(333, 222);
      clipped.getFirst().attachTo(old, Dock.LEFT);
    });
    next = Running::new;
    replace(old, old::isClosed);
    onScreen(() -> {
      Map<MachineFrame, String> on = machines().equipment().equipmentOn(theOnlyMachine());
      assertEquals(List.of("Deck"), List.copyOf(on.values()));
      MachineFrame now = on.keySet().iterator().next();
      assertEquals(Dock.LEFT, now.dockedTo());
      assertEquals(new java.awt.Dimension(333, 222), now.getSize());
    });
    return clipped.getFirst();
  }

  @Test
  void aDeckOfTheMenuAsksItsOwnDeskForAMachine() throws Exception {
    next = Running::new;
    File tape = Files.write(disk.resolve("snapshot.z80"), new byte[] {1}).toFile();
    List<MachineFrame> clipped = new ArrayList<>();
    onScreen(() -> {
      clipped.add(another("Deck"));
      ((Deck) clipped.getFirst()).play(tape);
    });
    waitFor(() -> clipped.getFirst().getMachineWindow() != null);
    onScreen(() -> assertEquals(theOnlyMachine(), clipped.getFirst().getMachineWindow()));
  }

  @Test
  void aFrameAsksTheDeskThatOpenedIt() throws Exception {
    File tape = disk.resolve("snapshot.z80").toFile();
    MachineDesk opener = mock(MachineDesk.class);
    onScreen(() -> {
      Deck frame = new Deck();
      frame.play(tape);
      OnADesk onADesk = frame;
      onADesk.openedBy(opener);
      frame.play(tape);
      verify(opener).openMachineFor(tape, frame);
    });
  }

  @Test
  void aPlayerThatAsksForARecordingIsGivenTheOneChosen() throws Exception {
    File recording = Files.write(disk.resolve("snapshot.z80"), new byte[] {1}).toFile();
    List<Deck> asking = new ArrayList<>();
    onScreen(() -> {
      try (var choosers = mockConstruction(JFileChooser.class, (chooser, how) -> {
        when(chooser.showOpenDialog(any())).thenReturn(JFileChooser.APPROVE_OPTION);
        when(chooser.getSelectedFile()).thenReturn(recording);
        when(chooser.getCurrentDirectory()).thenReturn(disk.toFile());
      })) {
        desk = newDesk();
      }
      asking.add((Deck) another("Deck"));
      machines().equipment().openRecording(asking.getFirst());
    });
    waitFor(() -> asking.getFirst().tape != null);
    assertEquals(recording, asking.getFirst().tape);
  }

  @Test
  void aRecordingDroppedOnAMachineTakesThatOnesPlaceAndNoOther() throws Exception {
    EmulatorInternalFrame old = machine(new Running());
    EmulatorInternalFrame other = machine(new Running());
    List<MachineFrame> clipped = new ArrayList<>();
    onScreen(() -> {
      old.setBounds(40, 50, 500, 400);
      clipped.add(another("Plain"));
      clipped.getFirst().attachTo(old, Dock.LEFT);
      other.toFront();
    });
    File recording = Files.write(disk.resolve("played.toyrec"), new byte[] {1}).toFile();
    onScreen(() -> old.replaceWith(Shelf.create().of(recording.getPath())));
    waitFor(old::isClosed);
    onScreen(() -> {
      assertFalse(other.isClosed());
      EmulatorInternalFrame now = desk.backToFront().stream().filter(one -> one != other)
          .filter(EmulatorInternalFrame.class::isInstance).map(EmulatorInternalFrame.class::cast).findFirst().orElseThrow();
      assertEquals(new Rectangle(40, 50, 500, 400), now.getBounds(), "the player goes to it, not it to the player");
      assertEquals(now, clipped.getFirst().getMachineWindow());
      assertEquals(List.of("Plain", "Replay"), machines().equipment().equipmentOn(now).values().stream().sorted().toList());
    });
  }

  @Test
  void aRecordingThatDoesNotLoadTakesNoPlaceThenNorLater() throws Exception {
    EmulatorInternalFrame old = machine(new Running());
    File broken = Files.write(disk.resolve("broken.toyrec"), new byte[] {1}).toFile();
    File recording = Files.write(disk.resolve("played.toyrec"), new byte[] {1}).toFile();
    onScreen(() -> old.replaceWith(Shelf.create().of(broken.getPath())));
    Thread.sleep(500);
    onScreen(() -> {
      assertEquals(old, theOnlyMachine());
      desk.open(recording.getPath());
    });
    for (int waited = 0; waited < 200 && desk.backToFront().stream().filter(EmulatorInternalFrame.class::isInstance).count() < 2; waited++)
      Thread.sleep(50);
    onScreen(() -> {
      assertFalse(old.isClosed());
      assertEquals(2, desk.backToFront().stream().filter(EmulatorInternalFrame.class::isInstance).count());
    });
  }

  /** As the recording player does: its own machine for what it loads, shown by the desk, the one before closed. */
  private class Recorder extends Toy implements Opens {
    private javax.swing.JInternalFrame own;
    private File held;

    @Override
    public void open(File file) {
      if (file.getName().startsWith("broken")) return;
      held = file;
      opened.add(file.getPath());
      setMachineWindow(null);
      if (own != null) own.dispose();
      machines().equipment().show(real().machine(), "Recording", this);
      own = getMachineWindow();
    }

    @Override
    public boolean empty() {
      return held == null;
    }
  }

  @Test
  void aMaximisedMachineIsReplacedByAMaximisedOne() throws Exception {
    EmulatorInternalFrame old = machine(new Running());
    onScreen(() -> {
      desk.setSize(900, 700);
      desk.doLayout();
      try {
        old.setMaximum(true);
      } catch (java.beans.PropertyVetoException refused) {
        throw new IllegalStateException(refused);
      }
    });
    next = Running::new;
    replace(old, old::isClosed);
    onScreen(() -> assertTrue(theOnlyMachine().isMaximum()));
  }

  @Test
  void theNewMachineLooksAsTheOldOneDid() throws Exception {
    MachineCore before = real();
    MachineCore after = real();
    EmulatorInternalFrame old = machine(before);
    onScreen(() -> before.wear(Map.of("scanlines", "0.35"), 2));
    next = () -> after;
    replace(old, old::isClosed);
    SpeccyScreen screen = (SpeccyScreen) after.getPanel();
    assertEquals(2, screen.getZoom());
    assertEquals("0.35", screen.getScreenSettings().values().get("scanlines"));
  }

  @Test
  void aCoreHandsHowItRunsToTheNext() {
    Running before = new Running();
    Running after = new Running();
    before.speed = 200;
    before.handOverTo(after);
    assertEquals(List.of("speed 200", "mute false"), after.told);
  }

  @Test
  void aLoadingMachineHandsOverTheSpeedThePersonChoseAndTakesOneWithoutSlowingDown() {
    SpeccyEmulatorCore before = loadingAt(200), after = loadingAt(Speed.REAL_TIME);
    before.handOverTo(after);
    Speccy next = after.machine();
    next.loop.applyWhatWasDeferred();
    assertEquals(Speed.UNLIMITED, next.speed.emulation);
    Hurried deck = next.speed;
    deck.hurried(false);
    assertEquals(200, next.speed.emulation);
    Likeness made = next;
    made.takeSpeedOf(loadingAt(50).machine());
    next.loop.applyWhatWasDeferred();
    assertEquals(50, next.speed.emulation);
  }

  private static SpeccyEmulatorCore loadingAt(int chosen) {
    Speccy speccy = Speccy.create();
    speccy.speed.emulation = chosen;
    speccy.speed.fastLoading = true;
    speccy.init();
    SpeccyEmulatorCore core = new SpeccyEmulatorCore(speccy);
    speccy.speed.hurried(true);
    return core;
  }

  @Test
  void whenTheGameCannotBeLoadedTheMachineStaysAsItWas() throws Exception {
    Running before = new Running();
    EmulatorInternalFrame old = machine(before);
    List<MachineFrame> clipped = new ArrayList<>();
    onScreen(() -> {
      clipped.add(another("Plain"));
      clipped.getFirst().attachTo(old, Dock.LEFT);
    });
    next = () -> {
      throw new IllegalStateException("no machine");
    };
    replace(old, () -> !said.isEmpty());
    onScreen(() -> {
      assertEquals(old, theOnlyMachine());
      assertEquals(old, clipped.getFirst().getMachineWindow());
      assertEquals(List.of(), happened);
    });
  }

  @Test
  void aStateLoadedTakesThePlaceOfTheMachineBeingUsed() throws Exception {
    File state = aDeskWhereTheStateChosenIs();
    EmulatorInternalFrame old = machine(new Running());
    Running after = new Running();
    next = () -> after;

    loadState();

    waitFor(old::isClosed);
    onScreen(() -> assertEquals(Optional.of(after), theOnlyMachine().core()));
    assertEquals(List.of(state.getPath()), opened);
  }

  @Test
  void aStateLoadedWithNoMachineStartsTheOneOfTheState() throws Exception {
    File state = aDeskWhereTheStateChosenIs();
    Running made = new Running();
    next = () -> made;

    loadState();

    waitFor(() -> desk.backToFront().stream().anyMatch(EmulatorInternalFrame.class::isInstance));
    onScreen(() -> assertEquals(Optional.of(made), theOnlyMachine().core()));
    assertEquals(List.of(state.getPath()), opened);
  }

  private File aDeskWhereTheStateChosenIs() throws Exception {
    File state = Files.write(disk.resolve("state.z80"), new byte[] {1}).toFile();
    onScreen(() -> {
      try (var choosers = mockConstruction(JFileChooser.class, (chooser, how) -> {
        when(chooser.showOpenDialog(any())).thenReturn(JFileChooser.APPROVE_OPTION);
        when(chooser.getSelectedFile()).thenReturn(state);
        when(chooser.getCurrentDirectory()).thenReturn(disk.toFile());
      })) {
        desk = newDesk();
      }
    });
    return state;
  }

  private void loadState() throws Exception {
    onScreen(() -> Stream.of(desk.menus().getMenu(0).getMenuComponents()).filter(javax.swing.JMenuItem.class::isInstance)
        .map(javax.swing.JMenuItem.class::cast)
        .filter(item -> "Load State...".equals(item.getText())).findFirst().orElseThrow().doClick(0));
  }

  @Test
  void aMachineThatCouldNotBeStartedLetsGoOfItsSound() throws Exception {
    onScreen(() -> assertThrows(IllegalStateException.class, () -> new Starting(made -> mock(MachineCore.class))
        .of(Shelf.create().of(disk.resolve("broken.toy").toString()), null, made -> { })));
    verify(unstarted, atLeastOnce()).close();
  }

  @Test
  void aFileThatIsNotThereIsSaidAndReachesNoMachineNorDeck() throws Exception {
    EmulatorInternalFrame old = machine(new Running());
    next = Running::new;
    String gone = disk.resolve("gone.z80").toString();

    onScreen(() -> desk.open(gone));

    waitFor(() -> said.stream().anyMatch(message -> message.startsWith("Could not open gone.z80.")));
    onScreen(() -> assertEquals(old, theOnlyMachine()));
    assertEquals(List.of(), opened);
    assertEquals(List.of(), decks);
  }

  @Test
  void theMachineBeingReplacedIsWhatTheNewOneIsMadeLike() throws Exception {
    MachineCore before = real();
    next = Running::new;
    EmulatorInternalFrame old = machine(before);
    replace(old, old::isClosed);
    assertEquals(List.of(before.machine()), likes);
    File other = Files.write(disk.resolve("third.z80"), new byte[] {1}).toFile();
    onScreen(() -> desk.loadInNewEmulator(other.getPath()));
    for (int waited = 0; waited < 400 && desk.backToFront().size() < 2; waited++) Thread.sleep(50);
    assertEquals(1, likes.size(), "a game opened as any is like no machine");
  }

  @Test
  void theNewMachineHasTheSettingsAndBoardsOfTheOldOneBeforeTheGameIsLoaded() throws Exception {
    onScreen(() -> {
      try (var plugins = withToyBoards()) {
        Speccy old = Speccy.create();
        old.init();
        ToyBoard board = board(old, ToyBoard.class);
        board.plugIn(true);
        board(old, Elsewhere.class).plugIn(true);
        old.peripheralRegistry.update();
        board.setVolume(80);
        board.setCard("work.hdf");
        old.speed.fastLoading = !old.speed.fastLoading;
        boolean fast = old.speed.fastLoading;
        board.hardResets = 0;
        Matching boards = old.peripheralRegistry;
        assertTrue(boards.pluggedAsIn(old.peripheralRegistry).contains(board));
        assertTrue(old.settings().devices().stream().anyMatch(device -> device.device().isMedia("card")));

        startToy(old);
        startToy(null);

        assertEquals(List.of(
            "plugged true, active true, hard resets 1, volume 80, card none, fast loading " + fast + ", elsewhere false",
            "plugged false, active false, hard resets 0, volume 10, card none, fast loading " + !fast + ", elsewhere false"), started);
        assertEquals(List.of(true, true, 0, 80, "work.hdf"), List.of(board.isPluggedIn(), board(old, Elsewhere.class).isPluggedIn(),
            board.hardResets, board.getVolume(), board.getCard()), "the old machine is only read");
        old.end();
      }
    });
  }

  @Test
  void aBoardWhoseRomIsNotHereIsNotPluggedIn() throws Exception {
    Map<String, List<String>> roms = Configuration.shared().of(RomFiles.class).files;
    onScreen(() -> {
      try (var plugins = withToyBoards()) {
        Speccy old = Speccy.create();
        old.init();
        board(old, ToyBoard.class).plugIn(true);
        roms.put("ToyBoard", List.of("nowhere.rom"));
        startToy(old);
        assertTrue(started.getFirst().startsWith("plugged false"), started.getFirst());
        old.end();
      } finally {
        roms.remove("ToyBoard");
      }
    });
  }

  @Test
  void afterAPluginIsBroughtTheNewMachineStillTakesThePlaceOfTheOldOne() throws Exception {
    MachineCore before = real();
    next = Running::new;
    EmulatorInternalFrame old = machine(before);
    File game = Files.write(disk.resolve("other.unknown"), new byte[] {1}).toFile();
    try (var missing = new AutoCloseable() {
      MockedStatic<WhatIsMissing> catalogue;

      public void close() throws Exception {
        onScreen(catalogue::close);
      }
    }) {
      onScreen(() -> {
        missing.catalogue = mockStatic(WhatIsMissing.class, asked -> {
          if (asked.getMethod().getName().equals("bringWhatIsNeeded") && asked.getArguments().length == 4) {
            game.delete();
            asked.<Runnable>getArgument(3).run();
          }
          return RETURNS_DEFAULTS.answer(asked);
        });
        old.replaceWith(Shelf.create().of(game.getPath()));
      });
      waitFor(old::isClosed);
    }
    assertEquals(List.of(before.machine()), likes);
    onScreen(() -> theOnlyMachine());
  }

  private static long cardsIn(Container where) {
    return Stream.of(where.getComponents()).mapToLong(part -> part instanceof LoadingCard ? 1
        : part instanceof Container inside ? cardsIn(inside) : 0).sum();
  }

  @Test
  void aCardCoversThePictureBeingReplacedUntilTheNewMachineIsThere() throws Exception {
    CountDownLatch made = new CountDownLatch(1);
    next = () -> {
      awaited(made);
      return new Running();
    };
    EmulatorInternalFrame old = machine(new Running());
    File game = file("other.z80");
    onScreen(() -> {
      sized(old, 0);
      old.replaceWith(Shelf.create().of(game.getPath()));
      assertEquals(1, cardsIn(old));
      assertEquals(old.pictureArea(),
          old.getLayeredPane().getComponentsInLayer(javax.swing.JLayeredPane.PALETTE_LAYER)[0].getBounds());
    });
    made.countDown();
    waitFor(old::isClosed);
    onScreen(() -> assertEquals(0, cardsIn(desk)));
  }

  @Test
  void anotherGameForTheSameMachineTakesTheCardOfTheOneBefore() throws Exception {
    CountDownLatch made = new CountDownLatch(1);
    next = () -> {
      awaited(made);
      return new Running();
    };
    EmulatorInternalFrame old = machine(new Running());
    File game = file("other.z80");
    onScreen(() -> {
      old.replaceWith(Shelf.create().of(game.getPath()));
      old.replaceWith(Shelf.create().of(game.getPath()));
      assertEquals(1, cardsIn(old));
    });
    made.countDown();
    waitFor(old::isClosed);
  }

  @Test
  void theCardGoesWhenTheGameCannotBeLoadedAndWhenItIsCancelled() throws Exception {
    next = () -> {
      throw new IllegalStateException("no machine");
    };
    File game = file("other.z80");
    onScreen(() -> desk.open(Shelf.create().of(game.getPath()), () -> { }));
    waitFor(() -> !said.isEmpty());
    onScreen(() -> assertEquals(0, cardsIn(desk)));

    next = () -> {
      throw new java.util.concurrent.CancellationException();
    };
    AtomicBoolean told = new AtomicBoolean();
    onScreen(() -> desk.open(Shelf.create().of(game.getPath()), () -> told.set(true)));
    waitFor(told::get);
    onScreen(() -> assertEquals(0, cardsIn(desk)));
  }

  @Test
  void theMachineDoesNotWaitForThePictureOfItsGame() throws Exception {
    CountDownLatch never = new CountDownLatch(1);
    CountDownLatch asked = new CountDownLatch(1);
    WhatGameThisIs slow = mock(WhatGameThisIs.class);
    when(slow.gameIn(any())).thenReturn(java.util.Optional.of(TheGame.InTheCatalogue.of("7", "A game", java.util.Optional.empty())));
    when(slow.screenOf(any())).thenAnswer(call -> {
      asked.countDown();
      awaited(never);
      return java.util.Optional.empty();
    });
    File game = file("other.z80");
    next = Running::new;
    onScreen(() -> {
      pluggedIn.when(WhatIsPluggedIn::theOne).thenReturn(new WhatIsPluggedIn(Set.of(), Set.of(toys), Set.of(slow), Set.of()));
      desk = newDesk();
      desk.open(Shelf.create().of(game.getPath()), () -> { });
    });
    waitFor(() -> desk.backToFront().size() == 1);
    assertTrue(asked.await(5, TimeUnit.SECONDS));
    never.countDown();
  }

  private static void awaited(CountDownLatch latch) {
    try {
      latch.await(10, TimeUnit.SECONDS);
    } catch (InterruptedException interrupted) {
      throw new IllegalStateException(interrupted);
    }
  }

  private static void waitFor(BooleanSupplier done) throws Exception {
    for (int waited = 0; waited < 200 && !done.getAsBoolean(); waited++) Thread.sleep(50);
    onScreen(() -> assertTrue(done.getAsBoolean()));
  }

  @Test
  void aCardDroppedOnAMachineOpensItsGameInItsPlace() throws Exception {
    next = Running::new;
    EmulatorInternalFrame old = machine(new Running());
    File game = Files.write(disk.resolve("other.z80"), new byte[] {1}).toFile();
    onScreen(() -> assertTrue(dropped(overTheMiddleOf(old), card(game, () -> { }), middleOf(old))));
    waitFor(old::isClosed);
    onScreen(() -> theOnlyMachine());
  }

  @Test
  void aFileFromTheFileManagerDoesTheSame() throws Exception {
    next = Running::new;
    EmulatorInternalFrame old = machine(new Running());
    File game = Files.write(disk.resolve("other.z80"), new byte[] {1}).toFile();
    onScreen(() -> assertTrue(dropped(overTheMiddleOf(old), files(game), middleOf(old))));
    waitFor(old::isClosed);
  }

  @Test
  void theZonesCoverThePictureWhileTheDragIsOverItAndSayWhatStays() throws Exception {
    EmulatorInternalFrame old = machine(new Running());
    File game = Files.write(disk.resolve("other.z80"), new byte[] {1}).toFile();
    onScreen(() -> {
      for (String name : List.of("Plain", "Full", "Board")) another(name).attachTo(old, Dock.LEFT);
      DropOverlay.OverAMachine over = overTheMiddleOf(old);
      List<DropOverlay> shown = shownOn(old);
      assertEquals(1, shown.size());
      assertEquals(SwingUtilities.convertRectangle(old.picture().getParent(), old.picture().getBounds(), old.getLayeredPane()),
          shown.getFirst().getBounds());
      assertEquals("Stay connected: Plain", ADropOnAMachineTest.chart(shown.getFirst(), shown.getFirst().getSize()).foot,
          "not the one with something in it, nor the board that would reset");
      over(over, card(game, () -> { }), middleOf(old));
      assertEquals(shown, shownOn(old), "one for the whole drag");
      over.dragExit(null);
      assertEquals(List.of(), shownOn(old));
    });
  }

  @Test
  void aCardDroppedOnTheEmptyDeskDoesWhatADoubleClickDoes() throws Exception {
    File game = Files.write(disk.resolve("other.z80"), new byte[] {1}).toFile();
    onScreen(() -> {
      DropOverlay.OnTheDesk dropped = new DropOverlay.OnTheDesk(desk);
      assertTrue(dropped.importData(new TransferHandler.TransferSupport(new JPanel(), card(game, () -> happened.add("opened")))));
      assertEquals(List.of("opened"), happened);
    });
  }

  @Test
  void whatIsDroppedInTheMiddleOfAZoneOpensTheFileThatZoneNames() throws Exception {
    File snapshot = file("snapshot.z80"), tape = file("b.z80"), recording = file("c.toyrec");
    Transferable card = new Carried(game(List.of(snapshot, tape), List.of(recording), () -> { }));
    for (var zone : List.of(Map.entry("Snapshot", snapshot), Map.entry("Cassette", tape), Map.entry("Replay", recording))) {
      next = Running::new;
      EmulatorInternalFrame old = machine(new Running());
      onScreen(() -> {
        DropOverlay.OverAMachine over = new DropOverlay.OverAMachine(old, machines());
        sized(old, 0);
        old.setSize(500, 180);
        layOut(old);
        over(over, card, middleOf(old));
        DropOverlay zones = shownOn(old).getFirst();
        Rectangle area = ADropOnAMachineTest.chart(zones, zones.getSize()).zones.stream()
            .filter(one -> one.way().equals(zone.getKey())).findFirst().orElseThrow().area();
        int above = SwingUtilities.convertPoint(zones, 0, 0, old).y;
        assertTrue(above > area.height / 2, "enough above the picture to miss the zone: " + above + " for " + area.height);
        assertTrue(dropped(over, card, SwingUtilities.convertPoint(zones, area.x + area.width / 2, area.y + area.height / 2, old)));
      });
      for (int waited = 0; waited < 200 && !old.isClosed(); waited++) Thread.sleep(50);
      assertTrue(old.isClosed(), zone.getKey() + " " + opened + said);
      assertEquals(zone.getValue().getPath(), opened.getLast(), zone.getKey());
      onScreen(() -> desk.backToFront().forEach(javax.swing.JInternalFrame::dispose));
    }
  }

  @Test
  void aCoveredMachineAnswersOnlyWhereItIsSeenAndComesToTheFrontThere() throws Exception {
    next = Running::new;
    EmulatorInternalFrame old = machine(new Running());
    File game = file("other.z80");
    Transferable card = card(game, () -> { });
    onScreen(() -> {
      DropOverlay.OverAMachine over = new DropOverlay.OverAMachine(old, machines());
      sized(old, 0);
      javax.swing.JInternalFrame browser = browserOver(old);
      Point hidden = new Point(100, middleOf(old).y), seen = new Point(400, middleOf(old).y);

      assertFalse(over(over, card, hidden));
      assertEquals(List.of(), shownOn(old));
      assertFalse(dropped(over, card, hidden));
      assertTrue(over(over, card, seen));
      assertEquals(1, shownOn(old).size());
      assertEquals(old, browser.getParent().getComponent(0), "in front of the browser, to be seen whole");
      browser.toFront();
      assertFalse(over(over, card, hidden));
      assertEquals(List.of(), shownOn(old));
    });
    assertEquals(List.of(), opened);
  }

  @Test
  void aFileOverACoveredMachineGoesToTheDeskAsBefore() throws Exception {
    next = Running::new;
    EmulatorInternalFrame old = machine(new Running());
    File game = file("other.z80");
    onScreen(() -> {
      DropOverlay.OverAMachine over = new DropOverlay.OverAMachine(old, machines());
      sized(old, 0);
      browserOver(old);
      theDeskTakesFiles();
      Point hidden = new Point(100, middleOf(old).y);
      assertTrue(over(over, files(game), hidden));
      assertEquals(List.of(), shownOn(old));
      assertTrue(dropped(over, files(game), hidden));
    });
    assertEquals(List.of("the desk took " + List.of(game)), happened);
  }

  private File file(String name) throws java.io.IOException {
    return Files.write(disk.resolve(name), new byte[] {1}).toFile();
  }

  /** A window in front of the left half of the machine, as the Game Browser is after a card is pressed. */
  private javax.swing.JInternalFrame browserOver(EmulatorInternalFrame machine) {
    javax.swing.JInternalFrame browser = new javax.swing.JInternalFrame("browser");
    machine.getParent().add(browser);
    browser.setBounds(0, 0, 250, 400);
    browser.setVisible(true);
    browser.toFront();
    return browser;
  }

  /** The desk and the machine on it given a size, without a screen. */
  private void sized(EmulatorInternalFrame machine, int at) {
    desk.setSize(900, 700);
    layOut(desk);
    machine.setBounds(at, at, 500, 400);
    layOut(machine);
  }

  private DropOverlay.OverAMachine overTheMiddleOf(EmulatorInternalFrame machine) {
    sized(machine, 0);
    DropOverlay.OverAMachine over = new DropOverlay.OverAMachine(machine, machines());
    over(over, card(disk.resolve("other.z80").toFile(), () -> { }), middleOf(machine));
    return over;
  }

  private static void layOut(Container container) {
    container.doLayout();
    for (Component part : container.getComponents()) if (part instanceof Container inside) layOut(inside);
  }

  private static Point middleOf(EmulatorInternalFrame machine) {
    return SwingUtilities.convertPoint(machine.picture(), machine.picture().getWidth() / 2, machine.picture().getHeight() / 2, machine);
  }

  private static List<DropOverlay> shownOn(EmulatorInternalFrame machine) {
    return Stream.of(machine.getLayeredPane().getComponents()).filter(DropOverlay.class::isInstance).map(DropOverlay.class::cast).toList();
  }

  private static Transferable card(File game, Runnable asDoubleClicked) {
    return new Carried(game(List.of(game), List.of(), asDoubleClicked));
  }

  private static DraggedGame game(List<File> files, List<File> recordings, Runnable asDoubleClicked) {
    return new DraggedGame() {
      public void offer(Starts to) {
        to.offered("A game", files.stream().map(one -> Shelf.create().of(one.getPath())).toList(),
            recordings.stream().map(one -> Shelf.create().of(one.getPath())).toList());
      }

      public void doubleClicked() {
        asDoubleClicked.run();
      }
    };
  }

  private static boolean over(DropOverlay.OverAMachine over, Transferable carried, Point at) {
    DropTargetDragEvent drag = mock(DropTargetDragEvent.class);
    when(drag.getTransferable()).thenReturn(carried);
    when(drag.getLocation()).thenReturn(at);
    over.dragOver(drag);
    return mockingDetails(drag).getInvocations().stream().anyMatch(call -> call.getMethod().getName().equals("acceptDrag"));
  }

  private static boolean dropped(DropOverlay.OverAMachine over, Transferable carried, Point at) {
    DropTargetDropEvent drop = mock(DropTargetDropEvent.class);
    when(drop.getTransferable()).thenReturn(carried);
    when(drop.getLocation()).thenReturn(at);
    over.drop(drop);
    return mockingDetails(drop).getInvocations().stream()
        .anyMatch(call -> call.getMethod().getName().equals("dropComplete") && call.<Boolean>getArgument(0));
  }

  private static Transferable files(File file) {
    return new Transferable() {
      public DataFlavor[] getTransferDataFlavors() {
        return new DataFlavor[] {DataFlavor.javaFileListFlavor};
      }

      public boolean isDataFlavorSupported(DataFlavor flavor) {
        return DataFlavor.javaFileListFlavor.equals(flavor);
      }

      public Object getTransferData(DataFlavor flavor) {
        return List.of(file);
      }
    };
  }

  private void startToy(Speccy like) {
    new Starting(made -> {
      made.session.finish();
      return mock(MachineCore.class);
    }).of(Shelf.create().of(disk.resolve("a.toy").toString()), null, made -> {
      if (like != null) ((Likeness) made).becomeLike(like);
    });
  }

  private static MockedStatic<Plugins> withToyBoards() {
    Extension toys = new ToyBoards();
    List<Extension> found = new ArrayList<>(Plugins.found(Extension.class));
    found.add(toys);
    MockedStatic<Plugins> plugins = mockStatic(Plugins.class, CALLS_REAL_METHODS);
    plugins.when(() -> Plugins.found(Extension.class)).thenReturn(found);
    return plugins;
  }

  private static <T extends Peripheral> T board(Speccy machine, Class<T> kind) {
    return kind.cast(machine.peripheralRegistry.find(kind));
  }

  public static class ToyBoards extends AbstractModule implements Extension {
    @Override
    protected void configure() {
      Settings.mirror(binder(), "toyboard", ToyBoard.class, "volume", "card");
    }

    @Override
    public List<Class<? extends Peripheral>> devices() {
      return List.of(ToyBoard.class, Elsewhere.class);
    }
  }

  @Singleton
  public static class ToyBoard extends PluggablePeripheral implements HoldsUnsaved {
    List<String> unsaved = List.of();

    @Override
    public Map<Object, String> unsaved() {
      return unsaved.stream().collect(Collectors.toMap(name -> name, name -> name));
    }

    int hardResets;
    private int volume = 10;
    private String card = "none";

    @Inject
    public ToyBoard() {
      super(List.of());
    }

    @Override
    public boolean fitsOn(SpectrumMachine machine) {
      return true;
    }

    @Override
    public boolean hasHardReset() {
      return true;
    }

    @Override
    public void machineWasReset(boolean hard) {
      if (hard) hardResets++;
    }

    public int getVolume() {
      return volume;
    }

    public void setVolume(int volume) {
      this.volume = volume;
    }

    @Settings.Media
    public String getCard() {
      return card;
    }

    public void setCard(String card) {
      this.card = card;
    }
  }

  @Singleton
  public static class Elsewhere extends PluggablePeripheral {
    @Inject
    public Elsewhere() {
      super(List.of());
    }

    @Override
    public boolean fitsOn(SpectrumMachine machine) {
      return false;
    }
  }

  @Test
  void aBoardSaysItWouldResetAMachineItIsNotPluggedInto() throws Exception {
    Speccy speccy = Speccy.create();
    speccy.init();
    Board board = mock(Board.class);
    when(board.fitsOn(speccy.machine.current)).thenReturn(true);
    onScreen(() -> {
      class Frame extends DeviceFrame<Board> {
        Frame() {
          super("Board", Board.class);
        }

        @Override
        protected Board find(Speccy machine) {
          return board;
        }

        @Override
        protected String expandTip() {
          return "";
        }

        @Override
        protected String attachTip() {
          return "";
        }
      }
      ResetsOnPlugging frame = new Frame();
      MachineCore onto = new SpeccyEmulatorCore(speccy);
      assertFalse(frame.resetsOnPlugging(onto), "a board with no hard reset");
      when(board.hasHardReset()).thenReturn(true);
      assertTrue(frame.resetsOnPlugging(onto));
      when(board.isPluggedIn()).thenReturn(true);
      assertFalse(frame.resetsOnPlugging(onto), "already plugged in");
    });
  }

  @Test
  void aNewerDropCancelsTheOneStillLoading() throws Exception {
    Running late = new Running(), newer = new Running();
    CountDownLatch asked = new CountDownLatch(1), let = heldBack(asked, late, newer);
    EmulatorInternalFrame old = machine(new Running());
    File first = file("first.z80"), second = file("second.z80");
    onScreen(() -> old.replaceWith(Shelf.create().of(first.getPath())));
    asked.await(20, TimeUnit.SECONDS);
    onScreen(() -> old.replaceWith(Shelf.create().of(second.getPath())));
    waitFor(old::isClosed);
    let.countDown();
    waitFor(() -> late.finished);
    onScreen(() -> assertEquals(newer, theOnlyMachine().core().orElseThrow()));
  }

  @Test
  void closingTheMachineCancelsWhatWasOnItsWayToIt() throws Exception {
    Running late = new Running();
    CountDownLatch asked = new CountDownLatch(1), let = heldBack(asked, late, new Running());
    EmulatorInternalFrame old = machine(new Running());
    File game = file("first.z80");
    onScreen(() -> old.replaceWith(Shelf.create().of(game.getPath())));
    asked.await(20, TimeUnit.SECONDS);
    onScreen(old::dispose);
    let.countDown();
    waitFor(() -> late.finished);
    onScreen(() -> assertEquals(List.of(), desk.backToFront()));
    assertEquals(List.of(), said);
  }

  /** The first machine asked for is not there until let. */
  private CountDownLatch heldBack(CountDownLatch asked, Running first, Running then) {
    CountDownLatch let = new CountDownLatch(1);
    AtomicInteger made = new AtomicInteger();
    next = () -> {
      if (made.getAndIncrement() > 0) return then;
      asked.countDown();
      try {
        let.await(20, TimeUnit.SECONDS);
      } catch (InterruptedException stopped) {
        throw new IllegalStateException(stopped);
      }
      return first;
    };
    return let;
  }

  @Test
  void theToolsAreToldOnceThatTheReplacedMachineGoes() throws Exception {
    next = Running::new;
    EmulatorInternalFrame old = machine(new Running());
    replace(old, old::isClosed);
    assertEquals(1, happened.size(), happened.toString());
  }

  @Test
  void aMachineThatCannotBePutUpLeavesNothingBehindAndTheDeckWhereItWas() throws Exception {
    Running broken = new Running();
    next = () -> broken;
    EmulatorInternalFrame old = machine(new Running());
    onScreen(() -> {
      MachineFrame deck = another("Deck");
      deck.attachTo(old, Dock.LEFT);
      ((Deck) deck).jammed = true;
    });
    replace(old, () -> !said.isEmpty());
    onScreen(() -> {
      assertEquals(old, theOnlyMachine());
      assertFalse(old.isClosed());
      assertEquals(List.of("Deck"), List.copyOf(machines().equipment().equipmentOn(old).values()));
    });
    assertTrue(broken.finished);
  }

  @Test
  void anotherVersionChosenOnceTheMachineIsGoneDoesNothing() throws Exception {
    next = Running::new;
    EmulatorInternalFrame old = machine(new Running());
    replace(old, old::isClosed);
    File game = file("another.z80");
    onScreen(() -> {
      old.replaceWith(Shelf.create().of(game.getPath()));
      assertEquals(0, cardsIn(old));
    });
  }

  @Test
  void theZonesGoAwayEvenIfTheDropFails() throws Exception {
    EmulatorInternalFrame old = machine(new Running());
    File game = file("other.z80");
    TheGame real = Shelf.create().of(game.getPath());
    AtomicBoolean broken = new AtomicBoolean();
    Supplier<TheGame> breaking = () -> (TheGame) Proxy.newProxyInstance(TheGame.class.getClassLoader(), new Class<?>[] {TheGame.class},
        (proxy, method, arguments) -> {
          if (broken.get()) throw new IllegalStateException("broken");
          return method.invoke(real, arguments);
        });
    Transferable card = new Carried(new DraggedGame() {
      public void offer(Starts to) {
        to.offered("A game", List.of(breaking.get(), breaking.get()), List.of());
      }

      public void doubleClicked() {
      }
    });
    onScreen(() -> {
      sized(old, 0);
      DropOverlay.OverAMachine over = new DropOverlay.OverAMachine(old, machines());
      over(over, card, middleOf(old));
      broken.set(true);
      DropOverlay zones = shownOn(old).getFirst();
      Point onTheRest = SwingUtilities.convertPoint(zones, zones.getWidth() / 2, zones.getHeight() - 10, old);
      assertThrows(RuntimeException.class, () -> dropped(over, card, onTheRest));
      assertEquals(List.of(), shownOn(old));
    });
  }

  @Test
  void aFileOnTheToolBarGoesToTheDesk() throws Exception {
    EmulatorInternalFrame old = machine(new Running());
    File game = file("other.z80");
    onScreen(() -> {
      sized(old, 0);
      theDeskTakesFiles();
      DropOverlay.OverAMachine over = new DropOverlay.OverAMachine(old, machines());
      Point toolBar = SwingUtilities.convertPoint(old.picture(), 10, -5, old);
      assertTrue(over(over, files(game), toolBar));
      assertTrue(dropped(over, files(game), toolBar));
    });
    assertEquals(List.of("the desk took " + List.of(game)), happened);
  }

  private void theDeskTakesFiles() {
    desk.setTransferHandler(new TransferHandler() {
      @Override
      public boolean importData(TransferSupport dropped) {
        happened.add("the desk took " + Carried.files(dropped.getTransferable()));
        return true;
      }
    });
  }

  private int answer;
  private final List<String> asked = new ArrayList<>();

  private int ask(Object message) {
    asked.add(String.valueOf(message));
    return answer;
  }

  private static final int DISCARD = 0, CANCEL = 1;

  private EmulatorInternalFrame machineWithUnsaved(String... changed) throws Exception {
    Speccy speccy = Speccy.create();
    speccy.init();
    SpeccyEmulatorCore core = new SpeccyEmulatorCore(speccy);
    board(speccy, ToyBoard.class).plugIn(true);
    speccy.peripheralRegistry.update();
    board(speccy, ToyBoard.class).unsaved = List.of(changed);
    return machine(core);
  }

  @Test
  void theWindowOfAMachineWithUnsavedMediaClosesOnlyIfTheyAreDiscarded() throws Exception {
    try (MockedStatic<Plugins> plugins = withToyBoards()) {
      EmulatorInternalFrame old = machineWithUnsaved("disk 1: game.dsk");
      onScreen(() -> {
        answer = CANCEL;
        old.doDefaultCloseAction();
        assertFalse(old.isClosed());
        assertEquals(List.of(), happened);
        assertEquals(old, theOnlyMachine());
        assertEquals(1, asked.size());
        assertTrue(asked.getFirst().contains("disk 1: game.dsk"), asked.toString());
        answer = DISCARD;
        old.doDefaultCloseAction();
        assertTrue(old.isClosed());
        assertEquals(2, asked.size());
      });
    }
  }

  @Test
  void aMachineWithNothingUnsavedClosesWithoutAsking() throws Exception {
    try (MockedStatic<Plugins> plugins = withToyBoards()) {
      EmulatorInternalFrame old = machineWithUnsaved();
      onScreen(() -> {
        old.doDefaultCloseAction();
        assertTrue(old.isClosed());
        assertTrue(desk.discards(desk, List.of()), "nothing to lose");
        assertEquals(List.of(), asked);
      });
    }
  }

  @Test
  void aGameDoesNotTakeThePlaceOfAMachineWhoseUnsavedMediaAreKept() throws Exception {
    try (MockedStatic<Plugins> plugins = withToyBoards()) {
      next = Running::new;
      EmulatorInternalFrame old = machineWithUnsaved("disk 1: game.dsk");
      File game = file("kept.z80");
      onScreen(() -> {
        answer = CANCEL;
        old.replaceWith(Shelf.create().of(game.getPath()));
        assertEquals(1, asked.size());
        assertEquals(0, cardsIn(old), "nothing started");
        assertEquals(old, theOnlyMachine());
      });
      answer = DISCARD;
      replace(old, old::isClosed);
      assertEquals(2, asked.size(), "asked once, not again when the old machine goes");
    }
  }

  @Test
  void whatIsWrittenWhileTheNextGameLoadsIsAskedForBeforeTheOldMachineGoes() throws Exception {
    try (MockedStatic<Plugins> plugins = withToyBoards()) {
      Running late = new Running();
      CountDownLatch loading = new CountDownLatch(1), let = heldBack(loading, late, new Running());
      EmulatorInternalFrame old = machineWithUnsaved("disk 1: game.dsk");
      File game = file("late.z80");
      answer = DISCARD;
      onScreen(() -> old.replaceWith(Shelf.create().of(game.getPath())));
      loading.await(20, TimeUnit.SECONDS);
      board(old.core().orElseThrow().machine(), ToyBoard.class).unsaved = List.of("disk 1: game.dsk", "disk 2: save.dsk");
      answer = CANCEL;
      let.countDown();
      waitFor(() -> late.finished);
      onScreen(() -> {
        assertEquals(old, theOnlyMachine());
        assertEquals(2, asked.size(), asked.toString());
        assertTrue(asked.getLast().contains("save.dsk") && !asked.getLast().contains("game.dsk"), asked.toString());
      });
    }
  }

  @Test
  void aDroppedGameAsksOnlyOnceTheDropIsOver() throws Exception {
    try (MockedStatic<Plugins> plugins = withToyBoards()) {
      next = Running::new;
      EmulatorInternalFrame old = machineWithUnsaved("disk 1: game.dsk");
      File game = file("dropped.z80");
      answer = CANCEL;
      onScreen(() -> {
        assertTrue(dropped(overTheMiddleOf(old), card(game, () -> { }), middleOf(old)));
        assertEquals(List.of(), asked, "the drop is still going on");
        assertEquals(List.of(), shownOn(old));
      });
      waitFor(() -> asked.size() == 1);
      onScreen(() -> assertEquals(old, theOnlyMachine()));
    }
  }

  @Test
  void leavingAsksOnceForWhatNoSessionCarries() throws Exception {
    try (MockedStatic<Plugins> plugins = withToyBoards()) {
      machineWithUnsaved("IDE master: disk.hdf");
      machineWithUnsaved("card: other.mmc");
      onScreen(() -> {
        answer = CANCEL;
        assertFalse(new KeptSession(desk).mayLeave());
        assertEquals(1, asked.size());
        assertTrue(asked.getFirst().contains("disk.hdf") && asked.getFirst().contains("other.mmc"), asked.toString());
        answer = DISCARD;
        assertTrue(new KeptSession(desk).mayLeave());
      });
    }
  }

  @Test
  void leavingAsksOnlyForWhatTheSessionSaysItLoses() throws Exception {
    try (MockedStatic<Plugins> plugins = withToyBoards()) {
      machineWithUnsaved("disk 1: game.dsk");
      onScreen(() -> {
        MachineSession carrying = mock(MachineSession.class);
        try (MockedStatic<Plugins> here = mockStatic(Plugins.class, CALLS_REAL_METHODS)) {
          here.when(() -> Plugins.found(MachineSession.class)).thenReturn(List.of(carrying));
          assertTrue(new KeptSession(desk).mayLeave());
          assertEquals(List.of(), asked);
          when(carrying.loses(any())).thenReturn(List.of("disk.hdf"));
          answer = CANCEL;
          assertFalse(new KeptSession(desk).mayLeave());
          assertTrue(asked.getFirst().contains("disk.hdf"), asked.toString());
        }
      });
    }
  }

  private interface Board extends Peripheral, Pluggable {
  }

  private static MachineCore real() {
    Speccy speccy = Speccy.create();
    speccy.init();
    return new SpeccyEmulatorCore(speccy);
  }

  private EmulatorInternalFrame machine(MachineCore core) throws Exception {
    List<EmulatorInternalFrame> made = new ArrayList<>();
    onScreen(() -> made.add(machines().createNewEmulator(core)));
    return made.getFirst();
  }

  private void replace(EmulatorInternalFrame old, BooleanSupplier done) throws Exception {
    File game = Files.write(disk.resolve("other.z80"), new byte[] {1}).toFile();
    onScreen(() -> old.replaceWith(Shelf.create().of(game.getPath())));
    for (int waited = 0; waited < 400 && !done.getAsBoolean(); waited++) Thread.sleep(50);
    onScreen(() -> assertTrue(done.getAsBoolean()));
  }

  private EmulatorInternalFrame theOnlyMachine() {
    List<EmulatorInternalFrame> here = desk.backToFront().stream().filter(EmulatorInternalFrame.class::isInstance)
        .map(EmulatorInternalFrame.class::cast).toList();
    assertEquals(1, here.size());
    return here.getFirst();
  }

  private static void onScreen(Runnable what) throws Exception {
    SwingUtilities.invokeAndWait(what);
  }

  private static Equipment kind(String name, Supplier<MachineFrame> open) {
    return kind(name, open, "nothing");
  }

  private static Equipment kind(String name, Supplier<MachineFrame> open, String ending) {
    return new Equipment() {
      @Override
      public boolean opens(File file) {
        return file.getName().endsWith(ending) && !file.getName().startsWith("snapshot");
      }

      public String name() {
        return name;
      }

      public MachineFrame open() {
        return open.get();
      }
    };
  }

  private Deck deck() {
    decks.add(new Deck());
    return decks.getLast();
  }

  private static class Deck extends Toy implements Opens {
    File tape;
    boolean jammed;

    void play(File file) {
      desk().openMachineFor(file, this);
    }

    @Override
    public void open(File file) {
      if (jammed) throw new IllegalStateException("jammed");
      tape = file;
    }

    @Override
    public boolean empty() {
      return tape == null;
    }
  }

  private static class Running extends MockEmulatorCore implements MachineCore {
    private final Speccy speccy = Speccy.create();
    private String filename;

    @Override
    public Speccy machine() {
      return speccy;
    }

    @Override
    public String getFilename() {
      return filename;
    }

    @Override
    public void setFilename(String filename) {
      this.filename = filename;
    }

    final List<String> told = new ArrayList<>();
    double speed = 100;
    boolean muted;
    boolean finished;

    Running() {
      super(new JPanel());
    }

    @Override
    public void finishEmulation() {
      finished = true;
    }

    @Override
    public double getEmulationSpeed() {
      return speed;
    }

    @Override
    public boolean isMuted() {
      return muted;
    }

    @Override
    public void setGeneralOption(String option, Object value) {
      if (!option.equals("turbo")) told.add(option + " " + value);
    }
  }

  private static class Toy extends MachineFrame {
    Toy() {
      super("Toy");
      assemble(new JPanel());
    }

    @Override
    protected String expandTip() {
      return "";
    }

    @Override
    protected String attachTip() {
      return "";
    }
  }

  private static class Player extends Toy implements Opens {
    @Override
    public void open(File file) {
    }

    @Override
    public boolean empty() {
      return false;
    }
  }

  private static class Resetting extends Toy {
    @Override
    public boolean resetsOnPlugging(MachineCore onto) {
      return true;
    }
  }
}
