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

package com.fpetrola.oozx.speccy.media;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.io.*;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.net.URLDecoder;
import java.util.stream.Stream;
import java.util.zip.*;

public class DownloadAndUnzip implements Download {
  private static final Map<Path, Object> READING = new ConcurrentHashMap<>();
  private static final Pattern ESCAPED = Pattern.compile("(%(?!00)\\p{XDigit}{2})+");
  private final String url;
  private final Path place;
  private final boolean zip;
  private final Path held;

  DownloadAndUnzip(String url) {
    this.url = url;
    place = placeFor(url);
    zip = isZip(url);
    held = place.resolveSibling(place.getFileName() + ".held");
  }

  /**
   * Fetches whatever is at a URL into a folder of the caller's and returns what to load: a zip is unpacked and the entry
   * worth loading chosen, anything else is written as it comes. The catalogue builder keeps each game's image with the game.
   */
  public static Path fetch(String url, Path into) throws IOException {
    return chooseLoadable(fetchAll(url, into));
  }

  @Override
  public Optional<Path> onThisDisk() {
    if (!url.regionMatches(true, 0, "file:", 0, 5))
      return url.contains("://") ? Optional.empty() : Optional.of(Path.of(url));
    String written = url.substring(5).replaceFirst("^(?i)//localhost(?=/)", "");
    Path asWritten = new File(written).toPath();
    String unescaped = ESCAPED.matcher(written)
        .replaceAll(run -> Matcher.quoteReplacement(URLDecoder.decode(run.group(), StandardCharsets.UTF_8)));
    return Optional.of(Files.exists(asWritten) ? asWritten : new File(unescaped).toPath());
  }

  @Override
  public List<Path> brought() throws IOException {
    synchronized (READING.computeIfAbsent(place, taken -> new Object())) {
      List<Path> kept = kept();
      if (!kept.isEmpty()) return inOrder(kept.stream());
      if (!zip) return fetchAll(url, place.getParent());
      Files.createDirectories(place);
      Files.write(held, List.of());
      List<Path> all = unzipAll(url, place);
      Files.write(held, all.stream().map(file -> place.relativize(file).toString()).toList());
      return inOrder(all.stream());
    }
  }

  @Override
  public boolean isHere() {
    try {
      return onThisDisk().map(Files::exists).orElse(!kept().isEmpty());
    } catch (IOException | UncheckedIOException cannotBeKnown) {
      System.err.println("Taken as not here: " + cannotBeKnown);
      return false;
    }
  }

  /** What an address brought and is still worth having; nothing for a file of this disk, read every time. */
  private List<Path> kept() throws IOException {
    if (onThisDisk().isPresent()) return List.of();
    if (!zip) return Files.isRegularFile(place) ? List.of(place) : List.of();
    boolean noted = Files.exists(held);
    if (!noted && !Files.isDirectory(place)) return List.of();
    try (Stream<Path> files = noted ? Files.readAllLines(held).stream().map(place::resolve) : Files.walk(place)) {
      List<Path> all = files.filter(Files::isRegularFile).toList();
      return worthListing(all.stream()).isEmpty() ? List.of() : all;
    }
  }

  private static List<Path> worthListing(Stream<Path> files) {
    return inOrder(files.filter(file -> loadable(file.getFileName().toString())));
  }

  private static List<Path> inOrder(Stream<Path> files) {
    return files.sorted(Comparator.comparing((Path file) -> file.getFileName().toString()).thenComparing(Function.identity()))
        .toList();
  }

  public static List<Path> fetchAll(String url, Path into) throws IOException {
    Files.createDirectories(into);
    if (isZip(url)) return worthListing(unzipAll(url, into).stream());
    Path file = into.resolve(nameOf(url).isEmpty() ? "download" : nameOf(url));
    replaceIfChanged(file, downloadFile(new URL(url)));
    return List.of(file);
  }

  private static boolean isZip(String url) {
    return url.toLowerCase().endsWith(".zip") || nameOf(url).toLowerCase().endsWith(".zip");
  }

  /**
   * Under ~/.oozx/downloads, by host and then the path as it reads, so the folders say where each thing came from.
   * A zip is a folder of its name with its entries inside; what a query asks for goes in a folder of its own.
   */
  public static Path placeFor(String url) {
    String host = "disk";
    String path = url;
    String query = null;
    try {
      URI address = new URI(url);
      if (address.getHost() != null) host = address.getHost();
      if (address.getPath() != null) path = address.getPath();
      query = address.getRawQuery();
    } catch (URISyntaxException unescaped) {
      String[] parts = url.replaceFirst("^[a-zA-Z]+://", "").split("\\?", 2);
      path = parts[0];
      if (parts.length > 1) query = parts[1];
    }
    Path place = dev.plugdesk.app.Configuration.home().toPath().resolve("downloads").resolve(host);
    for (String segment : path.split("/")) {
      if (!segment.isEmpty() && !segment.equals(".") && !segment.equals("..")) place = place.resolve(segment);
    }
    if (nameOf(url).isEmpty()) place = place.resolve("download");
    return query == null ? place : place.resolveSibling(folderFor(query)).resolve(place.getFileName());
  }

  private static String folderFor(String query) {
    String spelt = URLEncoder.encode(query, StandardCharsets.UTF_8).replace("*", "%2A");
    return "query-" + (spelt.length() > 100 ? UUID.nameUUIDFromBytes(query.getBytes(StandardCharsets.UTF_8)) : spelt);
  }

  /** The whole archive is read before any of it is written, so one that arrived broken leaves nothing behind. */
  private static List<Path> unzipAll(String zipUrl, Path extractTo) throws IOException {
    Path packed = Files.createTempFile("oozx", ".zip");
    try {
      Files.write(packed, downloadFile(new URL(zipUrl)));
      Map<Path, byte[]> entries = new LinkedHashMap<>();
      try (ZipFile zip = new ZipFile(packed.toFile())) {
        for (ZipEntry entry : Collections.list(zip.entries())) {
          Path filePath = extractTo.resolve(entry.getName()).normalize();
          if (!filePath.startsWith(extractTo)) throw new IOException("Entrada ZIP maliciosa: " + entry.getName());
          if (entry.isDirectory()) continue;
          try (InputStream in = zip.getInputStream(entry)) {
            entries.put(filePath, in.readAllBytes());
          }
        }
      }
      for (Map.Entry<Path, byte[]> entry : entries.entrySet()) replaceIfChanged(entry.getKey(), entry.getValue());
      return List.copyOf(entries.keySet());
    } finally {
      Files.delete(packed);
    }
  }

  private static void replaceIfChanged(Path file, byte[] content) throws IOException {
    if (Files.isRegularFile(file) && Arrays.equals(Files.readAllBytes(file), content)) return;
    Files.createDirectories(file.getParent());
    Path fresh = file.resolveSibling(UUID.randomUUID() + ".writing");
    try {
      Files.write(fresh, content);
      Files.move(fresh, file, StandardCopyOption.ATOMIC_MOVE);
    } finally {
      Files.deleteIfExists(fresh);
    }
  }

  /**
   * The file to load out of a zip's entries. Not the first one: that is whatever order the archive has, which may be a
   * 128K tape for a 48K machine, or a Makefile.
   */
  public static Path chooseLoadable(List<Path> entries) {
    return preferred(entries, entry -> entry.getFileName().toString());
  }

  /**
   * Picks the best of several candidates by name, or null when none is loadable. The one choice both among the files
   * ZXDB lists for a game and among the entries of the zip that comes back, so the two cannot disagree.
   */
  public static <T> T preferred(List<T> candidates, Function<T, String> nameOf) {
    T best = null;
    int bestScore = Integer.MIN_VALUE;
    for (T candidate : candidates) {
      int score = scoreOf(nameOf.apply(candidate));
      if (score > bestScore) {
        bestScore = score;
        best = candidate;
      }
    }
    return bestScore <= UNLOADABLE ? null : best;
  }

  /** The same candidates, best first by the same rule, so the list a person sees cannot disagree with the pick. */
  public static <T> List<T> byPreference(List<T> candidates, Function<T, String> nameOf) {
    List<T> ordered = new ArrayList<>(candidates);
    ordered.sort((one, other) -> Integer.compare(scoreOf(nameOf.apply(other)),
        scoreOf(nameOf.apply(one))));
    return ordered;
  }

  /** Whether this is something the emulator can open at all, by the one rule that decides it. */
  public static boolean loadable(String fileName) {
    return scoreOf(fileName) != UNLOADABLE;
  }

  private static final int UNLOADABLE = Integer.MIN_VALUE + 1;

  /**
   * Whether this is a snapshot: one of the three the emulator reads on its own, or one a plugged
   * format reads, asked of them so a format plugged in later counts at once.
   */
  private static boolean aSnapshot(String name) {
    return name.endsWith(".z80") || name.endsWith(".sna") || name.endsWith(".szx")
        || dev.plugdesk.app.Plugins.found(com.fpetrola.oozx.speccy.modules.snapshot.SnapshotFormat.class).stream()
        .anyMatch(format -> format.reads(new File(name)));
  }

  @Override
  public String nameInside() {
    return unzipped(nameOf(url));
  }

  private static String unzipped(String name) {
    return name.toLowerCase().endsWith(".zip") ? name.substring(0, name.length() - 4) : name;
  }

  private static int scoreOf(String fileName) {
    // A URL carries TOSEC's brackets escaped, and the rules below read the name, not the escaping.
    String path = fileName.toLowerCase().replace("%5b", "[");
    // ZXDB puts what it is not allowed to hand out under /denied/. Such a file is still the kind
    // of thing that could be loaded, so it is not rejected here - it is simply the last resort,
    // behind anything that will actually come down.
    int denied = available(path) ? 0 : 50;
    String name = path.substring(path.lastIndexOf('/') + 1);
    name = unzipped(name);
    int score;
    if (name.endsWith(".rzx")) {
      score = 40; // a recording: a zip holding one holds nothing else worth loading
    } else if (aSnapshot(name)) {
      score = 30; // a snapshot loads instantly and cannot fail on tape timing
    } else if (name.endsWith(".tzx")) {
      score = 22; // a TZX can say which machine it wants, and keeps a loader's timing; a TAP neither
    } else if (name.endsWith(".tap")) {
      score = 20;
    } else if (name.endsWith(".csw")) {
      score = 10;
    } else {
      return UNLOADABLE; // not something the emulator can load at all
    }
    score -= denied;

    // The emulator boots a 48K machine, so a 48K variant beats a 128K one.
    if (name.contains("128")) {
      score -= 5;
    }
    if (name.contains("48")) {
      score += 5;
    }
    // Not the plain dump: ZXDB says so in words, TOSEC in brackets - [a2], [h Byte Rus], [tr ru],
    // [m tzxtools]. What somebody translated or hung a trainer on is another program and not
    // another file of the same one, so it outweighs any preference between formats.
    if (name.contains("different") || name.contains("alternate") || name.contains("[")) {
      score -= 25;
    }
    return score;
  }

  /** A download that did not happen, with a sentence worth showing someone: the URL and a status number say nothing. */
  public static class DownloadFailed extends IOException {
    public DownloadFailed(String message) {
      super(message);
    }
  }

  public static byte[] downloadFile(URL url) throws IOException {
    URLConnection connection = url.openConnection();
    connection.setConnectTimeout(20_000);
    connection.setReadTimeout(60_000);
    // Archives that publish ROMs hang up on a request that does not say who is asking.
    connection.setRequestProperty("User-Agent", "oozx (ZX Spectrum emulator)");
    try {
      connection.connect();
    } catch (IOException unreachable) {
      throw new DownloadFailed(cannotReach(url, unreachable));
    }
    int status = statusOf(connection);
    if (status / 100 != 2) {
      throw new DownloadFailed(refusal(url, status));
    }
    // A page that says it is missing, or asks for something, answers 200 like the file would.
    String type = String.valueOf(connection.getContentType()).toLowerCase();
    try (InputStream in = connection.getInputStream()) {
      byte[] body = in.readAllBytes();
      long announced = connection.getContentLengthLong();
      if (announced >= 0 && body.length != announced) throw new DownloadFailed(url.getHost() + " cut " + nameOf(url) + " short");
      // Some hosts label every file text/html, so a page also has to begin like one.
      if (type.startsWith("text/html") && !nameOf(url.toString()).matches("(?i)(.*\\.html?)?")
          && new String(body, StandardCharsets.ISO_8859_1).matches("(?s)(\u00ef\u00bb\u00bf)?\\s*<.*")) {
        throw new DownloadFailed(url.getHost() + " sent a web page instead of " + nameOf(url));
      }
      return body;
    } catch (java.net.SocketTimeoutException timeout) {
      throw new DownloadFailed(url.getHost() + " stopped sending " + nameOf(url) + " partway through");
    }
  }

  /** What the other end answered, by the status line a web server answers with; a file on disk answers none, and is there. */
  private static int statusOf(URLConnection connection) {
    String line = connection.getHeaderField(0);
    return line == null || !line.startsWith("HTTP/") ? 200 : Integer.parseInt(line.split(" ")[1]);
  }

  /** In words: whether the archive said 403 or 404 changes nothing the person can do. */
  private static String refusal(URL url, int status) {
    String file = nameOf(url);
    String host = url.getHost();
    return switch (status) {
      case 401, 403 -> file + " is not available: " + host + " is not allowed to hand it out";
      case 404, 410 -> file + " is not available from " + host + " any more";
      case 429 -> host + " is asking for fewer requests just now - worth another go in a minute";
      default -> status / 100 == 5
          ? host + " has a problem of its own and could not send " + file
          : host + " answered HTTP " + status + " for " + file;
    };
  }

  /**
   * Whether this one can be expected to come down at all. ZXDB keeps what it may not distribute
   * under /denied/, so this is known before anything is tried; an entry left with only those is
   * offered its TOSEC files instead.
   */
  public static boolean available(String fileName) {
    return fileName != null && !fileName.toLowerCase().contains("/denied/");
  }

  private static String cannotReach(URL url, IOException failure) {
    if (failure instanceof java.net.UnknownHostException) {
      return "there is no answer for " + url.getHost() + " - the name does not resolve, so this looks like being offline";
    }
    if (failure instanceof java.net.SocketTimeoutException) {
      return url.getHost() + " did not answer in time";
    }
    return url.getHost() + " could not be reached: " + failure.getMessage();
  }

  /** What the thing at a URL or a path is called, as it reads and not as a URL spells it: without the escaping. */
  public static String nameOf(String urlOrPath) {
    String path = urlOrPath.contains("://") ? urlOrPath.split("\\?", 2)[0] : urlOrPath;
    try {
      String decoded = new URI(urlOrPath).getPath();
      path = decoded == null ? path : decoded;
    } catch (URISyntaxException aPathAndNotAUrl) {
    }
    return path.substring(Math.max(path.lastIndexOf('/'), path.lastIndexOf(File.separatorChar)) + 1);
  }

  private static String nameOf(URL url) {
    String name = nameOf(url.toString());
    return name.isEmpty() ? "the file" : name;
  }
}