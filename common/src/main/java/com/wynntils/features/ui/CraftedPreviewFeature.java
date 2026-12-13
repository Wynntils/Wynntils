/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.ui;

import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.persisted.config.ConfigProfile;
import com.wynntils.handlers.tooltip.builders.CraftedItemRecipeTooltipBuilder;
import com.wynntils.handlers.tooltip.type.ItemSourceType;
import com.wynntils.mc.event.ContainerRenderEvent;
import com.wynntils.models.containers.containers.CraftingStationContainer;
import com.wynntils.models.gear.type.GearTier;
import com.wynntils.models.profession.type.CraftedItemRecipe;
import com.wynntils.utils.render.RenderUtils;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.UI)
public class CraftedPreviewFeature extends Feature {
    private CraftedItemRecipe cachedItemRecipe;
    private List<Component> cachedTooltip;

    public CraftedPreviewFeature() {
        super(new ProfileDefault.Builder()
                .enabledFor(ConfigProfile.DEFAULT, ConfigProfile.LITE)
                .build());
    }

    @SubscribeEvent
    public void onContainerRender(ContainerRenderEvent event) {
        if (!(event.getScreen() instanceof ContainerScreen screen)) return;
        if (!(Models.Container.getCurrentContainer() instanceof CraftingStationContainer)) return;

        if (Models.Crafting.hasValidCraft()) {
            if (cachedItemRecipe != Models.Crafting.getCurrentCraftedItem()) {
                cachedItemRecipe = Models.Crafting.getCurrentCraftedItem();
                CraftedItemRecipeTooltipBuilder tooltipBuilder = Handlers.Tooltip.buildNew(
                        cachedItemRecipe, ItemSourceType.CRAFTED_PREVIEW, "From crafted preview");
                cachedTooltip = tooltipBuilder.getTooltipLines(Models.Character.getClassType());
            }

            RenderUtils.renderTooltip(
                    event.getGuiGraphics(),
                    cachedTooltip,
                    screen.leftPos + screen.imageWidth + 4,
                    screen.topPos + 12,
                    GearTier.CRAFTED.getTooltipStyle(false));
        }
    }
}
