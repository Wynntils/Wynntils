/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder.type;

import java.util.Optional;

public record WynnBuilderEquipment(
        Kind kind, int id, WynnBuilderCraft craft, Optional<WynnBuilderCustomItem> customItem) {
    public static final WynnBuilderEquipment EMPTY = new WynnBuilderEquipment(Kind.EMPTY, -1, null, Optional.empty());

    public static WynnBuilderEquipment normal(int id) {
        return new WynnBuilderEquipment(Kind.NORMAL, id, null, Optional.empty());
    }

    public static WynnBuilderEquipment crafted(WynnBuilderCraft craft) {
        return new WynnBuilderEquipment(Kind.CRAFTED, craft.recipeId(), craft, Optional.empty());
    }

    // The item is empty if the link doesn't contain a type that can be worn
    public static WynnBuilderEquipment custom(Optional<WynnBuilderCustomItem> customItem) {
        return new WynnBuilderEquipment(Kind.CUSTOM, -1, null, customItem);
    }

    public enum Kind {
        EMPTY,
        NORMAL,
        CRAFTED,
        CUSTOM
    }
}
