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

import org.eclipse.jdt.annotation.Nullable;
import org.openhab.binding.tedee.internal.TedeeBindingConstants;
import org.openhab.binding.tedee.internal.config.TedeeKeypadConfig;
import org.openhab.binding.tedee.internal.dto.TedeeDeviceState;
import org.openhab.binding.tedee.internal.dto.TedeeKeypad;
import org.openhab.core.library.types.DecimalType;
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

/**
 * Updates channels for a Tedee Keypad.
 *
 */
public class TedeeKeypadHandler extends BaseThingHandler {

    private Long keypadId;

    public TedeeKeypadHandler(Thing thing) {
        super(thing);
    }

    @Override
    public void initialize() {
        keypadId = getConfigAs(TedeeKeypadConfig.class).getKeypadId();
        if (keypadId == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR, "Keypad ID is missing.");
            return;
        }
        TedeeBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE);
            return;
        }
        bridgeHandler.registerKeypadHandler(keypadId, this);
        updateStatus(ThingStatus.ONLINE);
    }

    @Override
    public void dispose() {
        TedeeBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler != null && keypadId != null) {
            bridgeHandler.unregisterKeypadHandler(keypadId);
        }
        super.dispose();
    }

    @Override
    public void handleCommand(ChannelUID channelUID, Command command) {
        if (command instanceof RefreshType) {
            TedeeBridgeHandler bridgeHandler = getBridgeHandler();
            if (bridgeHandler != null) {
                bridgeHandler.refreshDevices();
            }
        }
    }

    public void updateKeypadData(TedeeKeypad keypad, @Nullable String connectedLockName) {
        boolean connected = Boolean.TRUE.equals(keypad.isConnected);
        updateState(TedeeBindingConstants.CHANNEL_IS_CONNECTED,
                connected ? OpenClosedType.OPEN : OpenClosedType.CLOSED);
        updateStatus(connected ? ThingStatus.ONLINE : ThingStatus.OFFLINE,
                connected ? ThingStatusDetail.NONE : ThingStatusDetail.COMMUNICATION_ERROR);

        TedeeDeviceState deviceState = keypad.deviceState;
        if (deviceState != null) {
            Integer batteryLevel = deviceState.batteryLevel;
            if (batteryLevel != null) {
                updateState(TedeeBindingConstants.CHANNEL_BATTERY_LEVEL, new DecimalType(batteryLevel.intValue()));
            }
        }
        if (connectedLockName != null) {
            updateState(TedeeBindingConstants.CHANNEL_CONNECTED_LOCK_NAME, new StringType(connectedLockName));
        }
    }

    private TedeeBridgeHandler getBridgeHandler() {
        Bridge bridge = getBridge();
        return bridge != null && bridge.getHandler() instanceof TedeeBridgeHandler handler ? handler : null;
    }
}
