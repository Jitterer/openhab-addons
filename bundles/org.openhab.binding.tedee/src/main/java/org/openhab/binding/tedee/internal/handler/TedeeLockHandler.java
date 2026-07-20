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
package org.openhab.binding.tedee.internal.handler;

import org.openhab.binding.tedee.internal.TedeeBindingConstants;
import org.openhab.binding.tedee.internal.api.TedeeCloudApiClient;
import org.openhab.binding.tedee.internal.config.TedeeLockConfig;
import org.openhab.binding.tedee.internal.dto.TedeeDeviceState;
import org.openhab.binding.tedee.internal.dto.TedeeLock;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handles openHAB commands and reflects state updates for a specific Tedee Smart Lock.
 *
 */
public class TedeeLockHandler extends BaseThingHandler {

    private final Logger logger = LoggerFactory.getLogger(TedeeLockHandler.class);
    private Long lockId;
    private int unlockMode = 4;

    public TedeeLockHandler(Thing thing) {
        super(thing);
    }

    @Override
    public void initialize() {
        TedeeLockConfig config = getConfigAs(TedeeLockConfig.class);
        lockId = config.getLockId();
        unlockMode = config.getMode();

        if (lockId == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR, "Lock-ID fehlt.");
            return;
        }

        TedeeBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler != null) {
            bridgeHandler.registerLockHandler(lockId, this);
            updateStatus(ThingStatus.ONLINE);
        } else {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE, "Parent Bridge ist nicht bereit.");
        }
    }

    @Override
    public void dispose() {
        TedeeBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler != null && lockId != null) {
            bridgeHandler.unregisterLockHandler(lockId);
        }
        super.dispose();
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        // Holt die String-ID aus der ChannelUID, damit Geminis Code darunter direkt funktioniert
        String channelId = channelUID.getId();

        TedeeBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE);
            return;
        }

        TedeeCloudApiClient client = bridgeHandler.getClient();
        if (client == null) {
            return;
        }

        if (command instanceof RefreshType) {
            // State updates occur through Bridge poll cycle
            return;
        }

        scheduler.execute(() -> {
            try {
                if (TedeeBindingConstants.CHANNEL_STATE.equals(channelId)) {
                    if (command == OnOffType.ON) {
                        client.lock(lockId);
                        updateState(TedeeBindingConstants.CHANNEL_LOCK_STATE, new StringType("Locking"));
                    } else if (command == OnOffType.OFF) {
                        client.unlock(lockId, unlockMode);
                        updateState(TedeeBindingConstants.CHANNEL_LOCK_STATE, new StringType("Unlocking"));
                    }
                } else if (TedeeBindingConstants.CHANNEL_PULL_SPRING.equals(channelId)) {
                    if (command == OnOffType.ON) {
                        client.pullSpring(lockId);
                        updateState(TedeeBindingConstants.CHANNEL_LOCK_STATE, new StringType("Pulling"));
                        scheduler.schedule(() -> {
                            updateState(TedeeBindingConstants.CHANNEL_PULL_SPRING, OnOffType.OFF);
                        }, 2, java.util.concurrent.TimeUnit.SECONDS);
                    }
                }
            } catch (Exception e) {
                logger.error("Fehler beim Senden des Befehls an Tedee Smart Lock {}: {}", lockId, e.getMessage());
            }
        });
    }

    /**
     * Called by Bridge poll cycles to update state channels.
     */
    public void updateLockData(TedeeLock lock) {
        try {
            boolean isConnected = Boolean.TRUE.equals(lock.isConnected);
            updateState(TedeeBindingConstants.CHANNEL_IS_CONNECTED,
                    isConnected ? OpenClosedType.OPEN : OpenClosedType.CLOSED);
            updateStatus(isConnected ? ThingStatus.ONLINE : ThingStatus.OFFLINE,
                    isConnected ? ThingStatusDetail.NONE : ThingStatusDetail.COMMUNICATION_ERROR);

            TedeeDeviceState deviceState = lock.deviceState;
            if (deviceState == null) {
                return;
            }

            Integer batteryLevel = deviceState.batteryLevel;
            if (batteryLevel != null) {
                updateState(TedeeBindingConstants.CHANNEL_BATTERY_LEVEL, new DecimalType(batteryLevel.intValue()));
            }
            Boolean isCharging = deviceState.isCharging;
            if (isCharging != null) {
                updateState(TedeeBindingConstants.CHANNEL_IS_CHARGING, isCharging ? OnOffType.ON : OnOffType.OFF);
            }
            Integer doorState = deviceState.doorState;
            if (doorState != null) {
                updateState(TedeeBindingConstants.CHANNEL_DOOR_STATE,
                        new StringType(mapDoorState(doorState.intValue())));
            }

            Integer lockState = deviceState.state;
            if (lockState != null) {
                String stateStr = mapLockState(lockState.intValue());
                updateState(TedeeBindingConstants.CHANNEL_LOCK_STATE, new StringType(stateStr));

                if ("Locked".equals(stateStr)) {
                    updateState(TedeeBindingConstants.CHANNEL_STATE, OnOffType.ON);
                } else if ("Unlocked".equals(stateStr)) {
                    updateState(TedeeBindingConstants.CHANNEL_STATE, OnOffType.OFF);
                }
            }
        } catch (Exception e) {
            logger.warn("Fehler beim Aktualisieren der Kanäle für Tedee Schloss {}: {}", lockId, e.getMessage());
        }
    }

    static String mapLockState(int state) {
        return switch (state) {
            case 0 -> "Uncalibrated";
            case 1 -> "Calibrating";
            case 2 -> "Unlocked";
            case 3 -> "SemiLocked";
            case 4 -> "Unlocking";
            case 5 -> "Locking";
            case 6 -> "Locked";
            case 7 -> "Pulled";
            case 8 -> "Pulling";
            case 18 -> "Updating";
            default -> "Unknown";
        };
    }

    static String mapDoorState(int state) {
        return switch (state) {
            case 0 -> "NotPaired";
            case 1 -> "Disconnected";
            case 2 -> "Opened";
            case 3 -> "Closed";
            case 4 -> "Uncalibrated";
            default -> "Unknown";
        };
    }

    private TedeeBridgeHandler getBridgeHandler() {
        Bridge bridge = getBridge();
        if (bridge == null) {
            return null;
        }
        return (TedeeBridgeHandler) bridge.getHandler();
    }
}
