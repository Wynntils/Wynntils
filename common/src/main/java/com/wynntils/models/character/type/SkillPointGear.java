/*
 * Copyright © Wynntils 2026-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.character.type;

import com.wynntils.core.components.Models;
import com.wynntils.models.gear.type.GearInstanceRequirements;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.items.items.game.GearItem;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;

public record SkillPointGear(String name, ItemSkillPoints skillPoints, GearInstanceRequirements requirements) {
    public static Optional<SkillPointGear> fromItemStack(ItemStack itemStack) {
        return Models.Item.getWynnItem(itemStack)
                .map(wynnItem -> switch (wynnItem) {
                    case GearItem gear ->
                        new SkillPointGear(
                                gear.getName(),
                                ItemSkillPoints.fromGearInfo(gear.getItemInfo()),
                                gear.getGearInstanceRequirements());
                    case CraftedGearItem gear ->
                        new SkillPointGear(
                                gear.getName(),
                                ItemSkillPoints.fromCraftedGear(gear, true),
                                gear.getGearInstanceRequirements());
                    default -> null;
                })
                // The requirements are only known after the stats page of the item was shown
                .filter(gear -> gear.requirements() != null);
    }
}
