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
package org.openhab.binding.tedee.internal.config;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

/**
 * Configuration for a local Tedee Bridge REST API.
 *
 */
@NonNullByDefault
public class TedeeLocalBridgeConfig {

    public @Nullable String apiRoot;
    public @Nullable String apiToken;
    public boolean encryptedToken;
    public int refreshInterval = 10;

    public @Nullable String getApiRoot() {
        return apiRoot;
    }

    public @Nullable String getApiToken() {
        return apiToken;
    }

    public int getRefreshInterval() {
        return refreshInterval;
    }
}
