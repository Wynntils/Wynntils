/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.inventory;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.mc.event.HotbarSlotExtractEvent;
import com.wynntils.mc.event.ItemCountOverlayExtractEvent;
import com.wynntils.mc.event.SlotWidgetExtractEvent;
import com.wynntils.models.items.WynnItem;
import com.wynntils.models.items.properties.CountedItemProperty;
import com.wynntils.models.items.properties.LeveledItemProperty;
import com.wynntils.models.items.properties.UsesItemProperty;
import com.wynntils.utils.mc.KeyboardUtils;
import java.util.Optional;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.INVENTORY)
public class ExtendedItemCountFeature extends Feature {
    @Persisted
    private final Config<Boolean> inventoryTextOverlayEnabled = new Config<>(true);

    @Persisted
    private final Config<Boolean> hotbarTextOverlayEnabled = new Config<>(true);

    @Persisted
    private final Config<Boolean> showLevel = new Config<>(true);

    private boolean isInventory;

    public ExtendedItemCountFeature() {
        super(ProfileDefault.ENABLED);
    }

    @SubscribeEvent
    public void onSlotWidgetExtractPre(SlotWidgetExtractEvent.Pre e) {
        isInventory = true;
    }

    @SubscribeEvent
    public void onHotbarSlotExtractPre(HotbarSlotExtractEvent.Pre e) {
        isInventory = false;
    }

    @SubscribeEvent
    public void onItemCountOverlayExtract(ItemCountOverlayExtractEvent event) {
        if (isInventory && !inventoryTextOverlayEnabled.get()) return;
        if (!isInventory && !hotbarTextOverlayEnabled.get()) return;

        Optional<WynnItem> wynnItemOpt = Models.Item.getWynnItem(event.getItemStack());
        if (wynnItemOpt.isEmpty()) return;

        WynnItem wynnItem = wynnItemOpt.get();

        switch (wynnItem) {
            case LeveledItemProperty leveledItem
            when showLevel.get() && KeyboardUtils.isKeyDown(InputConstants.KEY_LCONTROL) && isInventory ->
                event.setCountString(String.valueOf(leveledItem.getLevel()));
            case UsesItemProperty usesItem
            when usesItem.hasCount() -> {
                event.setCountString(String.valueOf(
                        usesItem.getCount() * event.getItemStack().getCount()));
                event.setCountColor(usesItem.getCountColor().asInt());
            }
            case CountedItemProperty countedItem
            when countedItem.hasCount() -> {
                event.setCountString(String.valueOf(countedItem.getCount()));
                event.setCountColor(countedItem.getCountColor().asInt());
            }
            default -> {}
        }
    }
}
