package com.fpetrola.oozx.speccy.desktop;

import model.harness.PackedText;
import model.harness.MachineTest;
import com.fpetrola.oozx.RunsOnItsThread;
import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.machine.Spectrum;
import com.fpetrola.oozx.speccy.peripherals.Emulator;
import com.fpetrola.oozx.speccy.peripherals.EmulatorCore;
import dev.plugdesk.app.Plugins;
import dev.plugdesk.desk.Offered;
import org.junit.jupiter.api.Test;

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
import java.lang.reflect.InvocationTargetException;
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
import com.fpetrola.oozx.speccy.windows.MachineWindow;
import com.fpetrola.oozx.speccy.devices.Desk;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The desk is a panel the base puts in a window, not the window: so it is built where there is no screen, and what it
 * offers can be asked of the real one rather than of a copy.
 */
class TheDeskIsMadeWithoutAWindowTest {

  @Test
  void theRealDeskIsBuiltAndOffersItsMenus() throws Exception {
    AtomicReference<ZXSpectrumDesktopApp> made = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> made.set(AWindowNothingOpensYetTest.deskWith((game, model, like) -> null)));
    ZXSpectrumDesktopApp desk = made.get();
    JMenuBar menus = desk.menus();

    assertEquals(null, SwingUtilities.getWindowAncestor(desk), "in no window: the base makes the window");
    assertEquals(List.of("File", "Emulator", "Window"), names(menus).subList(0, 3));
    assertTrue(items(menus.getMenu(0)).containsAll(List.of("Open...", "Save State...", "Load State...", "Quit")));
    assertTrue(items(menus.getMenu(1)).containsAll(List.of("New Machine", "Plugins...")));
    assertEquals(List.of("TV"), items(menus.getMenu(2)),
        "the window menu, the looks and the help are plugins, and with plugins off they are not here");
    assertTrue(!names(menus).contains("Help") && !names(menus).contains("Discover"));
  }

  @Test
  void withNoEmulatorNoMachineIsMadeOfferedOrConfigured() throws Exception {
    List<String> asked = new ArrayList<>();
    AtomicReference<ZXSpectrumDesktopApp> built = new AtomicReference<>(), bare = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> {
      built.set(AWindowNothingOpensYetTest.deskWith((game, model, like) -> {
        asked.add(model);
        return new AWindowNothingOpensYetTest.StandIn();
      }));
      bare.set(new ZXSpectrumDesktopApp(Emulator.NONE));
    });

    List<String> models = built.get().machines();
    assertTrue(!modelsOffered(built.get(), models).isEmpty(), "with one there are machines");
    assertEquals(List.of(), modelsOffered(bare.get(), models));
    assertEquals(List.of(), bare.get().machines());
    assertTrue(!items(bare.get().menus().getMenu(1)).contains("New Machine"));
    Offered offered = new Offered(List.of(Spectrum.class), null, offer -> {});
    assertEquals(List.of(), bare.get().emulator().menus(offered));
    SwingUtilities.invokeAndWait(() -> built.get().emulator().menus(offered).stream()
        .filter(one -> one.kind() != null && Spectrum.class.isAssignableFrom(one.kind())).findFirst().orElseThrow().run());
    assertEquals(List.of(built.get().machines().getFirst()), asked);
    Emulator machines = built.get().emulator();
    JInternalFrame made = built.get().backToFront().getLast();
    assertEquals(Optional.of(made), machines.machineBeingUsed().flatMap(MachineWindow::frame));
    assertTrue(machines.coreOf(made).isPresent());
    assertEquals(List.of(), machines.lostOnLeaving(List.of(made)));
    EmulatorCore defaults = bare.get().emulator().defaults(bare.get().configuration());
    assertEquals(List.of(), defaults.getMachineModels());
    assertEquals(List.of(), defaults.getProcessors());
    assertEquals(List.of(), defaults.getRomSets());
    assertEquals(List.of(), defaults.deviceSettings());
  }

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
  void workAskedOfAMachineIsDoneByTheThreadThatRunsIt() throws InterruptedException {
    Speccy speccy = MachineTest.silentMachine();
    RunsOnItsThread machine = speccy;
    AtomicReference<Thread> ranOn = new AtomicReference<>();
    machine.later(() -> {
      ranOn.set(Thread.currentThread());
      speccy.session.finish();
    });
    Thread thread = new Thread(machine);
    thread.start();
    thread.join(20_000);

    assertEquals(thread, ranOn.get());
  }

  @Test
  void theMachinesAreFoundByTheirRole() {
    assertEquals(List.of(MachinesOnTheDesk.class), Plugins.found(Emulator.class).stream().map(Object::getClass).toList());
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

  private static List<String> modelsOffered(ZXSpectrumDesktopApp desk, List<String> models) {
    return IntStream.range(0, desk.menus().getMenuCount()).mapToObj(desk.menus()::getMenu)
        .flatMap(menu -> everyItem(menu)).filter(models::contains).toList();
  }

  private static Stream<String> everyItem(JMenu menu) {
    return Stream.of(menu.getMenuComponents()).filter(JMenuItem.class::isInstance).map(JMenuItem.class::cast)
        .flatMap(item -> item instanceof JMenu shelf ? everyItem(shelf) : Stream.of(item.getText()));
  }

  /** Swing maximises again, once shown, a window that was before, and takes the size it finds then for its own. */
  @Test
  void whatWasOpenComesBackOnceTheDeskIsOnTheScreen() throws Exception {
    assumeFalse(GraphicsEnvironment.isHeadless(), "a window needs a screen");
    Method opening = OOSpectrumLauncher.class.getDeclaredMethod("inItsWindow", ZXSpectrumDesktopApp.class, String[].class);
    opening.setAccessible(true);
    List<Boolean> onTheScreen = new ArrayList<>();
    SwingUtilities.invokeAndWait(() -> {
      ZXSpectrumDesktopApp desk = new ZXSpectrumDesktopApp(AWindowNothingOpensYetTest.madeBy((game, model, like) -> null)) {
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

  @Test
  void aMachineWhoseSessionDoesNotOpenIsEnded() throws Exception {
    Method opening = Starting.class.getDeclaredMethod("createSpeccy2", String.class);
    opening.setAccessible(true);
    Speccy made = spy(Speccy.create());
    try (var machines = mockStatic(Speccy.class, CALLS_REAL_METHODS)) {
      machines.when(Speccy::create).thenReturn(made);
      assertThrows(InvocationTargetException.class,
          () -> opening.invoke(new Starting(), "nobody:" + PackedText.of(new byte[2])));
    }
    verify(made).end();
  }

  private static List<String> names(JMenuBar bar) {
    return Stream.of(bar.getComponents()).map(menu -> ((JMenu) menu).getText()).toList();
  }

  private static List<String> items(JMenu menu) {
    return Stream.of(menu.getMenuComponents()).filter(JMenuItem.class::isInstance).map(Component.class::cast)
        .map(item -> ((JMenuItem) item).getText()).toList();
  }
}
