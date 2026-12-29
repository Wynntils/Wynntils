/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.features.inventory;

import com.mojang.blaze3d.platform.InputConstants;
import com.wynntils.core.components.Managers;
import com.wynntils.core.components.Models;
import com.wynntils.core.consumers.features.Feature;
import com.wynntils.core.consumers.features.ProfileDefault;
import com.wynntils.core.persisted.Persisted;
import com.wynntils.core.persisted.config.Category;
import com.wynntils.core.persisted.config.Config;
import com.wynntils.core.persisted.config.ConfigCategory;
import com.wynntils.core.text.StyledText;
import com.wynntils.mc.event.ContainerContentsExtractEvent;
import com.wynntils.models.containers.containers.CharacterInfoContainer;
import com.wynntils.models.containers.containers.EmeraldPouchContainer;
import com.wynntils.models.containers.containers.personal.PersonalStorageContainer;
import com.wynntils.models.emeralds.type.EmeraldUnits;
import com.wynntils.screens.bulkbuy.widgets.BulkBuyWidget;
import com.wynntils.screens.itemsharing.SavedItemsScreen;
import com.wynntils.screens.playerviewer.PlayerViewerScreen;
import com.wynntils.utils.StringUtils;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.mc.KeyboardUtils;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.neoforged.bus.api.SubscribeEvent;

@ConfigCategory(Category.INVENTORY)
public class InventoryEmeraldCountFeature extends Feature {
    private static final int TEXTURE_SIZE = 28;

    @Persisted
    private final Config<EmeraldCountType> emeraldCountType = new Config<>(EmeraldCountType.TEXTURE);

    @Persisted
    private final Config<TextDisplaySide> textDisplaySide = new Config<>(TextDisplaySide.LEFT);

    @Persisted
    private final Config<Boolean> showInventoryEmeraldCount = new Config<>(true);

    @Persisted
    private final Config<Boolean> showContainerEmeraldCount = new Config<>(true);

    @Persisted
    private final Config<Boolean> showZerosInEmeraldCount = new Config<>(true);

    @Persisted
    private final Config<Boolean> combineInventoryAndContainer = new Config<>(false);

    @Persisted
    private final Config<Boolean> smartEmeraldPouchRendering = new Config<>(true);

    public InventoryEmeraldCountFeature() {
        super(
                ProfileDefault.onlyDefault(),
                List.of(
                        ConfigDependency.functionality(Models.Emerald.countEmeralds),
                        ConfigDependency.customization(Models.Emerald.recountInterval)));
    }

    @SubscribeEvent
    public void onContainerContentsExtract(ContainerContentsExtractEvent event) {
        Screen screen = McUtils.screen();
        if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) return;
        if (isExcludedContainer(screen)) return;

        // Always draw top part, which is all there is if it is inventory,
        // and all there is if we combine them, otherwise it is just the
        // container
        boolean isInventory = (event.getScreen().getMenu().containerId == 0);
        boolean applySmartPouch = Models.Container.getCurrentContainer() instanceof EmeraldPouchContainer
                && smartEmeraldPouchRendering.get();
        int topEmeralds;
        if (isInventory) {
            if (!showInventoryEmeraldCount.get()) return;
            topEmeralds = Models.Emerald.getAmountInInventory();
        } else {
            topEmeralds = 0;
            if (showContainerEmeraldCount.get()) topEmeralds += Models.Emerald.getAmountInContainer();
            // When smart pouch rendering is active, we always show container and inventory separately, so don't combine
            // them into the top count
            if (!applySmartPouch && combineInventoryAndContainer.get() && showInventoryEmeraldCount.get()) {
                topEmeralds += Models.Emerald.getAmountInInventory();
            }
        }

        int topTextureX = containerScreen.leftPos;
        int bottomTextureX = containerScreen.leftPos;
        int textX = (textDisplaySide.get() == TextDisplaySide.LEFT)
                ? containerScreen.leftPos + 2
                : screen.width - containerScreen.leftPos - 2;

        // region Container-specific Exceptions
        if (Models.Container.getCurrentContainer() instanceof PersonalStorageContainer
                && Managers.Feature.getFeatureInstance(PersonalStorageUtilitiesFeature.class)
                        .isEnabled()) {
            topTextureX -= Texture.BANK_PANEL.width() + 10;
        }

        for (Renderable r : event.getScreen().renderables) {
            if (r instanceof BulkBuyWidget bulkBuyWidget) {
                topTextureX -= (int) ((Texture.BULK_BUY_PANEL.width() + 1)
                        * bulkBuyWidget.getAnimationPercentage().getAnimationWithoutUpdate());
                break; // usually only one bulk buy widget is present, but just in case
            }
        }
        // endregion

        int bottomEmeralds = Models.Emerald.getAmountInInventory();

        // When in an Emerald Pouch with smart rendering, subtract the pouch's value
        // from the inventory count to avoid duplication (the pouch's emeralds are already
        // shown in the container count above)
        if (applySmartPouch) {
            bottomEmeralds = Math.max(0, bottomEmeralds - Models.Emerald.getAmountInContainer());
        }

        boolean displayBottom = !isInventory
                && (applySmartPouch || !combineInventoryAndContainer.get())
                && showInventoryEmeraldCount.get()
                && bottomEmeralds != 0;
        if (topEmeralds != 0) {
            int y = isInventory ? containerScreen.topPos - 9 : containerScreen.topPos;
            switch (emeraldCountType.get()) {
                case TEXT -> extractTextCount(event.getGuiGraphics(), textX, y, topEmeralds);
                case TEXTURE -> {
                    if (displayBottom) { // ensure we don't overlap with bottom textures
                        int topDisplayedTextureCount = (int) Arrays.stream(getRenderableEmeraldAmounts(topEmeralds))
                                .filter(s -> showZerosInEmeraldCount.get() || !s.equals("0"))
                                .count();
                        int textureVerticalSize = topDisplayedTextureCount * TEXTURE_SIZE + 2;
                        int bottomStartY = containerScreen.topPos + containerScreen.imageHeight - TEXTURE_SIZE * 3 - 2;
                        y = Math.min(bottomStartY - textureVerticalSize, y);
                    }
                    extractTexturedCount(event.getGuiGraphics(), topTextureX, y, topEmeralds);
                }
            }
        }

        if (displayBottom) {
            int y = containerScreen.topPos + containerScreen.imageHeight;
            switch (emeraldCountType.get()) {
                case TEXT -> extractTextCount(event.getGuiGraphics(), textX, y + 11, bottomEmeralds);
                case TEXTURE ->
                    extractTexturedCount(
                            event.getGuiGraphics(), bottomTextureX, y - TEXTURE_SIZE * 3 - 2, bottomEmeralds);
            }
        }
    }

    private void extractTextCount(GuiGraphicsExtractor guiGraphics, int x, int y, int emeralds) {
        final HorizontalAlignment emeraldTextAlignment =
                textDisplaySide.get() == TextDisplaySide.LEFT ? HorizontalAlignment.LEFT : HorizontalAlignment.RIGHT;
        final int emeraldTextOffsetX = textDisplaySide.get() == TextDisplaySide.LEFT ? 1 : -1;

        String emeraldText;
        if (KeyboardUtils.isKeyDown(InputConstants.KEY_LSHIFT)) {
            emeraldText = emeralds + EmeraldUnits.EMERALD.getSymbol();
        } else {
            emeraldText = Models.Emerald.getFormattedString(emeralds, showZerosInEmeraldCount.get());
        }

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromString(emeraldText),
                        x + emeraldTextOffsetX,
                        y - 10,
                        0,
                        CommonColors.WHITE,
                        emeraldTextAlignment,
                        VerticalAlignment.TOP,
                        TextShadow.NORMAL);
    }

    private void extractTexturedCount(GuiGraphicsExtractor guiGraphics, int x, int y, int emeralds) {
        String[] emeraldAmounts = getRenderableEmeraldAmounts(emeralds);

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(x, y);

        int renderedCount = 0;

        for (int i = emeraldAmounts.length - 1; i >= 0; i--) {
            String emeraldAmount = emeraldAmounts[i];

            if (!showZerosInEmeraldCount.get() && emeraldAmount.equals("0")) continue;

            final int renderX = -TEXTURE_SIZE;
            final int renderY = renderedCount * TEXTURE_SIZE;
            RenderUtils.drawScalingTexturedRect(
                    guiGraphics, Texture.EMERALD_COUNT_BACKGROUND, renderX, renderY, TEXTURE_SIZE, TEXTURE_SIZE);

            guiGraphics.item(EmeraldUnits.values()[i].getItemStackTemplate().create(), renderX + 6, renderY + 6);

            if (EmeraldUnits.values()[i].getSymbol().equals("stx")) { // Make stx not look like normal LE
                guiGraphics.item(EmeraldUnits.values()[i].getItemStackTemplate().create(), renderX + 3, renderY + 4);
                guiGraphics.item(EmeraldUnits.values()[i].getItemStackTemplate().create(), renderX + 6, renderY + 6);
                guiGraphics.item(EmeraldUnits.values()[i].getItemStackTemplate().create(), renderX + 9, renderY + 8);
            } else {
                // This needs to be separate since Z levels are determined by order here
                guiGraphics.item(EmeraldUnits.values()[i].getItemStackTemplate().create(), renderX + 6, renderY + 6);
            }

            FontRenderer.getInstance()
                    .renderAlignedTextInBox(
                            guiGraphics,
                            StyledText.fromString(emeraldAmount),
                            renderX,
                            renderX + TEXTURE_SIZE - 2,
                            renderY,
                            renderY + TEXTURE_SIZE - 2,
                            0,
                            CommonColors.WHITE,
                            HorizontalAlignment.RIGHT,
                            VerticalAlignment.BOTTOM,
                            TextShadow.OUTLINE);

            renderedCount++;
        }

        guiGraphics.pose().popMatrix();
    }

    private String[] getRenderableEmeraldAmounts(int emeralds) {
        String[] emeraldAmounts = new String[4];
        if (KeyboardUtils.isKeyDown(InputConstants.KEY_LSHIFT)) {
            emeraldAmounts[0] = StringUtils.formatAmount(emeralds);
            emeraldAmounts[1] = StringUtils.formatAmount(emeralds / 64d);
            emeraldAmounts[2] = StringUtils.formatAmount(emeralds / 4096d);
            emeraldAmounts[3] = StringUtils.formatAmount(emeralds / 262144d);
        } else {
            emeraldAmounts = Arrays.stream(Models.Emerald.emeraldsPerUnit(emeralds))
                    .mapToObj(String::valueOf)
                    .toArray(String[]::new);
        }

        return emeraldAmounts;
    }

    private boolean isExcludedContainer(Screen screen) {
        return Models.Container.getCurrentContainer() instanceof CharacterInfoContainer
                || screen instanceof PlayerViewerScreen
                || screen instanceof SavedItemsScreen;
    }

    public enum EmeraldCountType {
        TEXT,
        TEXTURE
    }

    private enum TextDisplaySide {
        RIGHT,
        LEFT
    }
}
