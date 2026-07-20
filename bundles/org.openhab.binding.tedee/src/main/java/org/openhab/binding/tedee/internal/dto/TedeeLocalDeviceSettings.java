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
 * Read-only lock settings returned by the local Tedee REST API.
 *
 */
public class TedeeLocalDeviceSettings {

    public @Nullable Integer autoLockEnabled;
    public @Nullable Integer autoLockDelay;
    public @Nullable Integer autoLockImplicitEnabled;
    public @Nullable Integer autoLockImplicitDelay;
    public @Nullable Integer pullSpringEnabled;
    public @Nullable Integer pullSpringDuration;
    public @Nullable Integer autoPullSpringEnabled;
    public @Nullable Integer postponedLockEnabled;
    public @Nullable Integer postponedLockDelay;
    public @Nullable Integer buttonLockEnabled;
    public @Nullable Integer buttonUnlockEnabled;
}
