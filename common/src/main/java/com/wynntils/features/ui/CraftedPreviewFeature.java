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
import com.wynntils.core.text.CommonStyles;
import com.wynntils.core.text.StyledText;
import com.wynntils.core.text.fonts.WynnFont;
import com.wynntils.core.text.fonts.wynnfonts.WynncraftKeybindsFont;
import com.wynntils.handlers.tooltip.builders.CraftedItemRecipeTooltipBuilder;
import com.wynntils.handlers.tooltip.type.ItemSourceType;
import com.wynntils.mc.event.ContainerClickEvent;
import com.wynntils.mc.event.ContainerContentsExtractEvent;
import com.wynntils.mc.event.MouseScrollEvent;
import com.wynntils.mc.event.TooltipExtractEvent;
import com.wynntils.models.containers.containers.CraftingStationContainer;
import com.wynntils.models.gear.type.GearAttackSpeed;
import com.wynntils.models.gear.type.GearTier;
import com.wynntils.models.profession.type.CraftedItemRecipe;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.mc.TooltipUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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

@ConfigCategory(Category.UI)
public class CraftedPreviewFeature extends Feature {
    private static final ClientTooltipPositioner PREVIEW_POSITIONER =
            (screenWidth, screenHeight, x, y, width, height) -> new Vector2i(x, y);
    private static final int HINT_OFFSET = 20;
    private static final int TOOLTIP_PADDING = 5;

    private boolean renderingPreview;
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
    public void onContainerContentsExtract(ContainerContentsExtractEvent event) {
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

            boolean showHint = cachedItemRecipe.getCraftedItemType().isWeapon();
            int x = screen.leftPos + screen.imageWidth + 12;
            int minY = showHint ? HINT_OFFSET : TOOLTIP_PADDING;
            int availableHeight = screen.height - minY - TOOLTIP_PADDING;
            if (availableHeight <= 0) return;

            int height = TooltipUtils.getTooltipHeight(cachedTooltip);
            float scale = Math.min(1f, (float) availableHeight / height);
            int maxY = screen.height - TOOLTIP_PADDING - (int) Math.ceil(height * scale);
            int y = Math.clamp(screen.topPos + 12, minY, Math.max(minY, maxY));

            if (showHint) {
                MutableComponent scrollComponent = Component.empty()
                        .append(WynnFont.asFont("middle_click", WynncraftKeybindsFont.class))
                        .append(" ")
                        .append(Component.translatable("feature.wynntils.craftedPreview.changeAttackSpeed")
                                .withStyle(CommonStyles.LANGUAGE_WYNNCRAFT));

                FontRenderer.getInstance()
                        .renderText(
                                event.getGuiGraphics(),
                                StyledText.fromComponent(scrollComponent),
                                x + 6,
                                y - HINT_OFFSET,
                                CommonColors.WHITE,
                                HorizontalAlignment.LEFT,
                                VerticalAlignment.TOP,
                                TextShadow.NORMAL);
            }

            GuiGraphicsExtractor graphics = event.getGuiGraphics();
            graphics.pose().pushMatrix();
            renderingPreview = true;
            graphics.pose().translate(x, y);
            graphics.pose().scale(scale, scale);
            graphics.tooltip(
                    FontRenderer.getInstance().getFont(),
                    cachedTooltip,
                    0,
                    0,
                    PREVIEW_POSITIONER,
                    GearTier.CRAFTED.getTooltipStyle(false),
                    0);
            renderingPreview = false;
            graphics.pose().popMatrix();
        } else {
            currentPage = 0;
        }
    }

    // Even though we render with this positioner we need to set it here so tooltip fitting doesn't replace it
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onTooltipExtractPosition(TooltipExtractEvent.Position event) {
        if (!renderingPreview) return;

        event.setPositioner(PREVIEW_POSITIONER);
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
}
