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
 * Tests state mappings specific to the local Bridge API.
 *
 * @author openHAB contributors - Initial contribution
 */
public class TedeeLocalLockHandlerTest {

    @Test
    public void mapsLocalLockStates() {
        assertEquals("Locked", TedeeLocalLockHandler.mapLockState(6));
        assertEquals("Pulling", TedeeLocalLockHandler.mapLockState(8));
        assertEquals("Unknown", TedeeLocalLockHandler.mapLockState(9));
        assertEquals("Unpulling", TedeeLocalLockHandler.mapLockState(255));
    }
}
