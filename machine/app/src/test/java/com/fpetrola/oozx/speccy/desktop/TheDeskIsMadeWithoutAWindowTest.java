package com.fpetrola.oozx.speccy.desktop;

import com.fpetrola.oozx.speccy.peripherals.Emulator;
import dev.plugdesk.app.Plugins;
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
