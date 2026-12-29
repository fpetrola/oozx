package com.fpetrola.oozx.speccy.desktop;

import com.fpetrola.oozx.speccy.peripherals.Emulator;
import dev.plugdesk.app.Plugins;
import org.junit.jupiter.api.Test;
import com.fpetrola.oozx.games.TheGame;
import dev.plugdesk.app.Configuration;
import dev.plugdesk.desk.Action;
import dev.plugdesk.desk.Offered;
import dev.plugdesk.desk.WhatIsMissing;
import javax.swing.JOptionPane;
import java.io.File;
import java.nio.file.Files;
import java.util.Set;
import java.util.function.Function;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import javax.swing.JInternalFrame;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration.WindowState;
import java.awt.Rectangle;
import java.util.Map;
import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CancellationException;
import java.util.Optional;
import javax.swing.SwingWorker;
import javax.swing.JFileChooser;
import com.fpetrola.oozx.speccy.devices.Desk;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

/**
 * The desk is a panel the base puts in a window, not the window: so it is built where there is no screen, and what it
 * offers can be asked of the real one rather than of a copy.
 */
class TheDeskIsMadeWithoutAWindowTest {

  @Test
  void withNoEmulatorItShowsItsMenusAndKeepsAndRestoresItsSession() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      ZXSpectrumDesktopApp desk = new ZXSpectrumDesktopApp(Emulator.NONE) {
        @Override
        public java.util.Optional<JInternalFrame> window(String name) {
          JInternalFrame notes = new JInternalFrame(name);
          notes.setVisible(true);
          return java.util.Optional.of(notes);
        }

        @Override
        public String nameOf(javax.swing.JComponent window) {
          return ((JInternalFrame) window).getTitle();
        }
      };
      JMenuBar menus = desk.menus();
      assertEquals(List.of("File", "Emulator", "Window"), names(menus).subList(0, 3));
      assertTrue(items(menus.getMenu(0)).containsAll(List.of("Open...", "Quit")));
      assertTrue(!items(menus.getMenu(0)).contains("Save State..."));
      assertEquals(List.of("Plugins..."), items(menus.getMenu(1)));

      WindowState notes = new WindowState("WINDOW", 50, 60, 400, 300);
      notes.setInside(Map.of("kind", "Notes"));
      desk.configuration().setOpenWindows(List.of(notes));
      desk.comeBack();
      assertEquals(List.of(new Rectangle(50, 60, 400, 300)), desk.backToFront().stream().map(JInternalFrame::getBounds).toList());
      desk.keepTheSession();
      assertEquals(List.of("Notes"), desk.configuration().getOpenWindows().stream().map(state -> state.getInside().get("kind")).toList());
    });
  }

  @Test
  void whatIsDecidedOffTheEventThreadIsActedOnItAndWhatIsDeclinedCancelsItsWorker() throws Exception {
    CompletableFuture<Boolean> acted = new CompletableFuture<>();
    AtomicReference<ZXSpectrumDesktopApp> made = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> {
      made.set(new ZXSpectrumDesktopApp(Emulator.NONE));
      made.get().decided("Not done", () -> !SwingUtilities.isEventDispatchThread(),
          away -> acted.complete(away && SwingUtilities.isEventDispatchThread()));
    });
    assertTrue(acted.get(10, TimeUnit.SECONDS));
    SwingWorker<Object, Object> worker = new SwingWorker<>() {
      @Override
      protected Object doInBackground() {
        return null;
      }
    };
    assertThrows(CancellationException.class, () -> made.get().unlessDeclined(worker, () -> {
      throw new CancellationException();
    }));
    assertTrue(worker.isCancelled());
  }

  @Test
  void givingUpOnTheFileChooserPicksNothingAndTheWindowsGoInTheDesksOwnArea() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      try (var choosers = mockConstruction(JFileChooser.class, (chooser, how) -> {
        when(chooser.showOpenDialog(any())).thenReturn(JFileChooser.CANCEL_OPTION);
        when(chooser.showSaveDialog(any())).thenReturn(JFileChooser.CANCEL_OPTION);
      })) {
        Desk desk = new ZXSpectrumDesktopApp(Emulator.NONE);
        JInternalFrame notes = new JInternalFrame("Notes");
        desk.place(notes);
        assertSame(desk.area(), notes.getParent());
        assertSame(desk, desk.component());
        assertEquals(Optional.empty(), desk.chooseStateToSave());
        assertEquals(Optional.empty(), desk.chooseStateToLoad());
        assertEquals(Optional.empty(), assertDoesNotThrow(desk::chooseRecording));
      }
    });
  }

  @Test
  void withNoEmulatorAMachineKeptInTheConfigurationWaitsThere() throws Exception {
    OOZxConfiguration old = OOZxConfiguration.read(
        "{\"openWindows\":[{\"type\":\"EMULATOR\",\"snapshotId\":\"snapshot_1\"}],\"snapshots\":{\"snapshot_1\":\"an old state\"}}");
    SwingUtilities.invokeAndWait(() -> {
      ZXSpectrumDesktopApp desk = new ZXSpectrumDesktopApp(Emulator.NONE);
      desk.configuration().setSnapshots(old.getSnapshots());
      desk.configuration().setOpenWindows(old.getOpenWindows());
      desk.comeBack();
      desk.keepTheSession();
      assertEquals(List.of("snapshot_1"), desk.configuration().getOpenWindows().stream().map(WindowState::getSnapshotId).toList());
      desk.configuration().setOpenWindows(new ArrayList<>());
      desk.configuration().setSnapshots(new HashMap<>());
    });
  }

  @Test
  void withNoEmulatorWhatAsksToPlayOffersOneAndDoesItOnceItIsIn() throws Exception {
    Player player = new Player();
    AtomicReference<Emulator> installed = new AtomicReference<>(Emulator.NONE);
    List<Runnable> offered = new ArrayList<>();
    List<String> done = new ArrayList<>();
    SwingUtilities.invokeAndWait(() -> {
      try (var missing = mockStatic(WhatIsMissing.class)) {
        missing.when(() -> WhatIsMissing.bringWhatIsNeeded(any(), eq("Emulator"), anyString(), any()))
            .thenAnswer(asked -> offered.add(asked.getArgument(3)));
        ZXSpectrumDesktopApp desk = new ZXSpectrumDesktopApp(installed::get);
        desk.emulator().openChosen(null);
        desk.open((TheGame) null, () -> done.add("told"));
        desk.openSaved(null);
        assertEquals(3, offered.size());
        assertEquals(List.of("told"), done);

        installed.set(player);
        offered.get(1).run();
        assertEquals(List.of("start", "open"), player.said);
      }
    });
  }

  @Test
  void aMachineKeptWaitsForAnEmulatorWithoutBeingAskedAbout() throws Exception {
    Player player = new Player();
    AtomicReference<Emulator> installed = new AtomicReference<>(Emulator.NONE);
    File folder = new File(Configuration.home(), "session");
    folder.mkdirs();
    File machine = Files.writeString(new File(folder, "0.kept").toPath(), "a machine").toFile();
    SwingUtilities.invokeAndWait(() -> {
      List<WindowState> asked = new ArrayList<>();
      ZXSpectrumDesktopApp desk = new ZXSpectrumDesktopApp(installed::get) {
        @Override
        public void sayItDidNotComeBack(WindowState state, String notice) {
          asked.add(state);
        }
      };
      WindowState state = new WindowState("EMULATOR", 10, 20, 300, 200);
      state.setFilePath(machine.getPath());
      desk.configuration().setOpenWindows(List.of(state));
      desk.comeBack();
      desk.keepTheSession();
      assertEquals(List.of(), asked);
      assertEquals(List.of(machine.getPath()), desk.configuration().getOpenWindows().stream().map(WindowState::getFilePath).toList());
      assertTrue(machine.exists());

      installed.set(player);
      desk.somethingWasPluggedIn();
      assertEquals(List.of("start", "back 0.kept"), player.said);
      desk.configuration().setOpenWindows(new ArrayList<>());
    });
  }

  @Test
  void anEmulatorThatGoesPutsItsMachinesAwayAndOneThatArrivesBringsThemAndWhatLeftWithIt() throws Exception {
    Player player = new Player();
    AtomicReference<Emulator> installed = new AtomicReference<>(Emulator.NONE);
    AtomicReference<Function<Set<String>, Runnable>> held = new AtomicReference<>();
    AtomicReference<ZXSpectrumDesktopApp> made = new AtomicReference<>();
    List<String> in = new ArrayList<>(List.of("oozx-emulator", "tool-mappings"));
    List<String> added = new ArrayList<>();
    onAThreadWithPlugins(player, in, added, held, () -> {
      ZXSpectrumDesktopApp desk = new ZXSpectrumDesktopApp(installed::get);
      made.set(desk);
      assertTrue(!items(desk.menus().getMenu(1)).contains("New Machine"));
      installed.set(player);
      desk.somethingWasPluggedIn();
      assertTrue(items(desk.menus().getMenu(1)).contains("New Machine"));
      player.makeAMachine(desk);
      desk.configuration().setOpenWindows(List.of());
      desk.comeBack();

      player.wouldLose = List.of("a disk");
      try (var person = mockStatic(JOptionPane.class)) {
        person.when(() -> JOptionPane.showOptionDialog(any(), any(), any(), anyInt(), anyInt(), any(), any(), any())).thenReturn(1);
        held.get().apply(Set.of("oozx-emulator", "tool-mappings")).run();
      }
      assertEquals(1, desk.backToFront().size(), "said no, it stays");
      assertEquals(List.of("oozx-emulator", "tool-mappings"), added.stream().sorted().toList(), "and is not removed at all");
      added.clear();

      player.wouldLose = List.of();
      Runnable after = held.get().apply(Set.of("oozx-emulator", "tool-mappings"));
      assertEquals(List.of(), desk.backToFront());
      assertTrue(!items(desk.menus().getMenu(1)).contains("New Machine"), "a menu of its models holds a machine of them");
      assertEquals(List.of("start", "closing"), player.said);
      in.clear();
      installed.set(Emulator.NONE);
      after.run();
      desk.somethingWasPluggedIn();
      desk.keepTheSession();
      assertTrue(!items(desk.menus().getMenu(1)).contains("New Machine"));
      assertEquals(1, desk.configuration().getOpenWindows().size(), "the machine waits");
    });
    onAThreadWithPlugins(player, in, added, held, () -> {
      player.said.clear();
      installed.set(player);
      made.get().somethingWasPluggedIn();
      assertEquals(List.of("tool-mappings"), added, "what left with it comes back with it");
      assertEquals("start", player.said.getFirst());
      assertTrue(player.said.getLast().startsWith("back "), player.said.toString());
      made.get().configuration().setOpenWindows(new ArrayList<>());
    });
  }

  private static void onAThreadWithPlugins(Player player, List<String> in, List<String> added,
                                           AtomicReference<Function<Set<String>, Runnable>> held, Runnable doing) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      try (var plugins = mockStatic(dev.plugdesk.app.Plugins.class, CALLS_REAL_METHODS)) {
        plugins.when(() -> dev.plugdesk.app.Plugins.whenHeld(any())).thenAnswer(asked -> {
          held.set(asked.getArgument(0));
          return null;
        });
        plugins.when(() -> dev.plugdesk.app.Plugins.whoBrought((Object) player)).thenReturn("oozx-emulator");
        plugins.when(dev.plugdesk.app.Plugins::pluggedIn).thenAnswer(asked -> List.copyOf(in));
        plugins.when(() -> dev.plugdesk.app.Plugins.add(anyString())).thenAnswer(asked -> added.add(asked.getArgument(0)));
        doing.run();
      }
    });
    SwingUtilities.invokeAndWait(() -> { });
  }

  /** An emulator of one kind of machine, which only says what it was asked. */
  static class Player implements Emulator {
    final List<String> said = new ArrayList<>();
    List<String> wouldLose = List.of();
    private Desk desk;
    private final List<JInternalFrame> machines = new ArrayList<>();

    @Override
    public void start() {
      desk = Desk.theOne();
      said.add("start");
    }

    void makeAMachine(Desk on) {
      JInternalFrame machine = new JInternalFrame("machine");
      machine.setVisible(true);
      machines.add(machine);
      on.area().add(machine);
    }

    @Override
    public List<Action> menus(Offered offered) {
      return List.of(Desk.theOne().offering("Emulator/New Machine", javax.swing.KeyStroke.getKeyStroke("ctrl N"), 100, () -> { }));
    }

    @Override
    public void openChosen(TheGame chosen) {
      said.add("open");
    }

    @Override
    public void open(TheGame game, Runnable whenDone) {
      said.add("open");
    }

    @Override
    public Optional<String> writtenMachine(JInternalFrame window, File file) {
      if (!machines.contains(window)) return Optional.empty();
      try {
        file.getParentFile().mkdirs();
        return Optional.of(Files.writeString(file.toPath(), "a machine").toString());
      } catch (java.io.IOException cannot) {
        throw new java.io.UncheckedIOException(cannot);
      }
    }

    @Override
    public Optional<JInternalFrame> machineBack(File file) {
      said.add("back " + file.getName());
      return Optional.of(new JInternalFrame("back"));
    }

    @Override
    public List<String> lostOnLeaving(List<JInternalFrame> windows) {
      return wouldLose;
    }

    @Override
    public Optional<String> nameOf(javax.swing.JComponent window) {
      return machines.stream().filter(machine -> machine == window).map(JInternalFrame::getTitle).findFirst();
    }

    @Override
    public void closing() {
      said.add("closing");
    }
  }

  /** Swing maximises again, once shown, a window that was before, and takes the size it finds then for its own. */
  @Test
  void whatWasOpenComesBackOnceTheDeskIsOnTheScreen() throws Exception {
    assumeFalse(GraphicsEnvironment.isHeadless(), "a window needs a screen");
    Method opening = OOSpectrumLauncher.class.getDeclaredMethod("inItsWindow", ZXSpectrumDesktopApp.class, String[].class);
    opening.setAccessible(true);
    List<Boolean> onTheScreen = new ArrayList<>();
    SwingUtilities.invokeAndWait(() -> {
      ZXSpectrumDesktopApp desk = new ZXSpectrumDesktopApp(Emulator.NONE) {
        @Override
        public void comeBack() {
          onTheScreen.add(isShowing());
        }
      };
      try {
        opening.invoke(null, desk, new String[0]);
      } catch (ReflectiveOperationException broken) {
        throw new IllegalStateException(broken);
      } finally {
        java.util.Optional.ofNullable(SwingUtilities.getWindowAncestor(desk)).ifPresent(Window::dispose);
      }
    });
    assertEquals(List.of(true), onTheScreen);
  }

  static List<String> names(JMenuBar bar) {
    return Stream.of(bar.getComponents()).map(menu -> ((JMenu) menu).getText()).toList();
  }

  static List<String> items(JMenu menu) {
    return Stream.of(menu.getMenuComponents()).filter(JMenuItem.class::isInstance).map(Component.class::cast)
        .map(item -> ((JMenuItem) item).getText()).toList();
  }
}
