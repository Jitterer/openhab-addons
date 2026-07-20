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

/**
 * Configuration class for the Tedee Smart Lock handler.
 *
 */
public class TedeeLockConfig {

    public Long lockId;
    public int mode = 4;

    public Long getLockId() {
        return lockId;
    }

    public int getMode() {
        return mode;
    }
}
