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

import javax.swing.JComponent;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Optional;

interface Rendering {
  void render(Graphics2D pen, Dimension size);

  /** Centred in the area at that height, elided in the middle when it does not fit. */
  default void written(Graphics2D pen, String text, Rectangle area, double middle) {
    FontMetrics metrics = pen.getFontMetrics();
    String shown = text;
    for (int kept = text.length() - 1; metrics.stringWidth(shown) > area.width - 12 && kept > 1; kept--)
      shown = text.substring(0, (kept + 1) / 2) + "…" + text.substring(text.length() - kept / 2);
    pen.drawString(shown, (float) (area.getCenterX() - metrics.stringWidth(shown) / 2.0),
        (float) (middle + (metrics.getAscent() - metrics.getDescent()) / 2.0));
  }
}

/** Drawn whole at the screen's own scale before it is shown, smooth. */
abstract class Drawn extends JComponent implements Rendering {
  @Override
  protected void paintComponent(Graphics graphics) {
    double scale = Optional.ofNullable(getGraphicsConfiguration())
        .map(screen -> screen.getDefaultTransform().getScaleX()).orElse(1.0);
    BufferedImage drawn = new BufferedImage((int) Math.ceil(getWidth() * scale), (int) Math.ceil(getHeight() * scale),
        BufferedImage.TYPE_INT_ARGB);
    Graphics2D pen = drawn.createGraphics();
    pen.scale(scale, scale);
    pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    render(pen, getSize());
    pen.dispose();
    graphics.drawImage(drawn, 0, 0, getWidth(), getHeight(), null);
  }
}
