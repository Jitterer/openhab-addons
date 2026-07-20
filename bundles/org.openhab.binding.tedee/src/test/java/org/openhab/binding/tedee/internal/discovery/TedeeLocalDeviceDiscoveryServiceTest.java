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
import org.openhab.binding.tedee.internal.dto.TedeeLocalLock;
import org.openhab.core.config.discovery.DiscoveryResult;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingUID;

/**
 * Tests local Tedee lock discovery result mapping.
 *
 * @author openHAB contributors - Initial contribution
 */
public class TedeeLocalDeviceDiscoveryServiceTest {

    @Test
    public void startsAndStopsBackgroundDiscovery() throws Exception {
        TedeeLocalDeviceDiscoveryService service = new TedeeLocalDeviceDiscoveryService();
        Field jobField = TedeeLocalDeviceDiscoveryService.class.getDeclaredField("backgroundDiscoveryJob");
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
    public void createsLocalLockResult() {
        ThingUID bridgeUID = new ThingUID(TedeeBindingConstants.THING_TYPE_LOCAL_BRIDGE, "local");
        TedeeLocalLock lock = new TedeeLocalLock();
        lock.id = 10L;
        lock.name = "Local Front Door";
        lock.serialNumber = "LOCAL-123";
        lock.version = "2.0.1";

        DiscoveryResult result = TedeeLocalDeviceDiscoveryService.createDiscoveryResult(bridgeUID, lock);

        assertNotNull(result);
        assertEquals(new ThingUID(TedeeBindingConstants.THING_TYPE_LOCAL_LOCK, bridgeUID, "10"), result.getThingUID());
        assertEquals(bridgeUID, result.getBridgeUID());
        assertEquals("Local Front Door", result.getLabel());
        assertEquals(10L, result.getProperties().get(TedeeBindingConstants.CONFIG_LOCK_ID));
        assertEquals("LOCAL-123", result.getProperties().get(Thing.PROPERTY_SERIAL_NUMBER));
        assertEquals("2.0.1", result.getProperties().get(Thing.PROPERTY_FIRMWARE_VERSION));
    }
}
