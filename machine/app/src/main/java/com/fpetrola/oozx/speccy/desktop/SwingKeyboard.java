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

import com.fpetrola.oozx.speccy.modules.input.AwtKeyTable;
import com.fpetrola.oozx.speccy.modules.input.Input;
import com.fpetrola.oozx.speccy.modules.keyboard.Keyboard;

import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;

public class SwingKeyboard implements KeyListener {
    private final AwtKeyTable awt = new AwtKeyTable();
    private Keyboard keyboard;
    private Input input;

    public SwingKeyboard(Keyboard keyboard, Input input) {
      this.keyboard = keyboard;
      this.input = input;
        // Enable key repeat (Swing handles this via OS settings, but we can note it)
        // No direct equivalent to SDL_EnableKeyRepeat in Swing; relies on system settings

    }

    /** The key as the Spectrum should see it, and as the host's character says it, NONE where neither knows it. */
    private record Keysyms(Input.InputKey nativeKey, Input.InputKey spectrumKey) {
    }

    private Keysyms keysymsOf(int keycode, char keyChar) {
        Input.InputKey speccyKeysym = awt.keyOf(keycode);
        Input.InputKey unicodeKeysym = keyChar <= 0x7F ? input.keyFor(keyChar).orElse(Input.InputKey.INPUT_KEY_NONE) : Input.InputKey.INPUT_KEY_NONE;
        return new Keysyms(unicodeKeysym != Input.InputKey.INPUT_KEY_NONE ? unicodeKeysym : speccyKeysym, speccyKeysym);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        Keysyms keys = keysymsOf(e.getKeyCode(), e.getKeyChar());
        if (keys.nativeKey() != Input.InputKey.INPUT_KEY_NONE || keys.spectrumKey() != Input.InputKey.INPUT_KEY_NONE) {
            input.press(keys.spectrumKey());
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        Keysyms keys = keysymsOf(e.getKeyCode(), e.getKeyChar());
        if (keys.spectrumKey() != Input.InputKey.INPUT_KEY_NONE) {
            input.release(keys.spectrumKey());
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
        // Not used for Speccy keyboard handling, as we handle press/release separately
    }
}