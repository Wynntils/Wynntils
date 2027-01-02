/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.handlers.tooltip.type;

public enum ItemSourceType {
    // Real items
    ITEM,
    // Fake items that have been decoded
    ENCODED,
    // Items displayed in the guide screen
    GUIDE,
    // Items displayed in the crafted preview screen
    CRAFTED_PREVIEW
}
