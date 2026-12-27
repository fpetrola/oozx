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

package com.fpetrola.oozx.speccy.peripherals;

import com.fpetrola.oozx.speccy.modules.machine.Machine;
import com.google.inject.Provider;
import com.google.common.base.Suppliers;
import java.util.function.Supplier;
import com.fpetrola.oozx.speccy.modules.memory.MemoryBus;
import com.fpetrola.oozx.speccy.ports.Backplane;
import com.google.inject.Inject;
import com.google.inject.Singleton;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The peripherals this build has, and which of them are switched on. Switching one on binds it
 * to the machine that is running and puts its ports on the bus; off takes them back.
 * <p>
 * Everything is switched off when the machine changes, and switched on again by the update that
 * follows: a device binds to the machine it was switched on for, so one left on across the
 * change would go on answering for the machine that is no longer there.
 */
@Singleton
public class PeripheralRegistry implements Matching {
  /** A peripheral and whether it is switched on, which is not the peripheral's to know. */
  private static class Registration {
    boolean active;
    final Peripheral peripheral;

    Registration(Peripheral peripheral) {
      this.peripheral = peripheral;
    }
  }

  private final Map<Class<? extends Peripheral>, Registration> registry = new LinkedHashMap<>();
  private final Backplane backplane;
  private final MemoryBus memory;
  private final Supplier<Machine> machine;
  /** What made this machine, for what arrives after it was made. */
  @Inject
  private com.google.inject.Injector injector;

  /** Which lot of plugins the registry has made the devices of; none, before it is first asked. */
  private int caughtUpWith = -1;

  @Inject
  PeripheralRegistry(Backplane backplane, MemoryBus memory, Provider<Machine> machine) {
    this.machine = Suppliers.memoize(machine::get);
    this.backplane = backplane;
    this.memory = memory;
  }

  /**
   * One more kind of device on this machine, made as the machine makes the rest of it. One that
   * needs what its own module binds cannot be made by a machine that never installed that module.
   */
  public synchronized void register(Class<? extends Peripheral> kind) {
    try {
      registry.put(kind, new Registration(injector.getInstance(kind)));
    } catch (com.google.inject.ConfigurationException needsItsModule) {
      dev.plugdesk.app.TellsThePerson.thisBuildCannot(kind.getSimpleName()
          + " arrived after this machine was built and needs what only a new one has; open the machine again to use it ("
          + needsItsModule.getErrorMessages().iterator().next().getMessage() + ")");
    }
  }

  /** The registered peripheral of a kind, or null if this build has none. */
  public synchronized Peripheral find(Class<? extends Peripheral> type) {
    catchUp();
    Registration device = registry.get(type);
    return device == null ? null : device.peripheral;
  }

  @Override
  public synchronized java.util.Set<Peripheral> pluggedAsIn(PeripheralRegistry other) {
    catchUp();
    java.util.List<Pluggable> plugged = other.allThatAre(Pluggable.class).stream().filter(Pluggable::isPluggedIn).toList();
    return registry.keySet().stream().filter(kind -> plugged.contains(other.find(kind))).map(this::find)
        .collect(java.util.stream.Collectors.toSet());
  }

  /**
   * Makes the devices the extensions say they bring and this machine does not have yet: all of
   * them the first time, and those of a jar that arrived while it was running after that.
   */
  private void catchUp() {
    if (caughtUpWith == dev.plugdesk.app.Plugins.generation()) return;
    caughtUpWith = dev.plugdesk.app.Plugins.generation();
    dev.plugdesk.app.Plugins.found(com.fpetrola.oozx.Extension.class).stream()
        .flatMap(extension -> extension.devices().stream())
        .filter(kind -> !registry.containsKey(kind))
        .forEach(this::register);
  }

  /**
   * Whatever is registered that does a certain thing, asked for by what it does rather than by
   * what it is - for the places that must not know which device they are talking to.
   */
  public <T> T anyThatIs(Class<T> kind) {
    return allThatAre(kind).stream().findFirst().orElse(null);
  }

  /** Every one registered that does it, switched on or not, in the order they were registered. */
  public synchronized <T> java.util.List<T> allThatAre(Class<T> kind) {
    catchUp();
    return registry.values().stream().map(device -> device.peripheral).filter(kind::isInstance).map(kind::cast).toList();
  }

  /** The ones switched on, each presenting itself, in the order they were registered. */
  public synchronized void accept(com.fpetrola.oozx.speccy.parts.PartVisitor visitor) {
    catchUp();
    registry.values().stream().filter(device -> device.active).toList()
        .forEach(device -> device.peripheral.accept(visitor));
  }

  public synchronized boolean isActive(Class<? extends Peripheral> type) {
    Registration device = registry.get(type);
    return device != null && device.active;
  }

  /** Whether anything changed. */
  public synchronized boolean activateType(Class<? extends Peripheral> type, boolean active) {
    Registration device = registry.get(type);
    if (device == null || device.active == active) {
      return false;
    }
    device.active = active;

    if (active) {
      device.peripheral.activate(machine.get().current);
      backplane.attach(device.peripheral.getPorts(), device.peripheral instanceof Pluggable);
    } else {
      device.peripheral.deactivate();
      backplane.detach(device.peripheral.getPorts());
    }
    return true;
  }

  /** Switches on what belongs on that machine and has been asked for, off the rest; says whether that calls for a hard reset. */
  public synchronized boolean update() {
    catchUp();
    boolean needsHardReset = false;
    for (Registration device : registry.values()) {
      boolean wanted = device.peripheral.fitsOn(machine.get().current) && device.peripheral.isWanted();
      needsHardReset |= activateType(device.peripheral.getClass(), wanted) && device.peripheral.hasHardReset();
    }
    machine.get().current.memoryMap();
    return needsHardReset;
  }

  /** The machine reset: every device that is switched on for it puts itself back. */
  public synchronized void machineWasReset(boolean hard) {
    registry.values().forEach(device -> {
      if (device.active) {
        device.peripheral.machineWasReset(hard);
      }
    });
  }

  /** Everything off. Told, not just marked: a device that was on has things to put back - a chip in the mixer, a ROM paged over the machine's - and only it knows what they are. */
  public synchronized void clear() {
    backplane.clear();
    memory.unplugAll();
    registry.values().forEach(device -> {
      if (device.active) {
        device.peripheral.deactivate();
      }
      device.active = false;
    });
  }

  public synchronized void end() {
    clear();
    registry.clear();
  }
}
