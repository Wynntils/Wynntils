/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.container.widgets;

import com.google.common.collect.Lists;
import com.wynntils.screens.base.widgets.WynntilsButton;
import com.wynntils.utils.render.RenderUtils;
import com.wynntils.utils.render.Texture;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;

public abstract class CharacterInfoButton extends WynntilsButton {
    // Lines the scroll up with where Wynncraft draws its own, relative to the container
    public static final int SCROLL_OFFSET = -28;

    protected static final int LEFT_X = 31;
    protected static final int CENTER_X = 58;
    protected static final int RIGHT_X = 176;
    private static final int BUTTON_Y = 15;

    private final Texture texture;
    private final Texture hoveredTexture;
    private final List<Component> tooltip;

    protected CharacterInfoButton(
            ContainerScreen screen,
            int scrollX,
            Texture texture,
            Texture hoveredTexture,
            Component message,
            List<Component> tooltip) {
        super(
                screen.leftPos + SCROLL_OFFSET + scrollX,
                screen.topPos + SCROLL_OFFSET + BUTTON_Y,
                texture.width(),
                texture.height(),
                message);
        this.texture = texture;
        this.hoveredTexture = hoveredTexture;
        this.tooltip = tooltip;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics) {
        RenderUtils.drawTexturedRect(guiGraphics, isHovered ? hoveredTexture : texture, getX(), getY());

        if (isHovered && !tooltip.isEmpty()) {
            guiGraphics.setTooltipForNextFrame(
                    Lists.transform(tooltip, Component::getVisualOrderText),
                    guiGraphics.mouseX(),
                    guiGraphics.mouseY());
        }
    }
}
