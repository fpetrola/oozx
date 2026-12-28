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

import com.fpetrola.oozx.Speccy;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;

/** Where on a desk the next machine goes: anywhere free, or the place of one that is there. */
interface Place {
  /** What is seen here while the machine is coming. */
  interface Waiting {
    void tell(String title, LoadingCard.Stage stage);

    /** The picture at the address answered, brought apart: whoever waits does not wait for it. */
    void fetch(Callable<Optional<String>> address);

    void leave();
  }

  Opening.Host machines();

  default Waiting waiting() {
    return new LoadingCard(machines().onDesk().area());
  }

  /** What the machine being made takes of the one whose place it gets. */
  default void likeness(Speccy made) {
  }

  /** Nothing more is to be put here: something newer is on its way. */
  default void giveUp() {
  }

  default boolean givenUp() {
    return false;
  }

  /** Runs what makes the machine, and puts it here. */
  default void taken(Runnable making) {
    making.run();
  }

  /** What is clipped on here and would stay for the next machine. */
  default Collection<String> staying() {
    return List.of();
  }
}
