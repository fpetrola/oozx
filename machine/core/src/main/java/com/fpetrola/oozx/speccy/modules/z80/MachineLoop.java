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

package com.fpetrola.oozx.speccy.modules.z80;

import com.fpetrola.oozx.EmulationSession;
import com.fpetrola.oozx.speccy.modules.scheduler.Scheduler;
import com.google.inject.Inject;
import com.google.inject.Singleton;

import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.LockSupport;

/**
 * Running the machine: instructions until the next thing is due, whether it is stopped, and the
 * work another thread asked for.
 * <p>
 * Not the {@link Cpu}, which knows how to do one instruction and nothing about being driven, and
 * not the Timer, which decides how fast this is allowed to go rather than whether it goes at all.
 */
@Singleton
public class MachineLoop {
  private final Scheduler scheduler;
  private final SpectrumZ80Clock zxClock;
  private final EmulationSession session;
  private Cpu cpu;

  private volatile boolean paused;

  /**
   * Work asked for from another thread - the window, a menu - and done here, between instructions.
   * Selecting a machine rebuilds the port list and changing speed hands every sound source a new
   * synth; neither can happen while this thread is in the middle of a frame, and doing it from the
   * event thread is what used to hang the emulator on a fast enough double click.
   */
  private final ConcurrentLinkedQueue<Runnable> pending = new ConcurrentLinkedQueue<>();

  @Inject
  MachineLoop(Scheduler scheduler, SpectrumZ80Clock zxClock, EmulationSession session) {
    this.scheduler = scheduler;
    this.zxClock = zxClock;
    this.session = session;
  }

  /**
   * The machine this drives. Handed in from the Z80's constructor rather than injected, so that
   * the two do not have to be built at the same time.
   */
  public void drive(Cpu cpu) {
    this.cpu = cpu;
  }

  public boolean isPaused() {
    return paused;
  }

  public void setPaused(boolean paused) {
    this.paused = paused;
  }

  public void doOpcodes() {
    while (scheduler.nextIsAfter(zxClock.getTStates())) {
      while (paused && session.isAlive()) LockSupport.parkNanos(1_000_000);
      try {
        cpu.step();
      } catch (Exception e) {
        e.printStackTrace();
      }
    }

    applyWhatWasDeferred();
  }

  /**
   * Does whatever was asked for with {@link #later}, which every loop that advances this machine
   * has to call.
   * <p>
   * It used to happen at the end of doOpcodes and nowhere else, which was the same thing while
   * doOpcodes was the only way a machine ran. A recording drives its machine frame by frame
   * instead, through RzxSession, so while one played nothing was ever applied: changing the
   * speed, changing the machine, plugging a device in - all queued and none of it happening,
   * with no sign that anything had been asked for.
   */
  public void applyWhatWasDeferred() {
    // Only what was waiting when asked, so work that asks again is done in the next round and not forever in this one.
    for (int waiting = pending.size(); waiting > 0; waiting--) Optional.ofNullable(pending.poll()).ifPresent(Runnable::run);
  }

  /** Ask for something to be done on the emulator's own thread, as soon as it is between instructions. */
  public void later(Runnable work) {
    pending.add(work);
  }
}
