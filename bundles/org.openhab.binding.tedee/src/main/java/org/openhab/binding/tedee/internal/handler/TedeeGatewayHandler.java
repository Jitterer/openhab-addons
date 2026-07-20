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

import org.openhab.binding.tedee.internal.TedeeBindingConstants;
import org.openhab.binding.tedee.internal.config.TedeeGatewayConfig;
import org.openhab.binding.tedee.internal.dto.TedeeGateway;
import org.openhab.core.library.types.OpenClosedType;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.ChannelUID;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingStatus;
import org.openhab.core.thing.ThingStatusDetail;
import org.openhab.core.thing.binding.BaseThingHandler;
import org.openhab.core.types.Command;
import org.openhab.core.types.RefreshType;

/**
 * Updates channels for a physical Tedee Bridge.
 *
 */
public class TedeeGatewayHandler extends BaseThingHandler {

    private Long gatewayId;

    public TedeeGatewayHandler(Thing thing) {
        super(thing);
    }

    @Override
    public void initialize() {
        gatewayId = getConfigAs(TedeeGatewayConfig.class).getGatewayId();
        if (gatewayId == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.CONFIGURATION_ERROR, "Gateway ID is missing.");
            return;
        }
        TedeeBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler == null) {
            updateStatus(ThingStatus.OFFLINE, ThingStatusDetail.BRIDGE_OFFLINE);
            return;
        }
        bridgeHandler.registerGatewayHandler(gatewayId, this);
        updateStatus(ThingStatus.ONLINE);
    }

    @Override
    public void dispose() {
        TedeeBridgeHandler bridgeHandler = getBridgeHandler();
        if (bridgeHandler != null && gatewayId != null) {
            bridgeHandler.unregisterGatewayHandler(gatewayId);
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

    public void updateGatewayData(TedeeGateway gateway) {
        boolean connected = Boolean.TRUE.equals(gateway.isConnected);
        updateState(TedeeBindingConstants.CHANNEL_IS_CONNECTED,
                connected ? OpenClosedType.OPEN : OpenClosedType.CLOSED);
        updateStatus(connected ? ThingStatus.ONLINE : ThingStatus.OFFLINE,
                connected ? ThingStatusDetail.NONE : ThingStatusDetail.COMMUNICATION_ERROR);
    }

    private TedeeBridgeHandler getBridgeHandler() {
        Bridge bridge = getBridge();
        return bridge != null && bridge.getHandler() instanceof TedeeBridgeHandler handler ? handler : null;
    }
}
