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

package model.harness;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** A file as the text a settings file kept it in: gzipped, each byte a character 0x80 higher. */
public final class PackedText {

  public static String of(byte[] file) throws IOException {
    ByteArrayOutputStream packed = new ByteArrayOutputStream();
    try (GZIPOutputStream gzip = new GZIPOutputStream(packed)) {
      gzip.write(file);
    }
    StringBuilder text = new StringBuilder(packed.size());
    for (byte one : packed.toByteArray()) text.append((char) ((one & 0xff) + 0x80));
    return text.toString();
  }

  public static byte[] file(String text) throws IOException {
    byte[] bytes = new byte[text.length()];
    for (int at = 0; at < bytes.length; at++) bytes[at] = (byte) (text.charAt(at) - 0x80);
    return new GZIPInputStream(new ByteArrayInputStream(bytes)).readAllBytes();
  }
}
