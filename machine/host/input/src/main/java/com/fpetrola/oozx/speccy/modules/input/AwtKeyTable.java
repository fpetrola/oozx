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
package com.fpetrola.oozx.speccy.modules.input;

import com.fpetrola.oozx.speccy.modules.input.Input.InputKey;

import java.util.Map;

import static com.fpetrola.oozx.speccy.modules.input.Input.InputKey.*;
import static java.awt.event.KeyEvent.*;
import static java.util.Map.entry;

/** Which key of the host each AWT key code is. */
public class AwtKeyTable implements Input.KeyNumbering {
  private final Map<Integer, InputKey> byCode = Map.ofEntries(
      entry(VK_TAB, INPUT_KEY_Tab), entry(VK_ENTER, INPUT_KEY_Return), entry(VK_ESCAPE, INPUT_KEY_Escape),
      entry(VK_SPACE, INPUT_KEY_space), entry(VK_EXCLAMATION_MARK, INPUT_KEY_exclam),
      entry(VK_QUOTE, INPUT_KEY_apostrophe), entry(VK_NUMBER_SIGN, INPUT_KEY_numbersign),
      entry(VK_DOLLAR, INPUT_KEY_dollar), entry(VK_AMPERSAND, INPUT_KEY_ampersand),
      entry(VK_LEFT_PARENTHESIS, INPUT_KEY_parenleft), entry(VK_RIGHT_PARENTHESIS, INPUT_KEY_parenright),
      entry(VK_ASTERISK, INPUT_KEY_asterisk), entry(VK_PLUS, INPUT_KEY_plus), entry(VK_COMMA, INPUT_KEY_comma),
      entry(VK_MINUS, INPUT_KEY_minus), entry(VK_PERIOD, INPUT_KEY_period), entry(VK_SLASH, INPUT_KEY_slash),
      entry(VK_0, INPUT_KEY_0), entry(VK_1, INPUT_KEY_1), entry(VK_2, INPUT_KEY_2), entry(VK_3, INPUT_KEY_3),
      entry(VK_4, INPUT_KEY_4), entry(VK_5, INPUT_KEY_5), entry(VK_6, INPUT_KEY_6), entry(VK_7, INPUT_KEY_7),
      entry(VK_8, INPUT_KEY_8), entry(VK_9, INPUT_KEY_9), entry(VK_COLON, INPUT_KEY_colon),
      entry(VK_SEMICOLON, INPUT_KEY_semicolon), entry(VK_LESS, INPUT_KEY_less), entry(VK_EQUALS, INPUT_KEY_equal),
      entry(VK_GREATER, INPUT_KEY_greater), entry(VK_AT, INPUT_KEY_at), entry(VK_A, INPUT_KEY_a),
      entry(VK_B, INPUT_KEY_b), entry(VK_C, INPUT_KEY_c), entry(VK_D, INPUT_KEY_d), entry(VK_E, INPUT_KEY_e),
      entry(VK_F, INPUT_KEY_f), entry(VK_G, INPUT_KEY_g), entry(VK_H, INPUT_KEY_h), entry(VK_I, INPUT_KEY_i),
      entry(VK_J, INPUT_KEY_j), entry(VK_K, INPUT_KEY_k), entry(VK_L, INPUT_KEY_l), entry(VK_M, INPUT_KEY_m),
      entry(VK_N, INPUT_KEY_n), entry(VK_O, INPUT_KEY_o), entry(VK_P, INPUT_KEY_p), entry(VK_Q, INPUT_KEY_q),
      entry(VK_R, INPUT_KEY_r), entry(VK_S, INPUT_KEY_s), entry(VK_T, INPUT_KEY_t), entry(VK_U, INPUT_KEY_u),
      entry(VK_V, INPUT_KEY_v), entry(VK_W, INPUT_KEY_w), entry(VK_X, INPUT_KEY_x), entry(VK_Y, INPUT_KEY_y),
      entry(VK_Z, INPUT_KEY_z), entry(VK_OPEN_BRACKET, INPUT_KEY_bracketleft),
      entry(VK_BACK_SLASH, INPUT_KEY_backslash), entry(VK_CLOSE_BRACKET, INPUT_KEY_bracketright),
      entry(VK_CIRCUMFLEX, INPUT_KEY_asciicircum), entry(VK_UNDERSCORE, INPUT_KEY_underscore),
      entry(VK_BACK_SPACE, INPUT_KEY_BackSpace), entry(VK_UP, INPUT_KEY_Up), entry(VK_DOWN, INPUT_KEY_Down),
      entry(VK_LEFT, INPUT_KEY_Left), entry(VK_RIGHT, INPUT_KEY_Right), entry(VK_INSERT, INPUT_KEY_Insert),
      entry(VK_DELETE, INPUT_KEY_Delete), entry(VK_HOME, INPUT_KEY_Home), entry(VK_END, INPUT_KEY_End),
      entry(VK_PAGE_UP, INPUT_KEY_Page_Up), entry(VK_PAGE_DOWN, INPUT_KEY_Page_Down),
      entry(VK_CAPS_LOCK, INPUT_KEY_Caps_Lock), entry(VK_F1, INPUT_KEY_F1), entry(VK_F2, INPUT_KEY_F2),
      entry(VK_F3, INPUT_KEY_F3), entry(VK_F4, INPUT_KEY_F4), entry(VK_F5, INPUT_KEY_F5), entry(VK_F6, INPUT_KEY_F6),
      entry(VK_F7, INPUT_KEY_F7), entry(VK_F8, INPUT_KEY_F8), entry(VK_F9, INPUT_KEY_F9),
      entry(VK_F10, INPUT_KEY_F10), entry(VK_F11, INPUT_KEY_F11), entry(VK_F12, INPUT_KEY_F12),
      entry(VK_SHIFT, INPUT_KEY_Shift_L), entry(VK_CONTROL, INPUT_KEY_Control_L), entry(VK_ALT, INPUT_KEY_Alt_L),
      entry(VK_META, INPUT_KEY_Meta_L));

  @Override
  public InputKey keyOf(int code) {
    return byCode.getOrDefault(code, INPUT_KEY_NONE);
  }
}
