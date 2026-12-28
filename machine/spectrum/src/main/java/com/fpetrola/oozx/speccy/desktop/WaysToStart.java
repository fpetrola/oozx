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

import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.plugins.BesideTheGame;
import com.fpetrola.oozx.speccy.devices.DraggedGame;
import com.fpetrola.oozx.speccy.media.Download;
import dev.plugdesk.app.Plugins;

import javax.swing.JPopupMenu;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** One zone for each way of starting the offered game there is, and a strip for the rest of its files. */
class WaysToStart implements DraggedGame.Starts, DropZones {
  private static final Way SNAPSHOT = new Way("Snapshot", true, false, true), CASSETTE = new Way("Cassette", true, true, false),
      REPLAY = new Way("Replay", false, true, true), OPEN = new Way("Open", false, false, false);
  private static final int GAP = 6, STRIP = 28, FOOT = 22;

  private record Way(String name, boolean startsAMachine, boolean opensAWindow, boolean mayBeColoured) {
    private boolean answers(File named, WhatIsPluggedIn has) {
      return has.whoStartsOn(named).isPresent() == startsAMachine && has.opening(named).isPresent() == opensAWindow;
    }

    private boolean colours(TheGame file) {
      return mayBeColoured && Download.of(file.origin()).onThisDisk().isPresent()
          && Plugins.found(BesideTheGame.class).stream().anyMatch(kind -> kind.isBeside(file));
    }
  }

  private record Start(Way way, TheGame file, Set<Mark> marks) {
    private void open(Into into) {
      into.inPlace(file);
    }
  }

  private final WhatIsPluggedIn has;
  private String staying;
  private final List<Start> zones = new ArrayList<>(), rest = new ArrayList<>();
  private String title;

  WaysToStart(WhatIsPluggedIn has, Collection<String> staying) {
    this.has = has;
    this.staying = staying.isEmpty() ? "" : "Stay connected: " + String.join(", ", staying);
  }

  @Override
  public void offered(String title, List<TheGame> files, List<TheGame> recordings) {
    this.title = title;
    List<Start> all = Stream.concat(files.stream().map(file -> found(wayOf(file), file)),
        recordings.stream().map(file -> found(REPLAY, file))).toList();
    for (Way way : List.of(SNAPSHOT, CASSETTE, REPLAY))
      all.stream().filter(start -> start.way() == way).findFirst().ifPresent(zones::add);
    if (zones.isEmpty()) all.stream().limit(1).forEach(zones::add);
    rest.addAll(all.stream().filter(start -> !zones.contains(start)).toList());
    // A recording brings its own machine, which not every board here follows: nothing is promised then.
    if (zones.stream().anyMatch(start -> start.way() == REPLAY)) staying = "";
    zones.replaceAll(start -> marked(start, all.getFirst().file()));
  }

  private Start marked(Start start, TheGame first) {
    Set<Mark> marks = EnumSet.noneOf(Mark.class);
    if (start.file() == first) marks.add(Mark.PREFERRED);
    if (start.way().colours(start.file())) marks.add(Mark.COLOURED);
    return new Start(start.way(), start.file(), marks);
  }

  private Start found(Way way, TheGame file) {
    return new Start(way, file, Set.of());
  }

  private Way wayOf(TheGame file) {
    File named = new File(Download.of(file.origin()).nameInside());
    return Stream.of(SNAPSHOT, CASSETTE, REPLAY).filter(way -> way.answers(named, has)).findFirst().orElse(OPEN);
  }

  @Override
  public void chart(Dimension size, Chart on) {
    zones.forEach(start -> on.zone(boundsOf(start, size), start.way().name(), start.file(), start.marks()));
    if (!rest.isEmpty()) on.strip(strip(size));
    if (!staying.isEmpty()) on.foot(foot(size), staying);
  }

  private Rectangle boundsOf(Start zone, Dimension size) {
    int strip = strip(size).height, foot = foot(size).height;
    int gap = zones.size() + strip + foot > 1 ? GAP : 0;
    int each = (size.height - strip - foot - gap) / zones.size();
    return new Rectangle(gap, gap + zones.indexOf(zone) * each, size.width - 2 * gap, each - gap);
  }

  private Rectangle strip(Dimension size) {
    return rest.isEmpty() ? new Rectangle() : new Rectangle(GAP, size.height - foot(size).height - STRIP, size.width - 2 * GAP, STRIP - GAP);
  }

  private Rectangle foot(Dimension size) {
    return staying.isEmpty() ? new Rectangle() : new Rectangle(0, size.height - FOOT, size.width, FOOT);
  }

  @Override
  public boolean dropped(Point at, Dimension size, Into into) {
    Optional<Start> zone = zones.stream().filter(start -> boundsOf(start, size).contains(at)).findFirst();
    zone.ifPresent(start -> start.open(into));
    boolean asked = strip(size).contains(at);
    if (asked) into.ask(others(into), at);
    return asked || zone.isPresent();
  }

  private JPopupMenu others(Into into) {
    JPopupMenu menu = new JPopupMenu(title);
    List<String> names = Shelf.create().namesTellingApart(rest.stream().map(other -> other.file().origin()).toList());
    for (int i = 0; i < rest.size(); i++) {
      Start other = rest.get(i);
      menu.add(names.get(i)).addActionListener(chosen -> other.open(into));
    }
    return menu;
  }
}
