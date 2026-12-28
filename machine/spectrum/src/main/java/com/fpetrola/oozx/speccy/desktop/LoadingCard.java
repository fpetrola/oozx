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

import dev.plugdesk.desk.Shelves;

import javax.swing.JLayeredPane;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.UIManager;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/**
 * What is seen where a machine is coming: the screen of its game inside the border of a Spectrum loading a tape.
 * It takes no mouse and no keys, and a load that is over at once never shows it.
 */
class LoadingCard extends Drawn implements Place.Waiting {
  private static final Integer LAYER = JLayeredPane.PALETTE_LAYER;
  private static final Dimension SIZE = new Dimension(432, 336);
  private static final int GAP = 16, SHADOW = 6, ROUND = 16, SHOWN_AFTER = 300, FADE = 400;
  private static final Color SCREEN = new Color(0x101014), INK = Color.WHITE, QUIET = new Color(0xC4C4CC);
  private static final Color[] RAINBOW = {new Color(0xD70000), new Color(0xD7D700), new Color(0x00C000), new Color(0x00C0D7)};

  /** What is being waited for, and the stripes a tape shows then: the pilot's wide ones or the data's thin ones. */
  enum Stage {
    DOWNLOADING("Downloading…", RAINBOW[0], RAINBOW[3], 22, 18, 18),
    LOADING("Loading…", new Color(0x0000C8), RAINBOW[1], 18, 9, 5, 12, 6, 7, 13, 5, 8),
    STARTING("Starting the machine…", new Color(0x0000C8), RAINBOW[1], 18, 9, 5, 12, 6, 7, 13, 5, 8);

    private final String said;
    private final Color one, other;
    private final int drift;
    private final int[] bands;

    Stage(String said, Color one, Color other, int drift, int... bands) {
      this.said = said;
      this.one = one;
      this.other = other;
      this.drift = drift;
      this.bands = bands;
    }

    /** Horizontal bands of the two colours, drifting down slowly enough never to flash. */
    private void stripe(Graphics2D pen, Rectangle area, double seconds) {
      int period = IntStream.of(bands).sum();
      int band = 0;
      for (int y = area.y - period + (int) (seconds * drift) % period; y < area.y + area.height; y += bands[band++ % bands.length]) {
        pen.setColor(band % 2 == 0 ? one : other);
        pen.fillRect(area.x, y, area.width, bands[band % bands.length]);
      }
    }
  }

  private final Supplier<Rectangle> area;
  private final long since = System.nanoTime();
  private final Timer ticking = new Timer(40, tick -> tick());
  private volatile String title = "";
  private volatile Stage stage = Stage.LOADING;
  private Optional<Image> picture = Optional.empty();
  private long arrived;

  LoadingCard(JLayeredPane on, Supplier<Rectangle> area) {
    this.area = area;
    setFocusable(false);
    setVisible(false);
    setBounds(area.get());
    on.add(this, LAYER);
    ticking.setInitialDelay(SHOWN_AFTER);
    ticking.start();
  }

  /** In the middle of the desk, or beside or below those already there. */
  LoadingCard(JLayeredPane desk) {
    this(desk, stillAt(new Rectangle(freePlace(desk), SIZE)));
  }

  private static Supplier<Rectangle> stillAt(Rectangle place) {
    return () -> place;
  }

  private static Point freePlace(JLayeredPane desk) {
    int across = Math.max(1, (desk.getWidth() + GAP) / (SIZE.width + GAP));
    int columns = across - (across + 1) % 2;
    return IntStream.iterate(0, slot -> slot + 1).mapToObj(slot -> {
      int column = slot % columns, aside = (column + 1) / 2 * (column % 2 == 1 ? 1 : -1);
      return new Point(Math.max(0, (desk.getWidth() - SIZE.width) / 2 + aside * (SIZE.width + GAP)),
          Math.max(0, (desk.getHeight() - SIZE.height) / 2) + slot / columns * (SIZE.height + GAP));
    }).filter(at -> Arrays.stream(desk.getComponentsInLayer(LAYER)).noneMatch(card -> card.getLocation().equals(at)))
        .findFirst().orElseThrow();
  }

  @Override
  public void tell(String title, Stage stage) {
    this.title = title;
    this.stage = stage;
  }

  /** The copy of the picture kept on this disk is taken when there is one. */
  @Override
  public void fetch(Callable<Optional<String>> address) {
    new SwingWorker<Image, Void>() {
      @Override
      protected Image doInBackground() throws Exception {
        return address.call().map(Shelves.Picture::at)
            .map(at -> Optional.ofNullable(at.meanwhile()).orElse(at).made()).orElse(() -> null).call();
      }

      @Override
      protected void done() {
        try {
          if (ticking.isRunning()) show(get());
        } catch (InterruptedException | ExecutionException none) {
          System.err.println("No picture of " + title + ": " + none.getMessage());
        }
      }
    }.execute();
  }

  private void show(Image found) {
    picture = Optional.ofNullable(found);
    arrived = System.nanoTime();
  }

  @Override
  public void leave() {
    ticking.stop();
    picture = Optional.empty();
    Optional.ofNullable(getParent()).ifPresent(on -> {
      on.remove(this);
      on.repaint(getX(), getY(), getWidth(), getHeight());
    });
  }

  private void tick() {
    setBounds(area.get());
    setVisible(true);
    repaint();
  }

  /** The mouse goes through to what is under it, drags included. */
  @Override
  public boolean contains(int x, int y) {
    return false;
  }

  @Override
  public void render(Graphics2D pen, Dimension size) {
    Rectangle card = new Rectangle(SHADOW, SHADOW, size.width - 2 * SHADOW, size.height - 2 * SHADOW);
    shadow(pen, card);
    Shape shape = new RoundRectangle2D.Double(card.x, card.y, card.width, card.height, ROUND, ROUND);
    Shape unclipped = pen.getClip();
    pen.clip(shape);
    stage.stripe(pen, card, (System.nanoTime() - since) / 1e9);
    screen(pen, screenIn(card));
    pen.setClip(unclipped);
    pen.setColor(new Color(0, 0, 0, 150));
    pen.setStroke(new BasicStroke(1.5f));
    pen.draw(shape);
  }

  private static void shadow(Graphics2D pen, Rectangle card) {
    pen.setColor(new Color(0, 0, 0, 18));
    for (int spread = SHADOW; spread > 0; spread--)
      pen.fillRoundRect(card.x - spread, card.y - spread + 2, card.width + 2 * spread, card.height + 2 * spread - 2,
          ROUND + 2 * spread, ROUND + 2 * spread);
  }

  /** The largest 4:3 that leaves a border around it. */
  private static Rectangle screenIn(Rectangle card) {
    int border = Math.max(12, Math.min(card.width, card.height) / 13);
    int width = Math.min(card.width - 2 * border, (card.height - 2 * border) * 4 / 3), height = width * 3 / 4;
    return new Rectangle(card.x + (card.width - width) / 2, card.y + (card.height - height) / 2, width, height);
  }

  private void screen(Graphics2D pen, Rectangle screen) {
    pen.setColor(SCREEN);
    pen.fill(screen);
    pen.clip(screen);
    int large = Math.max(13, Math.min(30, screen.width / 17)), small = Math.max(11, large * 2 / 3);
    double foot = screen.y + screen.height - small * 1.6;
    picture.ifPresentOrElse(image -> {
      picture(pen, screen, image);
      caption(pen, screen, foot - large * 1.3, foot);
    }, () -> {
      rainbow(pen, screen);
      caption(pen, screen, screen.getCenterY() - large * 0.6, screen.getCenterY() + small * 1.1);
    });
  }

  private void picture(Graphics2D pen, Rectangle screen, Image image) {
    pen.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f, (System.nanoTime() - arrived) / (FADE * 1e6f))));
    pen.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    double fit = Math.min((double) screen.width / image.getWidth(null), (double) screen.height / image.getHeight(null));
    int width = (int) Math.round(image.getWidth(null) * fit), height = (int) Math.round(image.getHeight(null) * fit);
    pen.drawImage(image, screen.x + (screen.width - width) / 2, screen.y + (screen.height - height) / 2, width, height, null);
    pen.setComposite(AlphaComposite.SrcOver);
    dimFoot(pen, screen);
  }

  private static void dimFoot(Graphics2D pen, Rectangle screen) {
    float bottom = screen.y + screen.height;
    pen.setPaint(new GradientPaint(0, bottom - screen.height * 0.45f, new Color(0, 0, 0, 0), 0, bottom - screen.height * 0.22f,
        new Color(0, 0, 0, 230)));
    pen.fillRect(screen.x, screen.y + screen.height / 2, screen.width, screen.height - screen.height / 2);
  }

  /** The four slanted stripes of the machine's case, in the corner of a screen that has nothing else to show. */
  private static void rainbow(Graphics2D pen, Rectangle screen) {
    int width = screen.width / 24, rise = screen.height / 4, left = screen.x + screen.width - width * 9;
    int bottom = screen.y + screen.height;
    for (int stripe = 0; stripe < RAINBOW.length; stripe++) {
      int at = left + stripe * width;
      pen.setColor(RAINBOW[stripe]);
      pen.fillPolygon(new int[] {at, at + width, at + width + rise, at + rise}, new int[] {bottom, bottom, bottom - rise, bottom - rise}, 4);
    }
  }

  private void caption(Graphics2D pen, Rectangle screen, double titleAt, double stageAt) {
    int large = Math.max(13, Math.min(30, screen.width / 17));
    Font label = UIManager.getFont("Label.font");
    pen.setColor(INK);
    pen.setFont(label.deriveFont(Font.BOLD, large));
    written(pen, title, screen, titleAt);
    pen.setColor(QUIET);
    pen.setFont(label.deriveFont(Font.PLAIN, Math.max(11, large * 2 / 3)));
    written(pen, stage.said, screen, stageAt);
  }
}
