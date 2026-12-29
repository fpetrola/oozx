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
import com.fpetrola.oozx.speccy.config.OOZxConfiguration;
import com.fpetrola.oozx.speccy.config.OOZxConfiguration.WindowState;
import com.fpetrola.oozx.speccy.devices.*;
import com.fpetrola.oozx.speccy.media.DownloadAndUnzip;
import com.fpetrola.oozx.speccy.peripherals.Emulator;
import com.fpetrola.oozx.speccy.peripherals.EmulatorCore;
import com.fpetrola.oozx.speccy.screen.ScreenEffect;
import com.fpetrola.oozx.speccy.screen.ScreenProfile;
import com.fpetrola.oozx.speccy.screen.ScreenSettings;
import com.fpetrola.oozx.speccy.screen.TvScreen;
import dev.plugdesk.app.Plugins;
import dev.plugdesk.app.TellsThePerson;
import dev.plugdesk.desk.Action;
import dev.plugdesk.desk.WhatIsMissing;
import dev.plugdesk.desk.Widgets;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.stream.Stream;

import static dev.plugdesk.desk.Widgets.loadIcon;

public class ZXSpectrumDesktopApp extends JPanel implements Desk {
  /** Whatever runs the machines; the desk knows nothing else of them. */
  private final Emulator emulator;
  /** The windows of the desk, free inside it, and the desk that offers what the menus and the bar have. */
  private dev.plugdesk.desk.Mdi mdi;
  private JDesktopPane desktop;
  private dev.plugdesk.desk.Workbench workbench;
  private dev.plugdesk.desk.Offered offered;
  private final dev.plugdesk.desk.PluginsWindow pluginsWindow =
      new dev.plugdesk.desk.PluginsWindow("Emulator/Plugins...", loadIcon("1F9E9.svg"));
  private final JFileChooser fileChooser = new JFileChooser();
  protected OOZxConfiguration config;
  {
    // Everything this can be given, including the zips the archives serve: what to do with a
    // file is decided from the file, so there is no reason to ask for one kind at a time.
    FileNameExtensionFilter filter = new FileNameExtensionFilter(
        "ZX Spectrum files (*.tap, *.tzx, *.csw, *.z80, *.sna, *.szx, *.rzx, *.zip)",
        "tap", "tzx", "csw", "z80", "sna", "szx", "rzx", "zip");
    fileChooser.setFileFilter(filter);
    fileChooser.setCurrentDirectory(new java.io.File(System.getProperty("user.home")));
  }

  private void openFile() {
    java.io.File file = choose(null);
    if (file == null) return;
    config.addRecentFile(file.getAbsolutePath());
    workbench.changed();
    open(file.getAbsolutePath());
  }

  /** Opens whatever was picked in the window that plays it; every way of arriving at a file goes through here. */
  @Override
  public void open(String path) {
    String name = DownloadAndUnzip.nameOf(path);
    decided("Could not open " + name + ".", () -> chosen(name, path), emulator::openChosen);
  }

  /**
   * What goes wrong without anything on screen saying why stops the person; a remark goes to the status bar of each
   * machine window. Shown from the window's thread and never waited on: the emulator's thread is usually who tells.
   */
  private void stopsThePersonWhenSomethingIsMissing() {
    TellsThePerson.listens(new TellsThePerson.Listening() {
      @Override
      public void about(String what) {
      }

      @Override
      public void aboutNotDoingIt(String what, String thatNeeds) {
        SwingUtilities.invokeLater(() -> {
          if (thatNeeds == null) {
            JOptionPane.showMessageDialog(ZXSpectrumDesktopApp.this, what,
                "This build cannot do that", JOptionPane.WARNING_MESSAGE);
          } else {
            WhatIsMissing.bringWhatIsNeeded(ZXSpectrumDesktopApp.this, thatNeeds, what);
          }
        });
      }
    });
  }

  ZXSpectrumDesktopApp(Emulator emulator) {
    super(new BorderLayout());
    this.emulator = emulator;
    this.config = dev.plugdesk.app.Configuration.shared().of(OOZxConfiguration.class);
    // One place for the keyboard, rather than one per emulator window: which machine is being
    // typed into is a question about this desktop, not about any one of the machines on it.
    KeyboardFocusManager.getCurrentKeyboardFocusManager()
        .addKeyEventDispatcher(this::typeIntoTheMachineInFront);
    // What the windows that are found ask of whoever put them on the screen: this desk.
    Desk.isRunBy(this);
    WhatIsMissing.answering(Stream.concat(emulator.answers().stream(), Stream.of(BesideTheGame.class, Session.class)).toList());
    stopsThePersonWhenSomethingIsMissing();
    whatThereIs();
    adoptWhatTheBaseKeepsNow();
    screenDefaultsAsSaved();
    restoreKeptProfiles();

    // Made after the saved look is on: a pane takes its look from whoever is on when it is made.
    mdi = new dev.plugdesk.desk.Mdi();
    desktop = mdi.area();
    emulator.start();
    whatIsOffered();
  }

  private void whatIsOffered() {
    // The menus and the bar are what is offered: this desk's own, the plugins' windows, and what
    // the plugins that are not here would bring, each where its kind goes.
    List<Class<?>> kinds = Stream.of(Stream.of(Explains.class, DeskEquipment.class), emulator.offeredKinds().stream(),
        Stream.of(dev.plugdesk.desk.Look.class)).<Class<?>>flatMap(some -> some).toList();
    offered = new dev.plugdesk.desk.Offered(kinds, null, offer -> {
      somethingWasPluggedIn();
      doWhatIsOffered(offer);
    });
    workbench = new dev.plugdesk.desk.Workbench(mdi, Plugins.live(Action.class),
        List.of(this::offers, offered, () -> Plugins.found(dev.plugdesk.desk.Actions.class).stream()
            .flatMap(theirs -> theirs.actions().stream()).toList()),
        Plugins.live(dev.plugdesk.desk.Part.class));
    add(workbench, BorderLayout.CENTER);
    offered.look(workbench::changed);
  }

  /**
   * Emulators apply the defaults themselves as they are built, so putting the saved ones in place is all it takes for
   * the next window to open configured.
   */
  private void screenDefaultsAsSaved() {
    if (config.getScreenDefaults() != null && !config.getScreenDefaults().isEmpty()) {
      ScreenSettings.setDefaults(config.getScreenDefaults());
    }
  }

  /**
   * Sends what is typed to the machine in front, or the one the window in front is clipped onto,
   * whatever Swing last gave the focus to.
   */
  private boolean typeIntoTheMachineInFront(KeyEvent event) {
    // Run with -Doozx.keys=true to watch what the keyboard is actually sending, which is the only
    // way to tell a key this build is reading wrongly from one the desktop is sending twice.
    if (Boolean.getBoolean("oozx.keys")) {
      System.out.printf("key %s code=%d (%s) char=%d (%s) modifiers=%s%n",
          event.getID() == KeyEvent.KEY_PRESSED ? "down" : event.getID() == KeyEvent.KEY_RELEASED ? "up  " : "typed",
          event.getKeyCode(), KeyEvent.getKeyText(event.getKeyCode()), (int) event.getKeyChar(),
          event.getKeyChar() == KeyEvent.CHAR_UNDEFINED ? "none" : String.valueOf(event.getKeyChar()),
          KeyEvent.getModifiersExText(event.getModifiersEx()));
    }
    // A key let go always reaches the machine: pressed before a dialog opened and released in it, it stayed down.
    if (somebodyIsWriting() && event.getID() != KeyEvent.KEY_RELEASED) return false;
    return emulator.machineBeingUsed().filter(machine -> {
      KeyListener keys = machine.keys();
      if (keys == null) return false;
      switch (event.getID()) {
        case KeyEvent.KEY_PRESSED -> keys.keyPressed(event);
        case KeyEvent.KEY_RELEASED -> keys.keyReleased(event);
        case KeyEvent.KEY_TYPED -> keys.keyTyped(event);
        default -> { }
      }
      // Ctrl is the Spectrum's Symbol Shift: with the machine in front, Ctrl+L is "=" and not the menu's Load State.
      return event.isControlDown() && machine.frame().filter(JInternalFrame::isSelected).isPresent();
    }).isPresent();
  }

  /**
   * Whether the keys belong to somebody writing rather than to a machine: a box being typed in,
   * a list being chosen from, or a dialog that has taken the keyboard for itself.
   */
  private static boolean somebodyIsWriting() {
    KeyboardFocusManager focus = KeyboardFocusManager.getCurrentKeyboardFocusManager();
    Window window = focus.getFocusedWindow();
    if (window instanceof Dialog dialog && dialog.isModal()) return true;
    Component owner = focus.getFocusOwner();
    return owner instanceof javax.swing.text.JTextComponent
        || owner instanceof JComboBox<?> list && (list.isEditable() || list.isPopupVisible());
  }

  /** For the window the desk is put in. */
  public JMenuBar menus() {
    return workbench.menus();
  }

  /**
   * What the desk kept before the base kept it, taken once: the look it wore and where its window was. Those two are
   * plugdesk's now, and a desk opened for the first time after that would forget them.
   */
  private void adoptWhatTheBaseKeepsNow() {
    dev.plugdesk.desk.DeskConfiguration desk = dev.plugdesk.desk.DeskConfiguration.kept();
    if (desk.look == null) desk.look = config.getLookAndFeel();
    OOZxConfiguration.WindowState main = config.getMainWindowState();
    if (desk.place() == null && main != null && main.getWidth() > 0)
      desk.place(new Rectangle(main.getX(), main.getY(), main.getWidth(), main.getHeight()));
  }

  private final DeskSession kept = new KeptSession(this);

  /**
   * What was open when the desktop was last closed comes back. Not from the constructor: a machine
   * being rebuilt asks the desktop to take it, and the desktop is not there until it is built.
   */
  public void comeBack() {
    kept.comeBack();
  }

  /** Every window open, written down for the next start to find it as it was, whichever way the desk closes. */
  public void keepTheSession() {
    kept.write();
    emulator.closing();
  }

  private static final String PLUGINS = "Plugins";

  /** What this desk offers itself, each where it goes in the menus: the rest comes from the plugins. */
  private List<Action> offers() {
    List<Action> offers = new ArrayList<>(List.of(
        new Offering("File/Open...", "ctrl O", 100, this::openFile),
        new Offering("File/Quit", "ctrl Q", 400, () -> dev.plugdesk.desk.DeskWindow.close(this))));
    offers.addAll(recentFiles());
    offers.addAll(emulator.menus(offered));
    offers.add(pluginsWindow);
    offers.addAll(screens());
    return offers;
  }

  private List<Action> recentFiles() {
    List<Action> offers = new ArrayList<>();
    List<String> recent = config.getRecentFiles();
    for (int i = 0; i < recent.size(); i++) {
      String file = recent.get(i);
      offers.add(new Offering("File/Recent Files/" + Action.step(new java.io.File(file).getName()),
          i < 10 ? "ctrl " + (i + 1) % 10 : null, 200, () -> open(file)));
    }
    if (!recent.isEmpty()) offers.add(new Offering("File/Recent Files/Clear Recent Files", List.of(), 300, null, null, () -> {
      config.getRecentFiles().clear();
      config.save();
      workbench.changed();
    }));
    return offers;
  }

  /**
   * Does what an extension that was brought in offers, whatever it is: a window of the desk, a piece of equipment, a
   * tool of the machine in front, or a look.
   */
  private void doWhatIsOffered(dev.crystal.plugins.api.Offer offer) {
    workbench.offered().stream().filter(one -> offer.extension().equals(one.offeredBy())).findFirst().ifPresent(workbench::choose);
    emulator.use(offer.extension());
  }

  /** The kinds of television a machine is shown on, and its scan lines. */
  private List<dev.plugdesk.desk.Action> screens() {
    List<dev.plugdesk.desk.Action> offers = new java.util.ArrayList<>();
    String lead = screenDefault("tv", TvScreen.RGB_MONITOR.label());
    for (TvScreen tv : TvScreen.values())
      offers.add(new Offering("Window/TV/" + tv.label(), List.of(), 301, null, tv.label().equals(lead) || tv.name().equals(lead),
          () -> {
            setScreenDefault("tv", tv.label());
            workbench.changed();
          }));
    boolean scanLines = Double.parseDouble(screenDefault("scanlines", "0")) > 0;
    // Scan lines are a depth in the window, not a switch, so the shortcut ticks to a visible
    // amount and unticks to none rather than pretending there are only two states.
    offers.add(new Offering("Window/TV/Scan lines", List.of(), 401, null, scanLines,
        () -> {
          setScreenDefault("scanlines", scanLines ? "0" : "0.35");
          workbench.changed();
        }));
    return offers;
  }

  private record Offering(String path, List<KeyStroke> keys, int place, Icon icon, Boolean ticked, Runnable doing)
      implements Action {
    private Offering(String path, String key, int place, Runnable doing) {
      this(path, key == null ? List.of() : List.of(KeyStroke.getKeyStroke(key)), place, null, null, doing);
    }

    @Override
    public void run() {
      doing.run();
    }
  }

  /** Looks saved in an earlier run, put back where the windows look for them. */
  private void restoreKeptProfiles() {
    List<ScreenProfile> kept = new java.util.ArrayList<>();
    config.getKeptScreenProfiles().forEach((name, values) ->
        kept.add(new ScreenProfile(name, values, false)));
    ScreenSettings.setKeptProfiles(kept);
  }

  /** Changes one screen knob everywhere: in what new emulators start with, in the file and in the open windows. */
  @Override
  public void rememberScreen(String setting, String value) {
    setScreenDefault(setting, value);
  }

  private void setScreenDefault(String key, String value) {
    Map<String, String> defaults = new LinkedHashMap<>(config.getScreenDefaults());
    defaults.put(key, value);
    config.setScreenDefaults(defaults);
    config.save();
    ScreenSettings.setDefaults(defaults);
    emulator.screenChanged(key, value);
  }

  private String screenDefault(String key, String fallback) {
    return config.getScreenDefaults().getOrDefault(key, fallback);
  }

  @Override
  public void place(JInternalFrame window) {
    mdi.show(window.getTitle(), window, dev.plugdesk.desk.Window.Side.FREE);
  }

  @Override
  public void show(dev.plugdesk.desk.Window window) {
    workbench.show(window);
  }

  @Override
  public void changed() {
    somethingWasPluggedIn();
  }

  @Override
  public String nameOf(javax.swing.JComponent window) {
    String path = workbench.nameOf(mdi.shownIn(window));
    if (path != null) return path.equals(pluginsWindow.path()) ? PLUGINS
        : deskWindows().filter(kind -> kind.path().equals(path)).findFirst().map(DeskEquipment::name).orElse(path);
    return emulator.nameOf(window).orElse(null);
  }

  @Override
  public Optional<JInternalFrame> window(String name) {
    String path = PLUGINS.equals(name) ? pluginsWindow.path()
        : deskWindows().filter(kind -> kind.name().equals(name)).findFirst().map(DeskEquipment::path).orElse(name);
    return workbench.window(path).map(mdi::frameOf).or(() -> emulator.window(name));
  }

  private Stream<DeskEquipment> deskWindows() {
    return Plugins.found(DeskEquipment.class).stream();
  }

  @Override
  public EmulatorCore coreOf(java.awt.Component window) {
    return emulator.coreOf(window).orElse(null);
  }

  @Override
  public Emulator emulator() {
    return emulator;
  }

  @Override
  public OOZxConfiguration configuration() {
    return config;
  }

  @Override
  public JComponent component() {
    return this;
  }

  @Override
  public JDesktopPane area() {
    return desktop;
  }

  @Override
  public Optional<String> chooseStateToSave() {
    fileChooser.setCurrentDirectory(new java.io.File(config.getLastSaveStateDirectory()));
    return picked(fileChooser.showSaveDialog(component()), config::setLastSaveStateDirectory);
  }

  @Override
  public Optional<String> chooseStateToLoad() {
    fileChooser.setCurrentDirectory(new java.io.File(config.getLastLoadStateDirectory()));
    return picked(fileChooser.showOpenDialog(component()), config::setLastLoadStateDirectory);
  }

  private Optional<String> picked(int answer, java.util.function.Consumer<String> rememberDirectory) {
    if (answer != JFileChooser.APPROVE_OPTION) return Optional.empty();
    rememberDirectory.accept(fileChooser.getCurrentDirectory().getAbsolutePath());
    return Optional.of(fileChooser.getSelectedFile().getAbsolutePath());
  }

  @Override
  public Optional<JButton> more(Class<?> role, String tooltip) {
    List<Action> holes = offered.of(role);
    return Optional.of(holes).filter(any -> !any.isEmpty()).map(any -> workbench.more(any, tooltip));
  }

  @Override
  public void keepRecording(String url, String entry, String title) {
    if (url == null) {
      JOptionPane.showMessageDialog(this, "There is no recording open to keep.",
          "Favorites", JOptionPane.INFORMATION_MESSAGE);
      return;
    }
    String name = title == null ? url : title;
    boolean added = config.addFavorite(new OOZxConfiguration.Favorite(url, name, "RECORDING", null, entry));
    JOptionPane.showMessageDialog(this, added ? name + " is now a favourite."
        : name + " was already a favourite.", "Favorites", JOptionPane.INFORMATION_MESSAGE);
  }

  @Override
  public String choosePart(String label, java.util.List<String> parts) {
    if (parts.size() == 1) return parts.get(0);
    var question = new java.util.concurrent.FutureTask<>(() -> JOptionPane.showInputDialog(this,
        label + " has " + parts.size() + " parts. Which one?",
        "Open", JOptionPane.QUESTION_MESSAGE, null, parts.toArray(), parts.get(0)));
    if (SwingUtilities.isEventDispatchThread()) question.run();
    else SwingUtilities.invokeLater(question);
    try {
      return java.util.Optional.ofNullable(question.get()).orElseThrow(CancellationException::new).toString();
    } catch (InterruptedException | java.util.concurrent.ExecutionException unanswered) {
      throw new IllegalStateException(unanswered);
    }
  }

  /** The game of what was chosen, brought and asked which of its parts when there is more than one. */
  private TheGame chosen(String label, String where) throws java.io.IOException {
    TheGame game = Shelf.create().of(where, parts -> choosePart(label, parts));
    game.fileHandedTo(brought -> brought).toRealPath();
    return game;
  }

  @Override
  public Optional<TheGame> chooseRecording() throws java.io.IOException {
    fileChooser.setCurrentDirectory(new java.io.File(config.getLastOpenDirectory()));
    javax.swing.filechooser.FileFilter previous = fileChooser.getFileFilter();
    // Zips too: the archive serves much of its catalogue of recordings that way.
    var recordings = new javax.swing.filechooser.FileNameExtensionFilter("Recordings (*.rzx, *.zip)", "rzx", "zip");
    fileChooser.addChoosableFileFilter(recordings);
    fileChooser.setFileFilter(recordings);
    int answer = fileChooser.showOpenDialog(this);
    fileChooser.removeChoosableFileFilter(recordings);
    fileChooser.setFileFilter(previous);
    if (answer != JFileChooser.APPROVE_OPTION) return Optional.empty();
    config.setLastOpenDirectory(fileChooser.getCurrentDirectory().getAbsolutePath());
    java.io.File selected = fileChooser.getSelectedFile();
    return Optional.of(chosen(selected.getName(), selected.getPath()));
  }

  public void loadInNewEmulator(String path) {
    open(Shelf.create().of(path), () -> { });
  }

  @Override
  public <T> void decided(String whenItFails, java.util.concurrent.Callable<T> decide,
                       java.util.function.Consumer<T> then) {
    working(true);
    new SwingWorker<T, Void>() {
      @Override
      protected T doInBackground() throws Exception {
        return unlessDeclined(this, decide);
      }

      @Override
      protected void done() {
        working(false);
        try {
          if (!isCancelled()) java.util.Optional.ofNullable(get()).ifPresent(then);
        } catch (Exception itWouldNot) {
          JOptionPane.showMessageDialog(ZXSpectrumDesktopApp.this,
              whenItFails + "\n\n" + Widgets.reason(itWouldNot), "Not done", JOptionPane.ERROR_MESSAGE);
        }
      }
    }.execute();
  }

  /** The wait pointer over the whole application, for work nobody can see yet. */
  private void working(boolean busy) {
    java.awt.Window window = SwingUtilities.getWindowAncestor(this);
    java.awt.Component root = window == null ? this : window;
    root.setCursor(java.awt.Cursor.getPredefinedCursor(busy ? java.awt.Cursor.WAIT_CURSOR : java.awt.Cursor.DEFAULT_CURSOR));
    if (root instanceof javax.swing.RootPaneContainer panes) {
      panes.getGlassPane().setCursor(root.getCursor());
      panes.getGlassPane().setVisible(busy);
    }
  }

  /** A file from whoever is in front, remembering where they were looking. */
  @Override
  public java.io.File choose(String what) {
    fileChooser.setDialogTitle(what);
    fileChooser.setCurrentDirectory(new java.io.File(config.getLastOpenDirectory()));
    if (fileChooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return null;
    config.setLastOpenDirectory(fileChooser.getCurrentDirectory().getAbsolutePath());
    return fileChooser.getSelectedFile();
  }

  /**
   * Looks said of the screen and the effects there are, handed to whoever cannot go looking for them.
   * <p>
   * The screen knows about pictures and windows and nothing about jars, so it is told what
   * there is instead of asking. Said again whenever that changes.
   */
  private void whatThereIs() {
    ScreenSettings.thereAre(List.copyOf(Plugins.found(ScreenEffect.class)));
  }

  /**
   * Los menus se rearman cuando cambia lo enchufado, lo diga la ventana de plugins o lo haga
   * alguien por codigo: quien los maneja avisa, asi que no hay que preguntarle a cada rato.
   */
  private final AutoCloseable whileItChanges = Plugins.managing()
      .onChange(() -> javax.swing.SwingUtilities.invokeLater(this::somethingWasPluggedIn));

  {
    Plugins.whenHeld(leaving -> kept.putMachinesAway());
    Plugins.whenCatalogArrives(() -> SwingUtilities.invokeLater(() -> offered.look(workbench::changed)));
  }

  /** Said once the folder changed: the menus offer what is there now, and only that. */
  public void somethingWasPluggedIn() {
    whatThereIs();
    emulator.plugged();
    workbench.changed();
    kept.again();
    // What could not be done before may be done now, so it is worth saying again if it is not.
    TellsThePerson.thatMayHaveChanged();
    offered.look(workbench::changed);
  }

  /** Every window on the desk, from the back to the front, which is the order they are kept and brought back in. */
  public List<JInternalFrame> backToFront() {
    return List.of(desktop.getAllFrames()).reversed();
  }

  @Override
  public List<WindowState> bringBack(Session session, List<WindowState> kept) {
    List<WindowState> packed = kept.stream().filter(state -> config.getSnapshot(state.getSnapshotId()) != null).toList();
    List<WindowState> shut = packed.stream().filter(state -> !reopenPacked(state)).toList();
    return Stream.concat(shut.stream(),
        Desk.super.bringBack(session, kept.stream().filter(state -> !packed.contains(state)).toList()).stream()).toList();
  }

  /** A machine kept in the configuration itself goes back where it was; false where nothing here reopens it. */
  private boolean reopenPacked(OOZxConfiguration.WindowState windowState) {
    Optional<? extends JInternalFrame> reopened = emulator.reopen(windowState);
    reopened.filter(window -> windowState.getWidth() > 0).ifPresent(window ->
        window.setBounds(windowState.getX(), windowState.getY(), windowState.getWidth(), windowState.getHeight()));
    return reopened.isPresent();
  }

  @Override
  public void sayItDidNotComeBack(WindowState machine, String notice) {
    kept.offerToForget(notice, machine);
  }
}
