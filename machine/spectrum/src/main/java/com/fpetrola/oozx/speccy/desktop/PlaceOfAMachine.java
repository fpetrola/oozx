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

import java.util.List;
import java.util.ArrayList;
import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.devices.MachineFrame;
import com.fpetrola.oozx.speccy.peripherals.MachineCore;
import com.fpetrola.oozx.speccy.windows.AttachedFrame.Dock;

import javax.swing.JInternalFrame;
import java.awt.Dimension;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** The place of a machine on the desk: how it sat and ran, what is clipped onto it, and closing it once another is there. */
class PlaceOfAMachine implements Place {
  private final Opening.Host machines;
  private final EmulatorInternalFrame old;
  private final Optional<MachineCore> running;
  private boolean givenUp;
  private Waiting card;
  private final Collection<String> accepted = new ArrayList<>();

  PlaceOfAMachine(Opening.Host machines, EmulatorInternalFrame old) {
    this.machines = machines;
    this.old = old;
    this.running = old.core();
  }

  private record Clipped(Dock dock, boolean compact, int expandedHeight, Dimension size) {
    private void dress(MachineFrame window, JInternalFrame onto) {
      window.setCompact(compact, expandedHeight);
      window.setSize(size);
      window.attachTo(onto, dock);
    }
  }

  @Override
  public Opening.Host machines() {
    return machines;
  }

  @Override
  public Waiting waiting() {
    card = new LoadingCard(old.getLayeredPane(), old::pictureArea);
    return card;
  }

  @Override
  public void likeness(Speccy made) {
    running.map(MachineCore::machine).ifPresent(made::becomeLike);
  }

  @Override
  public Collection<String> staying() {
    return moving(running.orElseThrow()).values();
  }

  @Override
  public void giveUp() {
    givenUp = true;
    card.leave();
  }

  /** Also when what is unsaved here, from before or written while the next one was coming, is to be kept. */
  @Override
  public boolean givenUp() {
    if (!givenUp && !old.isClosed()) givenUp = !discarded();
    return givenUp || old.isClosed();
  }

  private boolean discarded() {
    List<String> news = new ArrayList<>(old.machine().unsaved().values());
    news.removeAll(accepted);
    if (!machines.onDesk().discards(old, news)) return false;
    accepted.addAll(news);
    return true;
  }

  /** A window of a kind the new machine brought one of, its deck, sits as the one here did. */
  @Override
  public void taken(Runnable making) {
    if (givenUp()) return;
    Map<String, Clipped> clipped = new HashMap<>();
    machines.equipment().equipmentOn(old).forEach((window, kind) -> {
      clipped.put(kind, new Clipped(window.dockedTo(), window.isCompact(), window.expandedHeight(), window.getSize()));
      machines.equipment().reuseFirst(window);
    });
    machines.made(making).ifPresent(next -> handOver(next, clipped));
  }

  private void handOver(EmulatorInternalFrame next, Map<String, Clipped> clipped) {
    if (old.isClosed()) return;
    machines.equipment().equipmentOn(next).forEach((window, kind) -> Optional.ofNullable(clipped.get(kind)).ifPresent(was -> was.dress(window, next)));
    old.closed(old);
    MachineCore onto = next.core().orElseThrow();
    running.orElseThrow().handOverTo(onto);
    sitAs(next);
    moving(onto).keySet().forEach(window -> window.attachTo(next, window.dockedTo()));
    old.dispose();
  }

  private void sitAs(EmulatorInternalFrame next) {
    next.setBounds(old.getNormalBounds());
    old.getDesktopPane().setPosition(next, old.getDesktopPane().getPosition(old));
    try {
      next.setMaximum(old.isMaximum());
      if (old.isSelected()) next.setSelected(true);
    } catch (java.beans.PropertyVetoException refused) {
      throw new IllegalStateException(refused);
    }
  }

  private Map<MachineFrame, String> moving(MachineCore onto) {
    Map<MachineFrame, String> moving = machines.equipment().equipmentOn(old);
    moving.keySet().removeIf(window -> window.player().filter(opened -> !opened.empty()).isPresent() || window.resetsOnPlugging(onto));
    return moving;
  }
}
