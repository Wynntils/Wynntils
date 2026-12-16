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
import com.wynntils.core.text.CommonStyles;
import com.wynntils.core.text.StyledText;
import com.wynntils.core.text.fonts.WynnFont;
import com.wynntils.core.text.fonts.wynnfonts.WynncraftKeybindsFont;
import com.wynntils.handlers.tooltip.builders.CraftedItemRecipeTooltipBuilder;
import com.wynntils.handlers.tooltip.type.ItemSourceType;
import com.wynntils.mc.event.ContainerClickEvent;
import com.wynntils.mc.event.ContainerRenderEvent;
import com.wynntils.mc.event.MouseScrollEvent;
import com.wynntils.models.containers.containers.CraftingStationContainer;
import com.wynntils.models.gear.type.GearAttackSpeed;
import com.wynntils.models.gear.type.GearTier;
import com.wynntils.models.profession.type.CraftedItemRecipe;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Util;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import org.joml.Vector2i;
import org.joml.Vector2ic;

@ConfigCategory(Category.UI)
public class CraftedPreviewFeature extends Feature {
    private CraftedItemRecipe cachedItemRecipe;
    private List<ClientTooltipComponent> cachedTooltip;
    int cachedPage = -1;
    int currentPage = 0;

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
            if (cachedItemRecipe != Models.Crafting.getCurrentCraftedItem() || currentPage != cachedPage) {
                cachedItemRecipe = Models.Crafting.getCurrentCraftedItem();
                CraftedItemRecipeTooltipBuilder tooltipBuilder = Handlers.Tooltip.buildNew(
                        cachedItemRecipe, ItemSourceType.CRAFTED_PREVIEW, "From crafted preview", currentPage);
                cachedTooltip = tooltipBuilder.getTooltipLines(Models.Character.getClassType()).stream()
                        .map(Component::getVisualOrderText)
                        .map(ClientTooltipComponent::create)
                        .collect(Util.toMutableList());
                cachedPage = currentPage;
            }

            // Ensure it renders underneath profession highlight button
            int yOffset = 0;
            if (Managers.Feature.getFeatureInstance(ProfessionHighlightFeature.class)
                    .isEnabled()) {
                yOffset += 28;
            }

            if (cachedItemRecipe.getCraftedItemType().isWeapon()) {
                MutableComponent scrollComponent = Component.empty()
                        .append(WynnFont.asFont("middle_click", WynncraftKeybindsFont.class))
                        .append(" ")
                        .append(Component.translatable("feature.wynntils.craftedPreview.changeAttackSpeed")
                                .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT));

                FontRenderer.getInstance()
                        .renderText(
                                event.getGuiGraphics(),
                                StyledText.fromComponent(scrollComponent),
                                screen.leftPos + screen.imageWidth + 18,
                                screen.topPos - 8 + yOffset,
                                CommonColors.WHITE,
                                HorizontalAlignment.LEFT,
                                VerticalAlignment.TOP,
                                TextShadow.NORMAL);
            }

            event.getGuiGraphics()
                    .tooltip(
                            FontRenderer.getInstance().getFont(),
                            cachedTooltip,
                            screen.leftPos + screen.imageWidth + 12,
                            screen.topPos + 12 + yOffset,
                            PassiveTooltipPositioner.INSTANCE,
                            GearTier.CRAFTED.getTooltipStyle(false),
                            0);
        } else {
            currentPage = 0;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onContainerClick(ContainerClickEvent event) {
        if (!Models.Crafting.hasValidCraft()) return;
        if (event.getSlotNum() != -999) return;

        Screen screen = McUtils.screen();

        if (!(screen instanceof AbstractContainerScreen<?> gui)) return;

        for (Renderable renderable : gui.renderables) {
            if (renderable instanceof AbstractWidget abstractWidget && abstractWidget.isHovered()) {
                return;
            }
        }

        currentPage = (currentPage + 1) % 3;
    }

    @SubscribeEvent
    public void onContainerScroll(MouseScrollEvent event) {
        if (!Models.Crafting.hasValidCraft()) return;

        Screen screen = McUtils.screen();

        if (!(screen instanceof AbstractContainerScreen<?>)) return;

        GearAttackSpeed currentAttackSpeed = Models.Crafting.getAttackSpeed();
        GearAttackSpeed[] craftingSpeeds = currentAttackSpeed.craftingSpeeds();
        int direction = event.isScrollingUp() ? 1 : -1;
        int currentIndex = Arrays.asList(craftingSpeeds).indexOf(currentAttackSpeed);

        if (currentIndex == -1) {
            Models.Crafting.setAttackSpeed(GearAttackSpeed.NORMAL);
        } else {
            currentIndex = (currentIndex + direction + craftingSpeeds.length) % craftingSpeeds.length;
            Models.Crafting.setAttackSpeed(craftingSpeeds[currentIndex]);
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
