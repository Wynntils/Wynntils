/*
 * Copyright © Wynntils 2026.
 * This file is released under LGPLv3. See LICENSE for full license details.
 */
package com.wynntils.screens.buildloadouts.widgets;

import com.wynntils.core.text.StyledText;
import com.wynntils.utils.colors.CustomColor;
import com.wynntils.utils.render.FontRenderer;
import com.wynntils.utils.render.type.HorizontalAlignment;
import com.wynntils.utils.render.type.TextShadow;
import com.wynntils.utils.render.type.VerticalAlignment;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class StatusLineWidget extends AbstractWidget {
    private final StyledText text;
    private final CustomColor color;
    private final HorizontalAlignment alignment;

    public StatusLineWidget(
            StyledText text, CustomColor color, HorizontalAlignment alignment, int x, int y, int width, int height) {
        super(x, y, width, height, Component.literal("Status Line Widget"));
        this.text = text;
        this.color = color;
        this.alignment = alignment;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics) {
        FontRenderer.getInstance()
                .renderText(
                        guiGraphics,
                        text,
                        alignment == HorizontalAlignment.CENTER ? getX() + this.width / 2f : getX(),
                        getY(),
                        color,
                        alignment,
                        VerticalAlignment.TOP,
                        TextShadow.NORMAL);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        return false;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {}
}
