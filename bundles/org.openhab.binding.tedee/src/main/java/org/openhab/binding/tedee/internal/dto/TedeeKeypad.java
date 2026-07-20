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
 * Relevant fields returned by the Tedee keypad endpoints.
 *
 */
public class TedeeKeypad {

    public @Nullable Long id;
    public @Nullable String name;
    public @Nullable String serialNumber;
    public @Nullable Boolean isConnected;
    public @Nullable Long connectedToLockId;
    public @Nullable Long connectedToId;
    public @Nullable TedeeDeviceState deviceState;
}
