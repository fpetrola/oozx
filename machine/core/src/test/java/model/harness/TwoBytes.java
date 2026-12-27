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

package model.harness;

import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.modules.snapshot.SnapshotFormat;
import com.fpetrola.oozx.speccy.modules.display.Border;
import com.fpetrola.oozx.speccy.modules.z80.Cpu;
import com.fpetrola.z80.bytecode.RegistersBase;

import java.io.IOException;
import java.io.File;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The border colour and A, in two bytes: a format as small as one can be. The tests that need one extend it: a whole class
 * here would be found by every test that uses this harness, the plugins' too, which have the real ones. The desk's tests call
 * their games .z80.
 */
public abstract class TwoBytes implements SnapshotFormat {
  public boolean reads(File file) {
    return file.getName().matches(".*\\.(two|z80)");
  }

  public boolean writes(File file) {
    return reads(file);
  }

  public void read(byte[] file, Speccy machine, Consumer<String> notes) throws IOException {
    if (file.length != 2) throw new IOException("two bytes, not " + file.length);
    machine.accept(part -> {
      if (part instanceof Border border) border.becomes(file[0]);
      if (part instanceof Cpu cpu) new RegistersBase(cpu.getOoz80().getState()).setRegA(file[1] & 0xff);
    });
    notes.accept("read two bytes");
  }

  public Optional<byte[]> ram(byte[] file) {
    return file.length == 2 ? Optional.of(file) : Optional.empty();
  }

  public byte[] write(Speccy machine, Consumer<String> notes) {
    byte[] file = new byte[2];
    machine.accept(part -> {
      if (part instanceof Border border) file[0] = (byte) border.colour();
      if (part instanceof Cpu cpu) file[1] = (byte) new RegistersBase(cpu.getOoz80().getState()).getRegA();
    });
    return file;
  }
}
