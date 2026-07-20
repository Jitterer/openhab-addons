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

public class TedeeBridgeConfig {

    public static final String DEFAULT_API_ROOT = "https://api.tedee.com/api/V37/my";

    public String apiToken;
    public String apiRoot = DEFAULT_API_ROOT;
    public int refreshInterval = 60;

    public String getApiToken() {
        return apiToken;
    }

    public String getApiRoot() {
        return apiRoot == null || apiRoot.isBlank() ? DEFAULT_API_ROOT : apiRoot;
    }

    public int getRefreshInterval() {
        return refreshInterval;
    }
}
