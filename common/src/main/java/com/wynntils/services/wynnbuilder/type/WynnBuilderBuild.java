/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder.type;

import com.wynntils.models.elements.type.Powder;
import com.wynntils.utils.type.Pair;
import java.util.List;
import java.util.Optional;

public record WynnBuilderBuild(
        int version,
        List<WynnBuilderEquipment> equipment,
        List<List<Pair<Powder, Integer>>> powders,
        List<Optional<Integer>> tomes,
        List<Optional<Integer>> skillPoints,
        int level,
        List<Optional<WynnBuilderAspect>> aspects,
        List<Boolean> abilityTreeBits) {
    // Helmet, chestplate, leggings, boots, ring, ring, bracelet, necklace, weapon, see
    // https://github.com/wynnbuilder/wynnbuilder.github.io/blob/0288d044948193c58c54ba2fb715e09e67be1dec/js/builder/builder_constants.js#L33-L43
    public static final int EQUIPMENT_SLOTS = 9;
    public static final int WEAPON_SLOT = 8;
    public static final List<Integer> POWDERABLE_SLOTS = List.of(0, 1, 2, 3, WEAPON_SLOT);

    public WynnBuilderEquipment weapon() {
        return equipment.get(WEAPON_SLOT);
    }
}
