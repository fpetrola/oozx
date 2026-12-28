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

import com.fpetrola.oozx.EmulatorListener;
import com.fpetrola.oozx.speccy.devices.EmulatorWindow;
import com.fpetrola.oozx.speccy.peripherals.MachineCore;
import dev.plugdesk.app.TellsThePerson;
import dev.plugdesk.desk.Widgets;

import javax.swing.*;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Under a machine's picture: its model, what the tools show of it, and the last things the emulator had to say. */
class StatusBar extends JPanel implements TellsThePerson.Listening {
  private final List<String> lately = new ArrayList<>();
  private final JLabel said = new JLabel();
  private final Timer clears = new Timer(12000, gone -> said.setText(""));

  /** The core is asked for each time: closed, the combo survives in Swing's caches and must not hold the machine. */
  <W extends JInternalFrame & EmulatorWindow> StatusBar(W window, Supplier<MachineCore> core) {
    super(new FlowLayout(FlowLayout.LEFT, 4, 2));
    add(models(core));
    WhatIsPluggedIn.theOne().status(window, this::add);
    said.setForeground(new Color(0x80, 0x60, 0x00));
    add(said);
    clears.setRepeats(false);
    TellsThePerson.listens(this);
    window.addInternalFrameListener(new InternalFrameAdapter() {
      @Override
      public void internalFrameClosed(InternalFrameEvent e) {
        TellsThePerson.stops(StatusBar.this);
        removeAll();
        window.removeInternalFrameListener(this);
      }
    });
  }

  /** Asked for, not written out again: a hand-written list had no +2A, no +3e and no NTSC. */
  private JComboBox<String> models(Supplier<MachineCore> core) {
    JComboBox<String> model = new JComboBox<>(core.get().getMachineModels().toArray(new String[0]));
    model.setSelectedItem(core.get().getCurrentModel());
    Widgets.whenChosen(model, () -> core.get() == null ? null : core.get().getCurrentModel(),
        chosen -> { if (core.get() != null) core.get().setMachineModel(chosen); });
    core.get().addEmulatorListener(new EmulatorListener() {
      @Override
      public void onModelChanged(String changed) {
        model.setSelectedItem(changed);
      }
    });
    return model;
  }

  @Override
  public void about(String what) {
    SwingUtilities.invokeLater(() -> {
      System.out.println("oozx: " + what);
      if (lately.size() == 8) lately.remove(0);
      lately.add(what);
      said.setText(what.length() > 70 ? what.substring(0, 68) + "..." : what);
      said.setToolTipText("<html>" + String.join("<br>", lately) + "</html>");
      clears.restart();
    });
  }
}
