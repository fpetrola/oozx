package com.fpetrola.oozx.speccy.windows;

import dev.plugdesk.desk.Widgets;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Every icon asked for is found by the desk, which looks beside the application's classes only, and draws something. */
class EveryIconIsDrawnTest {

  @Test
  void everySvgOfTheWindowsDrawsSomething() throws Exception {
    assertEquals(List.of(), blank(Path.of("src/main/resources/icons")));
  }

  @Test
  void everyIconAskedForIsTheApplications() throws Exception {
    Pattern named = Pattern.compile("\"([\\w-]+\\.svg)\"");
    Set<String> asked = new TreeSet<>(List.of("cartridge.svg", "floppy.svg", "rom.svg", "23CF.svg",
        "Sinclair_ZX_Spectrum-02b.svg", "slot-flip.svg", "slot-lock.svg", "slot-new.svg", "slot-save.svg")); // by plugins only
    try (Stream<Path> files = Files.walk(Path.of(".."))) {
      for (Path source : files.filter(f -> f.toString().contains("/src/main/java/") && f.toString().endsWith(".java")).toList())
        named.matcher(Files.readString(source)).results().forEach(found -> asked.add(found.group(1)));
    }
    assertEquals(List.of(), asked.stream().filter(name -> Widgets.class.getResource("/icons/" + name) == null).toList());
  }

  /** The icons of that folder that come out with nothing painted. */
  private static List<String> blank(Path folder) throws Exception {
    try (Stream<Path> files = Files.list(folder)) {
      return files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".svg")).sorted()
          .filter(name -> painted((BufferedImage) Widgets.loadIcon(name).getImage()) == 0).toList();
    }
  }

  private static int painted(BufferedImage image) {
    int count = 0;
    for (int y = 0; y < image.getHeight(); y++)
      for (int x = 0; x < image.getWidth(); x++)
        if ((image.getRGB(x, y) >>> 24) > 0) count++;
    return count;
  }
}
