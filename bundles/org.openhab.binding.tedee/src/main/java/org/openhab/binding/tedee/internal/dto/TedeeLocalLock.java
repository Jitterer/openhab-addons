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
package org.openhab.binding.tedee.internal.dto;

import org.eclipse.jdt.annotation.Nullable;

/**
 * Lock details returned by the local Tedee REST API.
 *
 */
public class TedeeLocalLock {

    public @Nullable Long id;
    public @Nullable String name;
    public @Nullable Integer type;
    public @Nullable String serialNumber;
    public @Nullable Integer isConnected;
    public @Nullable Integer rssi;
    public @Nullable Integer deviceRevision;
    public @Nullable String version;
    public @Nullable Integer state;
    public @Nullable Integer jammed;
    public @Nullable Integer doorState;
    public @Nullable Integer batteryLevel;
    public @Nullable Integer isCharging;
    public @Nullable TedeeLocalDeviceSettings deviceSettings;
}
