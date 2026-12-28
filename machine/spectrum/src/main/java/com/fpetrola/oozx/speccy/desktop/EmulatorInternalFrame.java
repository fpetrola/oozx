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
import com.fpetrola.oozx.games.Shelf;
import com.fpetrola.oozx.games.TheGame;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration;
import com.fpetrola.oozx.speccy.devices.Desk;
import com.fpetrola.oozx.speccy.devices.EmulatorWindow;
import com.fpetrola.oozx.speccy.devices.MachineDesk;
import com.fpetrola.oozx.speccy.devices.MachineSession;
import com.fpetrola.oozx.speccy.devices.MachineTool;
import com.fpetrola.oozx.speccy.peripherals.MachineCore;
import com.fpetrola.oozx.speccy.screen.ScreenProfile;
import com.fpetrola.oozx.speccy.screen.ScreenSettings;
import dev.plugdesk.desk.Widgets;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import javax.swing.event.InternalFrameAdapter;
import javax.swing.event.InternalFrameEvent;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Optional;

/** What opening, a place and the session ask of the window of a machine. */
interface WindowOfAMachine {
  Optional<MachineCore> core();

  /** It now runs that game; answers what it is called there. */
  String runs(TheGame game, Optional<String> called, Optional<TheGame.InTheCatalogue> who);

  /** Writes itself there; answers the file it is in now, the last one it was in when this one cannot be written. */
  Optional<String> writtenTo(File file);

  /** Becomes the machine written in that file, or closes. */
  void broughtBack(File file) throws Exception;

  void refillTools();

  /** Where the picture is, on the layers of the window; nowhere once it is closed. */
  Rectangle pictureArea();
}

class EmulatorInternalFrame extends JInternalFrame implements EmulatorWindow, WindowOfAMachine, ToldAMachineGoes {
  @Override
  public JComponent picture() {
    return emulatorCore.getPanel();
  }

  @Override
  public Rectangle pictureArea() {
    if (isClosed()) return new Rectangle();
    return SwingUtilities.convertRectangle(picture().getParent(), picture().getBounds(), getLayeredPane());
  }

  @Override
  public Optional<JInternalFrame> frame() {
    return Optional.of(this);
  }

  /** Asked for once: getKeyListener builds a new keyboard on every call, and keys are routed here. */
  @Override
  public KeyListener keys() {
    if (keys == null) {
      keys = emulatorCore.getKeyListener();
    }
    return keys;
  }

  @Override
  public Optional<MachineCore> core() {
    return Optional.ofNullable(emulatorCore);
  }

  public com.fpetrola.oozx.Speccy machine() {
    return emulatorCore.machine();
  }

  private MachineCore emulatorCore;

  @Override
  public MachineDesk desk() {
    return machines.equipment();
  }
  private final Opening.Host machines;
  private KeyListener keys;
  private boolean toldItGoes;
  private Place heading;
  private Paths paths;
  private volatile Optional<Running> running = Optional.empty();

  /** The file it was built for, which there is to keep when no game was opened on it, and the one it was written in. */
  private record Paths(String chosen, String writtenIn) {
  }

  /** A game on a machine: what it was called when it got there, its file's name when nothing did, and who it is. */
  private record Running(TheGame game, String title, Optional<TheGame.InTheCatalogue> who) {
    private Running(TheGame game, Optional<TheGame.InTheCatalogue> who) {
      this(game, new File(game.part().orElse(game.origin())).getName(), who);
    }

    boolean keptIn(OOZxConfiguration config) {
      boolean added = config.keep(game, title);
      if (added && game.inTheCatalogue().isEmpty()) who.ifPresent(known -> {
        config.getFavorites().getLast().setGameId(known.id());
        config.save();
      });
      return added;
    }
  }

  EmulatorInternalFrame(MachineCore core, int x, int y, Opening.Host machines, String chosen) {
     super("ZX Spectrum Emulator", true, true, true, true);
    this.machines = machines;
    this.emulatorCore = core;
    this.paths = new Paths(chosen, null);
    setLocation(x, y);

    JComponent mainPanel = core.getPanel();
    mainPanel.setBackground(Color.BLACK);
    add(mainPanel, BorderLayout.CENTER);
    onRightClick(mainPanel);

    JToolBar toolBar = createToolBar();
    add(toolBar, BorderLayout.NORTH);
    add(new StatusBar(this, () -> emulatorCore), BorderLayout.SOUTH);
    new DropOverlay.OverAMachine(this, machines);

    emulatorCore.addEmulatorListener(new EmulatorListener() {
      @Override
      public void onModelChanged(String model) {
        setTitle("ZX Spectrum Emulator - " + model);
      }
    });
    addInternalFrameListener(new InternalFrameAdapter() {
      @Override
      public void internalFrameClosed(InternalFrameEvent e) {
        emulatorCore.finishEmulation();
        letGoOfTheMachine();
        removeInternalFrameListener(this);
      }
    });
  }

  @Override
  public String runs(TheGame game, Optional<String> called, Optional<TheGame.InTheCatalogue> who) {
    Running now = called.map(title -> new Running(game, title, who)).orElseGet(() -> new Running(game, who));
    running = Optional.of(now);
    return now.title();
  }

  @Override
  public Optional<TheGame> game() {
    return running.map(Running::game);
  }

  /** Keeps what the launcher can open again, the file and not the page of the game. */
  @Override
  public void keep() {
    running
        .or(() -> Optional.ofNullable(paths.chosen()).or(() -> Optional.ofNullable(emulatorCore.getFilename()))
            .filter(file -> !file.isEmpty()).map(file -> new Running(Shelf.create().of(file), Optional.empty())))
        .ifPresentOrElse(this::favourite, this::keepWhatPlaysInto);
  }

  private void favourite(Running kept) {
    Desk desk = machines.onDesk();
    JOptionPane.showMessageDialog(desk.component(),
        kept.title() + (kept.keptIn(desk.configuration()) ? " is now a favourite." : " was already a favourite."),
        "Favorites", JOptionPane.INFORMATION_MESSAGE);
  }

  /** A machine started from a recording was not opened as a game: what is worth keeping is the recording driving it. */
  private void keepWhatPlaysInto() {
    machines.equipment().equipmentOn(this).keySet().stream().flatMap(window -> window.player().stream())
        .filter(playing -> playing.cameFrom() != null).findFirst().ifPresentOrElse(
            player -> machines.onDesk().keepRecording(player.cameFrom(), player.entryInside(), player.label()),
            () -> JOptionPane.showMessageDialog(machines.onDesk().component(), "This game has nothing to download, so "
                + "there is nothing to come back to.", "Favorites", JOptionPane.INFORMATION_MESSAGE));
  }

  @Override
  public Optional<String> writtenTo(File file) {
    try {
      write(file);
      paths = new Paths(paths.chosen(), file.getPath());
    } catch (RuntimeException | LinkageError cannot) {
      if (paths.writtenIn() == null) throw cannot;
      System.err.println("Error guardando la ventana " + getTitle() + ", que queda como estaba: " + cannot);
    }
    return Optional.of(paths.writtenIn());
  }

  private void write(File file) {
    try {
      byte[] bytes = MachineSession.installed().write(this);
      file.getParentFile().mkdirs();
      Files.write(file.toPath(), bytes);
    } catch (IOException cannot) {
      throw new UncheckedIOException(cannot);
    }
  }

  @Override
  public void broughtBack(File file) throws Exception {
    try {
      MachineSession.installed().bringBack(Files.readAllBytes(file.toPath()), this);
    } catch (Exception | LinkageError cannot) {
      dispose();
      throw cannot;
    }
    paths = new Paths(paths.chosen(), file.getPath());
  }

  /** The X, the window's menu and setClosed all ask here before closing. */
  @Override
  protected void fireVetoableChange(String property, Object was, Object becomes) throws java.beans.PropertyVetoException {
    if (IS_CLOSED_PROPERTY.equals(property) && becomes == Boolean.TRUE && !mayGo())
      throw new java.beans.PropertyVetoException("kept for what is unsaved", null);
    super.fireVetoableChange(property, was, becomes);
  }

  private boolean mayGo() {
    return Desk.theOne().discards(this, machine().unsaved().values());
  }

  /** Told here and not on closed: by then the windows clipped onto it have unplugged their devices. */
  @Override
  public void dispose() {
    closed(this);
    super.dispose();
  }

  @Override
  public void closed(EmulatorWindow window) {
    if (!toldItGoes) WhatIsPluggedIn.theOne().closed(window);
    toldItGoes = true;
  }

  /** Cerrada, suelta todo lo que llega a su maquina: caches de Swing la retenian, y con ella sus plugins. */
  private void letGoOfTheMachine() {
    toolBar.removeAll();
    getContentPane().removeAll();
    emulatorCore = null;
    keys = null;
  }

  @Override
  public void replaceWith(TheGame game) {
    PlaceOfAMachine next = new PlaceOfAMachine(machines, this);
    if (next.givenUp()) return;
    if (heading != null) heading.giveUp();
    heading = next;
    new Opening(heading, game, Optional.empty(), () -> { }).execute();
  }

  private JToolBar toolBar;

  private JToolBar createToolBar() {
    toolBar = new JToolBar();
    toolBar.setFloatable(false);
    refillTools();
    return toolBar;
  }

  /**
   * Lo que traen los plugins: cada herramienta pone su boton, y al final un + con las que se
   * podrian traer. Rearmada cuando cambia lo enchufado, asi que lo que llega aparece aca tambien.
   */
  @Override
  public void refillTools() {
    toolBar.removeAll();
    WhatIsPluggedIn.theOne().buttons(this, toolBar::add);
    machines.onDesk().more(MachineTool.class, "More for this machine: choosing one brings its plugin").ifPresent(toolBar::add);
    Widgets.tighten(toolBar, 1);
    toolBar.revalidate();
    toolBar.repaint();
  }

  /** Built on every click, so what it shows is what the machine says right then. */
  private void onRightClick(JComponent picture) {
    picture.addMouseListener(new MouseAdapter() {
      @Override
      public void mousePressed(MouseEvent clicked) {
        offer(clicked);
      }

      @Override
      public void mouseReleased(MouseEvent clicked) {
        offer(clicked);
      }

      // Which of the two is the popup trigger is the desk's business and not the same everywhere.
      private void offer(MouseEvent clicked) {
        if (clicked.isPopupTrigger()) quickMenu().show(clicked.getComponent(), clicked.getX(), clicked.getY());
      }
    });
  }

  /** One choice among several: the group is what makes the previous tick go out when a new one lights. */
  private static JMenu radioMenu(String title, java.util.Map<String, Runnable> options, String chosen) {
    JMenu menu = new JMenu(title);
    ButtonGroup group = new ButtonGroup();
    options.forEach((name, action) -> {
      JRadioButtonMenuItem item = new JRadioButtonMenuItem(name, name.equals(chosen));
      item.addActionListener(e -> action.run());
      group.add(item);
      menu.add(item);
    });
    return menu;
  }

  /** What is worth reaching with no toolbar in sight, writing where the toolbar writes. */
  private JPopupMenu quickMenu() {
    JPopupMenu menu = new JPopupMenu();

    emulatorCore.screen().ifPresent(settings -> {
      ScreenProfile current = settings.currentProfile();
      java.util.Map<String, Runnable> looks = new java.util.LinkedHashMap<>();
      for (ScreenProfile profile : ScreenSettings.profiles())
        looks.put(profile.name(), () -> settings.apply(profile));
      menu.add(radioMenu("Look", looks, current == null ? null : current.name()));
    });

    WhatIsPluggedIn.theOne().menuItems(this, menu::add);
    return menu;
  }
}
