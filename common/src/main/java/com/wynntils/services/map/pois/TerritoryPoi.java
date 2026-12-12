/*
 * Copyright © Wynntils 2022-2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.services.map.pois;

import com.wynntils.core.components.Models;
import com.wynntils.core.text.StyledText;
import com.wynntils.models.territories.TerritoryInfo;
import com.wynntils.models.territories.TerritoryInfo.TerritoryLocation;
import com.wynntils.screens.maps.GuildMapScreen;
import com.wynntils.services.map.type.DisplayPriority;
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
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class TerritoryPoi implements Poi {
    private final PoiLocation territoryCenter;
    private final int width;
    private final int height;

    private final TerritoryInfo territoryInfo;

    public TerritoryPoi(TerritoryInfo territoryInfo) {
        this(territoryInfo.getLocation(), territoryInfo);
    }

    public TerritoryPoi(TerritoryLocation bounds, TerritoryInfo territoryInfo) {
        this.territoryInfo = territoryInfo;
        this.width = bounds.endX() - bounds.startX();
        this.height = bounds.endZ() - bounds.startZ();
        this.territoryCenter =
                new PoiLocation((bounds.startX() + bounds.endX()) / 2, 0, (bounds.startZ() + bounds.endZ()) / 2);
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

        List<CustomColor> colors;
        if (territoryInfo != null
                && McUtils.screen() instanceof GuildMapScreen guildMapScreen
                && guildMapScreen.isResourceMode()) {
            colors = territoryInfo.getResourceColors();
        } else if (territoryInfo.getGuildInfo() == TerritoryInfo.GuildInfo.NONE) {
            // Uncaptured territory at season reset
            colors = List.of(CommonColors.WHITE);
        } else {
            colors = List.of(territoryInfo
                    .getGuildInfo()
                    .color()
                    .orElseGet(() -> Models.Guild.getColor(territoryInfo.getGuild())));
        }

        RenderUtils.drawMulticoloredRect(
                guiGraphics,
                colors.stream().map(x -> x.withAlpha(80)).toList(),
                actualRenderX,
                actualRenderZ,
                renderWidth,
                renderHeight);
        RenderUtils.drawMulticoloredRectBorders(
                guiGraphics, colors, actualRenderX, actualRenderZ, renderWidth, renderHeight, 1.5f, 0.5f);

        if (territoryInfo.isHeadquarters()) {
            RenderUtils.drawTexturedRect(
                    guiGraphics,
                    Texture.GUILD_HEADQUARTERS,
                    actualRenderX + renderWidth / 2f - Texture.GUILD_HEADQUARTERS.width() / 2f,
                    actualRenderZ + renderHeight / 2f - Texture.GUILD_HEADQUARTERS.height() / 2f);
        } else {
            String mapText;
            if (McUtils.screen() instanceof GuildMapScreen guildMapScreen && guildMapScreen.isTerritoryNameMode()) {
                mapText = Arrays.stream(territoryInfo.getName().split(" "))
                        .map(s -> s.substring(0, 1))
                        .collect(Collectors.joining());
            } else {
                mapText = territoryInfo.getGuildPrefix();
            }
            FontRenderer.getInstance()
                    .renderAlignedTextInBox(
                            guiGraphics,
                            StyledText.fromString(mapText),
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

        Models.GuildAttackTimer.getAttackTimerForTerritory(territoryInfo.getFriendlyName())
                .ifPresent(attackTimer -> {
                    final String timeLeft = attackTimer.timerString();

                    FontRenderer.getInstance()
                            .renderAlignedTextInBox(
                                    guiGraphics,
                                    StyledText.fromString(timeLeft),
                                    actualRenderX,
                                    actualRenderX + renderWidth,
                                    actualRenderZ,
                                    actualRenderZ + renderHeight,
                                    0,
                                    CommonColors.WHITE,
                                    HorizontalAlignment.CENTER,
                                    VerticalAlignment.BOTTOM,
                                    TextShadow.OUTLINE);
                });

        if (hovered) {
            FontRenderer.getInstance()
                    .renderAlignedTextInBox(
                            guiGraphics,
                            StyledText.fromString(territoryInfo.getFriendlyName()),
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
    public PoiLocation getLocation() {
        return territoryCenter;
    }

    @Override
    public boolean hasStaticLocation() {
        return true;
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
        return getTerritoryInfo().getName();
    }

    @Override
    public DisplayPriority getDisplayPriority() {
        return DisplayPriority.HIGHEST;
    }

    public TerritoryInfo getTerritoryInfo() {
        return territoryInfo;
    }
}
