/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.profession.type;

import com.wynntils.utils.type.RangedValue;
import java.util.Map;

public record RecipeInfo(
        String recipeName,
        RangedValue durabilityOrDuration,
        RangedValue basicDuration,
        RangedValue healthOrDamage,
        RangedValue level,
        Map<String, Integer> recipe,
        ProfessionType professionType,
        CraftedItemType craftedItemType,
        int xp) {}
