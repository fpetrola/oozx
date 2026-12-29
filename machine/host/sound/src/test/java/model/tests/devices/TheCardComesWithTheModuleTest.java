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
 */package model.tests.devices;

import com.fpetrola.oozx.Speccy;
import com.fpetrola.oozx.speccy.modules.sound.JavaSoundDevice;
import com.fpetrola.oozx.speccy.modules.sound.SilentSoundDevice;
import com.fpetrola.oozx.speccy.modules.sound.SoundCard;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** With this module on the classpath the mix reaches the platform's audio; a test can still ask for silence over it. */
class TheCardComesWithTheModuleTest {
  @Test
  void theModuleBindsThePlatformsCard() {
    assertInstanceOf(JavaSoundDevice.class, Speccy.create().sound.card());
  }

  @Test
  void aTestCanStillPlayIntoSilence() {
    Speccy speccy = Speccy.create(new com.fpetrola.oozx.speccy.modules.z80.SpectrumZ80Clock(),
        binder -> binder.bind(SoundCard.class).to(SilentSoundDevice.class));
    assertInstanceOf(SilentSoundDevice.class, speccy.sound.card());
  }

  @Test
  void theCardReplacedIsLetGoOfAndTheSameOneAgainIsNot() {
    boolean[] open = {true};
    SoundCard first = closing(open);
    Speccy speccy = playingInto(first);
    open[0] = true;

    speccy.sound.setCard(first);
    assertTrue(open[0], "the same card again goes on playing");

    speccy.sound.setCard(new SilentSoundDevice());
    assertFalse(open[0], "nobody else has the card to close it");
  }

  @Test
  void aMachineThatEndsLetsGoOfItsCard() {
    boolean[] open = {true};
    Speccy speccy = playingInto(closing(open));
    speccy.init();
    open[0] = true;

    speccy.session.finish();
    speccy.run();

    assertFalse(open[0], "its line and the threads of it stay for as long as the program does");
  }

  private static SoundCard closing(boolean[] open) {
    return new SilentSoundDevice() {
      @Override
      public void close() {
        open[0] = false;
      }
    };
  }

  private static Speccy playingInto(SoundCard card) {
    return Speccy.create(new com.fpetrola.oozx.speccy.modules.z80.SpectrumZ80Clock(),
        binder -> binder.bind(SoundCard.class).toInstance(card));
  }
}
