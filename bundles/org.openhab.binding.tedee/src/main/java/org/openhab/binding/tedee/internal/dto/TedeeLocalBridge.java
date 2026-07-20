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
 * Bridge details returned by the local Tedee REST API.
 *
 */
public class TedeeLocalBridge {

    public @Nullable String name;
    public @Nullable String serialNumber;
    public @Nullable String ssid;
    public @Nullable Integer isConnected;
    public @Nullable String version;
    public @Nullable String wifiVersion;
}
