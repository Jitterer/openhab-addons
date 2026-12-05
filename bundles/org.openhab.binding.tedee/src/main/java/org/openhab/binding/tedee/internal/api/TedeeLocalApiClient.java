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
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.tedee.internal.dto.TedeeLocalBridge;
import org.openhab.binding.tedee.internal.dto.TedeeLocalLock;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

/**
 * Client for the REST API exposed directly by a Tedee Bridge.
 *
 * @author openHAB contributors - Initial contribution
 */
@NonNullByDefault
public class TedeeLocalApiClient {

    private static final int CONNECT_TIMEOUT_MILLIS = 5000;
    private static final int READ_TIMEOUT_MILLIS = 10000;

    private final Gson gson = new Gson();
    private final String apiRoot;
    private final String apiToken;
    private final boolean encryptedToken;

    public TedeeLocalApiClient(String apiRoot, String apiToken, boolean encryptedToken) {
        this.apiRoot = normalizeApiRoot(apiRoot);
        this.apiToken = apiToken;
        this.encryptedToken = encryptedToken;
    }

    public TedeeLocalBridge getBridge() throws IOException {
        TedeeLocalBridge bridge = gson.fromJson(sendRequest(buildUrl("bridge"), "GET", null), TedeeLocalBridge.class);
        if (bridge == null) {
            throw new IOException("Local Tedee API returned an empty bridge response");
        }
        return bridge;
    }

    public List<TedeeLocalLock> getLocks() throws IOException {
        List<TedeeLocalLock> locks = gson.fromJson(sendRequest(buildUrl("lock"), "GET", null),
                new TypeToken<List<TedeeLocalLock>>() {
                }.getType());
        return locks == null ? List.of() : locks;
    }

    public TedeeLocalLock getLock(long lockId) throws IOException {
        TedeeLocalLock lock = gson.fromJson(sendRequest(buildUrl("lock/" + lockId), "GET", null), TedeeLocalLock.class);
        if (lock == null) {
            throw new IOException("Local Tedee API returned an empty lock response");
        }
        return lock;
    }

    public void lock(long lockId) throws IOException {
        sendRequest(buildUrl("lock/" + lockId + "/lock"), "POST", null);
    }

    public void unlock(long lockId, int mode) throws IOException {
        sendRequest(buildUrl("lock/" + lockId + "/unlock"), "POST", mode);
    }

    public void pullSpring(long lockId) throws IOException {
        sendRequest(buildUrl("lock/" + lockId + "/pull"), "POST", null);
    }

    String buildUrl(String relativePath) {
        return apiRoot + "/" + relativePath;
    }

    Map<String, String> requestHeaders(@Nullable Integer mode) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("api_token", encryptedToken ? encryptedApiKey(apiToken, System.currentTimeMillis()) : apiToken);
        headers.put("Accept", "application/json");
        if (mode != null) {
            headers.put("mode", String.valueOf(mode));
        }
        return headers;
    }

    static String encryptedApiKey(String token, long timestampMillis) {
        String timestamp = String.valueOf(timestampMillis);
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest((token + timestamp).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash) + timestamp;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }

    String errorMessage(int status, String response) {
        String description = response;
        try {
            JsonObject error = JsonParser.parseString(response).getAsJsonObject();
            if (error.has("error-description")) {
                description = error.get("error-description").getAsString();
            }
            if (error.has("error-code")) {
                description += " (BLE error " + error.get("error-code").getAsInt() + ")";
            }
        } catch (RuntimeException e) {
            // Keep the raw response when the bridge did not return its documented JSON error.
        }
        return "Local Tedee API request failed with HTTP " + status + (description.isBlank() ? "" : ": " + description);
    }

    private String sendRequest(String url, String method, @Nullable Integer mode) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create(url).toURL().openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
        connection.setReadTimeout(READ_TIMEOUT_MILLIS);
        for (Map.Entry<String, String> header : requestHeaders(mode).entrySet()) {
            connection.setRequestProperty(header.getKey(), header.getValue());
        }
        if ("POST".equals(method)) {
            connection.setDoOutput(true);
            connection.setFixedLengthStreamingMode(0);
            connection.getOutputStream().close();
        }

        int status = connection.getResponseCode();
        InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
        String response = readResponse(stream);
        connection.disconnect();
        if (status < 200 || status >= 300) {
            throw new IOException(errorMessage(status, response));
        }
        return response;
    }

    private String readResponse(@Nullable InputStream stream) throws IOException {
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
        String value = root.trim();
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }
}
