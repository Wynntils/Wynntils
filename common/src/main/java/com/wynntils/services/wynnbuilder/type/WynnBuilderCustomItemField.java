/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder.type;

import java.util.List;

// The values are only present for enums
public record WynnBuilderCustomItemField(String name, WynnBuilderCustomItemFieldType type, List<String> values) {}
