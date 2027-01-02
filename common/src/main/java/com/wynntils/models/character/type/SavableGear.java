/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.character.type;

import com.wynntils.models.items.encoding.type.ItemType;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCraft;

// The craft is null if unknown, as it can't be found from the item itself
public record SavableGear(String encoded, String itemName, ItemType itemType, WynnBuilderCraft craft)
        implements SavableItem {
    public SavableGear() {
        this("", null, ItemType.GEAR);
    }

    public SavableGear(String encoded, String itemName) {
        this(encoded, itemName, ItemType.GEAR);
    }

    public SavableGear(String encoded, String itemName, ItemType itemType) {
        this(encoded, itemName, itemType, null);
    }
}
