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

import java.util.List;

/**
 * A consistent set of Tedee devices returned during one refresh.
 *
 */

public record TedeeDeviceSnapshot(List<TedeeLock> locks, List<TedeeKeypad> keypads, List<TedeeGateway> gateways) {
}
