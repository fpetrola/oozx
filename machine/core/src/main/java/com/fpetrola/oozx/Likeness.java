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

package com.fpetrola.oozx;

/** A machine that can be made like another one. */
public interface Likeness {
  /** The settings of the other's devices and the boards plugged into it, before anything is loaded. What is put in a device stays. */
  void becomeLike(Speccy other);

  /** Runs at the speed chosen for the other, without stopping a load that has this one flat out. */
  void takeSpeedOf(Speccy other);
}
