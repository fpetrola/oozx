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
import com.fpetrola.oozx.speccy.devices.Equipment;
import com.fpetrola.oozx.speccy.devices.MachineFrame;
import com.fpetrola.oozx.speccy.machine.StartsAMachineOn;
import com.fpetrola.oozx.speccy.media.Download;
import dev.plugdesk.app.Plugins;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

class ADropOnAMachineTest {
  private static final Dimension BIG = new Dimension(640, 480), SMALL = new Dimension(256, 192);

  @TempDir
  Path disk;

  private final List<String> happened = new ArrayList<>();

  private final DropZones.Into into = new DropZones.Into() {
    public void inPlace(TheGame game) {
      happened.add("in place " + game.origin());
    }

    public void ask(JPopupMenu rest, Point at) {
      happened.add("asked at " + at.x + "," + at.y);
      for (java.awt.Component item : rest.getComponents())
        if (item instanceof JMenuItem choice && choice.isEnabled()) choice.doClick(0);
    }
  };

  private final StartsAMachineOn toys = new StartsAMachineOn() {
    public boolean handles(File file) {
      return file.getName().endsWith(".snap") || file.getName().endsWith(".tape");
    }

    public Going start(com.fpetrola.oozx.Speccy machine, TheGame game) {
      return null;
    }
  };

  private final WhatIsPluggedIn has = new WhatIsPluggedIn(Set.of(taking("Deck", ".tape"), taking("Player", ".rec")),
      Set.of(), Set.of(), Set.of(toys), Set.of(), Set.of());

  @Test
  void theNameInsideAZipIsSaidByTheOneThatOpensZips() {
    assertEquals("Manic.tzx", Download.of("http://here/Manic.tzx.ZIP").nameInside());
    assertEquals("Manic.tzx", Download.of("/there/Manic.tzx").nameInside());
  }

  @Test
  void eachFileGoesToTheZoneThatAnswersForItTheFirstOfEachInTheOrderGiven() {
    DropZones zones = zones(card(List.of("http://here/a.tape.zip", "http://here/b.snap", "http://here/c.tape", "http://here/d.snap"),
        List.of("http://here/played")), List.of());

    assertEquals(List.of("Snapshot http://here/b.snap false", "Cassette http://here/a.tape.zip true", "Replay http://here/played false"),
        chart(zones, BIG).zones.stream().map(zone -> zone.way + " " + zone.file.origin() + " " + zone.marks.contains(DropZones.Mark.PREFERRED)).toList());
    Rectangle strip = chart(zones, BIG).strip;
    zones.dropped(strip.getLocation(), BIG, into);
    assertEquals(List.of("asked at " + strip.x + "," + strip.y, "in place http://here/c.tape", "in place http://here/d.snap"), happened);
  }

  @Test
  void aRecordingAmongTheFilesIsAReplayAndOnlyTheWaysThereAreHaveAZone() {
    DropZones zones = zones(card(List.of("http://here/one.rec"), List.of()), List.of());
    assertEquals(List.of("Replay"), chart(zones, BIG).zones.stream().map(Zone::way).toList());
  }

  @Test
  void whatNoRoleAnswersForIsStillOpened() {
    DropZones zones = zones(card(List.of("http://here/mystery.zip"), List.of()), List.of());
    assertEquals(List.of("Open"), chart(zones, BIG).zones.stream().map(Zone::way).toList());
    assertTrue(zones.dropped(new Point(5, 5), BIG, into));
    assertEquals(List.of("in place http://here/mystery.zip"), happened);
  }

  @Test
  void aSingleZoneTakesEverything() {
    DropZones zones = zones(card(List.of("http://here/b.snap"), List.of()), List.of());
    assertEquals(new Rectangle(BIG), chart(zones, BIG).zones.getFirst().area);
    assertTrue(chart(zones, BIG).strip.isEmpty());
    for (Point at : List.of(new Point(0, 0), new Point(639, 479), new Point(320, 240))) assertTrue(zones.dropped(at, BIG, into));
    assertEquals(3, happened.size());
    assertFalse(zones.dropped(new Point(700, 10), BIG, into));
  }

  @Test
  void zonesAndStripDoNotOverlapAndEachPointBelongsToTheOneThere() {
    DropZones zones = zones(card(List.of("http://here/b.snap", "http://here/c.tape", "http://here/d.snap"),
        List.of("http://here/played")), List.of("Map"));
    for (Dimension size : List.of(BIG, SMALL)) {
      happened.clear();
      List<Rectangle> areas = new ArrayList<>(chart(zones, size).zones.stream().map(Zone::area).toList());
      areas.add(chart(zones, size).strip);
      for (Rectangle one : areas) {
        assertTrue(!one.isEmpty() && new Rectangle(size).contains(one), one.toString());
        assertEquals(1, areas.stream().filter(one::intersects).count(), areas.toString());
      }
      for (Rectangle one : areas) zones.dropped(new Point((int) one.getCenterX(), (int) one.getCenterY()), size, into);
      Rectangle strip = areas.getLast();
      assertEquals(List.of("in place http://here/b.snap", "in place http://here/c.tape", "in place http://here/played",
          "asked at " + (int) strip.getCenterX() + "," + (int) strip.getCenterY(), "in place http://here/d.snap"), happened);
    }
  }

  @Test
  void theStripIsThereOnlyWhenThereAreMoreFilesThanZones() {
    assertTrue(chart(zones(card(List.of("http://here/b.snap", "http://here/c.tape"), List.of()), List.of()), BIG).strip.isEmpty());
    assertFalse(chart(zones(card(List.of("http://here/b.snap", "http://here/d.snap"), List.of()), List.of()), BIG).strip.isEmpty());
  }

  @Test
  void whatStaysConnectedIsSaidAndNothingWhenNothingDoes() {
    DraggedGame card = card(List.of("http://here/b.snap"), List.of());
    assertEquals("Stay connected: Map, Spec256", chart(zones(card, List.of("Map", "Spec256")), BIG).foot);
    assertEquals("", chart(zones(card, List.of()), BIG).foot);
  }

  @Test
  void withAReplayOfferedNothingIsPromisedToStay() {
    DraggedGame card = card(List.of("http://here/b.snap"), List.of("http://here/played"));
    assertEquals("", chart(zones(card, List.of("Multiface")), BIG).foot);
  }

  @Test
  void coloursAreMarkedOnASnapshotOrAReplayOfThisDiskThatHasThemAndAskedOnce() throws IOException {
    List<String> asked = new ArrayList<>();
    BesideTheGame colours = new BesideTheGame() {
      public String what() {
        return "colours";
      }

      public boolean isBeside(TheGame game) {
        asked.add(game.origin());
        return !game.origin().endsWith("plain.rec");
      }
    };
    List<String> files = new ArrayList<>();
    for (String name : List.of("b.snap", "c.tape")) files.add(Files.write(disk.resolve(name), new byte[] {1}).toString());
    try (MockedStatic<Plugins> plugins = mockStatic(Plugins.class, CALLS_REAL_METHODS)) {
      plugins.when(() -> Plugins.found(BesideTheGame.class)).thenReturn(List.of(colours));
      DropZones zones = zones(card(files, List.of(disk.resolve("plain.rec").toString())), List.of());
      DropOverlay painted = new DropOverlay(zones);
      painted.setSize(BIG);
      painted.paint(pen());
      zones.dropped(new Point(5, 5), BIG, into);
      assertEquals(List.of(true, false, false), chart(zones, BIG).zones.stream().map(zone -> zone.marks.contains(DropZones.Mark.COLOURED)).toList());
      assertEquals(List.of(files.getFirst(), disk.resolve("plain.rec").toString()), asked);
      assertFalse(chart(zones(card(List.of("http://here/b.snap"), List.of()), List.of()), BIG).zones.getFirst().marks
          .contains(DropZones.Mark.COLOURED));
    }
  }

  private static Graphics2D pen() {
    return new BufferedImage(BIG.width, BIG.height, BufferedImage.TYPE_INT_ARGB).createGraphics();
  }

  private DropZones zones(DraggedGame card, List<String> staying) {
    WaysToStart ways = new WaysToStart(has, staying);
    card.offer(ways);
    return ways;
  }

  private static DraggedGame card(List<String> files, List<String> recordings) {
    return new DraggedGame() {
      public void offer(Starts to) {
        to.offered("A game", files.stream().map(Shelf.create()::of).toList(), recordings.stream().map(Shelf.create()::of).toList());
      }

      public void doubleClicked() {
      }
    };
  }

  record Zone(Rectangle area, String way, TheGame file, Set<DropZones.Mark> marks) {
  }

  static final class Charted implements DropZones.Chart {
    final List<Zone> zones = new ArrayList<>();
    Rectangle strip = new Rectangle();
    String foot = "";

    public void zone(Rectangle area, String way, TheGame file, Set<DropZones.Mark> marks) {
      zones.add(new Zone(area, way, file, marks));
    }

    public void strip(Rectangle area) {
      strip = area;
    }

    public void foot(Rectangle area, String staying) {
      foot = staying;
    }
  }

  static Charted chart(DropZones zones, Dimension size) {
    Charted charted = new Charted();
    zones.chart(size, charted);
    return charted;
  }

  private static Equipment taking(String name, String ending) {
    return new Equipment() {
      public String name() {
        return name;
      }

      public MachineFrame open() {
        return null;
      }

      public boolean opens(File file) {
        return file.getName().endsWith(ending);
      }
    };
  }
}
