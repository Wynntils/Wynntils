/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.map.pois;

import com.wynntils.core.components.Models;
import com.wynntils.core.text.StyledText;
import com.wynntils.models.emeralds.type.EmeraldUnits;
import com.wynntils.models.items.items.gui.TerritoryItem;
import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.models.territories.TerritoryInfo.TerritoryLocation;
import com.wynntils.models.territories.type.GuildResource;
import com.wynntils.models.territories.type.TerritoryConnectionType;
import com.wynntils.models.territories.type.TerritoryUpgrade;
import com.wynntils.screens.territorymanagement.TerritoryManagementHolder;
import com.wynntils.screens.territorymanagement.TerritoryManagementScreen;
import com.wynntils.services.map.type.DisplayPriority;
import com.wynntils.services.map.type.TerritoryInfoType;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.mc.McUtils;
import com.wynntils.utils.mc.type.PoiLocation;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class ManageTerritoryPoi implements Poi {
    private final Supplier<TerritoryItem> territoryItemSupplier;
    private final TerritoryManagementHolder holder;
    private final TerritoryInfo territoryInfo;
    private final ItemStack itemStack;
    private final PoiLocation territoryCenter;
    private final int width;
    private final int height;

    private TerritoryItem territoryItemCache;

    public ManageTerritoryPoi(
            TerritoryManagementHolder holder,
            TerritoryLocation bounds,
            TerritoryInfo territoryInfo,
            ItemStack itemStack,
            Supplier<TerritoryItem> territoryItemSupplier) {
        this.holder = holder;
        this.territoryInfo = territoryInfo;
        this.itemStack = itemStack;
        this.territoryItemSupplier = territoryItemSupplier;
        this.width = bounds.endX() - bounds.startX();
        this.height = bounds.endZ() - bounds.startZ();
        this.territoryCenter = new PoiLocation(bounds.startX() + width / 2, null, bounds.startZ() + height / 2);

        getTerritoryItem();
    }

    @Override
    public PoiLocation getLocation() {
        return territoryCenter;
    }

    @Override
    public DisplayPriority getDisplayPriority() {
        return DisplayPriority.HIGHEST;
    }

    @Override
    public boolean hasStaticLocation() {
        return true;
    }

    @Override
    public void renderAt(
            GuiGraphicsExtractor guiGraphics,
            float renderX,
            float renderY,
            boolean hovered,
            float scale,
            float zoomRenderScale,
            float zoomLevel,
            boolean showLabels) {
        final float renderWidth = width * zoomRenderScale;
        final float renderHeight = height * zoomRenderScale;
        final float actualRenderX = renderX - renderWidth / 2f;
        final float actualRenderZ = renderY - renderHeight / 2f;

        TerritoryItem territoryItem = getTerritoryItem();

        List<CustomColor> colors = new ArrayList<>();
        if (McUtils.screen() instanceof TerritoryManagementScreen territoryManagementScreen) {
            TerritoryInfoType infoType = territoryManagementScreen.getInfoType();
            switch (infoType) {
                case DEFENSE:
                    colors.add(CustomColor.fromChatFormatting(
                            territoryItem.getDefenseDifficulty().getDefenceColor()));
                    if (territoryItem.getUpgrades().getOrDefault(TerritoryUpgrade.TOWER_MULTI_ATTACKS, 0) > 0) {
                        colors.add(CustomColor.fromHSV(1 / 2f, 0.8f, 0.9f, 1));
                    }
                    break;
                case PRODUCTION:
                    colors = territoryItem.getProductionColors();
                    break;
                case SEEKING:
                    colors = territoryItem.getSeekingColors();
                    break;
                case TREASURY:
                    colors.add(territoryItem.getTreasuryColor());
                    break;
                default:
                    colors.add(CommonColors.WHITE);
            }
        } else {
            colors.add(CommonColors.WHITE);
        }

        RenderUtils.drawMulticoloredRect(
                guiGraphics,
                colors.stream().map(x -> x.withAlpha(80)).toList(),
                actualRenderX,
                actualRenderZ,
                renderWidth,
                renderHeight);
        if (holder.territoryConnections().get(territoryItem) == TerritoryConnectionType.UNCONNECTED) {
            RenderUtils.drawRectBorders(
                    guiGraphics,
                    CommonColors.RED,
                    actualRenderX,
                    actualRenderZ,
                    actualRenderX + renderWidth,
                    actualRenderZ + renderHeight,
                    1.5f);
        } else {
            RenderUtils.drawMulticoloredRectBorders(
                    guiGraphics, colors, actualRenderX, actualRenderZ, renderWidth, renderHeight, 1.5f, 0.5f);
        }

        // Render the territory production type icons
        Set<GuildResource> productionTypes = territoryItem.getProduction().keySet().stream()
                .filter(GuildResource::isMaterialResource)
                .collect(Collectors.toUnmodifiableSet());

        if (!productionTypes.isEmpty() && zoomRenderScale >= 0.2f) {
            // Render the production types

            int iconYOffset = 4;
            if (territoryItem.isSelected() || territoryItem.isPending() || territoryItem.isHeadquarters()) {
                iconYOffset += 4;
            }

            if (productionTypes.size() <= 2) {
                GuildResource productionType = productionTypes.iterator().next();
                String symbol = productionType.getPrettySymbol().trim();
                symbol += productionTypes.size() == 2
                        ? productionTypes.iterator().next().getPrettySymbol().trim()
                        : "";
                if (territoryItem.getDoubleResource()) {
                    symbol += symbol;
                }

                FontRenderer.getInstance()
                        .renderAlignedTextInBox(
                                guiGraphics,
                                StyledText.fromString(symbol),
                                actualRenderX,
                                actualRenderX + renderWidth + (territoryItem.getDoubleEmeralds() ? 8 : 0),
                                actualRenderZ + renderHeight / 2 + iconYOffset,
                                actualRenderZ + renderHeight,
                                0,
                                CommonColors.WHITE,
                                HorizontalAlignment.CENTER,
                                VerticalAlignment.TOP,
                                TextShadow.NORMAL);

                // Render E icon separately so we can shift it down to be aligned
                if (territoryItem.getDoubleEmeralds()) {
                    FontRenderer.getInstance()
                            .renderAlignedTextInBox(
                                    guiGraphics,
                                    StyledText.fromComponent(Component.literal(EmeraldUnits.EMERALD.getSymbol())
                                            .withStyle(ChatFormatting.GREEN)),
                                    actualRenderX,
                                    actualRenderX + renderWidth - 8,
                                    actualRenderZ + renderHeight / 2 + iconYOffset + 1,
                                    actualRenderZ + renderHeight,
                                    0,
                                    CommonColors.WHITE,
                                    HorizontalAlignment.CENTER,
                                    VerticalAlignment.TOP,
                                    TextShadow.NORMAL);
                }
            } else {
                int i = 0;
                for (GuildResource productionType : productionTypes) {
                    String symbol = productionType.getPrettySymbol().trim();
                    FontRenderer.getInstance()
                            .renderText(
                                    guiGraphics,
                                    StyledText.fromString(symbol),
                                    actualRenderX + renderWidth / 2 + i * 8 - 12,
                                    actualRenderZ + renderHeight / 2 + iconYOffset,
                                    CommonColors.WHITE,
                                    HorizontalAlignment.CENTER,
                                    VerticalAlignment.TOP,
                                    TextShadow.NORMAL);
                    i++;
                }
            }
        }

        if (territoryItem.isPending() && !territoryItem.isSelected()) {
            RenderUtils.drawTexturedRect(
                    guiGraphics,
                    Texture.CHECKMARK_GRAY,
                    actualRenderX + renderWidth / 2f - Texture.CHECKMARK_GRAY.width() / 2f,
                    actualRenderZ + renderHeight / 2f - Texture.CHECKMARK_GRAY.height() / 2f);
        } else if (!territoryItem.isPending() && territoryItem.isSelected()) {
            RenderUtils.drawTexturedRect(
                    guiGraphics,
                    Texture.CHECKMARK_GREEN,
                    actualRenderX + renderWidth / 2f - Texture.CHECKMARK_GREEN.width() / 2f,
                    actualRenderZ + renderHeight / 2f - Texture.CHECKMARK_GREEN.height() / 2f);
        } else if (territoryItem.isPending() && territoryItem.isSelected()) {
            RenderUtils.drawTexturedRect(
                    guiGraphics,
                    Texture.CHECKMARK_YELLOW,
                    actualRenderX + renderWidth / 2f - Texture.CHECKMARK_YELLOW.width() / 2f,
                    actualRenderZ + renderHeight / 2f - Texture.CHECKMARK_YELLOW.height() / 2f);

        } else if (territoryItem.isHeadquarters()) {
            RenderUtils.drawTexturedRect(
                    guiGraphics,
                    Texture.GUILD_HEADQUARTERS,
                    actualRenderX + renderWidth / 2f - Texture.GUILD_HEADQUARTERS.width() / 2f,
                    actualRenderZ + renderHeight / 2f - Texture.GUILD_HEADQUARTERS.height() / 2f);
        } else {
            String shortName = Arrays.stream(territoryItem.getName().split(" "))
                    .map(s -> s.substring(0, 1))
                    .collect(Collectors.joining());
            FontRenderer.getInstance()
                    .renderAlignedTextInBox(
                            guiGraphics,
                            StyledText.fromString(shortName),
                            actualRenderX,
                            actualRenderX + renderWidth,
                            actualRenderZ,
                            actualRenderZ + renderHeight,
                            0,
                            colors.getFirst(),
                            HorizontalAlignment.CENTER,
                            VerticalAlignment.MIDDLE,
                            TextShadow.OUTLINE);
        }

        if (hovered) {
            FontRenderer.getInstance()
                    .renderAlignedTextInBox(
                            guiGraphics,
                            StyledText.fromString(territoryItem.getName()),
                            actualRenderX,
                            actualRenderX + renderWidth,
                            actualRenderZ,
                            actualRenderZ + renderHeight,
                            0,
                            CommonColors.WHITE,
                            HorizontalAlignment.CENTER,
                            VerticalAlignment.TOP,
                            TextShadow.OUTLINE);
        }
    }

    @Override
    public int getWidth(float mapZoom, float scale) {
        return (int) (width * mapZoom);
    }

    @Override
    public int getHeight(float mapZoom, float scale) {
        return (int) (height * mapZoom);
    }

    @Override
    public String getName() {
        return territoryItemCache.getName();
    }

    public TerritoryInfo getTerritoryInfo() {
        TerritoryInfo latest = Models.Territory.getTerritoryInfoForManagement(getName());
        return latest == null ? territoryInfo : latest;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public void onClick() {
        holder.territoryItemClicked(getTerritoryItem());
    }

    public TerritoryItem getTerritoryItem() {
        return tryGetUpdatedTerritoryItem();
    }

    private TerritoryItem tryGetUpdatedTerritoryItem() {
        TerritoryItem territoryItem = territoryItemSupplier.get();
        if (territoryItem != null) {
            territoryItemCache = territoryItem;
        }
        return territoryItemCache;
    }
}
