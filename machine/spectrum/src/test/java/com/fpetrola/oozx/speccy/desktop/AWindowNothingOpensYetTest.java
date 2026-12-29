package com.fpetrola.oozx.speccy.desktop;

import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration.WindowState;
import com.fpetrola.oozx.speccy.devices.EmulatorWindow;
import com.fpetrola.oozx.speccy.devices.MachineSession;
import com.fpetrola.oozx.speccy.devices.Session;
import com.fpetrola.oozx.speccy.peripherals.MachineCore;
import com.fpetrola.oozx.speccy.peripherals.MockEmulatorCore;
import dev.plugdesk.app.Configuration;
import dev.plugdesk.app.Plugins;
import dev.plugdesk.app.TellsThePerson;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.swing.JDialog;
import javax.swing.JInternalFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Rectangle;
import java.awt.SecondaryLoop;
import java.awt.Toolkit;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

/** What did not come back this time, for want of a plugin or a ROM or because the desk was stopped first, is not lost. */
class AWindowNothingOpensYetTest {

  private boolean here;
  /** What the desk does when a plugin that is going away is held. */
  private Function<Set<String>, Runnable> held;
  private Runnable meanwhile = () -> { };
  private final ZXSpectrumDesktopApp desk = onItsThread();

  /** What a desk tells the person stops them with a dialog, and here nobody answers. */
  private static final Timer ANSWERS = new Timer(50, tick -> Stream.of(Window.getWindows())
      .filter(window -> window instanceof JDialog && window.isShowing()).forEach(Window::dispose));

  @BeforeAll
  static void somebodyAnswers() {
    ANSWERS.start();
  }

  @AfterAll
  static void nobodyDoes() {
    ANSWERS.stop();
  }

  @Test
  void itIsKeptAsItWasUntilSomethingOpensIt() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      desk.comeBack();
      desk.keepTheSession();
      assertEquals(List.of("Notes"), kept());
      assertEquals(400, desk.configuration().getOpenWindows().getFirst().getWidth());
    });
  }

  @Test
  void itComesBackWhereItWasWhenWhatOpensItArrives() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      desk.comeBack();
      here = true;
      desk.somethingWasPluggedIn();
      desk.somethingWasPluggedIn();

      assertEquals(List.of(new Rectangle(50, 60, 400, 300)), desk.backToFront().stream().map(JInternalFrame::getBounds).toList());
      desk.keepTheSession();
      assertEquals(List.of("Notes"), kept());
      desk.backToFront().getFirst().dispose();
      desk.keepTheSession();
      assertEquals(List.of(), kept(), "closed by hand, it stays closed");
    });
  }

  /** A window coming back may ask something, and while it waits for the answer the desk can be stopped. */
  @Test
  void stoppedWhileItComesBackTheSessionIsLeftAsItWas() throws Exception {
    Path machine = machineKept("0.none");
    SwingUtilities.invokeAndWait(() -> {
      here = true;
      meanwhile = desk::keepTheSession;
      List<WindowState> before = desk.configuration().getOpenWindows();
      desk.comeBack();
      assertSame(before, desk.configuration().getOpenWindows());
      assertTrue(Files.exists(machine));
    });
  }

  @Test
  void aMachineThatCouldNotComeBackKeepsItsFileAndAnotherOneDoesNotTakeItsPlace() throws Exception {
    Path machine = machineKept("0.toy");
    SwingUtilities.invokeAndWait(() -> {
      desk.comeBack();
      desk.keepTheSession();
      assertTrue(Files.exists(machine), "nothing plugged in keeps machines");
      assertEquals(List.of(machine.toString()), machinesKept());
    });
    withTheToy(() -> {
      machines(desk).createNewEmulator(new StandIn());
      JInternalFrame another = desk.backToFront().getLast();
      assertSame(another, ((EmulatorWindow) another).frame().orElseThrow(), "what is put back where it was");
      List<WindowState> kept = desk.keep(toy, desk.backToFront(), machine.getParent().toFile());
      assertEquals(List.of(machine.resolveSibling("1.toy").toString()), kept.stream().map(WindowState::getFilePath).toList());
      assertEquals("the one before", read(machine));
      assertEquals("another", read(machine.resolveSibling("1.toy")));
    });
  }

  @Test
  void whatFailedOnTheWayBackIsNotLeftHalfWayAndWhatIsGoneIsNotWaitedFor() throws Exception {
    Path machine = machineKept("0.toy");
    WindowState broken = desk.configuration().getOpenWindows().getLast();
    WindowState gone = new WindowState("EMULATOR", 0, 0, 0, 0);
    gone.setFilePath(machine.resolveSibling("7.toy").toString());
    withTheToy(() -> {
      assertEquals(List.of(broken), desk.bringBack(toy, List.of(broken, gone, new WindowState("EMULATOR", 0, 0, 0, 0))));
      assertEquals(List.of(), desk.backToFront());
    });
  }

  @Test
  void thePersonIsToldOfAMachineThatDidNotComeBack() throws Exception {
    machineKept("0.toy");
    WindowState broken = desk.configuration().getOpenWindows().getLast();
    List<String> said = new ArrayList<>();
    TellsThePerson.Listening listening = said::add;
    withTheToy(() -> {
      TellsThePerson.thatMayHaveChanged();
      TellsThePerson.listens(listening);
      desk.bringBack(toy, List.of(broken, broken));
      TellsThePerson.stops(listening);
    });
    assertEquals(1, said.stream().filter(what -> what.contains("cannot read the one before")).count(), said.toString());
  }

  /** The files the session had are what the configuration written before names, until another one is. */
  @Test
  void whatTheSessionHadGoesOnceANewOneIsWrittenAndNotBefore() throws Exception {
    Path machine = machineKept("0.toy"), mine = Files.writeString(machine.resolveSibling("mine.toy"), "a stranger's");
    Path file = Configuration.home().toPath().resolve("config.json"), aside = file.resolveSibling("config.aside");
    reads = true;
    withTheToy(desk::comeBack);
    if (Files.exists(file)) Files.move(file, aside, StandardCopyOption.REPLACE_EXISTING);
    Files.createDirectories(file.resolve("in the way"));
    try {
      withTheToy(() -> assertThrows(UncheckedIOException.class, desk::keepTheSession));
      assertTrue(Files.exists(machine));
    } finally {
      Files.delete(file.resolve("in the way"));
      Files.delete(file);
      if (Files.exists(aside)) Files.move(aside, file);
    }
    withTheToy(desk::keepTheSession);
    assertFalse(Files.exists(machine));
    assertEquals(1, machinesKept().size());
    assertTrue(Files.exists(Path.of(machinesKept().getFirst())));
    assertTrue(Files.exists(mine));
  }

  /** Closed before anything came back, as when putting it on the screen fails. */
  @Test
  void aSessionThatNeverCameBackIsLeftAsItWas() throws Exception {
    Path machine = machineKept("0.toy");
    List<WindowState> before = desk.configuration().getOpenWindows();
    withTheToy(desk::keepTheSession);
    assertSame(before, desk.configuration().getOpenWindows());
    assertTrue(Files.exists(machine));
  }

  @Test
  void whatBreaksComingBackIsToldAndKeptAndTheRestGoesOn() throws Exception {
    machineKept("0.toy");
    reads = true;
    List<String> said = new ArrayList<>();
    TellsThePerson.Listening listening = said::add;
    TellsThePerson.listens(listening);
    meanwhile = () -> {
      throw new StackOverflowError("too deep");
    };
    withTheToy(desk::comeBack);
    TellsThePerson.stops(listening);
    assertTrue(said.stream().anyMatch(what -> what.contains("too deep")), said.toString());
    withTheToy(desk::keepTheSession);
    assertEquals(2, desk.configuration().getOpenWindows().size());
    assertEquals("Notes", desk.configuration().getOpenWindows().getFirst().getInside().get("kind"));
    assertEquals("another", read(Path.of(machinesKept().getFirst())));
  }

  @Test
  void aHomeThatMovedKeepsItsMachines() throws Exception {
    Path machine = machineKept("0.toy");
    desk.configuration().getOpenWindows().getLast().setFilePath("/another/home/.oozx/session/0.toy");
    withTheToy(() -> {
      desk.comeBack();
      desk.keepTheSession();
      assertEquals("the one before", read(machine));
      reads = true;
      desk.somethingWasPluggedIn();
      assertEquals(1, desk.backToFront().size());
    });
  }

  @Test
  void aMachineThatCannotBeWrittenIsKeptAsItWasBefore() throws Exception {
    Path machine = machineKept("0.toy");
    reads = true;
    withTheToy(() -> {
      desk.comeBack();
      writes = false;
      desk.keepTheSession();
    });
    assertEquals("the one before", read(machine));
    assertEquals(List.of(machine.toString()), machinesKept());
  }

  /** Stopped while a plugin is taken out, the next start finds them all where the configuration says. */
  @Test
  void theMachinesPutAwayForAPluginAreInTheSessionUntilTheyAreBack() throws Exception {
    Path machine = machineKept("0.toy");
    reads = true;
    withTheToy(() -> {
      desk.comeBack();
      SwingUtilities.invokeLater(desk::somethingWasPluggedIn);
      SwingUtilities.invokeLater(desk::keepTheSession);
      Runnable back = held.apply(Set.of());
      assertEquals(List.of(), desk.backToFront());
      String written = read(Configuration.home().toPath().resolve("config.json"));
      Path away = Path.of(machinesKept().getFirst());
      assertEquals(machine.getParent(), away.getParent());
      assertEquals("another", read(away));
      assertTrue(written.contains(away.getFileName().toString()), written);
      desk.keepTheSession();
      assertEquals("another", read(Path.of(machinesKept().getFirst())));
      back.run();
      assertEquals(1, desk.backToFront().size());
      desk.keepTheSession();
      assertEquals(1, machinesKept().size());
    });
  }

  /** Each thing a desk asks of its session, and what it finds after it. */
  @Test
  void aSessionIsWhatTheDeskLeavesAndFindsAgain() throws Exception {
    machineKept("0.toy");
    withTheToy(() -> {
      DeskSession session = new KeptSession(desk);
      session.comeBack();
      assertEquals(List.of(), desk.backToFront(), "neither opens yet");
      here = reads = true;
      session.again();
      assertEquals(2, desk.backToFront().size());
      session.write();
      assertEquals(1, machinesKept().size());
      Runnable back = session.putMachinesAway();
      assertEquals(1, desk.backToFront().size());
      back.run();
      assertEquals(2, desk.backToFront().size());
    });
  }

  @Test
  void forgettingItDeletesThatMachineAndNothingElse() throws Exception {
    Path machine = machineKept("0.toy"), other = alsoKept("1.toy", "another one");
    answering(notice -> notice.contains("the one before") ? 1 : 0, () -> {
      desk.comeBack();
      dealWithWhatIsPending();
    });
    assertFalse(Files.exists(machine));
    assertTrue(Files.exists(other));
    assertEquals(List.of(other.toString()), machinesKept());
    assertEquals(2, desk.configuration().getOpenWindows().size());
  }

  @Test
  void twoMachinesDamagedAlikeAreAskedAboutOnce() throws Exception {
    Path machine = machineKept("0.toy"), other = alsoKept("1.toy", "the one before");
    List<String> asked = new ArrayList<>();
    answering(notice -> asked.add(notice) ? 1 : 0, () -> {
      desk.comeBack();
      dealWithWhatIsPending();
    });
    assertEquals(1, asked.size(), asked.toString());
    assertFalse(Files.exists(machine));
    assertFalse(Files.exists(other));
    assertEquals(List.of(), machinesKept());
  }

  /** Restoring says once that it did not come back, and nothing about a machine that never came up. */
  @Test
  void aMachineNothingOpensIsRefusedWithoutADialog() throws Exception {
    Path file = Files.createTempFile("kept", ".nothing");
    var starting = new Starting(speccy -> null);
    assertThrows(IllegalStateException.class, () -> starting.of(Shelf.create().of(file.toString()), null, made -> { }));
  }

  @Test
  void anythingElseLeavesItKeptAndItIsTriedAgain() throws Exception {
    for (int answer : new int[]{0, JOptionPane.CLOSED_OPTION}) {
      Path machine = machineKept("0.toy");
      reads = false;
      answering(notice -> answer, () -> {
        desk.comeBack();
        dealWithWhatIsPending();
        desk.keepTheSession();
        assertEquals(List.of(machine.toString()), machinesKept());
        reads = true;
        desk.somethingWasPluggedIn();
        assertEquals(1, desk.backToFront().size());
        desk.backToFront().getFirst().dispose();
      });
    }
  }

  @Test
  void forgottenWhileTheRestIsStillComingBackTheRestIsKept() throws Exception {
    Path machine = machineKept("0.toy");
    desk.configuration().setOpenWindows(desk.configuration().getOpenWindows().reversed());
    meanwhile = AWindowNothingOpensYetTest::dealWithWhatIsPending;
    answering(notice -> 1, () -> {
      desk.comeBack();
      assertFalse(Files.exists(machine), "without waiting for the session to be written");
      desk.keepTheSession();
    });
    assertEquals(List.of("Notes"), kept());
  }

  @Test
  void aMachineIsAskedAboutOnce() throws Exception {
    machineKept("0.toy");
    WindowState machine = desk.configuration().getOpenWindows().getFirst();
    List<String> asked = new ArrayList<>();
    answering(notice -> {
      asked.add(notice);
      return 0;
    }, () -> {
      desk.sayItDidNotComeBack(machine, "damaged");
      desk.sayItDidNotComeBack(machine, "damaged");
      dealWithWhatIsPending();
    });
    assertEquals(List.of("damaged"), asked);
  }

  private void answering(ToIntFunction<String> answer, Runnable doing) throws Exception {
    withTheToy(() -> {
      try (var person = mockStatic(JOptionPane.class)) {
        person.when(() -> JOptionPane.showOptionDialog(any(), any(), any(), anyInt(), anyInt(), any(), any(), any()))
            .thenAnswer(asked -> answer.applyAsInt(asked.getArgument(1)));
        doing.run();
      }
    });
  }

  private static void dealWithWhatIsPending() {
    SecondaryLoop pending = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
    SwingUtilities.invokeLater(pending::exit);
    pending.enter();
  }

  private Path alsoKept(String name, String content) throws Exception {
    Path file = Files.writeString(Configuration.home().toPath().resolve("session").resolve(name), content);
    WindowState machine = new WindowState("EMULATOR", 20, 20, 200, 200);
    machine.setFilePath(file.toString());
    desk.configuration().setOpenWindows(Stream.concat(desk.configuration().getOpenWindows().stream(), Stream.of(machine)).toList());
    return file;
  }

  private boolean reads, writes = true;

  private void withTheToy(Runnable doing) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      try (var plugins = mockStatic(Plugins.class, CALLS_REAL_METHODS)) {
        plugins.when(() -> Plugins.found(Session.class)).thenReturn(List.of(toy));
        plugins.when(() -> Plugins.found(MachineSession.class)).thenReturn(List.of(toy));
        doing.run();
      }
    });
  }

  private final MachineSession toy = new MachineSession() {
    public String extension() {
      return "toy";
    }

    public byte[] write(EmulatorWindow window) {
      if (!writes) throw new IllegalStateException("cannot write");
      return "another".getBytes();
    }

    public void bringBack(byte[] file, EmulatorWindow window) {
      if (!reads) throw new IllegalStateException("cannot read " + new String(file));
    }
  };

  private Path machineKept(String name) throws Exception {
    Path folder = Files.createDirectories(Configuration.home().toPath().resolve("session"));
    for (File before : folder.toFile().listFiles()) before.delete();
    Path file = Files.writeString(folder.resolve(name), "the one before");
    WindowState machine = new WindowState("EMULATOR", 10, 10, 200, 200);
    machine.setFilePath(file.toString());
    desk.configuration().setOpenWindows(List.of(desk.configuration().getOpenWindows().getFirst(), machine));
    return file;
  }

  private static String read(Path file) {
    try {
      return Files.readString(file);
    } catch (IOException cannot) {
      throw new UncheckedIOException(cannot);
    }
  }

  private List<String> machinesKept() {
    return desk.configuration().getOpenWindows().stream().map(WindowState::getFilePath).filter(Objects::nonNull).toList();
  }

  private List<String> kept() {
    return desk.configuration().getOpenWindows().stream().map(state -> state.getInside().get("kind")).toList();
  }

  private ZXSpectrumDesktopApp onItsThread() {
    ZXSpectrumDesktopApp[] made = new ZXSpectrumDesktopApp[1];
    try {
      SwingUtilities.invokeAndWait(() -> {
        try (var plugins = mockStatic(Plugins.class, CALLS_REAL_METHODS)) {
          plugins.when(() -> Plugins.whenHeld(any())).thenAnswer(asked -> {
            held = asked.getArgument(0);
            return null;
          });
          made[0] = theDesk();
        }
      });
    } catch (Exception cannot) {
      throw new AssertionError(cannot);
    }
    WindowState notes = new WindowState("WINDOW", 50, 60, 400, 300);
    notes.setInside(Map.of("kind", "Notes"));
    made[0].configuration().setOpenWindows(List.of(notes));
    return made[0];
  }

  private ZXSpectrumDesktopApp theDesk() {
    return new ZXSpectrumDesktopApp(madeBy((game, machine, like) -> {
      if (game != null) like.accept(null);
      return new StandIn();
    })) {
      @Override
      public java.util.Optional<JInternalFrame> window(String name) {
        meanwhile.run();
        if (!here) return java.util.Optional.empty();
        JInternalFrame notes = new JInternalFrame(name);
        notes.setVisible(true);
        return java.util.Optional.of(notes);
      }

      @Override
      public String nameOf(javax.swing.JComponent window) {
        return window instanceof JInternalFrame frame ? frame.getTitle() : null;
      }
    };
  }

  static MachinesOnTheDesk machines(ZXSpectrumDesktopApp desk) {
    return (MachinesOnTheDesk) desk.emulator();
  }

  /** The real desk with machines made as told. */
  static ZXSpectrumDesktopApp deskWith(MachinesOnTheDesk.MachineMaker building) {
    return new ZXSpectrumDesktopApp(madeBy(building));
  }

  static MachinesOnTheDesk madeBy(MachinesOnTheDesk.MachineMaker building) {
    return new MachinesOnTheDesk() {
      @Override
      public MachinesOnTheDesk.MachineMaker building() {
        return building;
      }
    };
  }

  static class StandIn extends MockEmulatorCore implements MachineCore {
    private final com.fpetrola.oozx.Speccy speccy = com.fpetrola.oozx.Speccy.create();

    StandIn() {
      super(new JPanel());
    }

    @Override
    public com.fpetrola.oozx.Speccy machine() {
      return speccy;
    }
  }
}
