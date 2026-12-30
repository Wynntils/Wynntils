/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.models.character.type;

import com.wynntils.core.components.Models;
import com.wynntils.models.gear.type.GearInstanceRequirements;
import com.wynntils.models.items.items.game.CraftedGearItem;
import com.wynntils.models.items.items.game.GearItem;
import com.wynntils.services.wynnbuilder.type.WynnBuilderCustomItem;
import com.wynntils.services.wynnbuilder.type.WynnBuilderItemSkillPoints;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;

public record SkillPointGear(
        String name, WynnBuilderItemSkillPoints skillPoints, GearInstanceRequirements requirements) {
    public static Optional<SkillPointGear> fromItemStack(ItemStack itemStack) {
        SkillPointGear skillPointGear =
                switch (Models.Item.getWynnItem(itemStack).orElse(null)) {
                    case GearItem gear ->
                        new SkillPointGear(
                                gear.getName(),
                                WynnBuilderItemSkillPoints.fromGearInfo(gear.getItemInfo()),
                                gear.getGearInstanceRequirements());
                    case CraftedGearItem gear ->
                        new SkillPointGear(
                                gear.getName(),
                                WynnBuilderItemSkillPoints.fromCustomItem(new WynnBuilderCustomItem(gear, true)),
                                gear.getGearInstanceRequirements());
                    case null, default -> null;
                };

        // The requirements are only known after the stats page of the item was shown
        return Optional.ofNullable(skillPointGear).filter(gear -> gear.requirements() != null);
    }
}
