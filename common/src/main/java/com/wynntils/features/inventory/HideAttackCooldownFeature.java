/*
 * Copyright © Wynntils 2025-2027.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.inventory;

import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.mc.event.ItemCooldownExtractEvent;
import com.wynntils.utils.wynn.ItemUtils;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.INVENTORY)
public class HideAttackCooldownFeature extends Feature {
    public HideAttackCooldownFeature() {
        super(ProfileDefault.ENABLED);
    }

    @SubscribeEvent
    public void onItemCooldownExtract(ItemCooldownExtractEvent event) {
        if (ItemUtils.isWeapon(event.getItemStack())) return;

        event.setCanceled(true);
    }
}
