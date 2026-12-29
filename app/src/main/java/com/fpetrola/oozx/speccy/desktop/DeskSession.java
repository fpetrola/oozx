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

import com.fpetrola.oozx.speccy.config.OOZxConfiguration.WindowState;

import javax.swing.JInternalFrame;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** What a desk does with the windows it has from one start to the next. None is lost on the way: each is open, or kept. */
interface DeskSession {

  /** The windows of the last start, on the desk again. */
  void comeBack();

  /** The ones that could not come back, tried once more, as when something was plugged in. */
  void again();

  /** Says that machine did not come back, once, offering to forget it. */
  void offerToForget(String notice, WindowState machine);

  /** Every window there is, for the next start; unless they are still coming back, when what was written stays. */
  void write();

  /** Writes every window, lets that close what it will, and keeps what it closed to come back. */
  void putAway(Consumer<Map<JInternalFrame, List<WindowState>>> closing);

  /** Every machine that can be written, written and closed, and what brings them back. */
  Runnable putMachinesAway();

  /** Asked once for all machines, of what leaving would lose: whether the desk may be closed. */
  boolean mayLeave();
}
