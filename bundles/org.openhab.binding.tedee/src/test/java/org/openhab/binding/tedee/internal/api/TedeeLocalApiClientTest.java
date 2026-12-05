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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.openhab.binding.tedee.internal.dto.TedeeLocalDeviceSettings;

import com.sun.net.httpserver.HttpServer;

/**
 * Tests the local Tedee Bridge API protocol.
 *
 * @author openHAB contributors - Initial contribution
 */
public class TedeeLocalApiClientTest {

    @Test
    public void buildsLocalUrlAndHeaders() {
        TedeeLocalApiClient client = new TedeeLocalApiClient("http://bridge/v1.0/", "secret", false);

        assertEquals("http://bridge/v1.0/lock", client.buildUrl("lock"));
        assertEquals("secret", client.requestHeaders(null).get("api_token"));
        assertEquals("4", client.requestHeaders(4).get("mode"));
    }

    @Test
    public void buildsEncryptedApiKey() {
        assertEquals("e59d9763edc6e59f2faccf9a769e5cf170d68439c3fd67afae5e3e72d0463a711691058833000",
                TedeeLocalApiClient.encryptedApiKey("BE9xnPnGfVUS", 1691058833000L));
    }

    @Test
    public void sendsEncryptedApiToken() throws IOException {
        AtomicReference<String> apiToken = new AtomicReference<>();
        HttpServer server = server(exchange -> {
            apiToken.set(exchange.getRequestHeaders().getFirst("api_token"));
            byte[] bytes = "[]".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        try {
            new TedeeLocalApiClient("http://127.0.0.1:" + server.getAddress().getPort() + "/v1.0", "secret", true)
                    .getLocks();

            String sentToken = apiToken.get();
            assertNotNull(sentToken);
            assertNotEquals("secret", sentToken);
            long timestamp = Long.parseLong(sentToken.substring(64));
            assertEquals(TedeeLocalApiClient.encryptedApiKey("secret", timestamp), sentToken);
        } finally {
            server.stop(0);
        }
    }

    @Test
    public void parsesDirectLockListAndSendsApiToken() throws IOException {
        String response = """
                [{
                  "id": 10,
                  "name": "Local Lock",
                  "isConnected": 1,
                  "state": 6,
                  "batteryLevel": 90,
                  "deviceSettings": {"autoLockEnabled": 1}
                }]
                """;
        AtomicReference<String> apiToken = new AtomicReference<>();
        HttpServer server = server(exchange -> {
            apiToken.set(exchange.getRequestHeaders().getFirst("api_token"));
            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        try {
            TedeeLocalApiClient client = client(server);
            var locks = client.getLocks();

            assertEquals("secret", apiToken.get());
            assertEquals(1, locks.size());
            assertEquals(10L, locks.get(0).id);
            assertEquals(6, locks.get(0).state);
            TedeeLocalDeviceSettings settings = locks.get(0).deviceSettings;
            assertNotNull(settings);
            assertEquals(1, settings.autoLockEnabled);
        } finally {
            server.stop(0);
        }
    }

    @Test
    public void sendsUnlockModeHeaderAndAcceptsNoContent() throws IOException {
        AtomicReference<String> mode = new AtomicReference<>();
        HttpServer server = server(exchange -> {
            mode.set(exchange.getRequestHeaders().getFirst("mode"));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        try {
            client(server).unlock(10, 4);

            assertEquals("4", mode.get());
        } finally {
            server.stop(0);
        }
    }

    @Test
    public void mapsBridgeErrorResponse() throws IOException {
        HttpServer server = server(exchange -> {
            byte[] bytes = "{\"error-code\":2,\"error-description\":\"BLE API error\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(406, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        try {
            IOException error = assertThrows(IOException.class, () -> client(server).pullSpring(10));

            String message = error.getMessage();
            assertNotNull(message);
            assertTrue(message.contains("HTTP 406"));
            assertTrue(message.contains("BLE API error (BLE error 2)"));
        } finally {
            server.stop(0);
        }
    }

    private HttpServer server(com.sun.net.httpserver.HttpHandler handler) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", handler);
        server.start();
        return server;
    }

    private TedeeLocalApiClient client(HttpServer server) {
        return new TedeeLocalApiClient("http://127.0.0.1:" + server.getAddress().getPort() + "/v1.0", "secret", false);
    }
}
