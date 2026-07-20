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
package org.openhab.binding.tedee.internal.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.openhab.binding.tedee.internal.config.TedeeBridgeConfig;
import org.openhab.binding.tedee.internal.dto.TedeeDeviceState;
import org.openhab.binding.tedee.internal.dto.TedeeLock;

import com.google.gson.reflect.TypeToken;

/**
 * Tests API URL construction and Tedee response parsing.
 *
 * @author openHAB contributors - Initial contribution
 */
public class TedeeCloudApiClientTest {

    @Test
    public void buildsUrlWithoutDuplicateSlash() {
        TedeeCloudApiClient client = new TedeeCloudApiClient("token", "https://example.test/root/");

        assertEquals("https://example.test/root/lock", client.buildUrl("lock"));
    }

    @Test
    public void usesDefaultApiRootForBlankConfiguration() {
        TedeeCloudApiClient client = new TedeeCloudApiClient("token", " ");

        assertEquals(TedeeBridgeConfig.DEFAULT_API_ROOT + "/keypad", client.buildUrl("keypad"));
    }

    @Test
    public void parsesDeviceStateFromApiEnvelope() throws IOException {
        String json = """
                {
                  "success": true,
                  "result": [{
                    "id": 42,
                    "name": "Front Door",
                    "isConnected": true,
                    "deviceState": {"state": 6, "doorState": 3, "batteryLevel": 75, "isCharging": false}
                  }]
                }
                """;
        TedeeCloudApiClient client = new TedeeCloudApiClient("token", null);

        List<TedeeLock> locks = client.parseList(json, new TypeToken<List<TedeeLock>>() {
        });

        assertEquals(1, locks.size());
        assertEquals(42L, locks.get(0).id);
        TedeeDeviceState deviceState = locks.get(0).deviceState;
        assertNotNull(deviceState);
        assertEquals(6, deviceState.state);
        assertEquals(75, deviceState.batteryLevel);
    }

    @Test
    public void rejectsUnsuccessfulApiEnvelope() {
        TedeeCloudApiClient client = new TedeeCloudApiClient("token", null);

        assertThrows(IOException.class,
                () -> client.parseList("{\"success\":false,\"errorMessages\":[\"invalid token\"],\"result\":null}",
                        new TypeToken<List<TedeeLock>>() {
                        }));
    }
}
