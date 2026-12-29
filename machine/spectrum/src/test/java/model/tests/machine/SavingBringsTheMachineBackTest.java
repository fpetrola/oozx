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

package model.tests.machine;

import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.machine.SpectrumMachine;
import com.fpetrola.oozx.speccy.modules.machine.MachineChangeListener;
import com.fpetrola.oozx.speccy.modules.snapshot.Snapshots;
import com.fpetrola.oozx.speccy.modules.z80.SpectrumZ80Clock;
import com.fpetrola.oozx.speccy.modules.sound.SoundCard;
import com.fpetrola.oozx.speccy.modules.sound.SilentSoundDevice;
import com.fpetrola.z80.bytecode.RegistersBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Writing the machine down, which until now printed a line and did nothing.
 * <p>
 * Getting a machine into an interesting state can be most of an afternoon - a program loaded
 * from tape, set up, and left on the screen worth working with - and without this the only way
 * back to it was to do all of that again.
 */
class SavingBringsTheMachineBackTest {
  public static class TwoBytes extends model.harness.TwoBytes {
  }


  private static Speccy machine() {
    Speccy speccy = Speccy.create(new SpectrumZ80Clock(),
        binder -> binder.bind(SoundCard.class).to(SilentSoundDevice.class));
    speccy.init();
    speccy.picture.active = false;
    // Saving a machine to a file is asked of it the way a window asks, so the test needs the same
    // adapter a window would have; building one is what an application does at startup.
    speccy.control = new com.fpetrola.oozx.speccy.peripherals.SpeccyEmulatorCore(speccy);
    return speccy;
  }

  @Test
  void what_was_written_can_be_read_back_into_a_machine(@TempDir Path where) {
    Speccy saved = machine();
    new RegistersBase(saved.cpu.getOoz80().getState()).setRegA(0x5A);
    Path file = where.resolve("state.two");
    saved.control.saveState(file.toString());

    Speccy reopened = machine();
    Snapshots.of(reopened).load(file.toString());

    assertEquals(0x5A, new RegistersBase(reopened.cpu.getOoz80().getState()).getRegA(),
        "the machine that came back is not the machine that was written");
  }

  @Test
  void whoKeepsAMachineIsToldBeforeItIsResetOrItsModelChosen() {
    Speccy speccy = machine();
    List<String> told = new ArrayList<>();
    speccy.machine.addMachineChangeListener(new MachineChangeListener() {
      public void aboutToChange() {
        told.add(speccy.machine.current.getName() + " " + speccy.cpu.getOoz80().getState().getPc().read());
      }

      public void machineChanged(SpectrumMachine newMachine) {
      }
    });
    String before = speccy.machine.current.getName();

    speccy.cpu.getOoz80().getState().getPc().write(0x8123);
    speccy.machine.reset(true);
    assertEquals(before + " " + 0x8123, told.get(0));

    told.clear();
    speccy.cpu.getOoz80().getState().getPc().write(0x8124);
    speccy.machine.select(speccy.machine.current);
    assertEquals(before + " " + 0x8124, told.get(0));
  }
}
