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
import com.fpetrola.oozx.speccy.devices.DraggedGame;
import com.fpetrola.oozx.speccy.media.DownloadAndUnzip;
import dev.plugdesk.desk.Carried;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.dnd.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** What a drag shows over a machine's picture. */
class DropOverlay extends JComponent implements DropZones {
  private static final Skin PLAIN = new Skin("Panel.background", "Panel.background", "Label.disabledForeground", "Label.foreground"),
      PREFERRED = new Skin("Panel.background", "List.selectionBackground", "List.selectionBackground", "Label.foreground"),
      UNDER = new Skin("List.selectionBackground", "List.selectionBackground", "Label.foreground", "List.selectionForeground");
  private static final String ANOTHER = "Choose another version…", MARK = "256";
  private static final int GAP = 6;

  /** How a zone is painted, by the names the look and feel gives its colours. */
  private record Skin(String ground, String tint, String border, String ink) {
    /** Leaves the pen with the ink that reads on what was painted. */
    void paint(Graphics2D pen, Rectangle area) {
      pen.setColor(seeThrough(UIManager.getColor(ground), 235));
      pen.fillRoundRect(area.x, area.y, area.width, area.height, 12, 12);
      pen.setColor(seeThrough(UIManager.getColor(tint), 60));
      pen.fillRoundRect(area.x, area.y, area.width, area.height, 12, 12);
      pen.setColor(UIManager.getColor(border));
      pen.setStroke(new BasicStroke(this == PLAIN ? 1 : 3));
      pen.drawRoundRect(area.x + 1, area.y + 1, area.width - 3, area.height - 3, 12, 12);
      pen.setStroke(new BasicStroke(1));
      pen.setColor(UIManager.getColor(ink));
    }
  }

  private final DropZones zones;
  private Point pointer = new Point(-1, -1);

  DropOverlay(DropZones zones) {
    this.zones = zones;
  }

  @Override
  public void chart(Dimension size, Chart on) {
    zones.chart(size, on);
  }

  @Override
  public boolean dropped(Point at, Dimension size, Into into) {
    return zones.dropped(at, size, into);
  }

  private void pointAt(Point at) {
    pointer = at;
    repaint();
  }

  @Override
  protected void paintComponent(Graphics graphics) {
    double scale = Optional.ofNullable(getGraphicsConfiguration())
        .map(screen -> screen.getDefaultTransform().getScaleX()).orElse(1.0);
    BufferedImage drawn = new BufferedImage((int) Math.ceil(getWidth() * scale), (int) Math.ceil(getHeight() * scale),
        BufferedImage.TYPE_INT_ARGB);
    Graphics2D pen = drawn.createGraphics();
    pen.scale(scale, scale);
    render(pen, getSize());
    pen.dispose();
    graphics.drawImage(drawn, 0, 0, getWidth(), getHeight(), null);
  }

  private void render(Graphics2D pen, Dimension size) {
    pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    pen.setColor(seeThrough(UIManager.getColor("Panel.background"), 190));
    pen.fillRect(0, 0, size.width, size.height);
    zones.chart(size, new Painter(pen));
  }

  private class Painter implements Chart {
    private final Graphics2D pen;

    private Painter(Graphics2D pen) {
      this.pen = pen;
    }

    @Override
    public void zone(Rectangle area, String way, TheGame file, Set<Mark> marks) {
      skin(area, marks.contains(Mark.PREFERRED)).paint(pen, area);
      Font small = font(Font.PLAIN, 12), big = font(Font.BOLD, Math.max(15, Math.min(30, area.height / 4)));
      int nameHigh = pen.getFontMetrics(big).getHeight(), fileHigh = pen.getFontMetrics(small).getHeight();
      double top = area.getCenterY() - (nameHigh + fileHigh) / 2.0;
      Rectangle text = new Rectangle(area);
      if (marks.contains(Mark.COLOURED)) text.grow(-mark(pen, area), 0);
      pen.setFont(big);
      write(pen, way, text, top + nameHigh / 2.0);
      pen.setFont(small);
      write(pen, DownloadAndUnzip.nameOf(file.origin()), text, top + nameHigh + fileHigh / 2.0);
    }

    @Override
    public void strip(Rectangle area) {
      skin(area, false).paint(pen, area);
      pen.setFont(font(Font.PLAIN, 13));
      write(pen, ANOTHER, area, area.getCenterY());
    }

    @Override
    public void foot(Rectangle area, String staying) {
      pen.setColor(UIManager.getColor("Panel.background"));
      pen.fill(area);
      pen.setColor(UIManager.getColor("Label.foreground"));
      pen.setFont(font(Font.PLAIN, 12));
      write(pen, staying, area, area.getCenterY());
    }
  }

  /** The mark at the right end of a zone, and how wide a margin it asks for. */
  private int mark(Graphics2D pen, Rectangle area) {
    pen.setFont(font(Font.BOLD, 11));
    FontMetrics metrics = pen.getFontMetrics();
    Rectangle badge = new Rectangle(metrics.stringWidth(MARK) + 3 * GAP, metrics.getHeight() + 2);
    badge.setLocation(area.x + area.width - badge.width - 8, area.y + (area.height - badge.height) / 2);
    Color before = pen.getColor();
    pen.drawRoundRect(badge.x, badge.y, badge.width, badge.height, 8, 8);
    write(pen, MARK, badge, badge.getCenterY());
    pen.setColor(before);
    return badge.width + 12;
  }

  private Skin skin(Rectangle area, boolean preferred) {
    if (area.contains(pointer)) return UNDER;
    return preferred ? PREFERRED : PLAIN;
  }

  private static Color seeThrough(Color color, int alpha) {
    return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
  }

  private static Font font(int style, int size) {
    return UIManager.getFont("Label.font").deriveFont(style, (float) size);
  }

  /** Centred in the area at that height, elided in the middle when it does not fit. */
  private static void write(Graphics2D pen, String text, Rectangle area, double middle) {
    FontMetrics metrics = pen.getFontMetrics();
    String shown = text;
    for (int kept = text.length() - 1; metrics.stringWidth(shown) > area.width - 2 * GAP && kept > 1; kept--)
      shown = text.substring(0, (kept + 1) / 2) + "…" + text.substring(text.length() - kept / 2);
    pen.drawString(shown, (float) (area.getCenterX() - metrics.stringWidth(shown) / 2.0),
        (float) (middle + (metrics.getAscent() - metrics.getDescent()) / 2.0));
  }

  /** The card being dragged, or a card of the one file a file manager drags; nothing for anything else. */
  private static Optional<DraggedGame> carriedBy(Transferable carried) {
    return Carried.as(carried, DraggedGame.class).or(() -> Optional.of(Carried.files(carried))
        .filter(files -> files.size() == 1).map(List::getFirst).map(OfOneFile::new));
  }

  private record OfOneFile(File file) implements DraggedGame {
    @Override
    public void offer(Starts to) {
      to.offered(file.getName(), List.of(Shelf.create().of(file.getPath())), List.of());
    }

    @Override
    public void doubleClicked() {
    }
  }

  /** Shows the zones over a machine's picture while something is dragged over its window, and takes the drop. */
  static final class OverAMachine extends DropTargetAdapter implements Into {
    private final EmulatorInternalFrame machine;
    private final ZXSpectrumDesktopApp desk;
    private Optional<DropOverlay> shown = Optional.empty();

    OverAMachine(EmulatorInternalFrame machine, ZXSpectrumDesktopApp desk) {
      this.machine = machine;
      this.desk = desk;
      if (!GraphicsEnvironment.isHeadless()) machine.setDropTarget(new DropTarget(machine, this));
    }

    @Override
    public void dragEnter(DropTargetDragEvent drag) {
      if (over(drag.getTransferable(), drag.getLocation())) drag.acceptDrag(DnDConstants.ACTION_COPY);
      else drag.rejectDrag();
    }

    @Override
    public void dragOver(DropTargetDragEvent drag) {
      dragEnter(drag);
    }

    @Override
    public void dragExit(DropTargetEvent gone) {
      gone();
    }

    @Override
    public void drop(DropTargetDropEvent drop) {
      drop.acceptDrop(DnDConstants.ACTION_COPY);
      drop.dropComplete(dropped(drop.getTransferable(), drop.getLocation()));
    }

    /** Whether it is taken there: by this machine where it is seen, and files anywhere, for the desk behind what covers it. */
    private boolean over(Transferable carried, Point at) {
      Container desktop = machine.getParent();
      if (desktop.getComponentAt(SwingUtilities.convertPoint(machine, at, desktop)) != machine) {
        gone();
        return carried.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
      }
      if (shown.isEmpty()) shown = carriedBy(carried).map(this::show);
      shown.ifPresent(zones -> zones.pointAt(SwingUtilities.convertPoint(machine, at, zones)));
      return Carried.carries(carried);
    }

    private DropOverlay show(DraggedGame dragged) {
      machine.toFront();
      WaysToStart ways = new WaysToStart(WhatIsPluggedIn.theOne(), new PlaceOfAMachine(desk, machine).staying());
      dragged.offer(ways);
      DropOverlay zones = new DropOverlay(ways);
      JComponent picture = machine.picture();
      zones.setBounds(SwingUtilities.convertRectangle(picture.getParent(), picture.getBounds(), machine.getLayeredPane()));
      machine.getLayeredPane().add(zones, JLayeredPane.DRAG_LAYER);
      return zones;
    }

    private void gone() {
      shown.ifPresent(zones -> {
        machine.getLayeredPane().remove(zones);
        machine.getLayeredPane().repaint();
      });
      shown = Optional.empty();
    }

    /** Several files at once are not a game to put here: the desk takes them as it takes any. */
    private boolean dropped(Transferable carried, Point at) {
      boolean taken = over(carried, at);
      try {
        return shown.map(one -> one.dropped(SwingUtilities.convertPoint(machine, at, one), one.getSize(), this))
            .filter(Boolean::booleanValue).orElseGet(() -> taken && Optional.ofNullable(desk.getTransferHandler())
                .filter(files -> files.importData(new TransferHandler.TransferSupport(desk, carried))).isPresent());
      } finally {
        gone();
      }
    }

    @Override
    public void inPlace(TheGame game) {
      SwingUtilities.invokeLater(() -> machine.replaceWith(game));
    }

    @Override
    public void ask(JPopupMenu rest, Point at) {
      Point here = SwingUtilities.convertPoint(machine.picture(), at, machine);
      rest.show(machine, here.x, here.y);
    }
  }

  /** A card dropped where the desk is empty does what a double click on it does; files go on as the desk takes them. */
  static final class OnTheDesk extends TransferHandler {
    private final JComponent desk;

    OnTheDesk(JComponent desk) {
      this.desk = desk;
    }

    @Override
    public boolean canImport(TransferSupport dropped) {
      if (Carried.as(dropped.getTransferable(), DraggedGame.class).isEmpty())
        return Optional.ofNullable(desk.getTransferHandler()).filter(files -> files.canImport(dropped)).isPresent();
      return !dropped.isDrop() || dropped.getComponent().getComponentAt(dropped.getDropLocation().getDropPoint()) == dropped.getComponent();
    }

    @Override
    public boolean importData(TransferSupport dropped) {
      Optional<DraggedGame> card = Carried.as(dropped.getTransferable(), DraggedGame.class);
      card.ifPresent(DraggedGame::doubleClicked);
      return card.isPresent()
          || Optional.ofNullable(desk.getTransferHandler()).filter(files -> files.importData(dropped)).isPresent();
    }
  }
}
