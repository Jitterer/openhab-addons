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
package org.openhab.binding.tedee.internal;

import static org.openhab.binding.tedee.internal.TedeeBindingConstants.THING_TYPE_BRIDGE;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.THING_TYPE_GATEWAY;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.THING_TYPE_KEYPAD;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.THING_TYPE_LOCAL_BRIDGE;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.THING_TYPE_LOCAL_LOCK;
import static org.openhab.binding.tedee.internal.TedeeBindingConstants.THING_TYPE_LOCK;

import java.util.Set;

import org.openhab.binding.tedee.internal.handler.TedeeBridgeHandler;
import org.openhab.binding.tedee.internal.handler.TedeeGatewayHandler;
import org.openhab.binding.tedee.internal.handler.TedeeKeypadHandler;
import org.openhab.binding.tedee.internal.handler.TedeeLocalBridgeHandler;
import org.openhab.binding.tedee.internal.handler.TedeeLocalLockHandler;
import org.openhab.binding.tedee.internal.handler.TedeeLockHandler;
import org.openhab.core.thing.Bridge;
import org.openhab.core.thing.Thing;
import org.openhab.core.thing.ThingTypeUID;
import org.openhab.core.thing.binding.BaseThingHandlerFactory;
import org.openhab.core.thing.binding.ThingHandler;
import org.openhab.core.thing.binding.ThingHandlerFactory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;

/**
 * Registers handlers for Bridges and Lock things in openHAB.
 *
 */
@Component(service = ThingHandlerFactory.class, configurationPid = "binding.tedee")
public class TedeeHandlerFactory extends BaseThingHandlerFactory {

    private static final Set<ThingTypeUID> SUPPORTED_THING_TYPES_UIDS = Set.of(THING_TYPE_BRIDGE, THING_TYPE_LOCK,
            THING_TYPE_KEYPAD, THING_TYPE_GATEWAY, THING_TYPE_LOCAL_BRIDGE, THING_TYPE_LOCAL_LOCK);

    @Activate
    public TedeeHandlerFactory() {
        super();
    }

    @Override
    public boolean supportsThingType(ThingTypeUID thingTypeUID) {
        return SUPPORTED_THING_TYPES_UIDS.contains(thingTypeUID);
    }

    @Override
    protected ThingHandler createHandler(Thing thing) {
        ThingTypeUID thingTypeUID = thing.getThingTypeUID();

        if (TedeeBindingConstants.THING_TYPE_BRIDGE.equals(thingTypeUID)) {
            return new TedeeBridgeHandler((Bridge) thing);
        } else if (TedeeBindingConstants.THING_TYPE_LOCK.equals(thingTypeUID)) {
            return new TedeeLockHandler(thing);
        } else if (TedeeBindingConstants.THING_TYPE_KEYPAD.equals(thingTypeUID)) {
            return new TedeeKeypadHandler(thing);
        } else if (TedeeBindingConstants.THING_TYPE_GATEWAY.equals(thingTypeUID)) {
            return new TedeeGatewayHandler(thing);
        } else if (TedeeBindingConstants.THING_TYPE_LOCAL_BRIDGE.equals(thingTypeUID)) {
            return new TedeeLocalBridgeHandler((Bridge) thing);
        } else if (TedeeBindingConstants.THING_TYPE_LOCAL_LOCK.equals(thingTypeUID)) {
            return new TedeeLocalLockHandler(thing);
        }

        return null;
    }
}
