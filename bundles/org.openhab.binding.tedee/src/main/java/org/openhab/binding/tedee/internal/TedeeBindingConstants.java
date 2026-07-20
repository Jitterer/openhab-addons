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

import org.openhab.core.thing.ThingTypeUID;

/**
 * Constant values used throughout the Tedee Smart Lock binding.
 *
 */
public final class TedeeBindingConstants {

    public static final String BINDING_ID = "tedee";

    // Thing Types
    public static final ThingTypeUID THING_TYPE_BRIDGE = new ThingTypeUID(BINDING_ID, "bridge");
    public static final ThingTypeUID THING_TYPE_LOCK = new ThingTypeUID(BINDING_ID, "lock");
    public static final ThingTypeUID THING_TYPE_KEYPAD = new ThingTypeUID(BINDING_ID, "keypad");
    public static final ThingTypeUID THING_TYPE_GATEWAY = new ThingTypeUID(BINDING_ID, "gateway");
    public static final ThingTypeUID THING_TYPE_LOCAL_BRIDGE = new ThingTypeUID(BINDING_ID, "local-bridge");
    public static final ThingTypeUID THING_TYPE_LOCAL_LOCK = new ThingTypeUID(BINDING_ID, "local-lock");

    // Channels
    public static final String CHANNEL_STATE = "state";
    public static final String CHANNEL_LOCK_STATE = "lock-state";
    public static final String CHANNEL_DOOR_STATE = "door-state";
    public static final String CHANNEL_BATTERY_LEVEL = "battery-level";
    public static final String CHANNEL_IS_CHARGING = "is-charging";
    public static final String CHANNEL_PULL_SPRING = "pull-spring";
    public static final String CHANNEL_IS_CONNECTED = "is-connected";
    public static final String CHANNEL_CONNECTED_LOCK_NAME = "connected-lock-name";
    public static final String CHANNEL_JAMMED = "jammed";
    public static final String CHANNEL_RSSI = "rssi";
    public static final String CHANNEL_FIRMWARE_VERSION = "firmware-version";
    public static final String CHANNEL_AUTO_LOCK_ENABLED = "auto-lock-enabled";
    public static final String CHANNEL_AUTO_LOCK_DELAY = "auto-lock-delay";
    public static final String CHANNEL_AUTO_LOCK_IMPLICIT_ENABLED = "auto-lock-implicit-enabled";
    public static final String CHANNEL_AUTO_LOCK_IMPLICIT_DELAY = "auto-lock-implicit-delay";
    public static final String CHANNEL_PULL_SPRING_ENABLED = "pull-spring-enabled";
    public static final String CHANNEL_PULL_SPRING_DURATION = "pull-spring-duration";
    public static final String CHANNEL_AUTO_PULL_SPRING_ENABLED = "auto-pull-spring-enabled";
    public static final String CHANNEL_POSTPONED_LOCK_ENABLED = "postponed-lock-enabled";
    public static final String CHANNEL_POSTPONED_LOCK_DELAY = "postponed-lock-delay";
    public static final String CHANNEL_BUTTON_LOCK_ENABLED = "button-lock-enabled";
    public static final String CHANNEL_BUTTON_UNLOCK_ENABLED = "button-unlock-enabled";
    public static final String CHANNEL_CLOUD_CONNECTED = "cloud-connected";

    // Configuration and discovery properties
    public static final String CONFIG_LOCK_ID = "lockId";
    public static final String CONFIG_KEYPAD_ID = "keypadId";
    public static final String CONFIG_GATEWAY_ID = "gatewayId";
    public static final String PROPERTY_CONNECTED_LOCK_ID = "connectedLockId";

    private TedeeBindingConstants() {
    }
}
