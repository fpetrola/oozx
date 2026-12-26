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

package com.fpetrola.oozx.speccy.config;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fpetrola.oozx.games.*;
import dev.plugdesk.app.Configuration;
import dev.plugdesk.app.Section;

import java.beans.Transient;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Section(value = "desktop", wasTheWholeFile = true)
public class OOZxConfiguration implements Configuration.Saves, KeepsGames {
  /** Null until a chooser has been somewhere: the home directory is a fact about this machine, not one to write down. */
  @JsonProperty
  private String lastOpenDirectory;
  @JsonProperty
  private String lastLoadStateDirectory;
  @JsonProperty
  private String lastSaveStateDirectory;
  private List<String> recentFiles = new ArrayList<>();
  private List<Favorite> favorites = new ArrayList<>();
  /** The folders this machine's games are looked for in. */
  @JsonProperty
  private List<String> gameFolders = new ArrayList<>();
  /** The ones inside those that are not being taken into account, which is usually none. */
  @JsonProperty
  private List<String> skippedFolders = new ArrayList<>();
  /** The theme chosen from the Look&Feel menu, by its name, or null for whatever starts up. */
  private String lookAndFeel;
  /** Plain text by knob key, so a file of another version still opens. */
  private Map<String, String> screenDefaults = new LinkedHashMap<>();
  private boolean turboByDefault;
  /** Saved looks by name, as plain text: a renamed knob costs that knob and not the profile. */
  private Map<String, Map<String, String>> keptScreenProfiles = new LinkedHashMap<>();
  private List<WindowState> openWindows = new ArrayList<>();
  private WindowState mainWindowState;
  private Map<String, String> snapshots = new HashMap<>();
  private Map<String, SnapshotHistoryEntry> snapshotHistory = new LinkedHashMap<>();
  private static final int MAX_RECENT_FILES = 10;
  private static final int MAX_SNAPSHOT_HISTORY = 20;

  /** Unknown fields are ignored: refusing them would start with an empty configuration and lose everything kept. */
  private static final ObjectMapper mapper = new ObjectMapper()
      .configure(com.fasterxml.jackson.databind.DeserializationFeature
          .FAIL_ON_UNKNOWN_PROPERTIES, false);
  
  private Runnable onHistoryChanged;
  private Runnable onFavoritesChanged = () -> { };

  /** Read with the mapper the file goes through, so a test of an older file proves the real thing. */
  public static OOZxConfiguration read(String json) throws IOException {
    return mapper.readValue(json, OOZxConfiguration.class);
  }

  /** Where this section came from, so that saving it saves that file. */
  @JsonIgnore
  public Configuration configuration;

  @Override
  public void savedBy(Configuration configuration) {
    this.configuration = configuration;
  }

  public void save() {
    cleanOrphanSnapshots();
    if (configuration != null)
      configuration.save();
  }

  public void addRecentFile(String filePath) {
    recentFiles.remove(filePath);
    recentFiles.add(0, filePath);
    if (recentFiles.size() > MAX_RECENT_FILES) {
      recentFiles = new ArrayList<>(recentFiles.subList(0, MAX_RECENT_FILES));
    }
    save();
  }

  @JsonIgnore
  public String getLastOpenDirectory() {
    return lastOpenDirectory == null ? System.getProperty("user.home") : lastOpenDirectory;
  }

  public void setLastOpenDirectory(String lastOpenDirectory) {
    this.lastOpenDirectory = lastOpenDirectory;
  }

  @JsonIgnore
  public String getLastLoadStateDirectory() {
    return lastLoadStateDirectory == null ? System.getProperty("user.home") : lastLoadStateDirectory;
  }

  public void setLastLoadStateDirectory(String lastLoadStateDirectory) {
    this.lastLoadStateDirectory = lastLoadStateDirectory;
  }

  @JsonIgnore
  public String getLastSaveStateDirectory() {
    return lastSaveStateDirectory == null ? System.getProperty("user.home") : lastSaveStateDirectory;
  }

  public void setLastSaveStateDirectory(String lastSaveStateDirectory) {
    this.lastSaveStateDirectory = lastSaveStateDirectory;
  }

  public Map<String, String> getScreenDefaults() {
    return screenDefaults;
  }

  public void setScreenDefaults(Map<String, String> screenDefaults) {
    this.screenDefaults = screenDefaults;
  }

  public boolean isTurboByDefault() {
    return turboByDefault;
  }

  public void setTurboByDefault(boolean turboByDefault) {
    this.turboByDefault = turboByDefault;
  }

  public Map<String, Map<String, String>> getKeptScreenProfiles() {
    return keptScreenProfiles;
  }

  public void setKeptScreenProfiles(Map<String, Map<String, String>> keptScreenProfiles) {
    this.keptScreenProfiles = keptScreenProfiles;
  }

  public String getLookAndFeel() {
    return lookAndFeel;
  }

  public void setLookAndFeel(String lookAndFeel) {
    this.lookAndFeel = lookAndFeel;
  }

  public List<String> getGameFolders() {
    return gameFolders;
  }

  public void setGameFolders(List<String> gameFolders) {
    this.gameFolders = gameFolders;
  }

  /** Keeps one entry per folder, and drops one that is inside another already being looked at. */
  public boolean addGameFolder(String folder) {
    if (gameFolders.stream().anyMatch(kept -> folder.equals(kept) || folder.startsWith(kept + File.separator))) return false;
    gameFolders.removeIf(kept -> kept.startsWith(folder + File.separator));
    gameFolders.add(folder);
    save();
    return true;
  }

  public List<String> getSkippedFolders() {
    return skippedFolders;
  }

  public void setSkippedFolders(List<String> skippedFolders) {
    this.skippedFolders = skippedFolders;
  }

  /** Whether a folder counts, which it does unless it or one it is inside was turned off. */
  public boolean takesIntoAccount(String folder) {
    return skippedFolders.stream()
        .noneMatch(skipped -> folder.equals(skipped) || folder.startsWith(skipped + File.separator));
  }

  public void takeIntoAccount(String folder, boolean taken) {
    skippedFolders.remove(folder);
    if (!taken) {
      skippedFolders.add(folder);
    } else {
      // Turning a folder back on turns on whatever was turned off inside it, which is the only
      // reading of the box that matches what it then shows.
      skippedFolders.removeIf(skipped -> skipped.startsWith(folder + File.separator));
    }
    save();
  }

  public List<Favorite> getFavorites() {
    return favorites;
  }

  public void setFavorites(List<Favorite> favorites) {
    this.favorites = favorites;
  }

  /** Keeps one entry per source and part; by the source alone, every part of it counts. */
  public boolean addFavorite(Favorite favorite) {
    if (favorites.stream().anyMatch(favorite::opensTheSameAs)) return false;
    favorites.add(favorite);
    favoritesChanged();
    return true;
  }

  private void favoritesChanged() {
    save();
    onFavoritesChanged.run();
  }

  @Override
  public boolean keep(TheGame game, String title) {
    Optional<TheGame.InTheCatalogue> known = game.inTheCatalogue();
    Favorite favorite = new Favorite(game.origin(), title, "GAME",
        known.map(TheGame.InTheCatalogue::id).orElse(null), game.part().orElse(null));
    favorite.machine = game.machine().orElse(null);
    return keepOrTeach(favorite, known.map(TheGame.InTheCatalogue::title).orElse(null));
  }

  @Override
  public boolean keeps(KeptGame kept) {
    return favorites.stream().anyMatch(asFavorite(kept)::opensTheSameAs);
  }

  @Override
  public boolean keep(KeptGame kept) {
    Favorite favorite = asFavorite(kept);
    return keepOrTeach(favorite, favorite.gameId == null ? null : favorite.title);
  }

  private boolean keepOrTeach(Favorite favorite, String catalogueTitle) {
    if (addFavorite(favorite)) return true;
    favorites.stream().filter(favorite::opensTheSameAs).findFirst()
        .filter(already -> already.learns(favorite, catalogueTitle)).ifPresent(learnt -> favoritesChanged());
    return false;
  }

  @Override
  public void forget(KeptGame kept) {
    if (favorites.removeIf(asFavorite(kept)::opensTheSameAs)) favoritesChanged();
  }

  /** Read as it is written, where an entry of the history names what a favourite names: no asking what it is. */
  private static Favorite asFavorite(KeptGame kept) {
    Favorite same = mapper.convertValue(kept, Favorite.class);
    Objects.requireNonNull(same.source, "nothing to open in " + kept);
    return same;
  }

  public List<String> getRecentFiles() {
    return recentFiles;
  }

  public void setRecentFiles(List<String> recentFiles) {
    this.recentFiles = recentFiles;
  }

  public List<WindowState> getOpenWindows() {
    return openWindows;
  }

  public void setOpenWindows(List<WindowState> openWindows) {
    this.openWindows = openWindows;
  }

  public WindowState getMainWindowState() {
    return mainWindowState;
  }

  public void setMainWindowState(WindowState mainWindowState) {
    this.mainWindowState = mainWindowState;
  }

  public Map<String, String> getSnapshots() {
    return snapshots;
  }

  public void setSnapshots(Map<String, String> snapshots) {
    this.snapshots = snapshots;
  }

  public Map<String, SnapshotHistoryEntry> getSnapshotHistory() {
    return snapshotHistory;
  }

  public void setSnapshotHistory(Map<String, SnapshotHistoryEntry> snapshotHistory) {
    this.snapshotHistory = snapshotHistory;
  }

  public void setOnFavoritesChanged(Runnable callback) {
    this.onFavoritesChanged = callback == null ? () -> { } : callback;
  }

  public void setOnHistoryChanged(Runnable callback) {
    this.onHistoryChanged = callback;
  }

  @Override
  public void played(TheGame game, String title) {
    SnapshotHistoryEntry entry = new SnapshotHistoryEntry(title, game.origin(), System.currentTimeMillis());
    entry.gameId = game.inTheCatalogue().map(TheGame.InTheCatalogue::id).orElse(null);
    entry.machine = game.machine().orElse(null);
    entry.part = game.part().orElse(null);
    note(entry);
  }

  /** One entry per file, the last noted at the end: the first one is the one dropped. */
  private void note(SnapshotHistoryEntry entry) {
    String key = new File(entry.getFilePath()).getAbsolutePath();
    snapshotHistory.remove(key);
    snapshotHistory.put(key, entry);

    if (snapshotHistory.size() > MAX_SNAPSHOT_HISTORY) {
      snapshotHistory.remove(snapshotHistory.keySet().iterator().next());
    }
    save();

    if (onHistoryChanged != null) onHistoryChanged.run();
  }

  /** Runs before every save so a file removed elsewhere does not linger in the snapshot map forever. */
  private void cleanOrphanSnapshots() {
    snapshots.keySet().retainAll(Stream.concat(snapshotHistory.values().stream().map(SnapshotHistoryEntry::getInitialStateId),
        openWindows.stream().map(WindowState::getSnapshotId)).filter(Objects::nonNull).collect(Collectors.toSet()));
  }

  public String getSnapshot(String snapshotId) {
    return snapshots.get(snapshotId);
  }

  public static class SnapshotHistoryEntry implements KeptGame {
    @JsonProperty
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String gameId, machine, part;
    private String gameName;
    private String filePath;
    private long loadedTime;
    private String initialStateId;

    public SnapshotHistoryEntry() {
    }

    public SnapshotHistoryEntry(String gameName, String filePath, long loadedTime) {
      this(gameName, filePath, loadedTime, null);
    }

    public SnapshotHistoryEntry(String gameName, String filePath, long loadedTime, String initialStateId) {
      this.gameName = gameName;
      this.filePath = filePath;
      this.loadedTime = loadedTime;
      this.initialStateId = initialStateId;
    }

    public String getGameName() {
      return gameName;
    }

    public void setGameName(String gameName) {
      this.gameName = gameName;
    }

    public String getFilePath() {
      return filePath;
    }

    public void setFilePath(String filePath) {
      this.filePath = filePath;
    }

    public long getLoadedTime() {
      return loadedTime;
    }

    public void setLoadedTime(long loadedTime) {
      this.loadedTime = loadedTime;
    }

    public String getInitialStateId() {
      return initialStateId;
    }

    public void setInitialStateId(String initialStateId) {
      this.initialStateId = initialStateId;
    }

    @Override
    public TheGame on(Shelf shelf, Function<List<String>, String> ask) {
      return asFavorite(this).on(shelf, ask);
    }

    @Override
    public KeptGame onMachine(String machine) {
      return asFavorite(this).onMachine(machine);
    }

    @Transient
    public String getDisplayName() {
      return gameName + " (" + new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm").format(new java.util.Date(loadedTime)) + ")";
    }
  }

  /** A game kept to play again: what the launcher opens, a URL or a path, rather than the page of the game. */
  public static class Favorite implements KeptGame {
    /** What the launcher opens: a URL or a local path. */
    @JsonAlias("filePath")
    private String source;
    @JsonAlias("gameName")
    private String title;
    /** GAME goes to the emulator, RECORDING to the RZX player. */
    private String kind = "GAME";
    /** The ZXInfo id when it came from a search, so the entry can be looked up again. */
    private String gameId;
    /** The file inside the zip that was played, when there were several. */
    @JsonAlias("part")
    private String entry;
    /** The emulator's name of the machine the catalogue says it is for. */
    @JsonProperty
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String machine;

    public Favorite() {
    }

    public Favorite(String source, String title, String kind, String gameId) {
      this(source, title, kind, gameId, null);
    }

    public Favorite(String source, String title, String kind, String gameId, String entry) {
      this.source = source;
      this.title = title;
      this.kind = kind;
      this.gameId = gameId;
      this.entry = entry;
    }

    /** Not a property: written out, it could not be read back. */
    @JsonIgnore
    public boolean isRecording() {
      return "RECORDING".equals(kind);
    }

    @Override
    public TheGame on(Shelf shelf, Function<List<String>, String> ask) {
      Function<List<String>, String> which = parts -> entry != null && parts.contains(entry) ? entry : ask.apply(parts);
      return (gameId == null ? shelf.of(source, which)
          : shelf.of(source, which, TheGame.InTheCatalogue.of(gameId, title, Optional.ofNullable(machine)))).onMachine(machine);
    }

    @Override
    public KeptGame onMachine(String machine) {
      Favorite same = asFavorite(this);
      same.machine = machine;
      return same;
    }

    private boolean opensTheSameAs(Favorite other) {
      return source.equals(other.source) && Objects.equals(entry, other.entry);
    }

    private boolean learns(Favorite other, String catalogueTitle) {
      List<String> before = Arrays.asList(gameId, title, machine);
      gameId = Objects.toString(other.gameId, gameId);
      title = Objects.toString(catalogueTitle, title);
      machine = Objects.toString(other.machine, machine);
      return !before.equals(Arrays.asList(gameId, title, machine));
    }

    public String getSource() {
      return source;
    }

    public void setSource(String source) {
      this.source = source;
    }

    public String getTitle() {
      return title;
    }

    public void setTitle(String title) {
      this.title = title;
    }

    public String getKind() {
      return kind;
    }

    public void setKind(String kind) {
      this.kind = kind;
    }

    public String getEntry() {
      return entry;
    }

    public void setEntry(String entry) {
      this.entry = entry;
    }

    public String getGameId() {
      return gameId;
    }

    public void setGameId(String gameId) {
      this.gameId = gameId;
    }
  }

  public static class WindowState {
    private String type;
    private int x;
    private int y;
    private int width;
    private int height;
    private String filePath;
    private String snapshotId;
    /** What the session says the window is and has inside, which the desk keeps without reading. */
    private Map<String, String> inside;
    /** Maximised or minimised, over the place above, which is where it goes back to. */
    private boolean maximum;
    private boolean icon;

    public WindowState() {
    }

    public Map<String, String> getInside() {
      return inside;
    }

    public void setInside(Map<String, String> inside) {
      this.inside = inside;
    }

    public boolean isMaximum() {
      return maximum;
    }

    public void setMaximum(boolean maximum) {
      this.maximum = maximum;
    }

    public boolean isIcon() {
      return icon;
    }

    public void setIcon(boolean icon) {
      this.icon = icon;
    }

    public WindowState(String type, int x, int y, int width, int height) {
      this.type = type;
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
    }

    public String getType() {
      return type;
    }

    public void setType(String type) {
      this.type = type;
    }

    public int getX() {
      return x;
    }

    public void setX(int x) {
      this.x = x;
    }

    public int getY() {
      return y;
    }

    public void setY(int y) {
      this.y = y;
    }

    public int getWidth() {
      return width;
    }

    public void setWidth(int width) {
      this.width = width;
    }

    public int getHeight() {
      return height;
    }

    public void setHeight(int height) {
      this.height = height;
    }

    public String getFilePath() {
      return filePath;
    }

    public void setFilePath(String filePath) {
      this.filePath = filePath;
    }

    public String getSnapshotId() {
      return snapshotId;
    }

    public void setSnapshotId(String snapshotId) {
      this.snapshotId = snapshotId;
    }
  }
}
