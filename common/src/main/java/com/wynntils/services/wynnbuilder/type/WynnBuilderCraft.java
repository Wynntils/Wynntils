/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.wynnbuilder.type;

import com.wynntils.models.gear.type.GearAttackSpeed;
import java.util.List;

public record WynnBuilderCraft(
        int recipeId, List<Integer> ingredientIds, List<Integer> materialTiers, GearAttackSpeed attackSpeed) {}
