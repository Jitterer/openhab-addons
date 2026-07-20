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

import org.openhab.binding.tedee.internal.api.TedeeCloudApiClient;
import org.openhab.binding.tedee.internal.config.TedeeBridgeConfig;
import org.openhab.binding.tedee.internal.discovery.TedeeDeviceDiscoveryService;
import org.openhab.binding.tedee.internal.dto.TedeeDeviceSnapshot;
import org.openhab.binding.tedee.internal.dto.TedeeGateway;
import org.openhab.binding.tedee.internal.dto.TedeeKeypad;
import org.openhab.binding.tedee.internal.dto.TedeeLock;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseBridgeHandler;
import org.openhab.core.thing.binding.ThingHandlerService;
import org.openhab.core.types.Command;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handles communication for the Tedee Bridge / API connection.
 * Polls lock states and propagates them to child Lock Handlers.
 *
 */
public class TedeeBridgeHandler extends BaseBridgeHandler {

    private final Logger logger = LoggerFactory.getLogger(TedeeBridgeHandler.class);
    private TedeeCloudApiClient client;
    private ScheduledFuture<?> pollJob;

    // Map to quickly trigger lock state updates in active lock handlers
    private final Map<Long, TedeeLockHandler> registeredLocks = new ConcurrentHashMap<>();
    private final Map<Long, TedeeKeypadHandler> registeredKeypads = new ConcurrentHashMap<>();
    private final Map<Long, TedeeGatewayHandler> registeredGateways = new ConcurrentHashMap<>();

    public TedeeBridgeHandler(Bridge bridge) {
        super(bridge);
    }

    @Override
    public void initialize() {
        TedeeBridgeConfig config = getConfigAs(TedeeBridgeConfig.class);

        if (config.apiToken == null || config.apiToken.isEmpty()) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR, "API Token fehlt.");
            return;
        }

        client = new TedeeCloudApiClient(config.apiToken, config.getApiRoot());

        // Initial test connection and polling job initialization
        scheduler.execute(() -> {
            try {
                refreshAndGetDevices();
                updateStatus(ThingStatus.ONLINE);

                // Schedule state updates
                int interval = config.refreshInterval > 10 ? config.refreshInterval : 60;
                pollJob = scheduler.scheduleWithFixedDelay(this::pollDeviceStates, 5, interval, TimeUnit.SECONDS);
            } catch (Exception e) {
                logger.error("Verbindung zu Tedee Cloud API fehlgeschlagen: {}", e.getMessage());
                updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                        "Verbindung fehlgeschlagen: " + e.getMessage());
            }
        });
    }

    @Override
    public void dispose() {
        if (pollJob != null && !pollJob.isCancelled()) {
            pollJob.cancel(true);
        }
        registeredLocks.clear();
        registeredKeypads.clear();
        registeredGateways.clear();
        super.dispose();
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        // Eine Bridge verarbeitet in der Regel keine direkten Befehle von Items.
        // Die Methode muss formal für openHAB existieren, bleibt aber leer.
    }

    @Override
    public Collection<Class<? extends ThingHandlerService>> getServices() {
        return Set.of(TedeeDeviceDiscoveryService.class);
    }

    public void registerLockHandler(Long lockId, TedeeLockHandler lockHandler) {
        registeredLocks.put(lockId, lockHandler);
    }

    public void unregisterLockHandler(Long lockId) {
        registeredLocks.remove(lockId);
    }

    public void registerKeypadHandler(Long keypadId, TedeeKeypadHandler keypadHandler) {
        registeredKeypads.put(keypadId, keypadHandler);
    }

    public void unregisterKeypadHandler(Long keypadId) {
        registeredKeypads.remove(keypadId);
    }

    public void registerGatewayHandler(Long gatewayId, TedeeGatewayHandler gatewayHandler) {
        registeredGateways.put(gatewayId, gatewayHandler);
    }

    public void unregisterGatewayHandler(Long gatewayId) {
        registeredGateways.remove(gatewayId);
    }

    public TedeeCloudApiClient getClient() {
        return client;
    }

    public void refreshDevices() {
        scheduler.execute(this::pollDeviceStates);
    }

    /**
     * Loads all supported devices and updates registered child handlers.
     *
     * @return the loaded devices, also suitable for discovery
     */
    public synchronized TedeeDeviceSnapshot refreshAndGetDevices() throws IOException {
        TedeeCloudApiClient localClient = client;
        if (localClient == null) {
            throw new IOException("Tedee API client is not initialized");
        }

        List<TedeeLock> locks = localClient.getLocks();
        List<TedeeKeypad> keypads = localClient.getKeypads();
        List<TedeeGateway> gateways = localClient.getGateways();
        Map<Long, String> lockNames = new ConcurrentHashMap<>();
        for (TedeeLock lock : locks) {
            if (lock.id != null) {
                if (lock.name != null) {
                    lockNames.put(lock.id, lock.name);
                }
                TedeeLockHandler lockHandler = registeredLocks.get(lock.id);
                if (lockHandler != null) {
                    lockHandler.updateLockData(lock);
                }
            }
        }
        for (TedeeKeypad keypad : keypads) {
            if (keypad.id != null) {
                TedeeKeypadHandler keypadHandler = registeredKeypads.get(keypad.id);
                if (keypadHandler != null) {
                    keypadHandler.updateKeypadData(keypad, lockNames.get(keypad.connectedToLockId));
                }
            }
        }
        for (TedeeGateway gateway : gateways) {
            if (gateway.id != null) {
                TedeeGatewayHandler gatewayHandler = registeredGateways.get(gateway.id);
                if (gatewayHandler != null) {
                    gatewayHandler.updateGatewayData(gateway);
                }
            }
        }
        return new TedeeDeviceSnapshot(locks, keypads, gateways);
    }

    private void pollDeviceStates() {
        try {
            refreshAndGetDevices();
            updateStatus(ThingStatus.ONLINE);
        } catch (Exception e) {
            logger.warn("Error while refreshing Tedee devices: {}", e.getMessage());
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.COMMUNICATION_ERROR,
                    "API request failed: " + e.getMessage());
        }
    }
}
