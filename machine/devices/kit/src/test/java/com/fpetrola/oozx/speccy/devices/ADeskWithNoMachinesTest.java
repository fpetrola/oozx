package com.fpetrola.oozx.speccy.devices;

import com.fpetrola.oozx.speccy.config.OOZxConfiguration.WindowState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JInternalFrame;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

      public byte[] write(EmulatorWindow window) {
        throw new AssertionError("there is no machine to write");
      }

      public void bringBack(byte[] file, EmulatorWindow window) {
        throw new AssertionError("there is no machine to read into");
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
    assertEquals(Optional.empty(), desk.machineBack(session, file));
    assertEquals(Optional.empty(), desk.writtenMachine(session, browser, file));
    assertEquals(Optional.empty(), desk.window("Game Browser"));
    assertEquals(List.of(machine), desk.bringBack(session, List.of(machine, games)));
    assertEquals(List.of(browser), placed);
    assertEquals(List.of(machine), said);
  }
}
