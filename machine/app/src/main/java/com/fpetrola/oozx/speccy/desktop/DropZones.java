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

import com.fpetrola.oozx.games.TheGame;

import javax.swing.JPopupMenu;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.Set;

/** What lies where over a machine while a card is over it, and what a drop on each place does. */
interface DropZones {
  /** Where the zones send what is dropped on them. */
  interface Into {
    void inPlace(TheGame game);

    void ask(JPopupMenu rest, Point at);
  }

  enum Mark { PREFERRED, COLOURED }

  interface Chart {
    void zone(Rectangle area, String way, TheGame file, Set<Mark> marks);

    /** The place that offers the files with no zone of their own. */
    void strip(Rectangle area);

    void foot(Rectangle area, String staying);
  }

  void chart(Dimension size, Chart on);

  boolean dropped(Point at, Dimension size, Into into);
}
