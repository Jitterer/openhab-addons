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

import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.tedee.internal.TedeeBindingConstants;
import org.openhab.binding.tedee.internal.api.TedeeLocalApiClient;
import org.openhab.binding.tedee.internal.config.TedeeLocalLockConfig;
import org.openhab.binding.tedee.internal.dto.TedeeLocalDeviceSettings;
import org.openhab.binding.tedee.internal.dto.TedeeLocalLock;
import org.openhab.core.library.types.DecimalType;
import org.openhab.core.library.types.OnOffType;
import org.openhab.core.library.types.OpenClosedType;
import org.openhab.core.library.types.StringType;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseThingHandler;
import org.openhab.core.types.Command;
import org.openhab.core.types.RefreshType;
import org.openhab.core.types.UnDefType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handles a lock paired with a local Tedee Bridge.
 *
 */
@NonNullByDefault
public class TedeeLocalLockHandler extends BaseThingHandler {

    private final Logger logger = LoggerFactory.getLogger(TedeeLocalLockHandler.class);

    private @Nullable Long lockId;
    private int unlockMode = 4;

    public TedeeLocalLockHandler(Thing thing) {
        super(thing);
    }

    @Override
    public void initialize() {
        TedeeLocalLockConfig config = getConfigAs(TedeeLocalLockConfig.class);
        Long configuredLockId = config.getLockId();
        lockId = configuredLockId;
        unlockMode = config.getMode();
        if (configuredLockId == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR, "Lock ID is missing.");
            return;
        }
        TedeeLocalBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE);
            return;
        }
        bridgeHandler.registerLockHandler(configuredLockId, this);
        updateStatus(ThingStatus.ONLINE);
        bridgeHandler.refreshDevices();
    }

    @Override
    public void dispose() {
        TedeeLocalBridgeHandler bridgeHandler = getBridgeHandler();
        Long localLockId = lockId;
        if (bridgeHandler != null && localLockId != null) {
            bridgeHandler.unregisterLockHandler(localLockId);
        }
        super.dispose();
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        TedeeLocalBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE);
            return;
        }
        if (command instanceof RefreshType) {
            bridgeHandler.refreshDevices();
            return;
        }

        TedeeLocalApiClient client = bridgeHandler.getClient();
        Long localLockId = lockId;
        if (client == null || localLockId == null) {
            return;
        }
        scheduler.execute(() -> {
            try {
                String channelId = channelUID.getId();
                if (TedeeBindingConstants.CHANNEL_STATE.equals(channelId)) {
                    if (command == OnOffType.ON) {
                        client.lock(localLockId);
                        updateState(TedeeBindingConstants.CHANNEL_LOCK_STATE, new StringType("Locking"));
                    } else if (command == OnOffType.OFF) {
                        client.unlock(localLockId, unlockMode);
                        updateState(TedeeBindingConstants.CHANNEL_LOCK_STATE, new StringType("Unlocking"));
                    }
                } else if (TedeeBindingConstants.CHANNEL_PULL_SPRING.equals(channelId) && command == OnOffType.ON) {
                    client.pullSpring(localLockId);
                    updateState(TedeeBindingConstants.CHANNEL_LOCK_STATE, new StringType("Pulling"));
                    scheduler.schedule(() -> updateState(TedeeBindingConstants.CHANNEL_PULL_SPRING, OnOffType.OFF), 2,
                            TimeUnit.SECONDS);
                }
            } catch (Exception e) {
                logger.warn("Unable to send local Tedee command to lock {}: {}", localLockId, e.getMessage());
            }
        });
    }

    public void updateLockData(TedeeLocalLock lock) {
        boolean connected = Integer.valueOf(1).equals(lock.isConnected);
        updateState(TedeeBindingConstants.CHANNEL_IS_CONNECTED,
                connected ? OpenClosedType.OPEN : OpenClosedType.CLOSED);
        updateStatus(connected ? ThingStatus.ONLINE : ThingStatus.OFFLINE,
                connected ? ThingStatusDetail.NONE : ThingStatusDetail.COMMUNICATION_ERROR);

        updateNumber(TedeeBindingConstants.CHANNEL_RSSI, lock.rssi);
        updateBoolean(TedeeBindingConstants.CHANNEL_JAMMED, lock.jammed);
        updateBoolean(TedeeBindingConstants.CHANNEL_IS_CHARGING, lock.isCharging);
        if (lock.version != null) {
            updateState(TedeeBindingConstants.CHANNEL_FIRMWARE_VERSION, new StringType(lock.version));
        }
        Integer batteryLevel = lock.batteryLevel;
        if (batteryLevel != null) {
            if (batteryLevel.intValue() == 255) {
                updateState(TedeeBindingConstants.CHANNEL_BATTERY_LEVEL, UnDefType.UNDEF);
            } else {
                updateNumber(TedeeBindingConstants.CHANNEL_BATTERY_LEVEL, batteryLevel);
            }
        }
        Integer doorState = lock.doorState;
        if (doorState != null) {
            updateState(TedeeBindingConstants.CHANNEL_DOOR_STATE,
                    new StringType(TedeeLockHandler.mapDoorState(doorState.intValue())));
        }
        Integer lockState = lock.state;
        if (lockState != null) {
            String state = mapLockState(lockState.intValue());
            updateState(TedeeBindingConstants.CHANNEL_LOCK_STATE, new StringType(state));
            if ("Locked".equals(state)) {
                updateState(TedeeBindingConstants.CHANNEL_STATE, OnOffType.ON);
            } else if ("Unlocked".equals(state)) {
                updateState(TedeeBindingConstants.CHANNEL_STATE, OnOffType.OFF);
            }
        }
        updateSettings(lock.deviceSettings);
        updateThingProperties(lock);
    }

    static String mapLockState(int state) {
        return state == 255 ? "Unpulling" : TedeeLockHandler.mapLockState(state);
    }

    private void updateSettings(@Nullable TedeeLocalDeviceSettings settings) {
        if (settings == null) {
            return;
        }
        updateBoolean(TedeeBindingConstants.CHANNEL_AUTO_LOCK_ENABLED, settings.autoLockEnabled);
        updateNumber(TedeeBindingConstants.CHANNEL_AUTO_LOCK_DELAY, settings.autoLockDelay);
        updateBoolean(TedeeBindingConstants.CHANNEL_AUTO_LOCK_IMPLICIT_ENABLED, settings.autoLockImplicitEnabled);
        updateNumber(TedeeBindingConstants.CHANNEL_AUTO_LOCK_IMPLICIT_DELAY, settings.autoLockImplicitDelay);
        updateBoolean(TedeeBindingConstants.CHANNEL_PULL_SPRING_ENABLED, settings.pullSpringEnabled);
        updateNumber(TedeeBindingConstants.CHANNEL_PULL_SPRING_DURATION, settings.pullSpringDuration);
        updateBoolean(TedeeBindingConstants.CHANNEL_AUTO_PULL_SPRING_ENABLED, settings.autoPullSpringEnabled);
        updateBoolean(TedeeBindingConstants.CHANNEL_POSTPONED_LOCK_ENABLED, settings.postponedLockEnabled);
        updateNumber(TedeeBindingConstants.CHANNEL_POSTPONED_LOCK_DELAY, settings.postponedLockDelay);
        updateBoolean(TedeeBindingConstants.CHANNEL_BUTTON_LOCK_ENABLED, settings.buttonLockEnabled);
        updateBoolean(TedeeBindingConstants.CHANNEL_BUTTON_UNLOCK_ENABLED, settings.buttonUnlockEnabled);
    }

    private void updateBoolean(String channel, @Nullable Integer value) {
        if (value != null) {
            updateState(channel, value == 1 ? OnOffType.ON : OnOffType.OFF);
        }
    }

    private void updateNumber(String channel, @Nullable Integer value) {
        if (value != null) {
            updateState(channel, new DecimalType(value));
        }
    }

    private void updateThingProperties(TedeeLocalLock lock) {
        var properties = editProperties();
        putProperty(properties, Thing.PROPERTY_SERIAL_NUMBER, lock.serialNumber);
        putProperty(properties, Thing.PROPERTY_FIRMWARE_VERSION, lock.version);
        if (lock.type != null) {
            properties.put("deviceType", String.valueOf(lock.type));
        }
        updateProperties(properties);
    }

    private void putProperty(Map<String, String> properties, String key, @Nullable String value) {
        if (value != null && !value.isBlank()) {
            properties.put(key, value);
        }
    }

    private @Nullable TedeeLocalBridgeHandler getBridgeHandler() {
        Bridge bridge = getBridge();
        return bridge != null && bridge.getHandler() instanceof TedeeLocalBridgeHandler handler ? handler : null;
    }
}
