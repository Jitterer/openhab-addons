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
package org.openhab.binding.tedee.internal.handler;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.tedee.internal.TedeeBindingConstants;
import org.openhab.binding.tedee.internal.api.TedeeLocalApiClient;
import org.openhab.binding.tedee.internal.config.TedeeLocalBridgeConfig;
import org.openhab.binding.tedee.internal.discovery.TedeeLocalDeviceDiscoveryService;
import org.openhab.binding.tedee.internal.dto.TedeeLocalBridge;
import org.openhab.binding.tedee.internal.dto.TedeeLocalLock;
import org.openhab.core.library.types.OpenClosedType;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseBridgeHandler;
import org.openhab.core.thing.binding.ThingHandlerService;
import org.openhab.core.types.Command;

/**
 * Handles polling and child updates through the local Tedee Bridge REST API.
 *
 */
@NonNullByDefault
public class TedeeLocalBridgeHandler extends BaseBridgeHandler {

    private final Map<Long, TedeeLocalLockHandler> registeredLocks = new ConcurrentHashMap<>();

    private @Nullable TedeeLocalApiClient client;
    private @Nullable ScheduledFuture<?> pollJob;

    public TedeeLocalBridgeHandler(Bridge bridge) {
        super(bridge);
    }

    @Override
    public void initialize() {
        TedeeLocalBridgeConfig config = getConfigAs(TedeeLocalBridgeConfig.class);
        String apiRoot = config.apiRoot;
        if (apiRoot == null || apiRoot.isBlank()) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR, "Local API root URL is missing.");
            return;
        }
        String apiToken = config.apiToken;
        if (apiToken == null || apiToken.isBlank()) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR, "Local API token is missing.");
            return;
        }

        client = new TedeeLocalApiClient(apiRoot, apiToken, config.encryptedToken);
        scheduler.execute(() -> {
            try {
                refreshBridgeDetails();
                refreshAndGetLocks();
                updateStatus(ThingStatus.ONLINE);
                int interval = Math.max(5, config.refreshInterval);
                pollJob = scheduler.scheduleWithFixedDelay(this::pollDevices, interval, interval, TimeUnit.SECONDS);
            } catch (IOException e) {
                updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                        String.valueOf(e.getMessage()));
            }
        });
    }

    @Override
    public void dispose() {
        ScheduledFuture<?> localPollJob = pollJob;
        if (localPollJob != null) {
            localPollJob.cancel(true);
            pollJob = null;
        }
        registeredLocks.clear();
        client = null;
        super.dispose();
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        refreshDevices();
    }

    @Override
    public Collection<Class<? extends ThingHandlerService>> getServices() {
        return Set.of(TedeeLocalDeviceDiscoveryService.class);
    }

    public void registerLockHandler(Long lockId, TedeeLocalLockHandler handler) {
        registeredLocks.put(lockId, handler);
    }

    public void unregisterLockHandler(Long lockId) {
        registeredLocks.remove(lockId);
    }

    public @Nullable TedeeLocalApiClient getClient() {
        return client;
    }

    public void refreshDevices() {
        scheduler.execute(this::pollDevices);
    }

    public synchronized List<TedeeLocalLock> refreshAndGetLocks() throws IOException {
        TedeeLocalApiClient localClient = client;
        if (localClient == null) {
            throw new IOException("Local Tedee API client is not initialized");
        }
        List<TedeeLocalLock> locks = localClient.getLocks();
        for (TedeeLocalLock lock : locks) {
            Long id = lock.id;
            if (id != null) {
                TedeeLocalLockHandler handler = registeredLocks.get(id);
                if (handler != null) {
                    handler.updateLockData(lock);
                }
            }
        }
        return locks;
    }

    private void pollDevices() {
        try {
            refreshBridgeDetails();
            refreshAndGetLocks();
            updateStatus(ThingStatus.ONLINE);
        } catch (IOException e) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR, String.valueOf(e.getMessage()));
        }
    }

    private void refreshBridgeDetails() throws IOException {
        TedeeLocalApiClient localClient = client;
        if (localClient == null) {
            throw new IOException("Local Tedee API client is not initialized");
        }
        TedeeLocalBridge details = localClient.getBridge();
        boolean cloudConnected = Integer.valueOf(1).equals(details.isConnected);
        updateState(TedeeBindingConstants.CHANNEL_CLOUD_CONNECTED,
                cloudConnected ? OpenClosedType.OPEN : OpenClosedType.CLOSED);

        var properties = editProperties();
        putProperty(properties, Thing.PROPERTY_SERIAL_NUMBER, details.serialNumber);
        putProperty(properties, Thing.PROPERTY_FIRMWARE_VERSION, details.version);
        putProperty(properties, "wifiVersion", details.wifiVersion);
        putProperty(properties, "ssid", details.ssid);
        updateProperties(properties);
    }

    private void putProperty(Map<String, String> properties, String key, @Nullable String value) {
        if (value != null && !value.isBlank()) {
            properties.put(key, value);
        }
    }
}
