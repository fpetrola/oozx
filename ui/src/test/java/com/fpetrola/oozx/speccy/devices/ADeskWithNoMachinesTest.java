package com.fpetrola.oozx.speccy.devices;

import com.fpetrola.oozx.speccy.config.OOZxConfiguration.WindowState;
import com.fpetrola.oozx.speccy.peripherals.Emulator;
import com.fpetrola.oozx.speccy.windows.MachineWindow;
import dev.plugdesk.desk.Action;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JInternalFrame;
import javax.swing.KeyStroke;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ADeskWithNoMachinesTest {
  @Test
  void bringsBackTheOtherWindowsAndLeavesTheMachineWaiting(@TempDir File folder) throws Exception {
    JInternalFrame browser = new JInternalFrame();
    List<JInternalFrame> placed = new ArrayList<>();
    List<WindowState> said = new ArrayList<>();
    Desk desk = new Desk() {
      public void place(JInternalFrame window) {
        placed.add(window);
      }

      public void sayItDidNotComeBack(WindowState machine, String notice) {
        said.add(machine);
      }
    };
    Session session = new Session() {
      public String extension() {
        return "toy";
      }

      public Optional<JInternalFrame> bringBack(Map<String, String> kept) {
        return Optional.of(browser);
      }
    };
    File file = Files.write(folder.toPath().resolve("0.toy"), new byte[] {1}).toFile();
    WindowState machine = new WindowState("EMULATOR", 1, 2, 300, 200);
    machine.setFilePath(file.getPath());
    WindowState games = new WindowState("WINDOW", 10, 20, 300, 200);
    games.setInside(Map.of("name", "Game Browser"));

    assertEquals(Optional.empty(), desk.machineFrom(file));
    assertEquals(Optional.empty(), desk.emulator().machineBack(file));
    assertEquals(Optional.empty(), desk.emulator().writtenMachine(browser, file));
    assertEquals(Optional.empty(), desk.window("Game Browser"));
    assertEquals(List.of(machine), desk.bringBack(session, List.of(machine, games)));
    assertEquals(List.of(browser), placed);
    assertEquals(List.of(machine), said);
  }

  @Test
  void withNoEmulatorThereIsNothingToOfferOpenOrLose() throws Exception {
    Emulator none = Desk.NOBODY.emulator();
    none.start();
    none.asksThePerson();
    none.openChosen(null);
    none.openSaved(null);
    none.screenChanged("tv", "");
    none.plugged();
    none.use("");
    none.closing();
    List<String> done = new ArrayList<>();
    none.open(null, () -> done.add("done"));

    assertEquals(List.of("done"), done);
    assertFalse(none.starts(null));
    assertEquals(List.of(), Stream.of(none.offeredKinds(), none.answers(), none.machines(), none.menus(null),
        none.lostOnLeaving(List.of())).flatMap(List::stream).toList());
    assertEquals(List.of(), Stream.of(none.reopen(null), none.machineFrom(null), none.writtenMachine(null, null),
        none.machineBack(null), none.machineBeingUsed(), none.coreOf(null), none.window(""), none.nameOf(null))
        .flatMap(Optional::stream).toList());
  }

  @Test
  void anEntryOfTheMenusDoesWhatItIsGiven() {
    KeyStroke keys = KeyStroke.getKeyStroke("ctrl S");
    List<String> done = new ArrayList<>();
    Action entry = Desk.NOBODY.offering("File/Save", keys, 300, () -> done.add("saved"));
    Action button = Desk.NOBODY.offering("File/New", keys, new ImageIcon(), () -> done.add("made"));
    entry.run();
    button.run();

    assertEquals(List.of("saved", "made"), done);
    assertEquals(List.of(keys), button.keys());
    assertEquals(300, entry.place());
  }

  @Test
  void aDeskKeepsAMachineByAskingItToKeepItself() {
    List<MachineWindow> kept = new ArrayList<>();
    MachineWindow machine = new MachineWindow() {
      public JComponent picture() {
        return null;
      }

      public void keep() {
        kept.add(this);
      }
    };
    Desk.NOBODY.keep(machine);

    assertEquals(List.of(machine), kept);
    assertEquals(Optional.empty(), Desk.NOBODY.gameOn(machine));
    assertEquals(Optional.empty(), machine.frame());
    assertNotNull(machine.keys());
  }
}
