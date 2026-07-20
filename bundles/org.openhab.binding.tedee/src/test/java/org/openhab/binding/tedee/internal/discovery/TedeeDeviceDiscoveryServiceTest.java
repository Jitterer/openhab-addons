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
package org.openhab.binding.tedee.internal.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.concurrent.ScheduledFuture;

import org.junit.jupiter.api.Test;
import org.openhab.binding.tedee.internal.TedeeBindingConstants;
import org.openhab.binding.tedee.internal.dto.TedeeKeypad;
import org.openhab.binding.tedee.internal.dto.TedeeLock;
import org.openhab.core.config.discovery.DiscoveryResult;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingUID;

/**
 * Tests mapping API devices to openHAB discovery results.
 *
 * @author openHAB contributors - Initial contribution
 */
public class TedeeDeviceDiscoveryServiceTest {

    private static final ThingUID BRIDGE_UID = new ThingUID(TedeeBindingConstants.THING_TYPE_BRIDGE, "account");

    @Test
    public void startsAndStopsBackgroundDiscovery() throws Exception {
        TedeeDeviceDiscoveryService service = new TedeeDeviceDiscoveryService();
        Field jobField = TedeeDeviceDiscoveryService.class.getDeclaredField("backgroundDiscoveryJob");
        jobField.setAccessible(true);

        service.startBackgroundDiscovery();
        ScheduledFuture<?> job = (ScheduledFuture<?>) jobField.get(service);
        assertNotNull(job);
        assertFalse(job.isCancelled());

        service.stopBackgroundDiscovery();
        assertNull(jobField.get(service));
        assertTrue(job.isCancelled());
    }

    @Test
    public void createsLockDiscoveryResult() {
        TedeeLock lock = new TedeeLock();
        lock.id = 42L;
        lock.name = "Front Door";
        lock.serialNumber = "TL123";

        DiscoveryResult result = TedeeDeviceDiscoveryService.createLockResult(BRIDGE_UID, lock);

        assertNotNull(result);
        assertEquals("Front Door", result.getLabel());
        assertEquals(BRIDGE_UID, result.getBridgeUID());
        assertEquals(42L, result.getProperties().get(TedeeBindingConstants.CONFIG_LOCK_ID));
        assertEquals("TL123", result.getProperties().get(Thing.PROPERTY_SERIAL_NUMBER));
    }

    @Test
    public void createsKeypadResultWithConnectedLock() {
        TedeeKeypad keypad = new TedeeKeypad();
        keypad.id = 7L;
        keypad.name = "Entry Keypad";
        keypad.connectedToLockId = 42L;

        DiscoveryResult result = TedeeDeviceDiscoveryService.createKeypadResult(BRIDGE_UID, keypad);

        assertNotNull(result);
        assertEquals("Entry Keypad", result.getLabel());
        assertEquals(7L, result.getProperties().get(TedeeBindingConstants.CONFIG_KEYPAD_ID));
        assertEquals(42L, result.getProperties().get(TedeeBindingConstants.PROPERTY_CONNECTED_LOCK_ID));
    }
}
