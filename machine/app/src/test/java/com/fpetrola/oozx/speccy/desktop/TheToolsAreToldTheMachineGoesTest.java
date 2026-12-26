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

import com.fpetrola.oozx.speccy.devices.EmulatorWindow;
import com.fpetrola.oozx.speccy.devices.MachineTool;
import com.fpetrola.oozx.speccy.peripherals.MockEmulatorCore;
import org.junit.jupiter.api.Test;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mockStatic;

/** A tool keeping something of a machine is told it goes while there is still something to keep. */
class TheToolsAreToldTheMachineGoesTest {

  private final List<String> happened = new ArrayList<>();

  private final MachineTool tool = new MachineTool() {
    public javax.swing.Icon icon() {
      return null;
    }

    public String tooltip() {
      return "Told";
    }

    public void use(EmulatorWindow window) {
    }

    public void closed(EmulatorWindow window) {
      happened.add("told");
    }
  };

  @Test
  void closingAMachineTellsThemBeforeAnythingOfItIsUndone() throws Exception {
    onTheDesk((desk, machine) -> machine.dispose());

    assertEquals(List.of("told", "clipped window told", "emulation finished"), happened.stream().distinct().toList());
  }

  @Test
  void leavingTheDeskTellsThemAfterTheSessionIsWritten() throws Exception {
    onTheDesk((desk, machine) -> {
      desk.comeBack();
      Object before = desk.configuration().getOpenWindows();
      desk.keepTheSession();
      assertEquals(List.of("told"), happened);
      org.junit.jupiter.api.Assertions.assertNotSame(before, desk.configuration().getOpenWindows());
    });
  }

  private void onTheDesk(java.util.function.BiConsumer<ZXSpectrumDesktopApp, EmulatorInternalFrame> asked) throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      ZXSpectrumDesktopApp desk = new ZXSpectrumDesktopApp(session -> null, (game, machine) -> null);
      EmulatorInternalFrame machine = desk.createNewEmulator(new MockEmulatorCore(new JPanel()) {
        @Override
        public void finishEmulation() {
          happened.add("emulation finished");
        }
      });
      // Added after the desk's, so told before it: as a window clipped onto the machine is, which unplugs its device.
      machine.addInternalFrameListener(new InternalFrameAdapter() {
        @Override
        public void internalFrameClosed(InternalFrameEvent closed) {
          happened.add("clipped window told");
        }
      });
      WhatIsPluggedIn plugged = new WhatIsPluggedIn(Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of(tool));
      try (var theOne = mockStatic(WhatIsPluggedIn.class)) {
        theOne.when(WhatIsPluggedIn::theOne).thenReturn(plugged);
        asked.accept(desk, machine);
      }
    });
  }
}
