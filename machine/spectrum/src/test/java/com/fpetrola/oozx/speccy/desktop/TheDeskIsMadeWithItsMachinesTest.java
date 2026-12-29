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
import java.awt.Window;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import com.fpetrola.oozx.speccy.windows.MachineWindow;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static com.fpetrola.oozx.speccy.desktop.TheDeskIsMadeWithoutAWindowTest.items;
import static com.fpetrola.oozx.speccy.desktop.TheDeskIsMadeWithoutAWindowTest.names;

class TheDeskIsMadeWithItsMachinesTest {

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

  private static List<String> modelsOffered(ZXSpectrumDesktopApp desk, List<String> models) {
    return IntStream.range(0, desk.menus().getMenuCount()).mapToObj(desk.menus()::getMenu)
        .flatMap(menu -> everyItem(menu)).filter(models::contains).toList();
  }

  private static Stream<String> everyItem(JMenu menu) {
    return Stream.of(menu.getMenuComponents()).filter(JMenuItem.class::isInstance).map(JMenuItem.class::cast)
        .flatMap(item -> item instanceof JMenu shelf ? everyItem(shelf) : Stream.of(item.getText()));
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
}
