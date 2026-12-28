/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.buildloadouts.widgets;

import com.wynntils.core.components.Models;
import com.wynntils.core.text.StyledText;
import com.wynntils.screens.buildloadouts.BuildLoadoutsScreen;
import com.wynntils.services.loadout.type.Loadout;
import com.wynntils.utils.colors.CommonColors;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class LoadoutMenuOverviewWidget extends AbstractWidget {
    private final int x;
    private final int y;
    private final BuildLoadoutsScreen parent;
    private Loadout cachedLoadout;
    private int cachedLevel;

    public LoadoutMenuOverviewWidget(int x, int y, BuildLoadoutsScreen parent) {
        super(x, y, 98, 68, Component.literal("Loadout Menu Overview Widget"));
        this.x = x;
        this.y = y;
        this.parent = parent;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics, Texture.BUILD_LOADOUTS_WIDGET_BACKGROUND_LIGHT, x, y, this.width, this.height);

        RenderUtils.drawNineSliceScalingTexturedRect(
                guiGraphics, Texture.BUILD_LOADOUTS_MENU_RIBBON, x + 6, y + 2, this.width - 12, 17);

        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromComponent(Component.translatable(
                                "screens.wynntils.buildLoadouts.loadoutMenu.overviewWidget.text")),
                        this.x + 5 + (this.width - 10) / 2f,
                        this.y + 11,
                        CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NORMAL);

        int startY = 26;
        Loadout selectedLoadout = parent.getSelectedLoadout();
        if (selectedLoadout == null) return;

        if (selectedLoadout.hasClassType()) {
            FontRenderer.getInstance()
                    .renderText(
                            guiGraphics,
                            StyledText.fromString(selectedLoadout.getClassType().getName()),
                            this.x + this.width / 2f,
                            this.y + startY,
                            CommonColors.WHITE,
                            HorizontalAlignment.CENTER,
                            VerticalAlignment.MIDDLE,
                            TextShadow.NORMAL);
            startY += 11;
        }

        String archetype = selectedLoadout.getMainArchetype();
        if (archetype != null) {
            String text = archetype;
            if (selectedLoadout.getMainArchetypeColor() != null) {
                text = "§" + selectedLoadout.getMainArchetypeColor() + archetype;
            }
            FontRenderer.getInstance()
                    .renderText(
                            guiGraphics,
                            StyledText.fromString(text),
                            this.x + this.width / 2f,
                            this.y + startY,
                            CommonColors.WHITE,
                            HorizontalAlignment.CENTER,
                            VerticalAlignment.MIDDLE,
                            TextShadow.NORMAL);
            startY += 11;
        }

        int nodeCount = selectedLoadout.getNodeCount();
        if (nodeCount > 0) {
            FontRenderer.getInstance()
                    .renderText(
                            guiGraphics,
                            StyledText.fromString("Nodes: " + nodeCount),
                            this.x + this.width / 2f,
                            this.y + startY,
                            CommonColors.WHITE,
                            HorizontalAlignment.CENTER,
                            VerticalAlignment.MIDDLE,
                            TextShadow.NORMAL);
            startY += 11;
        }

        int level = getLevel(selectedLoadout);
        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        StyledText.fromString("Level: " + level),
                        this.x + this.width / 2f,
                        this.y + startY,
                        level > Models.CombatXp.getCombatLevel().current() ? parent.ERROR_COLOR : CommonColors.WHITE,
                        HorizontalAlignment.CENTER,
                        VerticalAlignment.MIDDLE,
                        TextShadow.NORMAL);
        startY += 11;
    }

    private int getLevel(Loadout loadout) {
        if (loadout != cachedLoadout) {
            cachedLoadout = loadout;
            cachedLevel = loadout.getMaxLevel();
        }
        return cachedLevel;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {}
}
