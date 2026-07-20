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
package org.openhab.binding.tedee.internal.discovery;

import static org.openhab.binding.tedee.internal.TedeeBindingConstants.CONFIG_GATEWAY_ID;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.CONFIG_KEYPAD_ID;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.CONFIG_LOCK_ID;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.PROPERTY_CONNECTED_LOCK_ID;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.THING_TYPE_GATEWAY;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.THING_TYPE_KEYPAD;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.THING_TYPE_LOCK;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.tedee.internal.dto.TedeeDeviceSnapshot;
import org.openhab.binding.tedee.internal.dto.TedeeGateway;
import org.openhab.binding.tedee.internal.dto.TedeeKeypad;
import org.openhab.binding.tedee.internal.dto.TedeeLock;
import org.openhab.binding.tedee.internal.handler.TedeeBridgeHandler;
import org.openhab.core.config.discovery.AbstractThingHandlerDiscoveryService;
import org.openhab.core.config.discovery.DiscoveryResult;
import org.openhab.core.config.discovery.DiscoveryResultBuilder;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingTypeUID;
import org.openhab.core.thing.ThingUID;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ServiceScope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Discovers all locks, keypads and physical bridges available to a Tedee account.
 *
 */
@Component(scope = ServiceScope.PROTOTYPE, service = TedeeDeviceDiscoveryService.class)
@NonNullByDefault
public class TedeeDeviceDiscoveryService extends AbstractThingHandlerDiscoveryService<TedeeBridgeHandler> {

    private static final Set<ThingTypeUID> SUPPORTED_TYPES = Set.of(THING_TYPE_LOCK, THING_TYPE_KEYPAD,
            THING_TYPE_GATEWAY);
    private static final int INITIAL_DISCOVERY_DELAY_SECONDS = 3;
    private static final int DISCOVERY_INTERVAL_SECONDS = 300;

    private final Logger logger = LoggerFactory.getLogger(TedeeDeviceDiscoveryService.class);
    private @Nullable ScheduledFuture<?> backgroundDiscoveryJob;

    public TedeeDeviceDiscoveryService() {
        super(TedeeBridgeHandler.class, SUPPORTED_TYPES, 15, true);
    }

    @Override
    protected void startBackgroundDiscovery() {
        ScheduledFuture<?> job = backgroundDiscoveryJob;
        if (job == null || job.isCancelled()) {
            backgroundDiscoveryJob = scheduler.scheduleWithFixedDelay(this::startScan, INITIAL_DISCOVERY_DELAY_SECONDS,
                    DISCOVERY_INTERVAL_SECONDS, TimeUnit.SECONDS);
        }
    }

    @Override
    protected void stopBackgroundDiscovery() {
        ScheduledFuture<?> job = backgroundDiscoveryJob;
        if (job != null) {
            job.cancel(true);
            backgroundDiscoveryJob = null;
        }
    }

    @Override
    public void startScan() {
        scheduler.execute(() -> {
            try {
                discover(thingHandler.refreshAndGetDevices());
            } catch (IOException e) {
                logger.warn("Unable to discover Tedee devices: {}", e.getMessage());
            }
        });
    }

    private void discover(TedeeDeviceSnapshot snapshot) {
        ThingUID bridgeUID = thingHandler.getThing().getUID();
        for (TedeeLock lock : snapshot.locks()) {
            DiscoveryResult result = createLockResult(bridgeUID, lock);
            if (result != null) {
                thingDiscovered(result);
            }
        }
        for (TedeeKeypad keypad : snapshot.keypads()) {
            DiscoveryResult result = createKeypadResult(bridgeUID, keypad);
            if (result != null) {
                thingDiscovered(result);
            }
        }
        for (TedeeGateway gateway : snapshot.gateways()) {
            DiscoveryResult result = createGatewayResult(bridgeUID, gateway);
            if (result != null) {
                thingDiscovered(result);
            }
        }
    }

    static @Nullable DiscoveryResult createLockResult(ThingUID bridgeUID, TedeeLock lock) {
        Long id = lock.id;
        if (id == null) {
            return null;
        }
        Map<String, Object> properties = baseProperties(lock.serialNumber);
        properties.put(CONFIG_LOCK_ID, id);
        ThingUID uid = new ThingUID(THING_TYPE_LOCK, bridgeUID, String.valueOf(id));
        return DiscoveryResultBuilder.create(uid).withBridge(bridgeUID).withProperties(properties)
                .withRepresentationProperty(CONFIG_LOCK_ID).withLabel(label("Tedee Lock", lock.name, id)).build();
    }

    static @Nullable DiscoveryResult createKeypadResult(ThingUID bridgeUID, TedeeKeypad keypad) {
        Long id = keypad.id;
        if (id == null) {
            return null;
        }
        Map<String, Object> properties = baseProperties(keypad.serialNumber);
        properties.put(CONFIG_KEYPAD_ID, id);
        Long connectedLockId = keypad.connectedToLockId;
        if (connectedLockId != null) {
            properties.put(PROPERTY_CONNECTED_LOCK_ID, connectedLockId);
        }
        ThingUID uid = new ThingUID(THING_TYPE_KEYPAD, bridgeUID, String.valueOf(id));
        return DiscoveryResultBuilder.create(uid).withBridge(bridgeUID).withProperties(properties)
                .withRepresentationProperty(CONFIG_KEYPAD_ID).withLabel(label("Tedee Keypad", keypad.name, id)).build();
    }

    static @Nullable DiscoveryResult createGatewayResult(ThingUID bridgeUID, TedeeGateway gateway) {
        Long id = gateway.id;
        if (id == null) {
            return null;
        }
        Map<String, Object> properties = baseProperties(gateway.serialNumber);
        properties.put(CONFIG_GATEWAY_ID, id);
        ThingUID uid = new ThingUID(THING_TYPE_GATEWAY, bridgeUID, String.valueOf(id));
        return DiscoveryResultBuilder.create(uid).withBridge(bridgeUID).withProperties(properties)
                .withRepresentationProperty(CONFIG_GATEWAY_ID).withLabel(label("Tedee Bridge", gateway.name, id))
                .build();
    }

    private static Map<String, Object> baseProperties(@Nullable String serialNumber) {
        Map<String, Object> properties = new HashMap<>();
        if (serialNumber != null && !serialNumber.isBlank()) {
            properties.put(Thing.PROPERTY_SERIAL_NUMBER, serialNumber);
        }
        return properties;
    }

    private static String label(String prefix, @Nullable String name, Long id) {
        return name == null || name.isBlank() ? prefix + " " + id : name;
    }
}
