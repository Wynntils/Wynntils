/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.ui;

import com.wynntils.core.components.Handlers;
import com.wynntils.core.components.Managers;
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
import com.wynntils.utils.render.FontRenderer;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.neoforged.bus.api.SubscribeEvent;
import org.joml.Vector2i;
import org.joml.Vector2ic;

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

            // Ensure it renders underneath profession highlight button
            int yOffset = 0;
            if (Managers.Feature.getFeatureInstance(ProfessionHighlightFeature.class)
                    .isEnabled()) {
                yOffset += 22;
            }

            List<ClientTooltipComponent> list = cachedTooltip.stream()
                    .map(Component::getVisualOrderText)
                    .map(ClientTooltipComponent::create)
                    .collect(Util.toMutableList());

            event.getGuiGraphics()
                    .tooltip(
                            FontRenderer.getInstance().getFont(),
                            list,
                            screen.leftPos + screen.imageWidth + 12,
                            screen.topPos + 12 + yOffset,
                            PassiveTooltipPositioner.INSTANCE,
                            GearTier.CRAFTED.getTooltipStyle(false),
                            0);
        }
    }

    private static final class PassiveTooltipPositioner implements ClientTooltipPositioner {
        private static final ClientTooltipPositioner INSTANCE = new PassiveTooltipPositioner();

        @Override
        public Vector2ic positionTooltip(
                int screenWidth, int screenHeight, int mouseX, int mouseY, int tooltipWidth, int tooltipHeight) {
            return new Vector2i(mouseX, mouseY);
        }
    }
}
