package com.fpetrola.oozx.speccy.desktop;

import model.harness.PackedText;
import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.machine.Spectrum;
import com.fpetrola.oozx.speccy.peripherals.Emulator;
import com.fpetrola.oozx.speccy.peripherals.EmulatorCore;
import dev.plugdesk.desk.Offered;
import org.junit.jupiter.api.Test;

import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/**
 * The desk is a panel the base puts in a window, not the window: so it is built where there is no screen, and what it
 * offers can be asked of the real one rather than of a copy.
 */
class TheDeskIsMadeWithoutAWindowTest {

  @Test
  void theRealDeskIsBuiltAndOffersItsMenus() throws Exception {
    AtomicReference<ZXSpectrumDesktopApp> made = new AtomicReference<>();
    SwingUtilities.invokeAndWait(() -> made.set(new ZXSpectrumDesktopApp(session -> null, (game, model, like) -> null)));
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
      built.set(new ZXSpectrumDesktopApp(session -> null, (game, model, like) -> null));
      bare.set(new ZXSpectrumDesktopApp(session -> null, (game, model, like) -> {
        asked.add(model);
        return null;
      }) {
        @Override
        public Emulator emulator() {
          return Emulator.NONE;
        }
      });
    });

    assertTrue(!modelsOffered(built.get()).isEmpty() && !built.get().machines().isEmpty(), "with one there are machines");
    assertEquals(List.of(), modelsOffered(bare.get()));
    assertEquals(List.of(), bare.get().machines());
    assertTrue(!items(bare.get().menus().getMenu(1)).contains("New Machine"));
    assertEquals(List.of(), asked);
    Offered offered = new Offered(List.of(Spectrum.class), null, offer -> {});
    assertEquals(List.of(), bare.get().emulator().newMachines(offered, asked::add));
    built.get().emulator().newMachines(offered, asked::add).getFirst().run();
    assertEquals(List.of(built.get().machines().getFirst()), asked);
    EmulatorCore defaults = bare.get().emulator().defaults(bare.get().configuration());
    assertEquals(List.of(), defaults.getMachineModels());
    assertEquals(List.of(), defaults.getProcessors());
    assertEquals(List.of(), defaults.getRomSets());
    assertEquals(List.of(), defaults.deviceSettings());
  }

  private static List<String> modelsOffered(ZXSpectrumDesktopApp desk) {
    return desk.workbench.offered().stream().filter(one -> one.kind() != null && Spectrum.class.isAssignableFrom(one.kind()))
        .map(dev.plugdesk.desk.Action::path).toList();
  }

  /** Swing maximises again, once shown, a window that was before, and takes the size it finds then for its own. */
  @Test
  void whatWasOpenComesBackOnceTheDeskIsOnTheScreen() throws Exception {
    assumeFalse(GraphicsEnvironment.isHeadless(), "a window needs a screen");
    Method opening = OOSpectrumLauncher.class.getDeclaredMethod("inItsWindow", ZXSpectrumDesktopApp.class, String[].class);
    opening.setAccessible(true);
    List<Boolean> onTheScreen = new ArrayList<>();
    SwingUtilities.invokeAndWait(() -> {
      ZXSpectrumDesktopApp desk = new ZXSpectrumDesktopApp(session -> null, (game, model, like) -> null) {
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
    Method opening = OOSpectrumLauncher.class.getDeclaredMethod("createSpeccy2", String.class);
    opening.setAccessible(true);
    Speccy made = spy(Speccy.create());
    try (var machines = mockStatic(Speccy.class, CALLS_REAL_METHODS)) {
      machines.when(Speccy::create).thenReturn(made);
      assertThrows(InvocationTargetException.class,
          () -> opening.invoke(new OOSpectrumLauncher(), "nobody:" + PackedText.of(new byte[2])));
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
