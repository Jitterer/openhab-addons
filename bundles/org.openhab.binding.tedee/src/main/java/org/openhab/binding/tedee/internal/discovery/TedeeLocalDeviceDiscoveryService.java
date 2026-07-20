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

import static org.openhab.binding.tedee.internal.TedeeBindingConstants.CONFIG_LOCK_ID;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.THING_TYPE_LOCAL_LOCK;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.tedee.internal.dto.TedeeLocalLock;
import org.openhab.binding.tedee.internal.handler.TedeeLocalBridgeHandler;
import org.openhab.core.config.discovery.AbstractThingHandlerDiscoveryService;
import org.openhab.core.config.discovery.DiscoveryResult;
import org.openhab.core.config.discovery.DiscoveryResultBuilder;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingUID;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ServiceScope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Discovers locks paired with a local Tedee Bridge.
 *
 */
@Component(scope = ServiceScope.PROTOTYPE, service = TedeeLocalDeviceDiscoveryService.class)
@NonNullByDefault
public class TedeeLocalDeviceDiscoveryService extends AbstractThingHandlerDiscoveryService<TedeeLocalBridgeHandler> {

    private static final int INITIAL_DISCOVERY_DELAY_SECONDS = 3;
    private static final int DISCOVERY_INTERVAL_SECONDS = 300;

    private final Logger logger = LoggerFactory.getLogger(TedeeLocalDeviceDiscoveryService.class);
    private @Nullable ScheduledFuture<?> backgroundDiscoveryJob;

    public TedeeLocalDeviceDiscoveryService() {
        super(TedeeLocalBridgeHandler.class, Set.of(THING_TYPE_LOCAL_LOCK), 15, true);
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
                ThingUID bridgeUID = thingHandler.getThing().getUID();
                for (TedeeLocalLock lock : thingHandler.refreshAndGetLocks()) {
                    DiscoveryResult result = createDiscoveryResult(bridgeUID, lock);
                    if (result != null) {
                        thingDiscovered(result);
                    }
                }
            } catch (IOException e) {
                logger.warn("Unable to discover locally paired Tedee locks: {}", e.getMessage());
            }
        });
    }

    static @Nullable DiscoveryResult createDiscoveryResult(ThingUID bridgeUID, TedeeLocalLock lock) {
        Long id = lock.id;
        if (id == null) {
            return null;
        }
        Map<String, Object> properties = new HashMap<>();
        properties.put(CONFIG_LOCK_ID, id);
        String serialNumber = lock.serialNumber;
        if (serialNumber != null && !serialNumber.isBlank()) {
            properties.put(Thing.PROPERTY_SERIAL_NUMBER, serialNumber);
        }
        String version = lock.version;
        if (version != null && !version.isBlank()) {
            properties.put(Thing.PROPERTY_FIRMWARE_VERSION, version);
        }
        ThingUID uid = new ThingUID(THING_TYPE_LOCAL_LOCK, bridgeUID, String.valueOf(id));
        String name = lock.name;
        String label = name == null || name.isBlank() ? "Tedee Local Lock " + id : name;
        return DiscoveryResultBuilder.create(uid).withBridge(bridgeUID).withProperties(properties)
                .withRepresentationProperty(CONFIG_LOCK_ID).withLabel(label).build();
    }
}
