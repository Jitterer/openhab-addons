/*
 * Copyright (c) 2010-2026 Contributors to the openHAB project
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.openhab.binding.tedee.internal.handler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Tests Tedee state mappings.
 *
 * @author openHAB contributors - Initial contribution
 */
public class TedeeLockHandlerTest {

    @Test
    public void mapsApiV37LockStates() {
        assertEquals("Unlocked", TedeeLockHandler.mapLockState(2));
        assertEquals("Unlocking", TedeeLockHandler.mapLockState(4));
        assertEquals("Locking", TedeeLockHandler.mapLockState(5));
        assertEquals("Locked", TedeeLockHandler.mapLockState(6));
        assertEquals("Pulling", TedeeLockHandler.mapLockState(8));
        assertEquals("Updating", TedeeLockHandler.mapLockState(18));
        assertEquals("Unknown", TedeeLockHandler.mapLockState(99));
    }

    @Test
    public void mapsDoorStates() {
        assertEquals("NotPaired", TedeeLockHandler.mapDoorState(0));
        assertEquals("Opened", TedeeLockHandler.mapDoorState(2));
        assertEquals("Closed", TedeeLockHandler.mapDoorState(3));
        assertEquals("Unknown", TedeeLockHandler.mapDoorState(99));
    }
}
