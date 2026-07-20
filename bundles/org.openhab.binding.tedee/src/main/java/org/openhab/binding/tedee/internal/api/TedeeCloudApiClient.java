/*
 * Copyright (c) 2010-2026 Marcel Lipp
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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.openhab.binding.tedee.internal.config.TedeeBridgeConfig;
import org.openhab.binding.tedee.internal.dto.TedeeGateway;
import org.openhab.binding.tedee.internal.dto.TedeeKeypad;
import org.openhab.binding.tedee.internal.dto.TedeeLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

public class TedeeCloudApiClient {

    private final Logger logger = LoggerFactory.getLogger(TedeeCloudApiClient.class);
    private final Gson gson = new Gson();
    private final String apiToken;
    private final String apiRoot;

    public TedeeCloudApiClient(String apiToken, String apiRoot) {
        this.apiToken = apiToken;
        this.apiRoot = normalizeApiRoot(apiRoot);
    }

    /**
     * Retrieve all locks registered under the Tedee Cloud account.
     */
    public List<TedeeLock> getLocks() throws IOException {
        return parseList(sendRequest(buildUrl("lock"), "GET"), new TypeToken<List<TedeeLock>>() {
        });
    }

    /**
     * Retrieve all keypads registered under the Tedee Cloud account.
     */
    public List<TedeeKeypad> getKeypads() throws IOException {
        return parseList(sendRequest(buildUrl("keypad"), "GET"), new TypeToken<List<TedeeKeypad>>() {
        });
    }

    /**
     * Retrieve all physical Tedee bridges registered under the account.
     */
    public List<TedeeGateway> getGateways() throws IOException {
        return parseList(sendRequest(buildUrl("bridge"), "GET"), new TypeToken<List<TedeeGateway>>() {
        });
    }

    /**
     * Lock the specified lock.
     */
    public boolean lock(long lockId) throws IOException {
        return triggerOperation(lockId, "lock", null);
    }

    /**
     * Unlock the specified lock using the configured Tedee operation mode.
     */
    public boolean unlock(long lockId, int mode) throws IOException {
        return triggerOperation(lockId, "unlock", mode);
    }

    /**
     * Pull the spring of the specified lock.
     */
    public boolean pullSpring(long lockId) throws IOException {
        return triggerOperation(lockId, "pull", null);
    }

    String buildUrl(String relativePath) {
        return apiRoot + "/" + relativePath;
    }

    private boolean triggerOperation(long lockId, String operation, Integer mode) throws IOException {
        String path = "lock/" + lockId + "/operation/" + operation;
        String url = buildUrl(path) + (mode == null ? "" : "?mode=" + mode);
        logger.debug("Sending Tedee operation '{}' for lock {}", operation, lockId);
        sendRequest(url, "POST");
        return true;
    }

    <T> List<T> parseList(String response, TypeToken<List<T>> type) throws IOException {
        try {
            JsonObject root = JsonParser.parseString(response).getAsJsonObject();
            if (!root.has("success") || !root.get("success").getAsBoolean()) {
                String error = root.has("errorMessages") ? root.get("errorMessages").toString() : "Unknown error";
                throw new IOException("Tedee API reported an error: " + error);
            }
            if (!root.has("result") || !root.get("result").isJsonArray()) {
                throw new IOException("Tedee API response does not contain a result array");
            }
            return gson.fromJson(root.get("result"), type.getType());
        } catch (RuntimeException e) {
            throw new IOException("Unable to parse Tedee API response", e);
        }
    }

    private String sendRequest(String urlStr, String method) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
        conn.setRequestMethod(method);
        conn.setRequestProperty("Authorization", "PersonalKey " + apiToken);
        conn.setRequestProperty("Accept", "application/json");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(15000);

        if ("POST".equals(method)) {
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(new byte[0]);
            }
        }

        int status = conn.getResponseCode();
        InputStream stream = status >= 200 && status < 300 ? conn.getInputStream() : conn.getErrorStream();
        String response = readResponse(stream);
        conn.disconnect();
        if (status < 200 || status >= 300) {
            throw new IOException("Tedee API request failed with HTTP " + status + ": " + response);
        }
        return response;
    }

    private String readResponse(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            return response.toString();
        }
    }

    private static String normalizeApiRoot(String root) {
        String value = root == null || root.isBlank() ? TedeeBridgeConfig.DEFAULT_API_ROOT : root.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }
}
