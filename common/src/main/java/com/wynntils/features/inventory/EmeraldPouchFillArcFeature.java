/*
 * Copyright © Wynntils 2023-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.inventory;

import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.persisted.config.ConfigProfile;
import com.wynntils.mc.event.HotbarSlotExtractEvent;
import com.wynntils.mc.event.SlotWidgetExtractEvent;
import com.wynntils.models.items.items.game.EmeraldPouchItem;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.type.CappedValue;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.INVENTORY)
public class EmeraldPouchFillArcFeature extends Feature {
    @Persisted
    private final Config<Boolean> renderFillArcHotbar = new Config<>(true);

    @Persisted
    private final Config<Boolean> renderFillArcInventory = new Config<>(true);

    public EmeraldPouchFillArcFeature() {
        super(new ProfileDefault.Builder()
                .enabledFor(ConfigProfile.DEFAULT, ConfigProfile.NEW_PLAYER)
                .build());
    }

    @SubscribeEvent
    public void onHotbarSlotExtractPost(HotbarSlotExtractEvent.Post e) {
        if (!renderFillArcHotbar.get()) return;
        extractFilledArc(e.getGuiGraphics(), e.getItemStack(), e.getX(), e.getY());
    }

    @SubscribeEvent
    public void onSlotWidgetExtractPost(SlotWidgetExtractEvent.Post e) {
        if (!renderFillArcInventory.get()) return;
        extractFilledArc(e.getGuiGraphics(), e.getSlot().getItem(), e.itemX(), e.itemY());
    }

    private void extractFilledArc(GuiGraphicsExtractor guiGraphics, ItemStack itemStack, int slotX, int slotY) {
        Optional<EmeraldPouchItem> optionalItem = Models.Item.asWynnItem(itemStack, EmeraldPouchItem.class);

        if (optionalItem.isEmpty()) return;

        CappedValue capacity = new CappedValue(
                optionalItem.get().getValue(), optionalItem.get().getCapacity());

        // calculate color of arc
        float capacityFraction = (float) capacity.current() / capacity.max();
        int colorInt = Mth.hsvToRgb((1 - capacityFraction) / 3f, 1f, 1f);
        CustomColor color = CustomColor.fromInt(colorInt).withAlpha(160);

        // The amount of ring to render
        float ringFraction = Math.min(1f, capacityFraction);

        // draw
        RenderUtils.drawArc(guiGraphics, color, slotX - 2, slotY - 2, ringFraction, 8, 10);
    }
}
