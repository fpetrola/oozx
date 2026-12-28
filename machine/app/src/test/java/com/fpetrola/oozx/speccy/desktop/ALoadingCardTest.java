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

import org.junit.jupiter.api.Test;

import javax.swing.JDesktopPane;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ALoadingCardTest {
  private final JDesktopPane desk = new JDesktopPane();

  @Test
  void aShortLoadShowsNothing() throws Exception {
    LoadingCard card = made(this::card);
    Thread.sleep(100);
    onScreen(() -> {
      assertFalse(card.isVisible());
      card.leave();
    });
    Thread.sleep(400);
    onScreen(() -> {
      assertFalse(card.isVisible());
      assertEquals(0, desk.getComponentCount());
    });
  }

  @Test
  void aLongLoadShowsItWhereItWasPutAndLeavingStopsIt() throws Exception {
    AtomicInteger ticks = new AtomicInteger();
    Rectangle put = new Rectangle(10, 10, 300, 200);
    LoadingCard card = made(() -> new LoadingCard(desk, () -> {
      ticks.incrementAndGet();
      return put;
    }));
    waitFor(() -> card.isVisible() && ticks.get() > 3);
    onScreen(() -> {
      assertEquals(put, card.getBounds());
      card.leave();
      assertEquals(null, card.getParent());
    });
    int told = ticks.get();
    Thread.sleep(200);
    assertEquals(told, ticks.get(), "no timer left behind");
  }

  @Test
  void itTakesNeitherTheMouseNorTheKeys() throws Exception {
    onScreen(() -> {
      LoadingCard card = card();
      assertFalse(card.contains(20, 20));
      assertFalse(card.isFocusable());
      assertEquals(desk, desk.getComponentAt(card.getX() + 20, card.getY() + 20));
    });
  }

  @Test
  void severalAtOnceDoNotCoverEachOther() throws Exception {
    onScreen(() -> {
      List<LoadingCard> cards = new ArrayList<>(List.of(card(), card(), card(), card()));
      cards.get(1).leave();
      cards.set(1, card());
      for (LoadingCard one : cards)
        for (LoadingCard other : cards)
          if (one != other) assertFalse(one.getBounds().intersects(other.getBounds()), one.getBounds() + " " + other.getBounds());
    });
  }

  @Test
  void withNoPictureItStillPaints() throws Exception {
    onScreen(() -> {
      LoadingCard card = card();
      card.tell("Jet Set Willy", LoadingCard.Stage.DOWNLOADING);
      BufferedImage painted = painted(card);
      assertEquals(255, new Color(painted.getRGB(card.getWidth() / 2, card.getHeight() / 2), true).getAlpha());
      assertTrue(colours(painted) > 3);
    });
  }

  @Test
  void aPictureThatIsSlowOrNeverComesChangesNothing() throws Exception {
    CountDownLatch never = new CountDownLatch(1);
    LoadingCard card = made(this::card);
    long before = System.nanoTime();
    onScreen(() -> card.fetch(() -> {
      never.await(5, TimeUnit.SECONDS);
      return Optional.empty();
    }));
    assertTrue(System.nanoTime() - before < 1_000_000_000L);
    onScreen(card::leave);
    never.countDown();
  }

  private LoadingCard card() {
    desk.setSize(1200, 800);
    return new LoadingCard(desk);
  }

  private static int colours(BufferedImage painted) {
    return (int) java.util.Arrays.stream(painted.getRGB(0, 0, painted.getWidth(), painted.getHeight(), null, 0, painted.getWidth()))
        .distinct().count();
  }

  private static BufferedImage painted(LoadingCard card) {
    BufferedImage painted = new BufferedImage(card.getWidth(), card.getHeight(), BufferedImage.TYPE_INT_ARGB);
    Graphics2D pen = painted.createGraphics();
    card.paint(pen);
    pen.dispose();
    return painted;
  }

  private static void waitFor(BooleanSupplier done) throws Exception {
    for (int waited = 0; waited < 100 && !done.getAsBoolean(); waited++) Thread.sleep(50);
    assertTrue(done.getAsBoolean());
  }

  private static <T> T made(java.util.function.Supplier<T> made) throws Exception {
    List<T> it = new ArrayList<>();
    SwingUtilities.invokeAndWait(() -> it.add(made.get()));
    return it.getFirst();
  }

  private static void onScreen(Runnable done) throws Exception {
    SwingUtilities.invokeAndWait(done);
  }
}
